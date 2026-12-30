package com.nuvio.app.features.cloudstream

import kotlinx.serialization.Serializable

/** Per-provider discovery deadline enforced by the CloudStream Android runtime. */
internal const val CLOUDSTREAM_DISCOVERY_TIMEOUT_MS = 30_000L
internal const val CLOUDSTREAM_DISCOVERY_MAX_TIMEOUT_MS = 120_000L
internal const val CLOUDSTREAM_LOAD_DEFAULT_TIMEOUT_MS = 120_000L
internal const val CLOUDSTREAM_LOAD_MAX_TIMEOUT_MS = 480_000L
internal const val CLOUDSTREAM_MIN_PROVIDER_TIMEOUT_MS = 5_000L

/**
 * The bundled runtime AAR can expose its legacy 5s default through MainAPI timeout
 * hints even when the provider did not explicitly request a 5s timeout. Treat that
 * exact value as "unspecified" for every stage so providers retain upstream behavior.
 */
internal const val CLOUDSTREAM_LEGACY_DEFAULT_TIMEOUT_MS = 5_000L

internal const val CLOUDSTREAM_PLUGIN_LOAD_BACKOFF_BASE_MS = 30_000L
internal const val CLOUDSTREAM_PLUGIN_LOAD_BACKOFF_MAX_MS = 300_000L

/**
 * Exponential backoff after a failed plugin load: 30s, 60s, 120s, 240s, then capped at
 * 300s. [attempt] is 1-based; values below 1 behave as the first attempt.
 */
internal fun cloudStreamPluginLoadBackoffMs(attempt: Int): Long {
    val exponent = (attempt - 1).coerceIn(0, 4)
    return (CLOUDSTREAM_PLUGIN_LOAD_BACKOFF_BASE_MS shl exponent)
        .coerceAtMost(CLOUDSTREAM_PLUGIN_LOAD_BACKOFF_MAX_MS)
}

/**
 * A memoized plugin load failure may be retried immediately when the plugin fingerprint
 * changed (new build installed), or once the backoff deadline for the same fingerprint
 * has elapsed. Callers treat "no memo entry" as retry-allowed and never consult this.
 */
internal fun shouldRetryCloudStreamPluginLoad(
    fingerprintMatches: Boolean,
    nowMs: Long,
    nextRetryAtMs: Long,
): Boolean = !fingerprintMatches || nowMs >= nextRetryAtMs

/**
 * Discovery stage (main page/search) timeout: the provider hint unless it is the legacy
 * 5s default, else the 30s host default, clamped to [5s, 120s].
 */
internal fun cloudStreamDiscoveryStageTimeoutMs(providerHintMs: Long?): Long {
    val effectiveHint = providerHintMs?.takeUnless { it == CLOUDSTREAM_LEGACY_DEFAULT_TIMEOUT_MS }
    return (effectiveHint ?: CLOUDSTREAM_DISCOVERY_TIMEOUT_MS).coerceIn(
        CLOUDSTREAM_MIN_PROVIDER_TIMEOUT_MS,
        CLOUDSTREAM_DISCOVERY_MAX_TIMEOUT_MS,
    )
}

/**
 * Load stage timeout: upstream hosts use a 120s default and clamp provider hints
 * between 5s and 8 minutes.
 */
internal fun cloudStreamLoadStageTimeoutMs(providerHintMs: Long?): Long {
    val effectiveHint = providerHintMs?.takeUnless { it == CLOUDSTREAM_LEGACY_DEFAULT_TIMEOUT_MS }
    return (effectiveHint ?: CLOUDSTREAM_LOAD_DEFAULT_TIMEOUT_MS).coerceIn(
        CLOUDSTREAM_MIN_PROVIDER_TIMEOUT_MS,
        CLOUDSTREAM_LOAD_MAX_TIMEOUT_MS,
    )
}

/** loadLinks shares the load stage policy: 120s default, clamped to [5s, 480s]. */
internal fun cloudStreamLoadLinksStageTimeoutMs(providerHintMs: Long?): Long =
    cloudStreamLoadStageTimeoutMs(providerHintMs)

@Serializable
data class CloudStreamRepositoryManifestDto(
    val name: String? = null,
    val description: String? = null,
    val iconUrl: String? = null,
    val manifestVersion: Int? = null,
    val pluginLists: List<String> = emptyList(),
)

@Serializable
data class CloudStreamPluginMetadataDto(
    val url: String? = null,
    val status: Int? = null,
    val version: Int? = null,
    val name: String? = null,
    val internalName: String? = null,
    val authors: List<String>? = null,
    val description: String? = null,
    val fileSize: Long? = null,
    val repositoryUrl: String? = null,
    val language: String? = null,
    val tvTypes: List<String>? = null,
    val iconUrl: String? = null,
    val apiVersion: Int? = null,
    val fileHash: String? = null,
)

data class CloudStreamRepositoryManifest(
    val sourceUrl: String,
    val name: String,
    val description: String?,
    val iconUrl: String?,
    val manifestVersion: Int,
    val pluginListUrls: List<String>,
)

data class CloudStreamPluginId(
    val normalizedRepositoryUrl: String,
    val internalName: String,
) {
    val value: String = "$normalizedRepositoryUrl#$internalName"
    val storageKey: String = sha256Hex(value.encodeToByteArray())
}

data class CloudStreamPluginMetadata(
    val id: CloudStreamPluginId,
    val repositoryManifestUrl: String,
    val packageUrl: String,
    val status: CloudStreamPluginStatus,
    val version: Int,
    val name: String,
    val internalName: String,
    val authors: List<String>,
    val description: String?,
    val fileSize: Long?,
    val projectUrl: String?,
    val language: String?,
    val tvTypes: List<CloudStreamTvType>,
    val rawTvTypes: List<String>,
    val iconUrl: String?,
    val apiVersion: Int,
    val fileHash: CloudStreamFileHash?,
    /**
     * True when the repository metadata carried a non-blank fileHash that
     * [CloudStreamFileHash.parse] rejected. Kept distinct from "no hash
     * metadata" (fileHash == null and this false) so an invalid present
     * hash is never treated as verified.
     */
    val fileHashUnparseable: Boolean = false,
)

enum class CloudStreamPluginStatus {
    Down,
    Ok,
    Slow,
    BetaOnly,
    Unknown,
    ;

    val canInstall: Boolean
        get() = this != Down

    companion object {
        fun fromWireValue(value: Int?): CloudStreamPluginStatus = when (value) {
            0 -> Down
            1 -> Ok
            2 -> Slow
            3 -> BetaOnly
            else -> Unknown
        }
    }
}

enum class CloudStreamTvType {
    Movie,
    TvSeries,
    Anime,
    AnimeMovie,
    Ova,
    Live,
    Documentary,
    Cartoon,
    AsianDrama,
    Music,
    Torrent,

    /**
     * UPSTREAM: TvType.NSFW. Kept distinct from [Other] because [Other] means "any type"
     * for provider eligibility; folding NSFW into it routed adult-only plugins to every
     * movie/series stream request.
     */
    Nsfw,
    Other,
    ;

    val nuvioType: String
        get() = when (this) {
            Movie, AnimeMovie, Documentary -> "movie"
            TvSeries, Anime, Ova, Cartoon, AsianDrama -> "series"
            Live, Music -> "live"
            Torrent, Nsfw, Other -> "other"
        }

    companion object {
        fun fromWireValue(value: String): CloudStreamTvType = when (value.trim().lowercase()) {
            "movie" -> Movie
            "tvseries", "series", "show" -> TvSeries
            "anime" -> Anime
            "animemovie" -> AnimeMovie
            "ova" -> Ova
            "live", "livetv" -> Live
            "documentary" -> Documentary
            "cartoon" -> Cartoon
            "asiandrama" -> AsianDrama
            // UPSTREAM TvType: Music, AudioBook, Audio and Podcast are all audio-only media.
            "music", "audiobook", "audio", "podcast" -> Music
            "torrent" -> Torrent
            "nsfw" -> Nsfw
            // Others, CustomMedia, Video and future values stay permissive.
            else -> Other
        }
    }
}

data class CloudStreamFileHash(
    val algorithm: String,
    val hex: String,
) {
    val wireValue: String = "$algorithm-$hex"

    fun matches(bytes: ByteArray): Boolean = when (algorithm.lowercase()) {
        "sha256" -> sha256Hex(bytes).equals(hex, ignoreCase = true)
        else -> false
    }

    companion object {
        fun parse(value: String?): CloudStreamFileHash? {
            val normalized = value?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
            val separator = normalized.indexOf('-')
            if (separator <= 0 || separator == normalized.lastIndex) return null
            val algorithm = normalized.substring(0, separator)
            val hex = normalized.substring(separator + 1)
            if (algorithm != "sha256" || hex.length != 64 || hex.any { it !in '0'..'9' && it !in 'a'..'f' }) {
                return null
            }
            return CloudStreamFileHash(algorithm = algorithm, hex = hex)
        }
    }
}

enum class CloudStreamRuntimeKind {
    PrecompiledCrossPlatformAdapter,
    AndroidDex,
    UnsupportedAndroidDex,
}

enum class CloudStreamPlatformSupport {
    AndroidAndIos,
    AndroidOnly,
    Unsupported,
}

data class CloudStreamCompatibility(
    val runtimeKind: CloudStreamRuntimeKind,
    val platformSupport: CloudStreamPlatformSupport,
    val adapterId: String? = null,
    val reason: String,
) {
    val isRunnable: Boolean
        get() = when (runtimeKind) {
            CloudStreamRuntimeKind.PrecompiledCrossPlatformAdapter ->
                platformSupport == CloudStreamPlatformSupport.AndroidAndIos
            CloudStreamRuntimeKind.AndroidDex ->
                platformSupport == CloudStreamPlatformSupport.AndroidOnly
            CloudStreamRuntimeKind.UnsupportedAndroidDex -> false
        }
}

data class CloudStreamInstalledPlugin(
    val metadata: CloudStreamPluginMetadata,
    val installedVersion: Int,
    val enabled: Boolean,
    val verified: Boolean,
    val compatibility: CloudStreamCompatibility,
    val installedAtEpochMs: Long,
)

enum class CloudStreamInstallAction {
    Install,
    Update,
    Reinstall,
    None,
}

fun CloudStreamPluginMetadata.installAction(installed: CloudStreamInstalledPlugin?): CloudStreamInstallAction = when {
    installed == null -> CloudStreamInstallAction.Install
    version > installed.installedVersion -> CloudStreamInstallAction.Update
    version < installed.installedVersion -> CloudStreamInstallAction.Reinstall
    !installed.verified -> CloudStreamInstallAction.Reinstall
    else -> CloudStreamInstallAction.None
}

/**
 * Prevents an automatic update run from continuing after its profile, preference,
 * or generation has changed. The generation also protects rapid off/on toggles.
 */
internal fun isCloudStreamProfileCurrent(operationProfileId: Int, currentProfileId: Int): Boolean =
    operationProfileId == currentProfileId

internal fun isCloudStreamOperationCurrent(
    operationProfileId: Int,
    currentProfileId: Int,
    operationGeneration: Long,
    currentGeneration: Long,
): Boolean =
    isCloudStreamProfileCurrent(operationProfileId, currentProfileId) &&
        operationGeneration == currentGeneration

internal fun shouldThrottleCloudStreamAutoUpdateCheck(
    lastCheckProfileId: Int,
    currentProfileId: Int,
    lastCheckEpochMs: Long,
    nowEpochMs: Long,
    cooldownMs: Long,
): Boolean =
    lastCheckProfileId == currentProfileId &&
        lastCheckEpochMs > 0L &&
        nowEpochMs >= lastCheckEpochMs &&
        nowEpochMs - lastCheckEpochMs < cooldownMs

internal fun shouldContinueCloudStreamAutoUpdate(
    checkProfileId: Int,
    currentProfileId: Int,
    autoUpdatesEnabled: Boolean,
    checkGeneration: Long,
    currentGeneration: Long,
): Boolean =
    isCloudStreamProfileCurrent(checkProfileId, currentProfileId) &&
        autoUpdatesEnabled &&
        checkGeneration == currentGeneration

@Serializable
internal data class StoredCloudStreamState(
    val repositories: List<StoredCloudStreamRepository> = emptyList(),
    val plugins: List<StoredCloudStreamPlugin> = emptyList(),
    val securityWarningAccepted: Boolean = false,
    // Keep the pre-existing enabled behavior when loading older saved state.
    val autoUpdatesEnabled: Boolean = true,
)

@Serializable
internal data class StoredCloudStreamRepository(
    val manifestUrl: String,
    val name: String,
    val description: String? = null,
    val iconUrl: String? = null,
    val manifestVersion: Int = 1,
    val pluginListUrls: List<String> = emptyList(),
)

@Serializable
internal data class StoredCloudStreamPlugin(
    val repositoryManifestUrl: String,
    val packageUrl: String,
    val status: String,
    val availableVersion: Int,
    val installedVersion: Int? = null,
    val name: String,
    val internalName: String,
    val authors: List<String> = emptyList(),
    val description: String? = null,
    val fileSize: Long? = null,
    val projectUrl: String? = null,
    val language: String? = null,
    val rawTvTypes: List<String> = emptyList(),
    val iconUrl: String? = null,
    val apiVersion: Int = 1,
    val fileHash: String? = null,
    val fileHashUnparseable: Boolean = false,
    val enabled: Boolean = false,
    val verified: Boolean = false,
    val installedAtEpochMs: Long = 0L,
)

@Serializable
data class CloudStreamCs3Manifest(
    val pluginClassName: String? = null,
    val name: String? = null,
    val version: Int? = null,
    val requiresResources: Boolean = false,
)

@Serializable
data class CloudStreamSubtitle(
    val url: String,
    val language: String,
    val name: String? = null,
    val headers: Map<String, String> = emptyMap(),
)

data class CloudStreamPlaybackSource(
    val name: String,
    val url: String,
    val quality: Int? = null,
    val referer: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val subtitles: List<CloudStreamSubtitle> = emptyList(),
    val isHls: Boolean = false,
    val isDash: Boolean = false,
)

data class CloudStreamSearchItem(
    val providerId: String,
    val data: String,
    val name: String,
    val type: CloudStreamTvType,
    val posterUrl: String? = null,
    val backgroundUrl: String? = null,
    val description: String? = null,
    val year: Int? = null,
)

data class CloudStreamEpisode(
    val data: String,
    val name: String,
    val season: Int? = null,
    val episode: Int? = null,
    val posterUrl: String? = null,
    val description: String? = null,
    /** UPSTREAM: Episode.runTime, in minutes. */
    val runtimeMinutes: Int? = null,
    /**
     * UPSTREAM: AnimeLoadResponse.episodes key (DubStatus name: "Subbed", "Dubbed", "None").
     * Null for non-anime responses. Dub and sub lists repeat the same episode numbers.
     */
    val dubStatus: String? = null,
)

data class CloudStreamLoadItem(
    val providerId: String,
    val data: String,
    val name: String,
    val type: CloudStreamTvType,
    val posterUrl: String? = null,
    val backgroundUrl: String? = null,
    val description: String? = null,
    val year: Int? = null,
    val ratingPercent: Int? = null,
    val tags: List<String> = emptyList(),
    val episodes: List<CloudStreamEpisode> = emptyList(),
    val logoUrl: String? = null,
    /** Runtime in minutes, as reported by the provider (`LoadResponse.duration`). */
    val durationMinutes: Int? = null,
    val contentRating: String? = null,
    val cast: List<CloudStreamCastMember> = emptyList(),
    /** UPSTREAM: LoadResponse.getImdbId() from syncData, when the provider set it. */
    val imdbId: String? = null,
    /** UPSTREAM: LoadResponse.getTMDbId() from syncData, when the provider set it. */
    val tmdbId: String? = null,
)

data class CloudStreamCastMember(
    val name: String,
    val character: String? = null,
    val photoUrl: String? = null,
)

sealed interface CloudStreamProviderError {
    val message: String

    data class Http(override val message: String, val status: Int? = null) : CloudStreamProviderError
    data class Parse(override val message: String) : CloudStreamProviderError
    data class Runtime(override val message: String) : CloudStreamProviderError
    data class Extractor(override val message: String) : CloudStreamProviderError
    data class NoLinks(override val message: String = "No links found") : CloudStreamProviderError
}


internal fun shouldKeepCloudStreamPluginEnabled(
    wasEnabled: Boolean,
    statusCanInstall: Boolean,
    compatibilityIsRunnable: Boolean,
): Boolean = wasEnabled && statusCanInstall && compatibilityIsRunnable

data class CloudStreamRepositoryCounts(
    val enabled: Int,
    val disabled: Int,
    val notDownloaded: Int,
)

fun cloudStreamRepositoryCounts(
    plugins: List<CloudStreamPluginItem>,
    repositoryUrl: String? = null,
): CloudStreamRepositoryCounts {
    val scoped = if (repositoryUrl == null) {
        plugins
    } else {
        plugins.filter { it.metadata.repositoryManifestUrl == repositoryUrl }
    }
    var enabled = 0
    var disabled = 0
    var notDownloaded = 0
    scoped.forEach { plugin ->
        when {
            !plugin.isInstalled -> notDownloaded += 1
            plugin.enabled && plugin.verified && plugin.compatibility.isRunnable -> enabled += 1
            else -> disabled += 1
        }
    }
    return CloudStreamRepositoryCounts(enabled = enabled, disabled = disabled, notDownloaded = notDownloaded)
}

internal fun shouldStartCloudStreamManualUpdate(isActiveJob: Boolean): Boolean = !isActiveJob

internal fun shouldRunCloudStreamAutoUpdateCheck(
    force: Boolean,
    autoUpdatesEnabled: Boolean,
    isThrottled: Boolean,
): Boolean = when {
    force -> true
    !autoUpdatesEnabled -> false
    isThrottled -> false
    else -> true
}

internal fun cloudStreamInstalledPluginIdsForRepository(
    plugins: List<CloudStreamPluginItem>,
    repositoryUrl: String,
): List<String> = plugins
    .filter { it.isInstalled && it.metadata.repositoryManifestUrl == repositoryUrl }
    .map { it.metadata.id.value }

/**
 * UPSTREAM: APIRepository.isInvalidData. CloudStream never calls load()/loadLinks() with
 * these placeholder values; providers rely on the host to filter them.
 */
internal fun isInvalidCloudStreamData(data: String): Boolean =
    data.isEmpty() || data == "[]" || data == "about:blank"

/**
 * UPSTREAM: ResultViewModel2 numbers episodes without an explicit number as `index + 1`.
 * TV series index after sorting by `season * 10_000 + episode` (nulls as 0, stable);
 * anime index within each DubStatus list in provider order ([sortBySeasonAndEpisode] = false).
 * Without this, unnumbered episodes cannot be matched to a requested S/E and sort by name.
 */
internal fun fillMissingCloudStreamEpisodeNumbers(
    episodes: List<CloudStreamEpisode>,
    sortBySeasonAndEpisode: Boolean,
): List<CloudStreamEpisode> {
    if (episodes.none { it.episode == null }) return episodes
    val ordered = if (sortBySeasonAndEpisode) {
        episodes.sortedBy { (it.season?.times(10_000) ?: 0) + (it.episode ?: 0) }
    } else {
        episodes
    }
    return ordered.mapIndexed { index, episode ->
        if (episode.episode != null) episode else episode.copy(episode = index + 1)
    }
}

/** UPSTREAM: SimklSyncServices ids are only meaningful when non-blank. */
internal fun normalizeCloudStreamExternalId(value: String?): String? =
    value?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
