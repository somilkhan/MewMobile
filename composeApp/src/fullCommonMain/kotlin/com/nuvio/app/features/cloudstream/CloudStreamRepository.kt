package com.nuvio.app.features.cloudstream

import co.touchlab.kermit.Logger
import com.nuvio.app.features.addons.httpGetBytesWithHeaders
import com.nuvio.app.features.addons.httpGetText
import com.nuvio.app.features.addons.httpRequestRaw
import com.nuvio.app.features.plugins.currentEpochMillis
import com.nuvio.app.core.diagnostics.DiagnosticLogSeverity
import com.nuvio.app.core.diagnostics.RuntimeDiagnostics
import com.nuvio.app.features.profiles.ProfileRepository
import com.nuvio.app.features.streams.runCatchingUnlessCallerCancelled
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

actual object CloudStreamRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val log = Logger.withTag("CloudStreamRepo")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val _uiState = MutableStateFlow(CloudStreamUiState())
    actual val uiState: StateFlow<CloudStreamUiState> = _uiState.asStateFlow()

    private var initialized = false
    private var updateCheckJob: Job? = null
    private var updateCheckGeneration = 0L
    private var lastUpdateCheckProfileId = 1
    private var lastUpdateCheckEpochMs = 0L
    private var currentProfileId = 1
    // Serialize package replacement/state commits so concurrent install/update requests cannot race.
    private val pluginInstallMutex = Mutex()
    /** Invalidates a download if its plugin is removed before the install commit. */
    private val pluginInstallGenerationById = mutableMapOf<String, Long>()
    private val refreshJobs = mutableMapOf<String, Job>()
    private val refreshJobsLock = Any()
    /** Serializes profile changes with the final package/state commit. */
    private val profileMutationLock = Any()
    private val mainPageRequestMutex = Any()
    private val mainPageRequests =
        mutableMapOf<String, Deferred<Result<List<Pair<String, List<CloudStreamSearchItem>>>>>>()
    private val loadLinksRequestMutex = Mutex()
    private val loadLinksRequests =
        mutableMapOf<String, Deferred<Result<List<CloudStreamPlaybackSource>>>>()
    // Sources collected so far by each in-flight loadLinks request, shared by every
    // coalesced caller so a second caller still sees links streaming in.
    private val loadLinksProgress =
        mutableMapOf<String, MutableStateFlow<List<CloudStreamPlaybackSource>>>()
    // Matches upstream's saturated loadLinks cache behavior (20 minutes).
    private val loadLinksCache = CloudStreamTtlLruCache<String, List<CloudStreamPlaybackSource>>(
        maxEntries = 16,
        ttlMs = 1_200_000L,
        now = ::currentEpochMillis,
    )
    // Matches upstream's load-result cache lifetime (10 minutes).
    private val loadResultCache = CloudStreamTtlLruCache<String, CloudStreamLoadItem>(
        maxEntries = 16,
        ttlMs = 600_000L,
        now = ::currentEpochMillis,
    )
    // Short-lived search-result cache: dedups re-queries per keystroke/back-navigation
    // without serving stale catalogs. Successes (including empty) are cached; a search
    // with any per-provider failure is not cached, so transient failures retry at once.
    // Keyed by (normalized query, providerId filter, registryRevision, profileId); installs,
    // removals, enable toggles and refreshes bump registryRevision and miss naturally.
    private val searchResultCache = CloudStreamTtlLruCache<String, List<Result<List<CloudStreamSearchItem>>>>(
        maxEntries = 32,
        ttlMs = 30_000L,
        now = ::currentEpochMillis,
    )
    private val searchQueryWhitespace = Regex("\\s+")
    // Main-page results are cached for 3 minutes on top of the in-flight
    // coalescing below. Registry changes within the TTL may not be reflected
    // until expiry; that staleness window is accepted for home-page sections.
    // Sized for one entry per (provider, page): 16 thrashed as soon as more than
    // 16 providers were installed, re-running every main page on each Home visit.
    private val mainPageCache = CloudStreamTtlLruCache<String, List<Pair<String, List<CloudStreamSearchItem>>>>(
        maxEntries = 96,
        ttlMs = 180_000L,
        now = ::currentEpochMillis,
    )
    /**
     * Persists state on a background thread. Snapshots carry their profile id, so a
     * write queued before a profile switch still lands in the profile it belongs to.
     */
    private val stateWriter = CloudStreamStateWriter<StoredCloudStreamState>(
        schedule = { drain -> scope.launch(Dispatchers.IO) { drain() } },
        write = { profileId, stored ->
            CloudStreamPlatformStorage.saveState(profileId, json.encodeToString(stored))
        },
        onWriteFailure = { error -> log.w(error) { "CloudStream state could not be saved" } },
    )
    private const val REPOSITORY_DISCOVERY_CONCURRENCY = 6
    private const val PROVIDER_REQUEST_CONCURRENCY = 4

    actual fun initialize() {
        val profileId = ProfileRepository.activeProfileId.coerceAtLeast(1)
        // Profile changes that bypass ProfileRepository.selectProfile (sign-in pull,
        // profile deletion) must still tear down the previous profile's runtime.
        val switchedFrom = synchronized(profileMutationLock) {
            if (initialized && currentProfileId == profileId) return
            currentProfileId.takeIf { initialized && it != profileId }
        }
        if (switchedFrom != null) {
            resetForProfile(profileId)
        }
        synchronized(profileMutationLock) {
            if (initialized && currentProfileId == profileId) return
            currentProfileId = profileId
            CloudStreamPlatformStorage.setActiveProfile(profileId)
            initialized = true
            _uiState.value = restoreState(profileId).copy(isRestored = true)
        }
    }

    actual fun initializeInBackground() {
        // initialize() is idempotent under profileMutationLock: concurrent
        // launches collapse into a single restore, later calls no-op.
        scope.launch(Dispatchers.IO) { initialize() }
    }

    /**
     * Called by ProfileRepository.selectProfile. Re-selecting the active profile is a
     * no-op so app start (which selects the stored profile) does not unload plugins.
     */
    actual fun onProfileChanged(profileId: Int) {
        val normalized = profileId.coerceAtLeast(1)
        synchronized(profileMutationLock) {
            if (initialized && currentProfileId == normalized) return
        }
        resetForProfile(normalized)
    }

    /** Sign-out: forget every profile's CloudStream state, packages and native registry. */
    actual fun clearLocalState() {
        resetForProfile(1)
        stateWriter.discardPendingAndRun {
            CloudStreamPlatformStorage.clearPackages()
            CloudStreamPlatformStorage.clearAllState()
        }
    }

    /**
     * Drops everything that belongs to the previous profile without blocking on a
     * running plugin load: the runtime unload happens in the background and plugins
     * loaded for the old profile are never handed to the new one.
     */
    private fun resetForProfile(profileId: Int) {
        updateCheckJob?.cancel()
        updateCheckJob = null
        synchronized(profileMutationLock) {
            updateCheckGeneration += 1
            lastUpdateCheckProfileId = profileId
            lastUpdateCheckEpochMs = 0L
            currentProfileId = profileId
            CloudStreamPlatformStorage.setActiveProfile(profileId)
            initialized = false
            _uiState.value = CloudStreamUiState()
        }
        synchronized(refreshJobsLock) {
            refreshJobs.values.forEach { it.cancel() }
            refreshJobs.clear()
        }
        cancelInFlightMainPageRequests()
        cancelInFlightLoadLinksRequests()
        loadLinksCache.clear()
        loadResultCache.clear()
        searchResultCache.clear()
        mainPageCache.clear()
        CloudStreamPlatformRuntime.clear()
    }

    actual fun acceptSecurityWarning() {
        initialize()
        _uiState.update { it.copy(securityWarningAccepted = true) }
        persist()
    }

    actual suspend fun addRepository(rawUrl: String): AddCloudStreamRepositoryResult {
        initialize()
        val profileId = currentProfileId
        val operationGeneration = updateCheckGeneration
        val manifestUrl = runCatching { resolveCloudStreamRepositoryInput(rawUrl) }
            .getOrElse { return AddCloudStreamRepositoryResult.Error(it.message ?: "Invalid repository URL") }
        if (_uiState.value.repositories.any { it.manifest.sourceUrl == manifestUrl }) {
            return AddCloudStreamRepositoryResult.AlreadyAdded
        }

        return runCatching { fetchRepository(manifestUrl) }
            .fold(
                onSuccess = { (repository, plugins) ->
                    if (!isCloudStreamOperationCurrent(profileId, currentProfileId, operationGeneration, updateCheckGeneration)) {
                        AddCloudStreamRepositoryResult.Error("Active profile changed while adding the repository")
                    } else {
                        _uiState.update { current ->
                            current.copy(
                                repositories = (current.repositories + CloudStreamRepositoryItem(repository))
                                    .distinctBy { it.manifest.sourceUrl },
                                plugins = (current.plugins + plugins.map(::newPluginItem))
                                    .distinctBy { it.metadata.id.value }
                                    .sortedBy { it.metadata.name.lowercase() }
                                    .withCloudStreamContentFilter(current.hideNsfw),
                                registryRevision = current.registryRevision + 1,
                            )
                        }
                        CloudStreamPlatformRuntime.registerNativeRepository(
                            url = manifestUrl,
                            name = repository.name,
                            iconUrl = repository.iconUrl,
                        )
                        persist()
                        AddCloudStreamRepositoryResult.Success(repository)
                    }
                },
                onFailure = { error ->
                    log.w(error) { "CloudStream repository install failed url=$manifestUrl" }
                    AddCloudStreamRepositoryResult.Error(error.message ?: "Could not load CloudStream repository")
                },
            )
    }

    actual suspend fun replaceRepository(oldManifestUrl: String, rawNewUrl: String): AddCloudStreamRepositoryResult {
        initialize()
        val profileId = currentProfileId
        val operationGeneration = updateCheckGeneration
        val normalizedOldUrl = runCatching { normalizeCloudStreamRepositoryUrl(oldManifestUrl) }
            .getOrElse { return AddCloudStreamRepositoryResult.Error(it.message ?: "Invalid repository URL") }
        val existingRepository = _uiState.value.repositories.firstOrNull { it.manifest.sourceUrl == normalizedOldUrl }
            ?: return AddCloudStreamRepositoryResult.Error("Repository not found")
        val manifestUrl = runCatching { resolveCloudStreamRepositoryInput(rawNewUrl) }
            .getOrElse { return AddCloudStreamRepositoryResult.Error(it.message ?: "Invalid repository URL") }

        return runCatching { fetchRepository(manifestUrl) }.fold(
            onSuccess = { (repository, plugins) ->
                if (!isCloudStreamOperationCurrent(profileId, currentProfileId, operationGeneration, updateCheckGeneration)) {
                    return@fold AddCloudStreamRepositoryResult.Error("Active profile changed while replacing the repository")
                }
                if (manifestUrl == normalizedOldUrl) {
                    refreshRepository(normalizedOldUrl)
                    return@fold AddCloudStreamRepositoryResult.Success(existingRepository.manifest)
                }
                if (_uiState.value.repositories.any { it.manifest.sourceUrl == manifestUrl }) {
                    return@fold AddCloudStreamRepositoryResult.AlreadyAdded
                }

                val oldInstalled = _uiState.value.plugins.filter {
                    it.metadata.repositoryManifestUrl == normalizedOldUrl && it.isInstalled
                }
                val oldByInternalName = linkedMapOf<String, CloudStreamPluginItem>()
                oldInstalled.forEach { plugin ->
                    val key = plugin.metadata.internalName
                    if (key.isNotBlank() && key !in oldByInternalName) {
                        oldByInternalName[key] = plugin
                    }
                }
                val replacementPlugins = mutableListOf<CloudStreamPluginItem>()
                val completedMigrations = mutableListOf<Pair<String, String>>()
                var migrationError: String? = null
                for (metadata in plugins) {
                    val base = newPluginItem(metadata)
                    val oldMatch = oldByInternalName.remove(metadata.internalName)
                    if (oldMatch == null) {
                        replacementPlugins += base
                        continue
                    }
                    val oldStorageKey = oldMatch.metadata.id.storageKey
                    val newStorageKey = metadata.id.storageKey
                    val packageExists = CloudStreamPlatformStorage.packageExists(oldStorageKey)
                    if (!packageExists) {
                        replacementPlugins += base
                        continue
                    }
                    if (oldStorageKey != newStorageKey &&
                        !CloudStreamPlatformStorage.migratePackage(oldStorageKey, newStorageKey)
                    ) {
                        migrationError = "Could not migrate installed package for ${oldMatch.metadata.name}"
                        break
                    }
                    if (oldStorageKey != newStorageKey) {
                        completedMigrations += oldStorageKey to newStorageKey
                    }
                    replacementPlugins += base.copy(
                        installedVersion = oldMatch.installedVersion,
                        installedAtEpochMs = oldMatch.installedAtEpochMs,
                        enabled = oldMatch.enabled,
                        verified = oldMatch.verified,
                        installedFileHash = oldMatch.installedFileHash,
                    )
                }
                if (migrationError != null) {
                    completedMigrations.asReversed().forEach { (oldKey, newKey) ->
                        runCatching { CloudStreamPlatformStorage.migratePackage(newKey, oldKey) }
                    }
                    return@fold AddCloudStreamRepositoryResult.Error(migrationError)
                }

                synchronized(profileMutationLock) {
                    oldInstalled.forEach { plugin ->
                        val pluginId = plugin.metadata.id.value
                        pluginInstallGenerationById[pluginId] = (pluginInstallGenerationById[pluginId] ?: 0L) + 1L
                    }
                }
                synchronized(refreshJobsLock) { refreshJobs.remove(normalizedOldUrl)?.cancel() }

                _uiState.update { current ->
                    val oldPluginIds = current.plugins
                        .filter { it.metadata.repositoryManifestUrl == normalizedOldUrl }
                        .mapTo(hashSetOf()) { it.metadata.id.value }
                    current.copy(
                        repositories = (current.repositories
                            .filterNot { it.manifest.sourceUrl == normalizedOldUrl } +
                            CloudStreamRepositoryItem(repository))
                            .distinctBy { it.manifest.sourceUrl },
                        plugins = (current.plugins.filterNot { it.metadata.id.value in oldPluginIds } + replacementPlugins)
                            .distinctBy { it.metadata.id.value }
                            .sortedBy { it.metadata.name.lowercase() }
                            .withCloudStreamContentFilter(current.hideNsfw),
                        registryRevision = current.registryRevision + 1,
                    )
                }
                persist()

                runCatching {
                    CloudStreamPlatformRuntime.registerNativeRepository(
                        url = repository.sourceUrl,
                        name = repository.name,
                        iconUrl = repository.iconUrl,
                    )
                    CloudStreamPlatformRuntime.removeNativeRepository(normalizedOldUrl)
                }.onFailure { error ->
                    log.w(error) { "CloudStream replace side effect failed old=$normalizedOldUrl new=${repository.sourceUrl}" }
                }
                oldInstalled.forEach { plugin ->
                    unloadPluginAsync(plugin.metadata.id.value, plugin.metadata.id.storageKey)
                }
                AddCloudStreamRepositoryResult.Success(repository)
            },
            onFailure = { error ->
                log.w(error) { "CloudStream repository replace failed old=$normalizedOldUrl new=$manifestUrl" }
                AddCloudStreamRepositoryResult.Error(error.message ?: "Could not load CloudStream repository")
            },
        )
    }

    actual suspend fun discoverRepositories(rawInput: String): Result<Int> {
        initialize()
        val profileId = currentProfileId
        val operationGeneration = updateCheckGeneration
        val input = rawInput.trim()
        if (input.isBlank()) return Result.failure(IllegalArgumentException("Repository input is empty"))

        return runCatching {
            val databaseUrl = when {
                input.equals("MegaProvider", ignoreCase = true) ||
                    input.equals("MegaRepo", ignoreCase = true) ||
                    input.contains("self-similarity/MegaRepo", ignoreCase = true) ||
                    input.contains("cs-repos/master/repos-db.json", ignoreCase = true) ->
                    "https://raw.githubusercontent.com/recloudstream/cs-repos/master/repos-db.json"
                else -> null
            }

            val repositoryUrls = if (databaseUrl != null) {
                json.parseToJsonElement(httpGetText(databaseUrl)).jsonArray.mapNotNull { element ->
                    when {
                        element is kotlinx.serialization.json.JsonPrimitive -> element.contentOrNull
                        element is kotlinx.serialization.json.JsonObject -> element["url"]?.jsonPrimitive?.contentOrNull
                        else -> null
                    }
                }.map(String::trim).filter(String::isNotBlank).distinct()
            } else {
                listOf(resolveCloudStreamRepositoryInput(input))
            }

            val manifests = coroutineScope {
                val gate = Semaphore(REPOSITORY_DISCOVERY_CONCURRENCY)
                repositoryUrls.map { url ->
                    async(Dispatchers.IO) {
                        gate.withPermit {
                            runCatching {
                                CloudStreamRepositoryParser.parseRepository(url, httpGetText(url))
                            }.onFailure { error ->
                                log.w(error) { "CloudStream repository discovery failed ${redactCloudStreamUrlForLog(url)}" }
                            }.getOrNull()
                        }
                    }
                }.mapNotNull { it.await() }
            }.distinctBy { it.sourceUrl }

            if (isCloudStreamOperationCurrent(profileId, currentProfileId, operationGeneration, updateCheckGeneration)) {
                _uiState.update { current ->
                    current.copy(
                        discoveredRepositories = manifests.filterNot { discovered ->
                            current.repositories.any { it.manifest.sourceUrl == discovered.sourceUrl }
                        },
                    )
                }
            }
            val failedCount = repositoryUrls.size - manifests.size
            log.i { "CloudStream repository discovery found " + manifests.size + " repositories, failed=" + failedCount }
            manifests.size
        }
    }

    actual fun refreshRepository(manifestUrl: String) {
        launchRepositoryRefresh(manifestUrl)
    }

    /**
     * Starts (or joins) the refresh of one repository and returns its job, so
     * callers can await completion instead of polling [refreshJobs].
     */
    private fun launchRepositoryRefresh(manifestUrl: String): Job? {
        initialize()
        val normalizedUrl = runCatching { normalizeCloudStreamRepositoryUrl(manifestUrl) }.getOrNull() ?: return null
        if (_uiState.value.repositories.none { it.manifest.sourceUrl == normalizedUrl }) return null
        val profileId = currentProfileId
        val operationGeneration = updateCheckGeneration
        lateinit var job: Job
        synchronized(refreshJobsLock) {
            refreshJobs[normalizedUrl]?.takeIf { !it.isCompleted }?.let { return it }
            job = scope.launch(start = CoroutineStart.LAZY) {
                try {
                    runCatching { fetchRepository(normalizedUrl) }
                        .fold(
                            onSuccess = { (repository, plugins) ->
                                if (!isCloudStreamOperationCurrent(profileId, currentProfileId, operationGeneration, updateCheckGeneration)) return@launch
                                applyRepositoryRefresh(repository, plugins)
                            },
                            onFailure = { error ->
                                if (error is CancellationException) throw error
                                if (!isCloudStreamOperationCurrent(profileId, currentProfileId, operationGeneration, updateCheckGeneration)) return@launch
                                log.w(error) { "CloudStream repository refresh failed url=$normalizedUrl" }
                                _uiState.update { current ->
                                    current.copy(
                                        repositories = current.repositories.map { item ->
                                            if (item.manifest.sourceUrl == normalizedUrl) {
                                                item.copy(isRefreshing = false, errorMessage = error.message ?: "Refresh failed")
                                            } else item
                                        },
                                    )
                                }
                            },
                        )
                    if (!isCloudStreamOperationCurrent(profileId, currentProfileId, operationGeneration, updateCheckGeneration)) return@launch
                    persist()
                } finally {
                    val released = synchronized(refreshJobsLock) {
                        if (refreshJobs[normalizedUrl] === job) {
                            refreshJobs.remove(normalizedUrl)
                            true
                        } else {
                            false
                        }
                    }
                    if (released) {
                        // Every exit path (profile switch, generation change,
                        // persist failure, a manifest URL that came back
                        // different) must release the badge and the buttons.
                        _uiState.update { current ->
                            current.copy(
                                repositories = current.repositories.map { item ->
                                    if (item.manifest.sourceUrl == normalizedUrl && item.isRefreshing) {
                                        item.copy(isRefreshing = false)
                                    } else item
                                },
                            )
                        }
                    }
                }
            }
            refreshJobs[normalizedUrl] = job
        }
        // Mark refreshing only once this call owns the slot: marking before the
        // lock check let a racing caller return and leave the badge on forever.
        _uiState.update { current ->
            current.copy(
                repositories = current.repositories.map { item ->
                    if (item.manifest.sourceUrl == normalizedUrl) item.copy(isRefreshing = true, errorMessage = null) else item
                },
            )
        }
        job.start()
        return job
    }

    actual fun refreshAll() {
        refreshAllJobs()
    }

    private fun refreshAllJobs(): List<Job> {
        initialize()
        return _uiState.value.repositories.mapNotNull { launchRepositoryRefresh(it.manifest.sourceUrl) }
    }

    actual fun checkForUpdates(force: Boolean): Boolean {
        initialize()
        if (updateCheckJob?.isActive == true) return false

        val profileId = currentProfileId
        val checkGeneration = updateCheckGeneration
        val now = currentEpochMillis()
        if (!force) {
            if (!_uiState.value.autoUpdatesEnabled) return false
            if (
                shouldThrottleCloudStreamAutoUpdateCheck(
                    lastUpdateCheckProfileId,
                    profileId,
                    lastUpdateCheckEpochMs,
                    now,
                    6 * 60 * 60 * 1_000L,
                )
            ) return false
            lastUpdateCheckProfileId = profileId
            lastUpdateCheckEpochMs = now
        }
        var updateCheckCompletedSuccessfully = false
        lateinit var job: Job
        job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                // Refresh repository metadata first; do not act on stale update information after a failed refresh.
                val refreshes = refreshAllJobs()
                withTimeoutOrNull(45_000L) { refreshes.joinAll() }
                if (!shouldContinueCloudStreamAutoUpdate(
                        checkProfileId = profileId,
                        currentProfileId = currentProfileId,
                        autoUpdatesEnabled = force || _uiState.value.autoUpdatesEnabled,
                        checkGeneration = checkGeneration,
                        currentGeneration = updateCheckGeneration,
                    )
                ) return@launch

                val repositorySnapshot = _uiState.value.repositories
                val repositoryRefreshesSucceeded = repositorySnapshot.none { it.isRefreshing } &&
                    repositorySnapshot.all { it.errorMessage == null }
                val refreshedRepositories = repositorySnapshot
                    .filter { !it.isRefreshing && it.errorMessage == null }
                    .mapTo(hashSetOf()) { it.manifest.sourceUrl }
                val candidates = _uiState.value.plugins.filter { plugin ->
                    plugin.isInstalled &&
                        // Upstream isOutdated: newer version or PLUGIN_VERSION_ALWAYS_UPDATE.
                        plugin.needsAutomaticUpdate &&
                        !plugin.isInstalling &&
                        plugin.metadata.status.canInstall &&
                        plugin.compatibility.isRunnable &&
                        plugin.metadata.repositoryManifestUrl in refreshedRepositories
                }

                var pluginUpdatesSucceeded = true
                val updatedNames = mutableListOf<String>()
                for (plugin in candidates) {
                    if (!shouldContinueCloudStreamAutoUpdate(
                            checkProfileId = profileId,
                            currentProfileId = currentProfileId,
                            autoUpdatesEnabled = force || _uiState.value.autoUpdatesEnabled,
                            checkGeneration = checkGeneration,
                            currentGeneration = updateCheckGeneration,
                        )
                    ) return@launch
                    when (val result = installOrUpdate(plugin.metadata.id.value)) {
                        is CloudStreamInstallResult.Success -> {
                            if (result.plugin.installedVersion != plugin.installedVersion) {
                                updatedNames += plugin.metadata.name
                            }
                        }
                        is CloudStreamInstallResult.Error -> {
                            pluginUpdatesSucceeded = false
                            log.w { "CloudStream automatic update failed id=${plugin.metadata.id.value}: ${result.message}" }
                        }
                    }
                }

                if (profileId == currentProfileId && updatedNames.isNotEmpty()) {
                    runCatching {
                        com.nuvio.app.features.notifications.EpisodeReleaseNotificationPlatform
                            .showCloudStreamPluginUpdates(updatedNames)
                    }.onFailure { error ->
                        log.w(error) { "CloudStream update notification could not be shown" }
                    }
                }
                updateCheckCompletedSuccessfully = repositoryRefreshesSucceeded && pluginUpdatesSucceeded
            } finally {
                // A failed or cancelled refresh must not suppress the next eligible check for six hours.
                if (!force && !updateCheckCompletedSuccessfully && profileId == currentProfileId) {
                    lastUpdateCheckEpochMs = 0L
                }
                if (updateCheckJob === job) updateCheckJob = null
            }
        }
        updateCheckJob = job
        job.start()
        return true
    }

    actual fun setAutoUpdatesEnabled(enabled: Boolean) {
        initialize()
        synchronized(profileMutationLock) {
            if (_uiState.value.autoUpdatesEnabled == enabled) return
            updateCheckGeneration += 1
            _uiState.update { it.copy(autoUpdatesEnabled = enabled) }
            persist()
            lastUpdateCheckProfileId = currentProfileId
            lastUpdateCheckEpochMs = 0L
        }
        updateCheckJob?.cancel()
        updateCheckJob = null
    }

    actual fun setHideNsfw(hide: Boolean) {
        initialize()
        var before: List<CloudStreamPluginItem> = emptyList()
        var after: List<CloudStreamPluginItem> = emptyList()
        synchronized(profileMutationLock) {
            if (_uiState.value.hideNsfw == hide) return
            _uiState.update { current ->
                before = current.plugins
                val next = current.copy(hideNsfw = hide, registryRevision = current.registryRevision + 1)
                    .withCloudStreamContentFilter()
                after = next.plugins
                next
            }
            persist()
        }
        // Hidden NSFW providers stop running now, like a disabled provider.
        cloudStreamPluginsThatStoppedRunning(before, after).forEach { plugin ->
            unloadPluginAsync(plugin.metadata.id.value)
        }
    }

    actual fun removeRepository(manifestUrl: String) {
        initialize()
        val normalizedUrl = runCatching { normalizeCloudStreamRepositoryUrl(manifestUrl) }.getOrNull() ?: return
        synchronized(refreshJobsLock) { refreshJobs.remove(normalizedUrl)?.cancel() }
        val removedPlugins = _uiState.value.plugins.filter { it.metadata.repositoryManifestUrl == normalizedUrl }
        // Invalidate downloads before deleting packages: an install that started earlier must
        // not commit a package after its repository has been removed.
        synchronized(profileMutationLock) {
            removedPlugins.forEach { plugin ->
                val pluginId = plugin.metadata.id.value
                pluginInstallGenerationById[pluginId] = (pluginInstallGenerationById[pluginId] ?: 0L) + 1L
            }
        }
        scope.launch {
            CloudStreamPlatformRuntime.removeNativeRepository(normalizedUrl)
        }
        _uiState.update { current ->
            current.copy(
                repositories = current.repositories.filterNot { it.manifest.sourceUrl == normalizedUrl },
                plugins = current.plugins.filterNot { it.metadata.repositoryManifestUrl == normalizedUrl },
                registryRevision = current.registryRevision + 1,
            )
        }
        persist()
        // Drop the packages only after the state no longer lists them; the
        // background unload guard then cannot tear down a reinstall.
        removedPlugins.forEach {
            unloadPluginAsync(it.metadata.id.value, it.metadata.id.storageKey)
        }
    }

    actual suspend fun installPlugin(pluginId: String): CloudStreamInstallResult = scope.async { installOrUpdate(pluginId) }.await()

    actual suspend fun updatePlugin(pluginId: String): CloudStreamInstallResult = installPlugin(pluginId)

    actual suspend fun retryPlugin(pluginId: String): CloudStreamInstallResult = scope.async {
        initialize()
        val plugin = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
            ?: return@async CloudStreamInstallResult.Error("CloudStream plugin was not found")
        val packageExists = CloudStreamPlatformStorage.packageExists(plugin.metadata.id.storageKey)
        CloudStreamPlatformRuntime.clearPluginLoadFailure(pluginId)
        if (cloudStreamRetryStep(plugin, packageExists) == CloudStreamRetryStep.Reinstall) {
            return@async installOrUpdate(pluginId)
        }
        // Retry means "make it work": turn the provider back on if the user had it off.
        if (!plugin.enabled) setPluginEnabled(pluginId, true)
        markInstalling(pluginId, true, null)
        try {
            val current = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
            if (current == null || !current.isRunnable) {
                val message = "This extension can't run right now"
                markInstalling(pluginId, false, message)
                return@async CloudStreamInstallResult.Error(message)
            }
            val provider = CloudStreamProviderRegistry.find(pluginId)
                ?: CloudStreamPlatformRuntime.provider(current)
            if (provider == null) {
                val message = CloudStreamPlatformRuntime.pluginLoadError(pluginId) ?: "Plugin load failed"
                markInstalling(pluginId, false, message)
                CloudStreamInstallResult.Error(message)
            } else {
                markInstalling(pluginId, false, null)
                CloudStreamInstallResult.Success(
                    _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId } ?: current,
                )
            }
        } catch (error: CancellationException) {
            markInstalling(pluginId, false, null)
            throw error
        } catch (error: Throwable) {
            val message = error.message ?: "Plugin load failed"
            markInstalling(pluginId, false, message)
            CloudStreamInstallResult.Error(message)
        }
    }.await()

    actual suspend fun installAndEnablePlugins(pluginIds: List<String>): CloudStreamBulkInstallResult =
        scope.async { installAndEnablePluginsInScope(pluginIds) }.await()

    private suspend fun installAndEnablePluginsInScope(pluginIds: List<String>): CloudStreamBulkInstallResult {
        initialize()
        val operationProfileId = currentProfileId
        val operationGeneration = updateCheckGeneration
        val requestedIds = pluginIds.distinct()
        if (requestedIds.isEmpty()) {
            return CloudStreamBulkInstallResult(
                requestedCount = 0,
                installedCount = 0,
                enabledCount = 0,
                skippedCount = 0,
            )
        }
        if (!_uiState.value.securityWarningAccepted) {
            return CloudStreamBulkInstallResult(
                requestedCount = requestedIds.size,
                installedCount = 0,
                enabledCount = 0,
                skippedCount = 0,
                failures = listOf(
                    CloudStreamBulkInstallFailure(
                        pluginName = "CloudStream",
                        message = "Accept the third-party plugin security warning before installation",
                    ),
                ),
            )
        }

        var installedCount = 0
        var enabledCount = 0
        var skippedCount = 0
        val failures = mutableListOf<CloudStreamBulkInstallFailure>()

        for (pluginId in requestedIds) {
            if (!isCloudStreamOperationCurrent(operationProfileId, currentProfileId, operationGeneration, updateCheckGeneration)) {
                failures += CloudStreamBulkInstallFailure(
                    pluginName = "CloudStream",
                    message = "Active profile changed during bulk install",
                )
                break
            }
            val before = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
            if (before == null) {
                failures += CloudStreamBulkInstallFailure(pluginName = pluginId, message = "CloudStream plugin was not found")
                continue
            }
            if (before.isInstalling) {
                skippedCount += 1
                continue
            }
            if (!before.metadata.status.canInstall) {
                failures += CloudStreamBulkInstallFailure(
                    pluginName = before.metadata.name,
                    message = "This CloudStream plugin is marked as down",
                )
                continue
            }
            if (!before.compatibility.isRunnable) {
                failures += CloudStreamBulkInstallFailure(
                    pluginName = before.metadata.name,
                    message = before.compatibility.reason,
                )
                continue
            }

            val needsInstall = !before.isInstalled || before.hasUpdate || !before.verified
            val installResult = if (needsInstall) installOrUpdate(pluginId) else CloudStreamInstallResult.Success(before)
            if (!isCloudStreamOperationCurrent(operationProfileId, currentProfileId, operationGeneration, updateCheckGeneration)) {
                failures += CloudStreamBulkInstallFailure(
                    pluginName = before.metadata.name,
                    message = "Active profile changed during bulk install",
                )
                break
            }
            when (installResult) {
                is CloudStreamInstallResult.Success -> {
                    if (needsInstall) installedCount += 1
                    setPluginEnabled(pluginId, true)
                    val after = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
                    if (after?.isRunnable == true) {
                        enabledCount += 1
                    } else {
                        failures += CloudStreamBulkInstallFailure(
                            pluginName = installResult.plugin.metadata.name,
                            message = "The package was installed, but could not be enabled because verification or compatibility checks failed.",
                        )
                    }
                }
                is CloudStreamInstallResult.Error -> {
                    failures += CloudStreamBulkInstallFailure(
                        pluginName = before.metadata.name,
                        message = installResult.message,
                    )
                }
            }
        }

        return CloudStreamBulkInstallResult(
            requestedCount = requestedIds.size,
            installedCount = installedCount,
            enabledCount = enabledCount,
            skippedCount = skippedCount,
            failures = failures,
        )
    }

    /**
     * Unloads a plugin without blocking the caller: settings clicks run on the
     * main thread while a plugin load can hold the runtime load lock for seconds.
     * The guard skips the unload when the provider became runnable again in the
     * meantime, so a quick re-enable or reinstall is not torn down by a stale
     * request. The package is only deleted together with its unload.
     */
    private fun unloadPluginAsync(pluginId: String, packageStorageKey: String? = null) {
        scope.launch {
            if (_uiState.value.plugins.any { it.metadata.id.value == pluginId && it.isRunnable }) {
                return@launch
            }
            CloudStreamPlatformRuntime.unload(pluginId)
            if (packageStorageKey != null) {
                CloudStreamPlatformStorage.deletePackage(packageStorageKey)
            }
        }
    }

    actual fun setPluginEnabled(pluginId: String, enabled: Boolean) {
        initialize()
        RuntimeDiagnostics.recordLog("cs-provider-enabled id=$pluginId enabled=$enabled")
        // A short critical section only (state update + snapshot); the install
        // commit no longer holds this lock while waiting for a plugin load, so a
        // toggle from the UI thread cannot stall behind a Dex load.
        synchronized(profileMutationLock) {
            _uiState.update { current ->
                var changed = false
                val plugins = current.plugins.map { item ->
                    if (item.metadata.id.value != pluginId) return@map item
                    // Store the user's intent; isRunnable decides whether it may run now.
                    val nextEnabled = enabled && item.isInstalled
                    changed = item.enabled != nextEnabled
                    item.copy(enabled = nextEnabled, errorMessage = null)
                }
                current.copy(
                    plugins = plugins,
                    registryRevision = current.registryRevision + if (changed) 1 else 0,
                )
            }
            persist()
        }
        if (!enabled) {
            unloadPluginAsync(pluginId)
        } else {
            // Explicit user re-enable is an immediate retry: drop any memoized load
            // failure so the next provider request loads right away.
            CloudStreamPlatformRuntime.clearPluginLoadFailure(pluginId)
            val enabledPlugin = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
            if (enabledPlugin?.isRunnable == true) {
                // Eagerly load so Dex failures surface on the card now (via the same
                // memoized-error path as providerResult) instead of on first use.
                scope.launch {
                    val currentPlugin = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
                    if (currentPlugin?.isRunnable != true) return@launch
                    val provider = CloudStreamProviderRegistry.find(pluginId)
                        ?: CloudStreamPlatformRuntime.provider(currentPlugin)
                    if (provider == null) {
                        CloudStreamPlatformRuntime.pluginLoadError(pluginId)
                            ?.let { setPluginLoadError(pluginId, it) }
                    }
                }
            }
        }
    }

    actual fun removePlugin(pluginId: String) {
        initialize()
        val plugin = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId } ?: return
        synchronized(profileMutationLock) {
            pluginInstallGenerationById[pluginId] = (pluginInstallGenerationById[pluginId] ?: 0L) + 1L
        }
        _uiState.update { current ->
            current.copy(
                plugins = current.plugins.map { item ->
                    if (item.metadata.id.value == pluginId) {
                        item.copy(
                            installedVersion = null,
                            installedAtEpochMs = 0L,
                            enabled = false,
                            verified = false,
                            errorMessage = null,
                            installedFileHash = null,
                        )
                    } else item
                },
                registryRevision = current.registryRevision + 1,
            )
        }
        persist()
        // State first, then the background unload, so its guard sees the plugin as
        // removed and a reinstall in between is not unloaded.
        unloadPluginAsync(pluginId, plugin.metadata.id.storageKey)
    }

    actual fun removePluginsInRepository(manifestUrl: String) {
        initialize()
        val normalizedUrl = runCatching { normalizeCloudStreamRepositoryUrl(manifestUrl) }.getOrNull() ?: return
        if (_uiState.value.repositories.none { it.manifest.sourceUrl == normalizedUrl }) return
        val installedPlugins = _uiState.value.plugins.filter {
            it.isInstalled && it.metadata.repositoryManifestUrl == normalizedUrl
        }
        if (installedPlugins.isEmpty()) return
        synchronized(profileMutationLock) {
            installedPlugins.forEach { plugin ->
                val pluginId = plugin.metadata.id.value
                pluginInstallGenerationById[pluginId] = (pluginInstallGenerationById[pluginId] ?: 0L) + 1L
            }
        }
        val removedIds = installedPlugins.mapTo(hashSetOf()) { it.metadata.id.value }
        _uiState.update { current ->
            current.copy(
                plugins = current.plugins.map { item ->
                    if (item.metadata.id.value in removedIds) {
                        item.copy(
                            installedVersion = null,
                            installedAtEpochMs = 0L,
                            enabled = false,
                            verified = false,
                            errorMessage = null,
                            installedFileHash = null,
                        )
                    } else item
                },
                registryRevision = current.registryRevision + 1,
            )
        }
        persist()
        installedPlugins.forEach { plugin ->
            unloadPluginAsync(plugin.metadata.id.value, plugin.metadata.id.storageKey)
        }
    }

    actual suspend fun getMainPage(
        providerId: String,
        page: Int,
    ): Result<List<Pair<String, List<CloudStreamSearchItem>>>> {
        // initialize() first: on cold start currentProfileId is still the default (1)
        // until restore runs, and the profile is baked into the cache key below.
        initialize()
        val normalizedPage = page.coerceAtLeast(1)
        val operationProfileId = currentProfileId
        val requestKey = operationProfileId.toString() + "\u0000" + providerId + ":" + normalizedPage
        val cachedSections = mainPageCache.get(requestKey)
        if (cachedSections != null) {
            RuntimeDiagnostics.recordLog("cs-mainpage-cache-hit id=$providerId page=$normalizedPage sections=${cachedSections.size}")
            return Result.success(cachedSections)
        }
        RuntimeDiagnostics.recordLog("cs-mainpage-start id=$providerId page=$normalizedPage")

        val request = synchronized(mainPageRequestMutex) {
            mainPageRequests[requestKey]?.takeIf { it.isActive || it.isCompleted }
                ?: scope.async(start = CoroutineStart.LAZY) {
                    providerResult(providerId) { getMainPage(normalizedPage) }
                }.also { deferred ->
                    mainPageRequests[requestKey] = deferred
                    deferred.invokeOnCompletion {
                        synchronized(mainPageRequestMutex) {
                            if (mainPageRequests[requestKey] === deferred) {
                                mainPageRequests.remove(requestKey)
                            }
                        }
                    }
                }
        }

        return request.await()
            .onSuccess { sections ->
                // A request that finished after a profile switch must not repopulate the cache.
                if (operationProfileId == currentProfileId) mainPageCache.put(requestKey, sections)
                RuntimeDiagnostics.recordLog(
                    "cs-mainpage-success id=$providerId sections=${sections.size} items=${sections.sumOf { it.second.size }}",
                )
            }
            .onFailure { error ->
                RuntimeDiagnostics.recordLog(
                    "cs-mainpage-failure id=$providerId error=${error.message?.take(160)}",
                    DiagnosticLogSeverity.Warn,
                )
            }
    }
    private fun cancelInFlightMainPageRequests() {
        val requests = synchronized(mainPageRequestMutex) {
            mainPageRequests.values.toList().also { mainPageRequests.clear() }
        }
        requests.forEach { it.cancel() }
    }

    actual suspend fun search(
        query: String,
        providerId: String?,
    ): List<Result<List<CloudStreamSearchItem>>> {
        initialize()
        val normalizedQuery = query.trim().lowercase().replace(searchQueryWhitespace, " ")
        val providerKey = if (providerId == null) "<all>" else "id:$providerId"
        val operationProfileId = currentProfileId
        val searchCacheKey =
            normalizedQuery + "\u0000" + providerKey + "\u0000" + _uiState.value.registryRevision +
                "\u0000" + operationProfileId
        val cachedSearch = searchResultCache.get(searchCacheKey)
        if (cachedSearch != null) {
            RuntimeDiagnostics.recordLog("cs-search-cache-hit provider=${providerId ?: "<all>"} providers=${cachedSearch.size}")
            return cachedSearch
        }
        val activeIds = runnableProviderIds().filter { providerId == null || it == providerId }
        val startedAt = currentEpochMillis()
        RuntimeDiagnostics.recordLog("cs-search-start providers=${activeIds.size}")
        val results = coroutineScope {
            val gate = Semaphore(PROVIDER_REQUEST_CONCURRENCY)
            activeIds.map { id ->
                async {
                    gate.withPermit {
                        RuntimeDiagnostics.recordLog("cs-search-provider-start id=$id")
                        providerResult(id) { search(query.trim()) }
                            .onSuccess { items -> RuntimeDiagnostics.recordLog("cs-search-provider-success id=$id count=${items.size}") }
                            .onFailure { error -> RuntimeDiagnostics.recordLog("cs-search-provider-failure id=$id error=${error.message?.take(160)}", DiagnosticLogSeverity.Warn) }
                    }
                }
            }.map { it.await() }
        }
        RuntimeDiagnostics.recordLog("cs-search-complete providers=${activeIds.size} successful=${results.count { it.isSuccess }} results=${results.sumOf { it.getOrNull()?.size ?: 0 }} durationMs=${currentEpochMillis() - startedAt}")
        // Only cache fully successful searches (empty results included); any
        // per-provider failure leaves the search uncached so it can retry.
        if (results.all { it.isSuccess }) {
            searchResultCache.put(searchCacheKey, results)
        }
        return results
    }

    actual suspend fun load(providerId: String, data: String): Result<CloudStreamLoadItem> {
        initialize()
        val operationProfileId = currentProfileId
        // Registry revision invalidates cached results after enable/disable,
        // removal or update instead of serving a stale provider response.
        val registryRevision = _uiState.value.registryRevision
        val cacheKey = "$operationProfileId\\u0000$providerId\\u0000$data\\u0000$registryRevision"
        val cachedItem = loadResultCache.get(cacheKey)
        if (cachedItem != null) {
            RuntimeDiagnostics.recordLog("cs-load-cache-hit id=$providerId dataLength=${data.length}")
            return Result.success(cachedItem)
        }

        val normalizedData = data.trimStart()
        val dataKind = when {
            normalizedData.startsWith("http://", ignoreCase = true) ||
                normalizedData.startsWith("https://", ignoreCase = true) -> "url"
            normalizedData.startsWith("[") -> "json-array"
            normalizedData.startsWith("{") -> "json-object"
            normalizedData.isBlank() -> "blank"
            else -> "other"
        }
        RuntimeDiagnostics.recordLog("cs-load-start id=$providerId dataKind=$dataKind dataLength=${data.length}")
        return providerResult(providerId) { load(data) }
            .onSuccess { item ->
                loadResultCache.putAll(
                    listOf(
                        cacheKey,
                        "$operationProfileId\\u0000$providerId\\u0000${item.data}\\u0000$registryRevision",
                    ),
                    item,
                )
                RuntimeDiagnostics.recordLog("cs-load-success id=$providerId episodes=${item.episodes.size}")
            }
            .onFailure { error ->
                RuntimeDiagnostics.recordLog("cs-load-failure id=$providerId dataKind=$dataKind error=${error.message?.take(160)}", DiagnosticLogSeverity.Warn)
            }
    }

    actual suspend fun loadByExternalId(
        providerId: String,
        externalId: String,
    ): Result<CloudStreamLoadItem?> = providerResult(providerId) {
        loadByExternalId(externalId)
    }

    actual suspend fun loadLinks(
        providerId: String,
        data: String,
        onProgress: ((List<CloudStreamPlaybackSource>) -> Unit)?,
    ): Result<List<CloudStreamPlaybackSource>> {
        initialize()
        val operationProfileId = currentProfileId
        // Same revision guard as load(): a disabled/removed/updated plugin must
        // not answer from a cache filled by its previous registration.
        val registryRevision = _uiState.value.registryRevision
        val requestKey = operationProfileId.toString() + "\u0000" + providerId + "\u0000" + data + "\u0000" + registryRevision
        loadLinksCache.get(requestKey)?.let { cached ->
            RuntimeDiagnostics.recordLog("cs-load-links-cache-hit provider=$providerId links=${cached.size}")
            return Result.success(cached)
        }

        var created = false
        lateinit var progress: MutableStateFlow<List<CloudStreamPlaybackSource>>
        val request = loadLinksRequestMutex.withLock {
            progress = loadLinksProgress.getOrPut(requestKey) { MutableStateFlow(emptyList()) }
            val requestProgress = progress
            loadLinksRequests[requestKey]
                ?: scope.async(start = CoroutineStart.LAZY) {
                    providerResult(providerId) {
                        loadLinks(data) { partial -> requestProgress.value = partial }
                    }
                }.also { deferred ->
                    loadLinksRequests[requestKey] = deferred
                    created = true
                }
        }
        if (!created) {
            RuntimeDiagnostics.recordLog("cs-load-links-coalesced provider=$providerId")
        }
        request.invokeOnCompletion {
            scope.launch {
                loadLinksRequestMutex.withLock {
                    if (loadLinksRequests[requestKey] === request) {
                        loadLinksRequests.remove(requestKey)
                        loadLinksProgress.remove(requestKey)
                    }
                }
            }
        }
        val result = if (onProgress == null) {
            request.await()
        } else {
            coroutineScope {
                val relay = launch {
                    progress.collect { partial -> if (partial.isNotEmpty()) onProgress(partial) }
                }
                try {
                    request.await()
                } finally {
                    relay.cancel()
                }
            }
        }
        return result.onSuccess { sources ->
            loadLinksCache.put(requestKey, sources)
        }
    }

    private fun cancelInFlightLoadLinksRequests() {
        scope.launch {
            val requests = loadLinksRequestMutex.withLock {
                loadLinksRequests.values.toList().also {
                    loadLinksRequests.clear()
                    loadLinksProgress.clear()
                }
            }
            requests.forEach { it.cancel() }
        }
    }

    private suspend fun installOrUpdate(pluginId: String): CloudStreamInstallResult =
        pluginInstallMutex.withLock { installOrUpdateSerialized(pluginId) }

    private suspend fun installOrUpdateSerialized(pluginId: String): CloudStreamInstallResult {
        initialize()
        val profileId = currentProfileId
        val operationGeneration = updateCheckGeneration
        val pluginOperationGeneration = synchronized(profileMutationLock) {
            pluginInstallGenerationById[pluginId] ?: 0L
        }
        if (!_uiState.value.securityWarningAccepted) {
            return CloudStreamInstallResult.Error("Accept the third-party plugin security warning before installation")
        }
        val item = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
            ?: return CloudStreamInstallResult.Error("CloudStream plugin was not found")
        if (!item.metadata.status.canInstall) {
            return CloudStreamInstallResult.Error("This CloudStream plugin is marked as down")
        }
        markInstalling(pluginId, true, null)
        return runCatching {
            val bytes = httpGetBytesWithHeaders(
                item.metadata.packageUrl,
                headers = mapOf("Accept" to "application/zip, application/octet-stream"),
                maxResponseBodyBytes = CloudStreamPackageInspector.MAX_PACKAGE_DOWNLOAD_BYTES,
            )
            currentCoroutineContext().ensureActive()
            require(bytes.isNotEmpty()) { "Downloaded .cs3 package is empty" }
            item.metadata.fileSize?.let { expectedSize ->
                require(bytes.size.toLong() == expectedSize) {
                    ".cs3 package size mismatch: expected $expectedSize bytes but downloaded ${bytes.size}"
                }
            }
            val inspection = CloudStreamPackageInspector.inspect(bytes)
            CloudStreamPlatformRuntime.validatePackage(bytes, inspection)
            val expectedHash = item.metadata.fileHash
            // A present-but-unparseable hash must never verify: verified=false
            // keeps the plugin out of the enabled/runnable set. The no-hash
            // metadata path is unchanged (verified=true).
            val verified = when {
                item.metadata.fileHashUnparseable -> false
                expectedHash != null -> expectedHash.matches(bytes)
                else -> true
            }
            if (item.metadata.fileHashUnparseable) {
                log.w { "CloudStream plugin has an unparseable SHA-256 hash; treating as unverified id=$pluginId" }
            }
            if (expectedHash != null) require(verified) { ".cs3 SHA-256 hash mismatch" }
            currentCoroutineContext().ensureActive()
            val committed = synchronized(profileMutationLock) {
                check(isCloudStreamOperationCurrent(profileId, currentProfileId, operationGeneration, updateCheckGeneration)) {
                    "Active profile changed during CloudStream install"
                }
                check((pluginInstallGenerationById[pluginId] ?: 0L) == pluginOperationGeneration) {
                    "CloudStream plugin was removed during installation"
                }
                val latestPlugin = _uiState.value.plugins.firstOrNull { it.metadata.id.value == pluginId }
                    ?: error("CloudStream plugin was removed during installation")
                check(
                    latestPlugin.metadata.packageUrl == item.metadata.packageUrl &&
                        latestPlugin.metadata.version == item.metadata.version &&
                        latestPlugin.metadata.repositoryManifestUrl == item.metadata.repositoryManifestUrl,
                ) { "CloudStream plugin metadata changed during installation; retry the install" }
                // Keep the active profile stable from the package replacement through state
                // persistence (the package directory is profile scoped). The runtime unload is
                // NOT done here: it waits for the plugin load lock, which a Dex load can hold
                // for seconds, and every main-thread caller of this lock would stall behind it.
                CloudStreamPlatformStorage.savePackageAtomically(item.metadata.id.storageKey, bytes)
                val installed = latestPlugin.copy(
                    metadata = item.metadata,
                    installedVersion = item.metadata.version,
                    installedAtEpochMs = currentEpochMillis(),
                    // First install activates the plugin (upstream parity); updates and
                    // reinstalls preserve the user's latest enable/disable choice.
                    enabled = cloudStreamEnabledAfterInstall(
                        wasInstalled = latestPlugin.isInstalled,
                        currentEnabled = latestPlugin.enabled,
                    ),
                    verified = verified,
                    isInstalling = false,
                    errorMessage = null,
                    installedFileHash = CloudStreamFileHash(algorithm = "sha256", hex = sha256Hex(bytes)),
                )
                _uiState.update { current ->
                    current.copy(
                        plugins = current.plugins.map { if (it.metadata.id.value == pluginId) installed else it },
                        registryRevision = current.registryRevision + 1,
                    )
                }
                persist()
                installed
            }
            // Drop the previously loaded instance (if any) so the next provider request
            // loads the new package. Off the commit lock and off the caller's thread.
            withContext(Dispatchers.IO) { CloudStreamPlatformRuntime.unload(pluginId) }
            committed
        }.fold(
            onSuccess = { CloudStreamInstallResult.Success(it) },
            onFailure = { error ->
                if (error is CancellationException) {
                    if (isCloudStreamOperationCurrent(profileId, currentProfileId, operationGeneration, updateCheckGeneration)) {
                        markInstalling(pluginId, false, null)
                    }
                    throw error
                }
                log.w(error) { "CloudStream plugin installation failed id=$pluginId" }
                if (isCloudStreamOperationCurrent(profileId, currentProfileId, operationGeneration, updateCheckGeneration)) {
                    markInstalling(pluginId, false, error.message ?: "Plugin installation failed")
                }
                CloudStreamInstallResult.Error(error.message ?: "Plugin installation failed")
            },
        )
    }

    private suspend fun fetchRepository(
        manifestUrl: String,
    ): Pair<CloudStreamRepositoryManifest, List<CloudStreamPluginMetadata>> {
        var lastManifestError: Throwable? = null
        val manifest = cloudStreamManifestCandidates(manifestUrl).firstNotNullOfOrNull { candidate ->
            runCatching {
                CloudStreamRepositoryParser.parseRepository(candidate, httpGetText(candidate))
            }.onFailure { error ->
                if (error is CancellationException) throw error
                lastManifestError = error
                log.w(error) { "CloudStream repository manifest failed url=$candidate" }
            }.getOrNull()
        } ?: throw lastManifestError ?: IllegalStateException("CloudStream repository manifest could not be loaded")
        var loadedListCount = 0
        val lists = manifest.pluginListUrls.mapNotNull { pluginListUrl ->
            runCatching {
                val listPayload = httpGetText(pluginListUrl)
                CloudStreamRepositoryParser.parsePluginList(manifest.sourceUrl, pluginListUrl, listPayload)
            }.onSuccess {
                loadedListCount += 1
            }.onFailure { error ->
                if (error is CancellationException) throw error
                log.w(error) { "CloudStream plugin list failed url=$pluginListUrl" }
            }.getOrNull()
        }
        require(loadedListCount > 0) { "CloudStream repository plugin lists could not be loaded" }
        return manifest to CloudStreamRepositoryParser.mergePluginLists(lists)
    }

    private fun cloudStreamManifestCandidates(manifestUrl: String): List<String> {
        val normalized = normalizeCloudStreamRepositoryUrl(manifestUrl)
        val alternate = when {
            "/master/repo.json" in normalized -> normalized.replace("/master/repo.json", "/main/repo.json")
            "/main/repo.json" in normalized -> normalized.replace("/main/repo.json", "/master/repo.json")
            else -> null
        }
        return listOfNotNull(normalized, alternate).distinct()
    }

    private fun applyRepositoryRefresh(
        repository: CloudStreamRepositoryManifest,
        plugins: List<CloudStreamPluginMetadata>,
    ) {
        var before: List<CloudStreamPluginItem> = emptyList()
        var after: List<CloudStreamPluginItem> = emptyList()
        _uiState.update { current ->
            if (current.repositories.none { it.manifest.sourceUrl == repository.sourceUrl }) {
                return@update current
            }
            before = current.plugins
            after = mergeCloudStreamRepositoryRefresh(
                current = current.plugins,
                repositoryUrl = repository.sourceUrl,
                refreshed = plugins,
                resolveCompatibility = ::resolveCompatibility,
            ).withCloudStreamContentFilter(current.hideNsfw)
            current.copy(
                repositories = current.repositories.map { item ->
                    if (item.manifest.sourceUrl == repository.sourceUrl) {
                        CloudStreamRepositoryItem(repository)
                    } else item
                },
                plugins = after,
                registryRevision = current.registryRevision + 1,
            )
        }
        // UPSTREAM: a plugin the repository marks Down is unloaded (but stays installed).
        cloudStreamPluginsThatStoppedRunning(before, after).forEach { plugin ->
            unloadPluginAsync(plugin.metadata.id.value)
        }
    }

    private fun newPluginItem(metadata: CloudStreamPluginMetadata): CloudStreamPluginItem =
        CloudStreamPluginItem(
            metadata = metadata,
            compatibility = resolveCompatibility(metadata),
        )

    private fun clearPluginLoadErrorIfUnchanged(pluginId: String, expectedMessage: String) {
        _uiState.update { current ->
            current.copy(
                plugins = current.plugins.map { item ->
                    if (item.metadata.id.value == pluginId && item.errorMessage == expectedMessage) {
                        item.copy(errorMessage = null)
                    } else {
                        item
                    }
                },
            )
        }
    }

    private fun setPluginLoadError(pluginId: String, message: String?) {
        _uiState.update { current ->
            current.copy(
                plugins = current.plugins.map { item ->
                    if (item.metadata.id.value == pluginId) {
                        item.copy(errorMessage = message)
                    } else {
                        item
                    }
                },
            )
        }
    }

    private fun markInstalling(pluginId: String, installing: Boolean, error: String?) {
        _uiState.update { current ->
            current.copy(
                plugins = current.plugins.map { item ->
                    if (item.metadata.id.value == pluginId) {
                        item.copy(isInstalling = installing, errorMessage = error)
                    } else item
                },
            )
        }
    }

    private fun restoreState(profileId: Int): CloudStreamUiState {
        // A write queued for this profile (e.g. A -> B -> A quickly) must land
        // before reading it back, otherwise the restore would be stale.
        if (stateWriter.hasPending(profileId)) stateWriter.flush()
        val payload = CloudStreamPlatformStorage.loadState(profileId) ?: return CloudStreamUiState()
        val stored = runCatching { json.decodeFromString<StoredCloudStreamState>(payload) }
            .onFailure { log.w(it) { "Could not restore CloudStream state" } }
            .getOrNull() ?: return CloudStreamUiState()
        val repositories = stored.repositories.map { repository ->
            val manifestUrl = runCatching { normalizeCloudStreamRepositoryUrl(repository.manifestUrl) }
                .getOrDefault(repository.manifestUrl)
            CloudStreamRepositoryItem(
                CloudStreamRepositoryManifest(
                    sourceUrl = manifestUrl,
                    name = repository.name,
                    description = repository.description,
                    iconUrl = repository.iconUrl,
                    manifestVersion = repository.manifestVersion,
                    pluginListUrls = repository.pluginListUrls,
                ),
            )
        }
        val plugins = stored.plugins.map { plugin ->
            val metadata = plugin.toMetadata()
            val legacyStorageKey = CloudStreamPluginId(plugin.repositoryManifestUrl, plugin.internalName).storageKey
            val storageKey = metadata.id.storageKey
            val packageExists = plugin.installedVersion != null && (
                CloudStreamPlatformStorage.packageExists(storageKey) ||
                    (legacyStorageKey != storageKey &&
                        CloudStreamPlatformStorage.migratePackage(legacyStorageKey, storageKey))
                )
            val compatibility = resolveCompatibility(metadata)
            CloudStreamPluginItem(
                metadata = metadata,
                compatibility = compatibility,
                installedVersion = plugin.installedVersion.takeIf { packageExists },
                installedAtEpochMs = plugin.installedAtEpochMs.takeIf { packageExists } ?: 0L,
                // Keep the user's choice; isRunnable applies status/compatibility/verification.
                enabled = plugin.enabled && packageExists,
                verified = plugin.verified && packageExists,
                delisted = plugin.delisted && packageExists,
                installedFileHash = CloudStreamFileHash.parse(plugin.installedFileHash).takeIf { packageExists },
            )
        }
        return CloudStreamUiState(
            // Dedup legacy persisted duplicates (LazyColumn keys are per-item ids/urls).
            repositories = repositories.distinctBy { it.manifest.sourceUrl },
            plugins = plugins.distinctBy { it.metadata.id.value },
            registryRevision = 1,
            securityWarningAccepted = stored.securityWarningAccepted,
            autoUpdatesEnabled = stored.autoUpdatesEnabled,
            hideNsfw = stored.hideNsfw,
        ).withCloudStreamContentFilter()
    }

    /**
     * Queues the current state for the active profile. Encoding and the
     * SharedPreferences write run on a background thread (see [stateWriter]);
     * snapshots are ordered per profile and never lost across a profile switch.
     */
    private fun persist() {
        stateWriter.submit(currentProfileId, _uiState.value.toStored())
    }

    private fun CloudStreamUiState.toStored(): StoredCloudStreamState {
        val current = this
        val stored = StoredCloudStreamState(
            repositories = current.repositories.map { item ->
                StoredCloudStreamRepository(
                    manifestUrl = item.manifest.sourceUrl,
                    name = item.manifest.name,
                    description = item.manifest.description,
                    iconUrl = item.manifest.iconUrl,
                    manifestVersion = item.manifest.manifestVersion,
                    pluginListUrls = item.manifest.pluginListUrls,
                )
            },
            plugins = current.plugins.map { item -> item.toStored() },
            securityWarningAccepted = current.securityWarningAccepted,
            autoUpdatesEnabled = current.autoUpdatesEnabled,
            hideNsfw = current.hideNsfw,
        )
        return stored
    }

    private fun CloudStreamPluginItem.toStored(): StoredCloudStreamPlugin = StoredCloudStreamPlugin(
        repositoryManifestUrl = metadata.repositoryManifestUrl,
        packageUrl = metadata.packageUrl,
        status = metadata.status.name,
        availableVersion = metadata.version,
        installedVersion = installedVersion,
        name = metadata.name,
        internalName = metadata.internalName,
        authors = metadata.authors,
        description = metadata.description,
        fileSize = metadata.fileSize,
        projectUrl = metadata.projectUrl,
        language = metadata.language,
        rawTvTypes = metadata.rawTvTypes,
        iconUrl = metadata.iconUrl,
        apiVersion = metadata.apiVersion,
        fileHash = metadata.fileHash?.wireValue,
        fileHashUnparseable = metadata.fileHashUnparseable,
        enabled = enabled,
        verified = verified,
        installedAtEpochMs = installedAtEpochMs.takeIf { installedVersion != null } ?: 0L,
        delisted = delisted,
        installedFileHash = installedFileHash?.wireValue?.takeIf { installedVersion != null },
    )

    private fun StoredCloudStreamPlugin.toMetadata(): CloudStreamPluginMetadata {
        val normalizedRepositoryUrl = runCatching { normalizeCloudStreamRepositoryUrl(repositoryManifestUrl) }
            .getOrDefault(repositoryManifestUrl)
        return CloudStreamPluginMetadata(
            id = CloudStreamPluginId(normalizedRepositoryUrl, internalName),
            repositoryManifestUrl = normalizedRepositoryUrl,
            packageUrl = packageUrl,
            status = runCatching { CloudStreamPluginStatus.valueOf(status) }
                .getOrDefault(CloudStreamPluginStatus.Unknown),
            version = availableVersion,
            name = name,
            internalName = internalName,
            authors = authors,
            description = description,
            fileSize = fileSize,
            projectUrl = projectUrl,
            language = language,
            tvTypes = rawTvTypes.map(CloudStreamTvType::fromWireValue).distinct(),
            rawTvTypes = rawTvTypes,
            iconUrl = iconUrl,
            apiVersion = apiVersion,
            fileHash = CloudStreamFileHash.parse(fileHash),
            fileHashUnparseable = fileHashUnparseable,
        )
    }

    private fun runnableProviderIds(): List<String> =
        _uiState.value.plugins.filter(CloudStreamPluginItem::isRunnable).map { it.metadata.id.value }

    private fun resolveCompatibility(metadata: CloudStreamPluginMetadata): CloudStreamCompatibility =
        CloudStreamCompatibilityResolver.resolve(
            metadata = metadata,
            supportsAndroidDex = CloudStreamPlatformRuntime.supportsAndroidDex,
        )

    private suspend fun <T> providerResult(
        providerId: String,
        block: suspend CloudStreamProvider.() -> T,
    ): Result<T> {
        initialize()
        if (providerId !in runnableProviderIds()) {
            return Result.failure(IllegalStateException("CloudStream provider is disabled or incompatible"))
        }
        // Caller cancellation propagates; a provider-internal withTimeout
        // (TimeoutCancellationException while the caller is still active)
        // is an ordinary failure for callers expecting Result/null.
        return runCatchingUnlessCallerCancelled {
            val plugin = _uiState.value.plugins.firstOrNull { it.metadata.id.value == providerId }
                ?: error("CloudStream plugin was not found")
            val provider = CloudStreamProviderRegistry.find(providerId)
                ?: CloudStreamPlatformRuntime.provider(plugin)
            val loadError = if (provider == null) {
                // Surface a memoized plugin load failure on the plugin card, and
                // keep its detail in the thrown message so callers are not left
                // with a generic "adapter was not found".
                CloudStreamPlatformRuntime.pluginLoadError(providerId)
                    ?.also { setPluginLoadError(providerId, it) }
            } else {
                null
            }
            provider ?: error(
                buildString {
                    append("CloudStream provider adapter was not found")
                    loadError?.let { append(": ").append(it) }
                },
            )
            val result = provider.block()
            // Success clears a stale load-memo error still shown on the plugin card,
            // but only if the card still shows that exact error (a newer failure may
            // have replaced it concurrently). Single guarded update, no revision bump.
            val staleError = _uiState.value.plugins
                .firstOrNull { it.metadata.id.value == providerId }
                ?.errorMessage
            if (staleError != null) {
                clearPluginLoadErrorIfUnchanged(providerId, staleError)
            }
            result
        }
            .onFailure { log.w(it) { "CloudStream provider request failed id=$providerId" } }
    }

    private suspend fun resolveCloudStreamRepositoryInput(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        val expanded = when {
            trimmed.startsWith("!", ignoreCase = false) ->
                resolveCloudStreamShortLink("https://py.md/${trimmed.removePrefix("!")}")
            trimmed.matches(Regex("^[a-zA-Z0-9!_-]+$")) ->
                resolveCloudStreamShortLink("https://cutt.ly/$trimmed")
            else -> trimmed
        }
        return normalizeCloudStreamRepositoryUrl(expanded)
    }

    private suspend fun resolveCloudStreamShortLink(url: String): String {
        val response = httpRequestRaw(
            method = "GET",
            url = url,
            headers = emptyMap(),
            body = "",
            followRedirects = false,
        )
        val location = response.headers["location"]?.substringBefore(',')?.trim()
        require(!location.isNullOrBlank()) { "CloudStream short repository link did not redirect" }
        require(!location.startsWith("https://py.md/404") && !location.startsWith("https://cutt.ly/404")) {
            "CloudStream short repository link was not found"
        }
        return location
    }
}
