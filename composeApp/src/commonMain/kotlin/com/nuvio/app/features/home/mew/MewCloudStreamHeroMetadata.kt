package com.nuvio.app.features.home

// Mew: Home hero data layer for "Use add-on metadata for CloudStream titles".
//
// With the toggle ON, CloudStream items in the hero list (HomeUiState.heroItems, already
// capped at the hero item count) get add-on/TMDB presentation - title, logo, backdrop,
// poster, overview, year, genres, rating - using the same id resolution as details
// (MewCloudStreamAddonMetadata: LoadResponse imdb/tmdb ids, else a confident TMDB
// title+year match; never a guess). The CloudStream route id and type are kept, so a
// tap still opens the same CloudStream details/playback.
//
// First paint is never delayed: HomeRepository publishes the list through [apply]
// (memory + short-TTL disk cache only, synchronous), then [request] resolves missing
// items in the background (small concurrency limit) and swaps them in. Failures keep
// the CloudStream item. Hero composables are untouched. See MEW_INTEGRATION.md.

import co.touchlab.kermit.Logger
import com.nuvio.app.core.storage.AppFileCache
import com.nuvio.app.features.cloudstream.parseCloudStreamRouteId
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.MewCloudStreamAddonMetadata
import com.nuvio.app.features.details.MewCloudStreamAddonMetadataSettings
import com.nuvio.app.features.details.mew.mewCertificationOrNull
import com.nuvio.app.features.details.mew.mewCleanGenres
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlin.time.Clock

private val cloudStreamHeroMetaLog = Logger.withTag("CloudStreamHeroMeta")

/** Presentation fields swapped into a CloudStream hero item. */
@Serializable
internal data class MewHeroPresentation(
    val name: String? = null,
    val logo: String? = null,
    val poster: String? = null,
    val background: String? = null,
    val description: String? = null,
    val releaseInfo: String? = null,
    val genres: List<String> = emptyList(),
    val imdbRating: String? = null,
    // Default hero parity (studio review): the Default/Studio heroes read status, language and
    // age rating from the item. Stored raw; withHeroPresentation sanitizes (mewCertificationOrNull).
    val status: String? = null,
    val language: String? = null,
    val ageRating: String? = null,
    val lastAirDate: String? = null,
    val source: String = "",
    val savedAtMs: Long = 0L,
)

internal fun MetaDetails.toHeroPresentation(source: String, savedAtMs: Long): MewHeroPresentation =
    MewHeroPresentation(
        name = name.takeIf { it.isNotBlank() },
        logo = logo?.takeIf { it.isNotBlank() },
        poster = poster?.takeIf { it.isNotBlank() },
        background = background?.takeIf { it.isNotBlank() },
        description = description?.takeIf { it.isNotBlank() },
        releaseInfo = releaseInfo?.takeIf { it.isNotBlank() },
        genres = genres,
        imdbRating = imdbRating?.takeIf { it.isNotBlank() },
        status = status?.takeIf { it.isNotBlank() },
        language = language?.takeIf { it.isNotBlank() },
        ageRating = ageRating?.takeIf { it.isNotBlank() },
        lastAirDate = lastAirDate?.takeIf { it.isNotBlank() },
        source = source,
        savedAtMs = savedAtMs,
    )

/** Presentation over a hero item; id, type, posterShape and every other field are kept. */
internal fun MetaPreview.withHeroPresentation(presentation: MewHeroPresentation): MetaPreview =
    copy(
        name = presentation.name ?: name,
        logo = presentation.logo ?: logo,
        poster = presentation.poster ?: poster,
        banner = presentation.background ?: banner,
        description = presentation.description ?: description,
        releaseInfo = presentation.heroReleaseInfo(type) ?: releaseInfo,
        // X8/X9 (#103): one sanitizer for every hero reader, including upstream HomeHeroMetaRows, and for
        // presentations cached before the parsers cleaned their input.
        genres = mewCleanGenres(presentation.genres).ifEmpty { genres },
        imdbRating = presentation.imdbRating ?: imdbRating,
        status = presentation.status ?: status,
        language = presentation.language ?: language,
        ageRating = mewCertificationOrNull(presentation.ageRating) ?: ageRating,
    )

/**
 * MetaPreview has no lastAirDate, so an ended series gets its range in releaseInfo in the
 * Cinemeta form ("2019–2022", what add-on series already carry). Running or unknown-status
 * series, movies and same-year runs keep the add-on releaseInfo unchanged.
 */
internal fun MewHeroPresentation.heroReleaseInfo(type: String): String? {
    val raw = releaseInfo?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (type.trim().lowercase() !in HERO_SERIES_TYPES) return raw
    val ended = status?.trim()?.lowercase()?.let { s ->
        "returning" !in s && "in production" !in s && ("ended" in s || "canceled" in s || "cancelled" in s)
    } == true
    if (!ended) return raw
    val start = HERO_YEAR.find(raw)?.value ?: return raw
    if (HERO_YEAR.findAll(raw).count() > 1) return raw // already a range
    val end = lastAirDate?.let { HERO_YEAR.find(it)?.value } ?: return raw
    return if (end == start) start else "$start\u2013$end"
}

private val HERO_SERIES_TYPES = setOf("series", "tv", "show", "tvshow")
private val HERO_YEAR = Regex("""\b(1[89]\d\d|2\d\d\d)\b""")

/**
 * Pure list transform. OFF (or nothing cached) returns [items] itself, so the hero sees
 * exactly the list it had before this feature.
 */
internal fun applyCloudStreamHeroPresentations(
    items: List<MetaPreview>,
    presentations: Map<String, MewHeroPresentation>,
    enabled: Boolean,
): List<MetaPreview> {
    if (!enabled || presentations.isEmpty()) return items
    if (items.none { it.id in presentations }) return items
    return items.map { item ->
        val presentation = presentations[item.id]
        if (presentation == null || parseCloudStreamRouteId(item.id) == null) item else item.withHeroPresentation(presentation)
    }
}

/**
 * Background resolver for hero items with an injected [resolve] (tests) and a small
 * concurrency limit. Misses are remembered for [missTtlMs] so every Home publish does
 * not re-query the same titles.
 */
internal class MewCloudStreamHeroEnricher(
    private val isEnabled: () -> Boolean,
    private val resolve: suspend (MetaPreview) -> MewHeroPresentation?,
    private val nowMs: () -> Long,
    concurrency: Int = HERO_ENRICH_CONCURRENCY,
    private val missTtlMs: Long = HERO_MISS_TTL_MS,
) {
    private val permits = Semaphore(concurrency)
    private val lock = SynchronizedObject()
    private val inFlight = HashSet<String>()
    private val missedAt = HashMap<String, Long>()
    private val _presentations = MutableStateFlow<Map<String, MewHeroPresentation>>(emptyMap())
    val presentations: StateFlow<Map<String, MewHeroPresentation>> = _presentations.asStateFlow()

    fun apply(items: List<MetaPreview>): List<MetaPreview> =
        applyCloudStreamHeroPresentations(items, _presentations.value, isEnabled())

    fun seed(cached: Map<String, MewHeroPresentation>) {
        if (cached.isEmpty()) return
        _presentations.update { current -> cached + current }
    }

    fun clear() {
        synchronized(lock) {
            inFlight.clear()
            missedAt.clear()
        }
        _presentations.value = emptyMap()
    }

    /** CloudStream items in [items] that still need a lookup (claims them as in flight). */
    private fun claimPending(items: List<MetaPreview>): List<MetaPreview> {
        val now = nowMs()
        val known = _presentations.value
        return synchronized(lock) {
            items.filter { item ->
                val id = item.id
                parseCloudStreamRouteId(id) != null &&
                    id !in known &&
                    id !in inFlight &&
                    (missedAt[id]?.let { now - it >= missTtlMs } ?: true)
            }.distinctBy { it.id }.onEach { inFlight += it.id }
        }
    }

    /**
     * Resolves the pending CloudStream items of [items]; [onUpdated] runs after each
     * item that gained a presentation. Returns how many items were enriched.
     */
    suspend fun enrich(items: List<MetaPreview>, onUpdated: () -> Unit = {}): Int {
        if (!isEnabled()) return 0
        val pending = claimPending(items)
        if (pending.isEmpty()) return 0
        var enriched = 0
        val counterLock = SynchronizedObject()
        coroutineScope {
            pending.forEach { item ->
                launch {
                    val presentation = try {
                        permits.withPermit { resolve(item) }
                    } catch (error: CancellationException) {
                        synchronized(lock) { inFlight -= item.id }
                        throw error
                    } catch (error: Throwable) {
                        cloudStreamHeroMetaLog.w { "hero meta failed errorClass=${error::class.simpleName}" }
                        null
                    }
                    synchronized(lock) {
                        inFlight -= item.id
                        if (presentation == null) missedAt[item.id] = nowMs() else missedAt -= item.id
                    }
                    if (presentation != null && isEnabled()) {
                        _presentations.update { current -> current + (item.id to presentation) }
                        synchronized(counterLock) { enriched += 1 }
                        onUpdated()
                    }
                }
            }
        }
        return enriched
    }
}

internal const val HERO_ENRICH_CONCURRENCY = 2
internal const val HERO_MISS_TTL_MS = 10L * 60_000L
internal const val HERO_DISK_TTL_MS = 12L * 60L * 60_000L
private const val HERO_ITEM_TIMEOUT_MS = 30_000L
private const val HERO_DISK_CACHE_PATH = "mew/cloudstream_hero_metadata.json"
private const val HERO_DISK_CACHE_MAX = 64

internal object MewCloudStreamHeroMetadata {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = MapSerializer(String.serializer(), MewHeroPresentation.serializer())
    private var diskLoaded = false

    private val enricher = MewCloudStreamHeroEnricher(
        isEnabled = MewCloudStreamAddonMetadataSettings::isEnabled,
        resolve = ::resolvePresentation,
        nowMs = { Clock.System.now().toEpochMilliseconds() },
    )

    /** Synchronous: cached presentations only. OFF returns [items] unchanged. */
    fun apply(items: List<MetaPreview>): List<MetaPreview> {
        if (!MewCloudStreamAddonMetadataSettings.isEnabled()) return items
        ensureDiskLoaded()
        return enricher.apply(items)
    }

    /** Fire-and-forget background enrichment; [onUpdated] republishes the hero list. */
    fun request(items: List<MetaPreview>, onUpdated: () -> Unit) {
        if (!MewCloudStreamAddonMetadataSettings.isEnabled()) return
        if (items.none { parseCloudStreamRouteId(it.id) != null }) return
        scope.launch {
            val count = enricher.enrich(items, onUpdated)
            if (count > 0) saveDisk()
        }
    }

    fun clear() {
        enricher.clear()
        runCatching { AppFileCache.write(HERO_DISK_CACHE_PATH, "{}") }
    }

    private suspend fun resolvePresentation(item: MetaPreview): MewHeroPresentation? {
        val route = parseCloudStreamRouteId(item.id) ?: return null
        val now = Clock.System.now().toEpochMilliseconds()
        return withTimeoutOrNull(HERO_ITEM_TIMEOUT_MS) {
            // Same path as details: provider load (cached) for LoadResponse ids, then add-ons/TMDB.
            val fromRoute = MewCloudStreamAddonMetadata.enrichRoute(route, item.type, item.id)
            if (fromRoute != null) {
                val source = fromRoute.sourceName ?: return@withTimeoutOrNull null
                return@withTimeoutOrNull fromRoute.meta.toHeroPresentation(source, now)
            }
            // Provider load failed: a confident title+year match on the hero item itself.
            val year = item.releaseInfo?.take(4)?.toIntOrNull()
            MewCloudStreamAddonMetadata.resolver
                .fetchPresentation(name = item.name, year = year, type = item.type, imdbId = null, tmdbId = null)
                ?.let { sourced -> sourced.meta.toHeroPresentation(sourced.sourceName, now) }
        }
    }

    private fun ensureDiskLoaded() {
        if (diskLoaded) return
        diskLoaded = true
        val now = Clock.System.now().toEpochMilliseconds()
        val cached = runCatching {
            AppFileCache.read(HERO_DISK_CACHE_PATH)?.takeIf { it.isNotBlank() }?.let { json.decodeFromString(serializer, it) }
        }.getOrNull().orEmpty().filterValues { now - it.savedAtMs in 0 until HERO_DISK_TTL_MS }
        enricher.seed(cached)
    }

    private fun saveDisk() {
        val now = Clock.System.now().toEpochMilliseconds()
        val fresh = enricher.presentations.value
            .filterValues { now - it.savedAtMs in 0 until HERO_DISK_TTL_MS }
            .entries.sortedBy { it.value.savedAtMs }.takeLast(HERO_DISK_CACHE_MAX)
            .associate { it.key to it.value }
        runCatching { AppFileCache.write(HERO_DISK_CACHE_PATH, json.encodeToString(serializer, fresh)) }
    }
}

/** Mew hook for HomeRepository.publishCurrentState: cached hero presentation (sync). */
internal fun mewCloudStreamHeroItems(items: List<MetaPreview>): List<MetaPreview> =
    try {
        MewCloudStreamHeroMetadata.apply(items)
    } catch (_: Throwable) {
        items
    }

/** Mew hook for HomeRepository.publishCurrentState: background hero enrichment. */
internal fun mewRequestCloudStreamHeroMetadata(items: List<MetaPreview>, onUpdated: () -> Unit) {
    try {
        MewCloudStreamHeroMetadata.request(items, onUpdated)
    } catch (_: Throwable) {
        // Never affects Home: the hero keeps its CloudStream items.
    }
}
