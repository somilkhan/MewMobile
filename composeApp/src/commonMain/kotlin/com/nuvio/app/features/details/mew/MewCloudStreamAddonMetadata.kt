package com.nuvio.app.features.details

// Mew: opt-in "Use add-on metadata for CloudStream titles".
//
// A CloudStream route normally shows only what the provider's load() returns, so
// release-style names ("Movie.2023.1080p.WEB-DL") and thin artwork reach the details
// page and the Home hero. With the toggle ON, the CloudStream LoadResponse is kept as
// the playback source of truth and only its presentation fields are replaced by the
// user's meta add-ons (in add-on order) or TMDB:
//
//   1. external id: LoadResponse imdbId/tmdbId, else a *confident* TMDB search match
//      (exact normalized title AND exact year, exactly one candidate); never a guess.
//   2. meta: enabled add-ons supporting meta for that id, in order, then TMDB.
//   3. merge: presentation from the add-on; CloudStream keeps id, type, videos (ids,
//      playback data, watch progress keys). Episode titles/thumbnails are overlaid only
//      on an exact season+episode match.
//   4. any failure or timeout returns the CloudStream meta unchanged.
//
// Default OFF: with the toggle off every function here returns its input untouched.
// Kept out of upstream MetaDetailsRepository.kt (same package). See MEW_INTEGRATION.md.

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.touchlab.kermit.Logger
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.addons.AddonManifest
import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.addons.ManagedAddon
import com.nuvio.app.features.addons.buildAddonResourceUrl
import com.nuvio.app.features.addons.enabledAddons
import com.nuvio.app.features.addons.fetchAddonResponseText
import com.nuvio.app.features.addons.hasPendingEnabledManifests
import com.nuvio.app.features.addons.httpGetText
import com.nuvio.app.features.addons.supportsResource
import com.nuvio.app.features.cloud.parseCloudTitleCached
import com.nuvio.app.features.cloudstream.CloudStreamLoadItem
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.cloudstream.CloudStreamRouteData
import com.nuvio.app.features.cloudstream.normalizeCloudStreamExternalId
import com.nuvio.app.features.cloudstream.parseCloudStreamRouteId
import com.nuvio.app.features.cloudstream.toMetaDetails
import com.nuvio.app.features.home.rememberCloudStreamHomeCopy
import com.nuvio.app.features.tmdb.TmdbMetadataService
import com.nuvio.app.features.tmdb.TmdbService
import com.nuvio.app.features.tmdb.TmdbSettingsRepository
import com.nuvio.app.features.tmdb.buildTmdbUrl
import io.ktor.http.encodeURLParameter
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val cloudStreamAddonMetaLog = Logger.withTag("CloudStreamAddonMeta")

// ---------------------------------------------------------------------------------
// Setting
// ---------------------------------------------------------------------------------

/** The persisted opt-in toggle. Default OFF so current behaviour is unchanged. */
internal object MewCloudStreamAddonMetadataSettings {
    private var loaded = false
    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    fun ensureLoaded() {
        if (loaded) return
        loaded = true
        _enabled.value = runCatching { MewCloudStreamAddonMetadataStorage.loadEnabled() }.getOrNull() ?: false
    }

    fun isEnabled(): Boolean {
        ensureLoaded()
        return _enabled.value
    }

    fun setEnabled(value: Boolean) {
        ensureLoaded()
        if (_enabled.value == value) return
        _enabled.value = value
        runCatching { MewCloudStreamAddonMetadataStorage.saveEnabled(value) }
        // Switching either way must not leave stale presentation behind.
        MewCloudStreamAddonMetadata.clearCaches()
        runCatching { com.nuvio.app.features.home.MewCloudStreamHeroMetadata.clear() }
    }
}

// ---------------------------------------------------------------------------------
// Pure helpers (unit tested)
// ---------------------------------------------------------------------------------

/** A presentation source: merged-in meta plus the add-on (or "TMDB") it came from. */
internal data class MewSourcedMeta(
    val meta: MetaDetails,
    val sourceName: String,
)

/** A TMDB search hit reduced to what the confident-match rule needs. */
internal data class MewTmdbCandidate(
    val tmdbId: Int,
    val title: String?,
    val originalTitle: String?,
    val year: Int?,
)

/** External ids of a CloudStream title. [lookupId] is the id add-ons are asked for. */
internal data class MewCloudStreamExternalId(
    val imdbId: String?,
    val tmdbId: Int?,
) {
    val lookupId: String?
        get() = imdbId ?: tmdbId?.let { "tmdb:$it" }
}

/** Only movie/series CloudStream titles have add-on/TMDB equivalents. */
internal fun isCloudStreamAddonMetaType(type: String): Boolean = type == "movie" || type == "series"

/** LoadResponse ids (CloudStreamModels imdbId/tmdbId); null when the provider set neither. */
internal fun cloudStreamExternalIdOf(imdbId: String?, tmdbId: String?): MewCloudStreamExternalId? {
    val imdb = normalizeCloudStreamExternalId(imdbId)
        ?.substringBefore(':')
        ?.lowercase()
        ?.takeIf { it.length > 2 && it.startsWith("tt") && it.drop(2).all(Char::isDigit) }
    val tmdb = normalizeCloudStreamExternalId(tmdbId)
        ?.removePrefix("tmdb:")
        ?.substringBefore(':')
        ?.toIntOrNull()
        ?.takeIf { it > 0 }
    if (imdb == null && tmdb == null) return null
    return MewCloudStreamExternalId(imdbId = imdb, tmdbId = tmdb)
}

/**
 * Search title + year for a CloudStream name. Reuses the shared release-name cleaner
 * ([parseCloudTitleCached], also used by Cloud library matching); falls back to the
 * trimmed raw name. [knownYear] (LoadResponse/SearchResponse year) wins over a parsed one.
 */
internal fun cleanCloudStreamSearchTitle(name: String, knownYear: Int?): Pair<String, Int?> {
    val parsed = parseCloudTitleCached(name)
    val title = parsed?.title?.takeIf { it.isNotBlank() } ?: name.trim()
    return title to (knownYear ?: parsed?.year)
}

/** Lowercase, "&" as "and", punctuation removed, whitespace collapsed. */
internal fun normalizeCloudStreamMatchTitle(value: String): String =
    value.lowercase()
        .replace("&", " and ")
        .map { if (it.isLetterOrDigit()) it else ' ' }
        .joinToString("")
        .split(' ')
        .filter { it.isNotEmpty() }
        .joinToString(" ")

/**
 * The single TMDB candidate whose title (or original title) equals [title] after
 * normalization AND whose year equals [year]. No year, no match, or more than one
 * distinct match returns null: a wrong poster/plot is worse than the raw name.
 */
internal fun pickConfidentTmdbMatch(
    title: String,
    year: Int?,
    candidates: List<MewTmdbCandidate>,
): MewTmdbCandidate? {
    if (year == null) return null
    val wanted = normalizeCloudStreamMatchTitle(title)
    if (wanted.isEmpty()) return null
    val matches = candidates.filter { candidate ->
        candidate.year == year &&
            listOfNotNull(candidate.title, candidate.originalTitle)
                .any { normalizeCloudStreamMatchTitle(it) == wanted }
    }.distinctBy { it.tmdbId }
    return matches.singleOrNull()
}

/**
 * Overlays add-on episode titles/thumbnails onto CloudStream videos, only where season
 * AND episode numbers match exactly. Ids, availability, playback data and everything
 * else on the CloudStream video are kept.
 */
internal fun overlayCloudStreamEpisodes(
    cloudStreamVideos: List<MetaVideo>,
    addonVideos: List<MetaVideo>,
): List<MetaVideo> {
    if (addonVideos.isEmpty()) return cloudStreamVideos
    val byNumber = HashMap<Pair<Int, Int>, MetaVideo>()
    addonVideos.forEach { video ->
        val season = video.season ?: return@forEach
        val episode = video.episode ?: return@forEach
        byNumber.getOrPut(season to episode) { video }
    }
    return cloudStreamVideos.map { video ->
        val season = video.season ?: return@map video
        val episode = video.episode ?: return@map video
        val match = byNumber[season to episode] ?: return@map video
        video.copy(
            title = match.title.takeIf { it.isNotBlank() } ?: video.title,
            thumbnail = match.thumbnail?.takeIf { it.isNotBlank() } ?: video.thumbnail,
        )
    }
}

private val tmdbPlaceholderName = Regex("""^TMDB \d+$""")

/**
 * CloudStream meta with the add-on's presentation fields. Kept from CloudStream: id,
 * type, videos (only titles/thumbnails overlaid on exact S/E), defaultVideoId, links,
 * imdbId (so no add-on stream/scrobble lookups start from it), more-like-this.
 */
internal fun mergeCloudStreamMetaWithAddon(cloudStream: MetaDetails, addon: MetaDetails): MetaDetails {
    fun String?.orKeep(fallback: String?): String? = this?.takeIf { it.isNotBlank() } ?: fallback
    val addonName = addon.name.trim().takeIf { it.isNotEmpty() && !tmdbPlaceholderName.matches(it) }
    return cloudStream.copy(
        name = addonName ?: cloudStream.name,
        poster = addon.poster.orKeep(cloudStream.poster),
        background = addon.background.orKeep(cloudStream.background),
        logo = addon.logo.orKeep(cloudStream.logo),
        description = addon.description.orKeep(cloudStream.description),
        releaseInfo = addon.releaseInfo.orKeep(cloudStream.releaseInfo),
        imdbRating = addon.imdbRating.orKeep(cloudStream.imdbRating),
        ageRating = addon.ageRating.orKeep(cloudStream.ageRating),
        runtime = addon.runtime.orKeep(cloudStream.runtime),
        genres = addon.genres.ifEmpty { cloudStream.genres },
        cast = addon.cast.ifEmpty { cloudStream.cast },
        director = addon.director.ifEmpty { cloudStream.director },
        writer = addon.writer.ifEmpty { cloudStream.writer },
        trailers = addon.trailers.ifEmpty { cloudStream.trailers },
        videos = if (cloudStream.type == "series") {
            overlayCloudStreamEpisodes(cloudStream.videos, addon.videos)
        } else {
            cloudStream.videos
        },
    )
}

/** One meta add-on in the user's add-on order; [fetch] returns its parsed meta. */
internal class MewMetaAddonSource(
    val name: String,
    val fetch: suspend () -> MetaDetails?,
)

/**
 * Enabled add-ons that serve `meta` for [type]/[id], in the user's add-on list order
 * (the same priority MetaDetailsRepository uses). Disabled or manifest-less add-ons
 * are skipped.
 */
internal fun orderedCloudStreamMetaAddons(addons: List<ManagedAddon>, type: String, id: String): List<AddonManifest> =
    addons.enabledAddons()
        .mapNotNull { it.manifest }
        .filter { it.supportsResource("meta", type, id) }

/**
 * The first add-on (in priority order) that returns a named meta. A failing, timing
 * out or empty add-on is skipped and the next one is asked; null when none answered.
 */
internal suspend fun firstCloudStreamAddonMeta(
    sources: List<MewMetaAddonSource>,
    perSourceTimeoutMs: Long,
): MewSourcedMeta? {
    for (source in sources) {
        val meta = try {
            withTimeoutOrNull(perSourceTimeoutMs) { source.fetch() }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            cloudStreamAddonMetaLog.w { "CS add-on meta failed source=${source.name} errorClass=${error::class.simpleName}" }
            null
        }
        if (meta != null && meta.name.isNotBlank()) return MewSourcedMeta(meta = meta, sourceName = source.name)
    }
    return null
}

/**
 * Source chain for one title: add-ons by IMDb id, then add-ons by `tmdb:<id>`, then
 * TMDB itself. A TMDB failure returns null (the caller keeps CloudStream data).
 */
internal suspend fun resolveCloudStreamMetaChain(
    externalId: MewCloudStreamExternalId,
    fromAddons: suspend (id: String) -> MewSourcedMeta?,
    fromTmdb: suspend () -> MewSourcedMeta?,
): MewSourcedMeta? {
    externalId.imdbId?.let { imdb -> fromAddons(imdb)?.let { return it } }
    externalId.tmdbId?.let { tmdb -> fromAddons("tmdb:$tmdb")?.let { return it } }
    return try {
        fromTmdb()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        cloudStreamAddonMetaLog.w { "CS TMDB meta failed errorClass=${error::class.simpleName}" }
        null
    }
}

// ---------------------------------------------------------------------------------
// Resolver (dependencies injected for tests)
// ---------------------------------------------------------------------------------

internal class MewCloudStreamAddonMetaResolver(
    private val isEnabled: () -> Boolean,
    /** TMDB search for (title, year, nuvio type); empty on failure. */
    private val searchTmdb: suspend (title: String, year: Int, type: String) -> List<MewTmdbCandidate>,
    /** TMDB id -> IMDb id (Cinemeta-style add-ons only know tt ids); null when unknown. */
    private val tmdbToImdb: suspend (tmdbId: Int, type: String) -> String?,
    /** Enabled meta add-ons in user order, then TMDB; null when none answered. */
    private val fetchMeta: suspend (type: String, externalId: MewCloudStreamExternalId) -> MewSourcedMeta?,
    private val searchTimeoutMs: Long = SEARCH_TIMEOUT_MS,
    private val totalTimeoutMs: Long = TOTAL_TIMEOUT_MS,
) {
    /**
     * External id for a title: provider ids first, then a confident TMDB match.
     * Never throws (except cancellation); null keeps the CloudStream data.
     */
    suspend fun resolveExternalId(
        name: String,
        year: Int?,
        type: String,
        imdbId: String?,
        tmdbId: String?,
    ): MewCloudStreamExternalId? {
        cloudStreamExternalIdOf(imdbId, tmdbId)?.let { return it }
        val (title, searchYear) = cleanCloudStreamSearchTitle(name, year)
        if (searchYear == null || title.isBlank()) return null
        val candidates = guarded(searchTimeoutMs) { searchTmdb(title, searchYear, type) }.orEmpty()
        val match = pickConfidentTmdbMatch(title, searchYear, candidates) ?: return null
        return MewCloudStreamExternalId(imdbId = null, tmdbId = match.tmdbId)
    }

    /**
     * Presentation meta for a CloudStream title, or null (OFF, unsupported type, no
     * confident id, every source failed, or the total timeout).
     */
    suspend fun fetchPresentation(
        name: String,
        year: Int?,
        type: String,
        imdbId: String?,
        tmdbId: String?,
    ): MewSourcedMeta? {
        if (!isEnabled() || !isCloudStreamAddonMetaType(type)) return null
        return guarded(totalTimeoutMs) {
            val resolved = resolveExternalId(name, year, type, imdbId, tmdbId) ?: return@guarded null
            val resolvedTmdbId = resolved.tmdbId
            val externalId = if (resolved.imdbId == null && resolvedTmdbId != null) {
                val imdb = guarded(searchTimeoutMs) { tmdbToImdb(resolvedTmdbId, type) }
                resolved.copy(imdbId = cloudStreamExternalIdOf(imdb, null)?.imdbId)
            } else {
                resolved
            }
            fetchMeta(type, externalId)?.takeIf { it.meta.name.isNotBlank() || !it.meta.poster.isNullOrBlank() }
        }
    }

    /** CloudStream details merged with add-on presentation; [cloudStreamMeta] on any miss. */
    suspend fun enrich(item: CloudStreamLoadItem, cloudStreamMeta: MetaDetails): MewEnrichment {
        val sourced = fetchPresentation(
            name = item.name,
            year = item.year,
            type = cloudStreamMeta.type,
            imdbId = item.imdbId,
            tmdbId = item.tmdbId,
        ) ?: return MewEnrichment(cloudStreamMeta, null)
        return MewEnrichment(mergeCloudStreamMetaWithAddon(cloudStreamMeta, sourced.meta), sourced.sourceName)
    }

    private suspend fun <T> guarded(timeoutMs: Long, block: suspend () -> T?): T? =
        try {
            withTimeoutOrNull(timeoutMs) { block() }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            cloudStreamAddonMetaLog.w { "CS add-on meta step failed errorClass=${error::class.simpleName}" }
            null
        }

    companion object {
        /** Same as MetaDetailsRepository FETCH_TIMEOUT_MS / TMDB_ENRICH_TIMEOUT_MS. */
        const val SEARCH_TIMEOUT_MS = 5_000L
        const val TOTAL_TIMEOUT_MS = 15_000L
    }
}

internal data class MewEnrichment(
    val meta: MetaDetails,
    /** Add-on name (or "TMDB") the presentation came from; null = CloudStream data. */
    val sourceName: String?,
)

// ---------------------------------------------------------------------------------
// Production wiring + caches
// ---------------------------------------------------------------------------------

internal object MewCloudStreamAddonMetadata {
    /** How long details wait for add-on meta before painting CloudStream data first. */
    internal const val FIRST_PAINT_BUDGET_MS = 3_500L
    private const val ADDON_META_TIMEOUT_MS = 5_000L
    private const val TMDB_META_TIMEOUT_MS = 5_000L
    private const val ADDON_READY_TIMEOUT_MS = 5_000L
    private const val MAX_CACHED = 40

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = SynchronizedObject()
    private val merged = LinkedHashMap<String, MewEnrichment>()
    private val inFlight = HashMap<String, Deferred<MewEnrichment>>()
    private val _sources = MutableStateFlow<Map<String, String>>(emptyMap())

    /** Route id -> add-on name for the "Metadata: <name>" line. */
    val sources: StateFlow<Map<String, String>> = _sources.asStateFlow()

    val resolver = MewCloudStreamAddonMetaResolver(
        isEnabled = MewCloudStreamAddonMetadataSettings::isEnabled,
        searchTmdb = ::searchTmdb,
        tmdbToImdb = { tmdbId, type -> TmdbService.tmdbToImdb(tmdbId = tmdbId, mediaType = type) },
        fetchMeta = ::fetchFromAddonsThenTmdb,
    )

    fun clearCaches() {
        synchronized(lock) {
            merged.clear()
            inFlight.clear()
        }
        _sources.value = emptyMap()
    }

    /**
     * Details entry point. OFF: returns [cloudStreamMeta] untouched. ON: waits up to
     * [FIRST_PAINT_BUDGET_MS] for add-on meta; a slower source keeps loading and is
     * picked up by [awaitLate] so the page is never blocked.
     */
    suspend fun enrichForDetails(item: CloudStreamLoadItem, cloudStreamMeta: MetaDetails): MetaDetails {
        if (!MewCloudStreamAddonMetadataSettings.isEnabled()) return cloudStreamMeta
        if (!isCloudStreamAddonMetaType(cloudStreamMeta.type)) return cloudStreamMeta
        val key = cloudStreamMeta.id
        synchronized(lock) { merged[key] }?.let { cached ->
            // Cached presentation over the freshly loaded CloudStream videos.
            return cached.reapplyTo(cloudStreamMeta)
        }
        val deferred = synchronized(lock) {
            inFlight.getOrPut(key) {
                scope.async {
                    val result = resolver.enrich(item, cloudStreamMeta)
                    storeResult(key, result)
                    result
                }
            }
        }
        val quick = withTimeoutOrNull(FIRST_PAINT_BUDGET_MS) { deferred.await() }
        return quick?.meta ?: cloudStreamMeta
    }

    /**
     * Enriched meta that finished after the first paint, or null when there is none
     * (OFF, no add-on data, or it was already returned by [enrichForDetails]).
     */
    suspend fun awaitLate(shown: MetaDetails): MetaDetails? {
        if (!MewCloudStreamAddonMetadataSettings.isEnabled()) return null
        val deferred = synchronized(lock) { inFlight[shown.id] }
        val result = deferred?.let {
            try {
                it.await()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                null
            }
        } ?: synchronized(lock) { merged[shown.id] }
        val meta = result?.takeIf { it.sourceName != null }?.reapplyTo(shown) ?: return null
        return meta.takeIf { it != shown }
    }

    /** Full (non-budgeted) enrichment for a route: used by the Home hero data layer. */
    suspend fun enrichRoute(route: CloudStreamRouteData, type: String, routeId: String): MewEnrichment? {
        if (!MewCloudStreamAddonMetadataSettings.isEnabled()) return null
        synchronized(lock) { merged[routeId] }?.let { return it }
        val item = CloudStreamRepository.load(route.providerId, route.data).getOrNull() ?: return null
        val cloudStreamMeta = item.toMetaDetails(routeId)
        if (!isCloudStreamAddonMetaType(cloudStreamMeta.type)) return null
        val result = resolver.enrich(item, cloudStreamMeta)
        storeResult(routeId, result)
        return result
    }

    fun sourceFor(routeId: String): String? = _sources.value[routeId]

    private fun storeResult(key: String, result: MewEnrichment) {
        synchronized(lock) {
            inFlight.remove(key)
            if (result.sourceName == null) return@synchronized
            merged.remove(key)
            merged[key] = result
            while (merged.size > MAX_CACHED) merged.remove(merged.keys.first())
        }
        val source = result.sourceName ?: return
        _sources.update { current -> (current + (key to source)).entries.toList().takeLast(MAX_CACHED).associate { it.key to it.value } }
    }

    /** Applies a cached presentation to a CloudStream meta without touching its videos' ids. */
    private fun MewEnrichment.reapplyTo(cloudStreamMeta: MetaDetails): MetaDetails {
        if (sourceName == null) return cloudStreamMeta
        // [meta] already is CloudStream + add-on; re-merge so a fresh provider load
        // (new episodes) keeps its own videos while the presentation stays.
        return mergeCloudStreamMetaWithAddon(
            cloudStream = cloudStreamMeta,
            addon = meta,
        )
    }

    // --- production sources -------------------------------------------------------

    private suspend fun fetchFromAddonsThenTmdb(type: String, externalId: MewCloudStreamExternalId): MewSourcedMeta? =
        resolveCloudStreamMetaChain(
            externalId = externalId,
            fromAddons = { id -> fetchFromAddons(type, id) },
            fromTmdb = { fetchFromTmdb(type, externalId) },
        )

    private suspend fun fetchFromAddons(type: String, id: String): MewSourcedMeta? {
        AddonRepository.initialize()
        // Same readiness rule as MetaDetailsRepository: on a cold start manifests may
        // still be refreshing; wait (bounded) so priority add-ons are not skipped.
        val state = withTimeoutOrNull(ADDON_READY_TIMEOUT_MS) {
            AddonRepository.uiState.first { state ->
                orderedCloudStreamMetaAddons(state.addons, type, id).isNotEmpty() ||
                    !state.addons.hasPendingEnabledManifests()
            }
        } ?: AddonRepository.uiState.value
        val sources = orderedCloudStreamMetaAddons(state.addons, type, id).map { manifest ->
            MewMetaAddonSource(name = manifest.name.ifBlank { "Add-on" }) {
                val url = buildAddonResourceUrl(manifestUrl = manifest.transportUrl, resource = "meta", type = type, id = id)
                val payload = fetchAddonResponseText(url)
                withContext(Dispatchers.Default) { MetaDetailsParser.parse(payload) }
            }
        }
        return firstCloudStreamAddonMeta(sources, ADDON_META_TIMEOUT_MS)
    }

    private suspend fun fetchFromTmdb(type: String, externalId: MewCloudStreamExternalId): MewSourcedMeta? {
        TmdbSettingsRepository.ensureLoaded()
        val tmdbId = externalId.tmdbId?.toString()
            ?: externalId.imdbId?.let { imdb ->
                withTimeoutOrNull(TMDB_META_TIMEOUT_MS) { TmdbService.ensureTmdbId(imdb, type) }
            }
            ?: return null
        val meta = withTimeoutOrNull(TMDB_META_TIMEOUT_MS) {
            TmdbMetadataService.fetchStandaloneMeta(
                type = type,
                id = "tmdb:$tmdbId",
                settings = TmdbSettingsRepository.snapshot(),
            )
        } ?: return null
        return MewSourcedMeta(meta = meta, sourceName = "TMDB")
    }

    private suspend fun searchTmdb(title: String, year: Int, type: String): List<MewTmdbCandidate> {
        val apiKey = TmdbSettingsRepository.effectiveApiKey()
        if (apiKey.isBlank()) return emptyList()
        val series = type == "series"
        val url = buildTmdbUrl(
            endpoint = if (series) "search/tv" else "search/movie",
            apiKey = apiKey,
            query = mapOf(
                "query" to title.encodeURLParameter(),
                "include_adult" to "false",
                (if (series) "first_air_date_year" else "year") to year.toString(),
            ),
        )
        val body = httpGetText(url)
        return if (series) {
            json.decodeFromString<TmdbTvSearch>(body).results.map {
                MewTmdbCandidate(it.id, it.name, it.originalName, it.firstAirDate?.take(4)?.toIntOrNull())
            }
        } else {
            json.decodeFromString<TmdbMovieSearch>(body).results.map {
                MewTmdbCandidate(it.id, it.title, it.originalTitle, it.releaseDate?.take(4)?.toIntOrNull())
            }
        }
    }

    @Serializable
    private data class TmdbMovieSearch(val results: List<TmdbMovieResult> = emptyList())

    @Serializable
    private data class TmdbMovieResult(
        val id: Int,
        val title: String? = null,
        @SerialName("original_title") val originalTitle: String? = null,
        @SerialName("release_date") val releaseDate: String? = null,
    )

    @Serializable
    private data class TmdbTvSearch(val results: List<TmdbTvResult> = emptyList())

    @Serializable
    private data class TmdbTvResult(
        val id: Int,
        val name: String? = null,
        @SerialName("original_name") val originalName: String? = null,
        @SerialName("first_air_date") val firstAirDate: String? = null,
    )
}

/** Small "Metadata: <add-on>" line under the details overview. Renders nothing otherwise. */
@Composable
internal fun MewCloudStreamMetadataSourceLine(meta: MetaDetails, modifier: Modifier = Modifier) {
    if (parseCloudStreamRouteId(meta.id) == null) return
    val enabled by remember {
        MewCloudStreamAddonMetadataSettings.ensureLoaded()
        MewCloudStreamAddonMetadataSettings.enabled
    }.collectAsStateWithLifecycle()
    val sources by MewCloudStreamAddonMetadata.sources.collectAsStateWithLifecycle()
    if (!enabled) return
    val source = sources[meta.id] ?: return
    val copy = rememberCloudStreamHomeCopy()
    Text(
        text = copy.addonMetadataSource(source),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.nuvio.colors.textSecondary,
        modifier = modifier
            .padding(top = 6.dp)
            .testTag(MEW_CLOUDSTREAM_METADATA_SOURCE_TAG),
    )
}

internal const val MEW_CLOUDSTREAM_METADATA_SOURCE_TAG = "mew_cloudstream_metadata_source"
