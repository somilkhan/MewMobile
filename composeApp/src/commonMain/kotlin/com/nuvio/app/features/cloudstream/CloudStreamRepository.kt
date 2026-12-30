package com.nuvio.app.features.cloudstream

import kotlinx.coroutines.flow.StateFlow

data class CloudStreamRepositoryItem(
    val manifest: CloudStreamRepositoryManifest,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
)

data class CloudStreamPluginItem(
    val metadata: CloudStreamPluginMetadata,
    val compatibility: CloudStreamCompatibility,
    val installedVersion: Int? = null,
    val installedAtEpochMs: Long = 0L,
    /**
     * The user's enable choice. It is kept as-is when the plugin is temporarily
     * not runnable (repository marks it Down, failed verification, missing
     * package), so it comes back on its own once the blocker is gone. Use
     * [isRunnable] for "may the runtime load and call this provider now".
     */
    val enabled: Boolean = false,
    val verified: Boolean = false,
    val isInstalling: Boolean = false,
    val errorMessage: String? = null,
    /**
     * True when the plugin is installed but its repository no longer lists it.
     * Like upstream CloudStream, the installed package is kept and stays usable;
     * it only stops receiving updates.
     */
    val delisted: Boolean = false,
    /**
     * SHA-256 of the package bytes actually saved at install time. The runtime checks
     * the local file against this, never against the current listing: repositories
     * rebuild packages without bumping the version, so the listing hash can change
     * while the installed file is still the one that was verified at download
     * (upstream CloudStream only checks the hash at download time). Null for
     * packages installed before this field existed.
     */
    val installedFileHash: CloudStreamFileHash? = null,
    /**
     * True while the profile's NSFW filter hides this plugin. Maintained by the
     * repository via [withCloudStreamContentFilter]; it keeps the plugin out of Home,
     * search and stream fan-out (through [isRunnable]) without touching [enabled].
     */
    val hiddenByContentFilter: Boolean = false,
) {
    val isInstalled: Boolean
        get() = installedVersion != null

    /** A newer listed version exists (what the UI shows as "Update"). */
    val hasUpdate: Boolean
        get() = installedVersion != null && !delisted && metadata.version > installedVersion

    /**
     * Upstream PluginManager.OnlinePluginData.isOutdated: newer version, or the
     * repository marks the plugin with PLUGIN_VERSION_ALWAYS_UPDATE (-1).
     */
    val needsAutomaticUpdate: Boolean
        get() = installedVersion != null && !delisted && (
            metadata.version > installedVersion ||
                metadata.version == CLOUDSTREAM_PLUGIN_VERSION_ALWAYS_UPDATE
            )

    val isRunnable: Boolean
        get() = isInstalled && enabled && verified && compatibility.isRunnable && metadata.status.canInstall &&
            !hiddenByContentFilter
}

/** Upstream PluginManager.PLUGIN_VERSION_ALWAYS_UPDATE. */
const val CLOUDSTREAM_PLUGIN_VERSION_ALWAYS_UPDATE: Int = -1

data class CloudStreamUiState(
    val repositories: List<CloudStreamRepositoryItem> = emptyList(),
    val discoveredRepositories: List<CloudStreamRepositoryManifest> = emptyList(),
    val plugins: List<CloudStreamPluginItem> = emptyList(),
    val registryRevision: Long = 0L,
    val securityWarningAccepted: Boolean = false,
    val autoUpdatesEnabled: Boolean = true,
    /**
     * True once [CloudStreamRepository.initialize] has restored the active profile's
     * state. Detail pages use it to tell "still loading" from "loaded and the requested
     * repository/provider is gone".
     */
    val isRestored: Boolean = false,
    /** Per-profile NSFW filter (upstream "enableAdult" off). Defaults to hiding NSFW. */
    val hideNsfw: Boolean = true,
)

sealed interface AddCloudStreamRepositoryResult {
    data class Success(val repository: CloudStreamRepositoryManifest) : AddCloudStreamRepositoryResult
    data object AlreadyAdded : AddCloudStreamRepositoryResult
    data class Error(val message: String) : AddCloudStreamRepositoryResult
}

sealed interface CloudStreamInstallResult {
    data class Success(val plugin: CloudStreamPluginItem) : CloudStreamInstallResult
    data class Error(val message: String) : CloudStreamInstallResult
}

data class CloudStreamBulkInstallFailure(
    val pluginName: String,
    val message: String,
)

data class CloudStreamBulkInstallResult(
    val requestedCount: Int,
    val installedCount: Int,
    val enabledCount: Int,
    val skippedCount: Int,
    val failures: List<CloudStreamBulkInstallFailure> = emptyList(),
)

expect object CloudStreamRepository {
    val uiState: StateFlow<CloudStreamUiState>

    fun initialize()

    /**
     * Launches [initialize] on a background dispatcher. Safe for composition/UI
     * call sites whose consumers read [uiState] as a flow; synchronous readers
     * that inspect [uiState].value immediately after must keep [initialize].
     */
    fun initializeInBackground()
    fun onProfileChanged(profileId: Int)
    fun clearLocalState()
    fun acceptSecurityWarning()

    suspend fun addRepository(rawUrl: String): AddCloudStreamRepositoryResult
    suspend fun replaceRepository(oldManifestUrl: String, rawNewUrl: String): AddCloudStreamRepositoryResult
    suspend fun discoverRepositories(rawInput: String): Result<Int>
    fun refreshRepository(manifestUrl: String)
    fun refreshAll()
    fun checkForUpdates(force: Boolean = false): Boolean
    fun setAutoUpdatesEnabled(enabled: Boolean)

    /** Hides NSFW extensions from the hub and keeps installed ones out of Home/search/streams. */
    fun setHideNsfw(hide: Boolean)
    fun removeRepository(manifestUrl: String)
    fun removePluginsInRepository(manifestUrl: String)

    /** Installs, updates or reinstalls (same operation, like upstream downloadPlugin). */
    suspend fun installPlugin(pluginId: String): CloudStreamInstallResult

    /** Alias of [installPlugin], kept for existing call sites. */
    suspend fun updatePlugin(pluginId: String): CloudStreamInstallResult

    /**
     * Re-runs the failing step for an installed provider: reloads the package now, or
     * re-downloads, verifies and loads it when the package itself is the problem
     * (see [cloudStreamRetryStep]). The enable choice and pins are kept.
     */
    suspend fun retryPlugin(pluginId: String): CloudStreamInstallResult
    suspend fun installAndEnablePlugins(pluginIds: List<String>): CloudStreamBulkInstallResult
    fun setPluginEnabled(pluginId: String, enabled: Boolean)
    fun removePlugin(pluginId: String)

    suspend fun getMainPage(providerId: String, page: Int = 1): Result<List<Pair<String, List<CloudStreamSearchItem>>>>
    suspend fun search(query: String, providerId: String? = null): List<Result<List<CloudStreamSearchItem>>>
    suspend fun loadByExternalId(providerId: String, externalId: String): Result<CloudStreamLoadItem?>
    suspend fun load(providerId: String, data: String): Result<CloudStreamLoadItem>
    /**
     * [onProgress] receives the sources collected so far while the provider is still
     * running (see CloudStreamProvider.loadLinks). It is not called for cache hits.
     */
    suspend fun loadLinks(
        providerId: String,
        data: String,
        onProgress: ((List<CloudStreamPlaybackSource>) -> Unit)? = null,
    ): Result<List<CloudStreamPlaybackSource>>
}

internal expect object CloudStreamPlatformStorage {
    fun initialize(context: Any?)
    fun setActiveProfile(profileId: Int)
    fun loadState(profileId: Int): String?
    fun saveState(profileId: Int, payload: String)
    fun savePackageAtomically(storageKey: String, bytes: ByteArray)
    fun packageExists(storageKey: String): Boolean
    fun migratePackage(oldStorageKey: String, newStorageKey: String): Boolean
    fun packagePath(storageKey: String): String?
    fun deletePackage(storageKey: String)
    fun clearPackages()
    fun clearAllState()
}
