package com.nuvio.app.features.cloudstream

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Resources
import co.touchlab.kermit.Logger
import com.lagradost.api.setContext
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.AnimeLoadResponse
import com.lagradost.cloudstream3.AnimeSearchResponse
import com.lagradost.cloudstream3.CloudStreamApp
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.CommonActivity
import com.lagradost.cloudstream3.LiveSearchResponse
import com.lagradost.cloudstream3.LiveStreamLoadResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.LoadResponse.Companion.getImdbId
import com.lagradost.cloudstream3.LoadResponse.Companion.getTMDbId
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.MovieSearchResponse
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.TorrentLoadResponse
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import com.lagradost.cloudstream3.TvSeriesSearchResponse
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.actions.VideoClickActionHolder
import com.lagradost.cloudstream3.fixUrl
import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.Plugin
import com.lagradost.cloudstream3.plugins.PluginData
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.network.initClient
import com.lagradost.cloudstream3.syncproviders.SyncIdName
import okhttp3.OkHttpClient
import com.lagradost.cloudstream3.utils.DrmExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.extractorApis
import com.nuvio.app.core.diagnostics.DiagnosticLogSeverity
import com.nuvio.app.core.diagnostics.RuntimeDiagnostics
import dalvik.system.PathClassLoader
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.lang.ref.WeakReference
import java.security.MessageDigest
import java.util.Collections
import java.util.concurrent.TimeUnit
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.reflect.full.callSuspend
import kotlin.reflect.full.memberFunctions

internal actual object CloudStreamPlatformRuntime {
    actual val supportsAndroidDex: Boolean = true

    private val log = Logger.withTag("CloudStreamDex")
    private val json = Json { ignoreUnknownKeys = true }
    private val pluginLoadLock = Any()
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nativeRepositorySyncLock = Any()
    private val nativeRepositorySyncMutex = Mutex()
    private var nativeRepositorySyncJob: Job? = null
    private var nativeRepositorySyncGeneration = 0L

    // Repository import memo, guarded by nativeRepositorySyncLock and cleared with each
    // sync generation. Success/already-added keys stay in attemptedNativeRepoImports for
    // the rest of the generation; transient failures move to failedNativeRepoImports
    // (key -> attempt epoch ms) and may retry only on a plugin-load-triggered sync pass,
    // never from the poll loop.
    private val attemptedNativeRepoImports = mutableSetOf<String>()
    private val failedNativeRepoImports = mutableMapOf<String, Long>()
    private val pluginLoadFailureLock = Any()
    private val pluginLoadFailures = mutableMapOf<String, PluginLoadFailure>()
    private val loadedLock = Any()
    private val loaded = linkedMapOf<String, LoadedPlugin>()
    private var appContext: Context? = null
    private var activityReference: WeakReference<Activity>? = null
    private var hostInitialized = false

    actual fun initialize(context: Any?) {
        val androidContext = context as? Context ?: return
        val applicationContext = androidContext.applicationContext
        if (appContext === applicationContext) {
            activityReference = (androidContext as? Activity)?.let(::WeakReference)
            return
        }
        appContext = applicationContext
        activityReference = (androidContext as? Activity)?.let(::WeakReference)
        hostInitialized = false
    }

    actual fun validatePackage(bytes: ByteArray, inspection: CloudStreamPackageInspection) {
        val expectedNames = inspection.entries.map { it.name }
        val localNames = mutableListOf<String>()
        val manifestBytes = ByteArrayOutputStream()
        var dexHeader: ByteArray? = null
        var totalUncompressedBytes = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { archive ->
            while (true) {
                val entry = archive.nextEntry ?: break
                require(localNames.size < 256) { "CloudStream package has too many entries" }
                require(entry.name !in localNames) { "CloudStream package has duplicate entries" }
                localNames += entry.name
                val isManifest = entry.name == "manifest.json"
                val isDex = entry.name == "classes.dex"
                val dexBytes = if (isDex) ByteArrayOutputStream(8) else null
                val buffer = ByteArray(8 * 1024)
                while (true) {
                    val count = archive.read(buffer)
                    if (count < 0) break
                    totalUncompressedBytes += count
                    require(totalUncompressedBytes <= 50L * 1024L * 1024L) {
                        "CloudStream package is too large when extracted"
                    }
                    if (isManifest) {
                        require(manifestBytes.size() + count <= 1024 * 1024) {
                            "CloudStream manifest is too large"
                        }
                        manifestBytes.write(buffer, 0, count)
                    }
                    if (dexBytes != null && dexBytes.size() < 8) {
                        dexBytes.write(buffer, 0, minOf(count, 8 - dexBytes.size()))
                    }
                }
                if (isDex) dexHeader = dexBytes?.toByteArray()
                archive.closeEntry()
            }
        }
        require(localNames.size == expectedNames.size && localNames.toSet() == expectedNames.toSet()) {
            "CloudStream ZIP headers do not match the central directory"
        }
        val manifest = json.decodeFromString<CloudStreamCs3Manifest>(
            manifestBytes.toString(Charsets.UTF_8.name()),
        )
        require(!manifest.pluginClassName.isNullOrBlank()) {
            "CloudStream manifest has no pluginClassName"
        }
        require(CloudStreamPackageInspector.hasValidDexMagic(dexHeader ?: byteArrayOf())) {
            "CloudStream package has an invalid classes.dex header"
        }
    }

    actual suspend fun provider(plugin: CloudStreamPluginItem): CloudStreamProvider? {
        if (plugin.compatibility.runtimeKind != CloudStreamRuntimeKind.AndroidDex) return null
        val syncGeneration = currentNativeRepositorySyncGeneration()
        return withContext(Dispatchers.IO) {
            var loadedNow = false
            val loadedPlugin = synchronized(pluginLoadLock) {
                if (!isNativeRepositorySyncGenerationCurrent(syncGeneration)) {
                    return@synchronized null
                }
                val pluginId = plugin.metadata.id.value
                val currentPlugin = synchronized(loadedLock) { loaded[pluginId] }
                if (currentPlugin != null) {
                    return@synchronized if (isNativeRepositorySyncGenerationCurrent(syncGeneration)) {
                        currentPlugin
                    } else {
                        null
                    }
                }
                // Negative cache: a fingerprint-identical plugin whose backoff has not
                // elapsed is not retried. A changed fingerprint retries immediately.
                val fingerprint = cloudStreamPluginLoadFingerprint(plugin)
                val failure = synchronized(pluginLoadFailureLock) { pluginLoadFailures[pluginId] }
                if (failure != null && !shouldRetryCloudStreamPluginLoad(
                        fingerprintMatches = failure.fingerprint == fingerprint,
                        nowMs = System.currentTimeMillis(),
                        nextRetryAtMs = failure.nextRetryAtEpochMs,
                    )
                ) {
                    return@synchronized null
                }
                val newlyLoaded = try {
                    loadPlugin(plugin)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    // Memoize with backoff instead of rethrowing so repeated provider
                    // requests do not re-run a failing Dex load on every call. Stale
                    // generations never memoize.
                    if (isNativeRepositorySyncGenerationCurrent(syncGeneration)) {
                        recordPluginLoadFailure(pluginId, fingerprint, error, plugin.metadata.apiVersion)
                    }
                    return@synchronized null
                }
                synchronized(pluginLoadFailureLock) { pluginLoadFailures.remove(pluginId) }
                synchronized(loadedLock) { loaded[pluginId] = newlyLoaded }
                loadedNow = true
                if (isNativeRepositorySyncGenerationCurrent(syncGeneration)) newlyLoaded else null
            } ?: return@withContext null

            if (!isNativeRepositorySyncGenerationCurrent(syncGeneration)) return@withContext null
            if (loadedNow) {
                // Reconcile synchronous registrations immediately. Keep a shared bounded poll
                // running after every plugin load: bootstrap plugins can register repositories
                // asynchronously even when that same plugin already exposes MainAPI providers.
                // This load-triggered pass is the only one allowed to retry timestamped
                // import failures.
                syncNativeRepositories(syncGeneration, allowFailureRetry = true)
                scheduleNativeRepositorySync(syncGeneration)
            }
            loadedPlugin.provider
        }
    }

    actual suspend fun registerNativeRepository(url: String, name: String, iconUrl: String?) {
        val normalized = cloudStreamRepositoryKey(url) ?: url.trim()
        if (normalized.isBlank()) return
        val context = appContext ?: return
        // Repository registration can happen before the first plugin load. In that path
        // CloudStreamApp.context has not yet been installed by prepareHostContext(), and
        // RepositoryManager.setKey() would silently become a no-op.
        if (CloudStreamApp.context == null) {
            prepareHostContext(context)
        }
        runCatching {
            val managerClass = Class.forName(CLOUDSTREAM_REPOSITORY_MANAGER_CLASS).kotlin
            val manager = managerClass.java.getField("INSTANCE").get(null) ?: return@runCatching
            val dataClass = Class.forName(CLOUDSTREAM_REPOSITORY_DATA_CLASS)
            val repository = dataClass.getDeclaredConstructor(
                String::class.java,
                String::class.java,
                String::class.java,
            ).newInstance(iconUrl, name, normalized)
            val addRepository = managerClass.memberFunctions.firstOrNull {
                it.name == "addRepository" && it.parameters.size == 2
            } ?: return@runCatching
            addRepository.callSuspend(manager, repository)
            val registeredCount = managerClass.memberFunctions
                .firstOrNull { it.name == "getRepositories" && it.parameters.size == 1 }
                ?.call(manager)
                ?.let { it as? Array<*> }
                ?.count { entry ->
                    cloudStreamRepositoryKey(
                        entry?.javaClass?.getMethod("getUrl")?.invoke(entry)?.toString().orEmpty(),
                    ) == normalized
                }
                ?: 0
            RuntimeDiagnostics.updateCloudStreamNativeRepositories(
                managerClass.memberFunctions
                    .firstOrNull { it.name == "getRepositories" && it.parameters.size == 1 }
                    ?.call(manager)
                    ?.let { it as? Array<*> }
                    ?.size
                    ?: 0,
            )
            RuntimeDiagnostics.recordLog(
                "CloudStream native-repository-register-success url=$normalized stored=$registeredCount",
            )
            log.i { "[CS-DYN] native repository registered url=$normalized" }
        }.onFailure { error ->
            RuntimeDiagnostics.recordLog("CloudStream native-repository-register-failure url=$normalized error=${error.message?.take(160)}", DiagnosticLogSeverity.Warn)
            log.w(error) { "[CS-DYN] native repository registration unavailable/failed url=$normalized" }
        }
    }

    actual suspend fun removeNativeRepository(url: String) {
        val context = appContext ?: return
        val normalized = cloudStreamRepositoryKey(url) ?: url.trim()
        if (normalized.isBlank()) return
        runCatching {
            val managerClass = Class.forName(CLOUDSTREAM_REPOSITORY_MANAGER_CLASS).kotlin
            val manager = managerClass.java.getField("INSTANCE").get(null) ?: return@runCatching
            val repository = managerClass.memberFunctions
                .firstOrNull { it.name == "getRepositories" && it.parameters.size == 1 }
                ?.call(manager)
                ?.let { it as? Array<*> }
                ?.firstOrNull { entry ->
                    cloudStreamRepositoryKey(
                        entry?.javaClass?.getMethod("getUrl")?.invoke(entry)?.toString().orEmpty(),
                    ) == normalized
                }
                ?: return@runCatching
            val removeRepository = managerClass.memberFunctions.firstOrNull {
                it.name == "removeRepository" && it.parameters.size == 3
            } ?: return@runCatching
            removeRepository.callSuspend(manager, context, repository)
            RuntimeDiagnostics.recordLog("CloudStream native-repository-remove-success url=$normalized")
            log.i { "[CS-DYN] native repository removed url=$normalized" }
        }.onFailure { error ->
            log.w(error) { "[CS-DYN] native repository removal unavailable/failed url=$normalized" }
        }
    }

    actual fun pluginLoadError(pluginId: String): String? =
        synchronized(pluginLoadFailureLock) { pluginLoadFailures[pluginId]?.message }

    actual fun clearPluginLoadFailure(pluginId: String) {
        synchronized(pluginLoadFailureLock) { pluginLoadFailures.remove(pluginId) }
    }

    private fun cloudStreamPluginLoadFingerprint(plugin: CloudStreamPluginItem): String {
        val metadata = plugin.metadata
        return "${metadata.version}|${metadata.fileHash?.wireValue}|${metadata.fileSize}|${plugin.installedAtEpochMs}"
    }

    private fun recordPluginLoadFailure(
        pluginId: String,
        fingerprint: String,
        error: Throwable,
        apiVersion: Int?,
    ) {
        val nowMs = System.currentTimeMillis()
        var attemptCount = 1
        synchronized(pluginLoadFailureLock) {
            val previous = pluginLoadFailures[pluginId]
            attemptCount = if (previous?.fingerprint == fingerprint) previous.attemptCount + 1 else 1
            pluginLoadFailures[pluginId] = PluginLoadFailure(
                fingerprint = fingerprint,
                message = error.message?.takeIf(String::isNotBlank) ?: error.javaClass.simpleName,
                failedAtEpochMs = nowMs,
                attemptCount = attemptCount,
                nextRetryAtEpochMs = nowMs + cloudStreamPluginLoadBackoffMs(attemptCount),
            )
        }
        RuntimeDiagnostics.recordLog(
            "cs-plugin-load-memoized id=$pluginId attempt=$attemptCount " +
                "errorType=${error.javaClass.name} apiVersion=$apiVersion error=" + error.message?.take(160),
            DiagnosticLogSeverity.Warn,
        )
    }

    actual fun unload(pluginId: String) {
        synchronized(pluginLoadLock) {
            synchronized(pluginLoadFailureLock) { pluginLoadFailures.remove(pluginId) }
            synchronized(loadedLock) { loaded.remove(pluginId) }?.unload()
        }
    }

    actual fun clear() {
        synchronized(pluginLoadLock) {
            val repositorySyncJob = synchronized(nativeRepositorySyncLock) {
                nativeRepositorySyncGeneration += 1L
                attemptedNativeRepoImports.clear()
                failedNativeRepoImports.clear()
                nativeRepositorySyncJob.also { nativeRepositorySyncJob = null }
            }
            repositorySyncJob?.cancel()
            synchronized(pluginLoadFailureLock) { pluginLoadFailures.clear() }
            val plugins = synchronized(loadedLock) {
                loaded.values.toList().also { loaded.clear() }
            }
            plugins.forEach(LoadedPlugin::unload)
            // The shared CloudStream HTTP client belongs to the host process, not the plugin registry.
            // Clearing/unloading plugins must not force the next provider load to recreate it.
            PluginManager.clear()
        }
    }

    private fun loadPlugin(item: CloudStreamPluginItem): LoadedPlugin {
        val context = requireNotNull(appContext) { "CloudStream Android runtime is not initialized" }
        prepareHostContext(context)
        val filePath = requireNotNull(CloudStreamPlatformStorage.packagePath(item.metadata.id.storageKey)) {
            "Installed CloudStream package is missing"
        }
        val file = File(filePath)
        require(file.isFile) { "Installed CloudStream package is missing" }
        item.metadata.fileSize?.let { expectedSize ->
            if (file.length() != expectedSize) {
                log.w {
                    "Installed CloudStream package metadata size mismatch id=${item.metadata.id.value} " +
                        "expected=$expectedSize actual=${file.length()}"
                }
            }
        }
        item.metadata.fileHash?.let { expectedHash ->
            require(expectedHash.matchesStreamingSha256(file)) {
                "Installed CloudStream package SHA-256 no longer matches metadata"
            }
        }
        require(file.setReadOnly() || !file.canWrite()) { "CloudStream package could not be made read-only" }

        val manifest = ZipFile(file).use { archive ->
            val entry = archive.getEntry("manifest.json")
                ?: error("CloudStream package has no manifest.json")
            archive.getInputStream(entry).bufferedReader().use { reader ->
                json.decodeFromString<CloudStreamCs3Manifest>(reader.readText())
            }
        }
        val pluginClassName = manifest.pluginClassName?.takeIf(String::isNotBlank)
            ?: error("CloudStream manifest has no pluginClassName")
        val loader = PathClassLoader(file.absolutePath, context.classLoader)
        val pluginClass = loader.loadClass(pluginClassName)
        require(BasePlugin::class.java.isAssignableFrom(pluginClass)) {
            "CloudStream entry point does not extend BasePlugin"
        }

        @Suppress("UNCHECKED_CAST")
        val instance = (pluginClass as Class<out BasePlugin>).getDeclaredConstructor().newInstance()
        instance.filename = file.absolutePath
        PluginManager.currentlyLoading = item.metadata.internalName
        val identityContext = CloudStreamIdentityContext(context)
        CloudStreamApp.context = identityContext
        setContext(identityContext)
        applyHostCompatibilityDefaults(pluginClassName)
        if (manifest.requiresResources) instance.attachResources(identityContext, file)

        val providersBefore = APIHolder.allProviders.toSet()
        val extractorsBefore = extractorApis.toSet()
        val pluginData = PluginData(
            internalName = item.metadata.internalName,
            url = item.metadata.packageUrl,
            isOnline = true,
            filePath = file.absolutePath,
            version = manifest.version ?: item.metadata.version,
        )
        // The real CloudStream host registers the plugin before invoking load(). Some
        // extensions inspect PluginManager during load(), so keep that lifecycle ordering.
        PluginManager.register(pluginData, instance)
        try {
            log.i { "[CS-DYN] plugin-load-start id=" + item.metadata.id.value }
            RuntimeDiagnostics.recordLog("CloudStream plugin-load-start id=" + item.metadata.id.value)
            if (instance is Plugin) instance.load(identityContext) else instance.load()
            val providers = APIHolder.allProviders
                .filter { it !in providersBefore || it.sourcePlugin == file.absolutePath }
                .distinct()
            RuntimeDiagnostics.recordLog(
                "cs-provider-register plugin=" + item.metadata.id.value + " count=" + providers.size,
            )
            // CloudStream plugins are allowed to be repository/bootstrap plugins with no MainAPI.
            // Some real plugins (for example MegaRepo) perform their work from an async coroutine
            // launched by load(). The upstream CloudStream host considers load() successful here;
            // rejecting zero providers would incorrectly break those plugins in Mew.
            RuntimeDiagnostics.recordLog(
                "CloudStream plugin-load-success id=" + item.metadata.id.value + " providers=" + providers.size,
            )
            providers.forEach(MainAPI::init)
            val registeredExtractors = extractorApis
                .filter { it !in extractorsBefore || it.sourcePlugin == file.absolutePath }
                .distinct()
            log.i {
                "Loaded ${item.metadata.internalName}: ${providers.size} provider(s), " +
                    "${registeredExtractors.size} extractor(s)"
            }
            return LoadedPlugin(
                id = item.metadata.id.value,
                path = file.absolutePath,
                context = identityContext,
                instance = instance,
                providers = providers,
                extractors = registeredExtractors,
                provider = providers.takeIf { it.isNotEmpty() }
                    ?.let { AndroidDexCloudStreamProvider(item.metadata.id.value, it) },
            )
        } catch (error: Throwable) {
            RuntimeDiagnostics.recordLog(
                "CloudStream plugin-load-failure id=" + item.metadata.id.value + " error=" + error.message,
                DiagnosticLogSeverity.Warn,
            )
            log.e(error) { "Failed to load ${item.metadata.internalName}" }
            APIHolder.allProviders.removeAll { it !in providersBefore && it.sourcePlugin == file.absolutePath }
            extractorApis.removeAll { it !in extractorsBefore && it.sourcePlugin == file.absolutePath }
            PluginManager.unregister(file.absolutePath)
            throw error
        } finally {
            PluginManager.currentlyLoading = null
        }
    }

    private fun prepareHostContext(context: Context) {
        activityReference?.get()?.let(CommonActivity::setActivityInstance)
        CloudStreamApp.context = context
        setContext(context)
        installCloudStreamCompatContexts(context)
        installSyncIdPrefixes()

        if (hostInitialized) {
            installMewExtractorOverrides()
            return
        }

        // CloudStream normally initializes NiceHttp from its Application lifecycle.
        // Mew does not run that Application, so initialize the shared client explicitly
        // before any third-party extension can call app.get().
        app.initClient(context)
        runCatching { insecureApp.initClient(context, ignoreSSL = true) }
        runCatching {
            val client = OkHttpClient.Builder()
                .followRedirects(true)
                .followSslRedirects(true)
                .retryOnConnectionFailure(true)
                .build()
            app.baseClient = client
            runCatching { insecureApp.baseClient = client }
            RuntimeDiagnostics.recordLog("cs-http baseClient configured redirects+retry")
        }.onFailure {
            RuntimeDiagnostics.recordLog("cs-http baseClient configure failed err=${it.javaClass.simpleName}")
        }
        // Mew invokes MainAPI directly rather than through CloudStream's APIRepository.
        // That removes the upstream 120s provider execution guard, so the shared NiceHttp
        // client must not inherit a shorter runtime default from the embedded CloudStream AAR.
        app.defaultTimeOut = DEFAULT_HTTP_TIMEOUT_SECONDS
        runCatching { insecureApp.defaultTimeOut = DEFAULT_HTTP_TIMEOUT_SECONDS }
        hostInitialized = true
        RuntimeDiagnostics.recordLog(
            "CloudStream HTTP client initialized defaultTimeoutSeconds=${app.defaultTimeOut}",
        )
        installMewExtractorOverrides()

    }

    private fun installCloudStreamCompatContexts(context: Context) {
        // Some extensions read AcraApplication/AppContextUtils globals that CloudStream sets in Application.onCreate().
        // Mew doesn't run CloudStream's Application, so set them reflectively when present.
        listOf(
            "com.lagradost.cloudstream3.AcraApplication" to "context",
            "com.lagradost.cloudstream3.utils.AppContextUtils" to "context",
            "com.lagradost.cloudstream3.utils.AppContextUtils" to "appContext",
        ).forEach { (className, fieldName) ->
            runCatching {
                val cls = Class.forName(className)
                val field = cls.getDeclaredField(fieldName)
                field.isAccessible = true
                val cur = runCatching { field.get(null) }.getOrNull()
                if (cur == null) {
                    field.set(null, context)
                    RuntimeDiagnostics.recordLog("cs-compat-context set ${className.substringAfterLast('.')}.$fieldName")
                }
            }
        }
        runCatching {
            val cls = Class.forName("com.lagradost.cloudstream3.AcraApplication")
            val activity = activityReference?.get()
            if (activity != null) {
                val m = cls.methods.firstOrNull { it.name == "setActivity" && it.parameterTypes.size == 1 }
                m?.invoke(null, activity)
            }
        }
        runCatching {
            val activity = activityReference?.get()
            if (activity != null) CommonActivity.activity = activity
        }
    }

    internal fun installMewExtractorOverrides() {
        val wanted = MewHubCloudOverride()
        val existing = extractorApis.filter { it.name.equals(wanted.name, ignoreCase = true) && it.mainUrl == wanted.mainUrl }
        if (existing.any { it is MewHubCloudOverride }) return
        if (existing.isNotEmpty()) {
            extractorApis.removeAll(existing.toSet())
        }
        extractorApis.add(0, wanted)
        RuntimeDiagnostics.recordLog(
            "cs-extractor-override active name=${wanted.name} mainUrl=${wanted.mainUrl} removed=${existing.size}",
        )
        android.util.Log.i("NuvioPlayerDiag", "cs-extractor-override active name=${wanted.name} mainUrl=${wanted.mainUrl} removed=${existing.size}")
    }

    private fun needsMewHubCloudResolve(url: String): Boolean {
        val lower = url.lowercase()
        val uri = runCatching { java.net.URI(url) }.getOrNull()
        val host = uri?.host?.lowercase().orEmpty()
        val path = uri?.path?.lowercase().orEmpty()
        if (lower.contains("hubcloud.php")) return true
        if (!host.contains("hubcloud")) return false
        val mediaExt = listOf(".m3u8", ".mpd", ".mp4", ".mkv", ".webm", ".avi", ".mov", ".ts", ".m4v")
        if (mediaExt.any { path.endsWith(it) }) return false
        // HubCloud page URLs are usually /drive/... /d/... /file/...; resolve any non-media hubcloud page.
        return path.startsWith("/drive/") || path.startsWith("/d/") || path.startsWith("/file/") ||
            path.startsWith("/download/") || path.startsWith("/video/") || path.startsWith("/v/") ||
            path.startsWith("/e/") || path.startsWith("/f/") || path.startsWith("/p/") ||
            path.startsWith("/view/") || path.startsWith("/watch/") || path.isNotBlank()
    }

    internal suspend fun resolveKnownPageLinks(links: List<ExtractorLink>): List<ExtractorLink> {
        if (links.none { needsMewHubCloudResolve(it.url) }) return links
        val out = mutableListOf<ExtractorLink>()
        val resolver = MewHubCloudOverride()
        for (link in links) {
            val url = link.url
            if (!needsMewHubCloudResolve(url)) {
                out += link
                continue
            }
            val resolved = mutableListOf<ExtractorLink>()
            runCatching {
                resolver.getUrl(url = url, referer = link.referer, subtitleCallback = { }, callback = { resolved += it })
            }.onFailure { e ->
                log.w(e) { "MewHubCloud resolve failed urlHost=${runCatching { java.net.URI(url).host }.getOrNull()}" }
                RuntimeDiagnostics.recordLog("cs-hubcloud-resolve-fail host=${runCatching { java.net.URI(url).host }.getOrNull()} err=${e.javaClass.simpleName}")
            }
            if (resolved.isEmpty()) {
                RuntimeDiagnostics.recordLog("cs-hubcloud-resolve-empty host=${runCatching { java.net.URI(url).host }.getOrNull()} path=${runCatching { java.net.URI(url).path }.getOrNull()}")
                out += link
            } else {
                RuntimeDiagnostics.recordLog("cs-hubcloud-resolved count=${resolved.size} host=${runCatching { java.net.URI(url).host }.getOrNull()}")
                out += resolved
            }
        }
        return out
    }

    /**
     * UPSTREAM: AccountManager.initMainAPI() assigns these before any plugin loads. The
     * library defaults are all "", so without it LoadResponse.addMalId/addAniListId and
     * addImdbId/addTMDbId (stored under simklIdPrefix) overwrite the same syncData key and
     * getImdbId()/getTMDbId() return nothing or garbage.
     */
    private fun installSyncIdPrefixes() {
        LoadResponse.malIdPrefix = "mal"
        LoadResponse.kitsuIdPrefix = "kitsu"
        LoadResponse.aniListIdPrefix = "anilist"
        LoadResponse.simklIdPrefix = "simkl"
    }

    private fun currentNativeRepositorySyncGeneration(): Long =
        synchronized(nativeRepositorySyncLock) { nativeRepositorySyncGeneration }

    private fun isNativeRepositorySyncGenerationCurrent(generation: Long): Boolean =
        synchronized(nativeRepositorySyncLock) { nativeRepositorySyncGeneration == generation }

    private fun scheduleNativeRepositorySync(generation: Long) {
        synchronized(nativeRepositorySyncLock) {
            if (generation != nativeRepositorySyncGeneration) return
            if (nativeRepositorySyncJob?.isActive == true) return
            nativeRepositorySyncJob = backgroundScope.launch {
                try {
                    repeat(NATIVE_REPOSITORY_SYNC_ATTEMPTS - 1) {
                        delay(NATIVE_REPOSITORY_SYNC_DELAY_MS)
                        if (!isNativeRepositorySyncGenerationCurrent(generation)) return@launch
                        // Poll passes never retry timestamped import failures; only the
                        // plugin-load-triggered pass in provider() may. Always run all
                        // passes (15 x 500ms): the import memo/AlreadyAdded path makes
                        // repeat passes cheap registry reads with no network re-fetch,
                        // and bootstrap plugins registering after >1s must be observed.
                        syncNativeRepositories(generation, allowFailureRetry = false)
                            ?: return@repeat
                    }
                } finally {
                    synchronized(nativeRepositorySyncLock) {
                        if (nativeRepositorySyncGeneration == generation) {
                            nativeRepositorySyncJob = null
                        }
                    }
                }
            }
        }
    }

    /**
     * CloudStream's RepositoryManager persists repositories registered by extensions, but the
     * upstream API does not expose a repository-added callback. Read that native registry after
     * plugin loading and reconcile only repositories Mew does not already own.
     */
    private suspend fun syncNativeRepositories(
        generation: Long,
        allowFailureRetry: Boolean,
    ): NativeRepositorySyncResult? {
        if (!isNativeRepositorySyncGenerationCurrent(generation)) return null
        // Skip overlapping reconciliation rather than queueing duplicate manifest fetches.
        if (!nativeRepositorySyncMutex.tryLock()) return null
        try {
            return if (isNativeRepositorySyncGenerationCurrent(generation)) {
                syncNativeRepositoriesLocked(generation, allowFailureRetry)
            } else {
                null
            }
        } finally {
            nativeRepositorySyncMutex.unlock()
        }
    }

    private suspend fun syncNativeRepositoriesLocked(
        generation: Long,
        allowFailureRetry: Boolean,
    ): NativeRepositorySyncResult {
        val nativeRepositories: List<String> = runCatching {
            val managerClass = Class.forName(CLOUDSTREAM_REPOSITORY_MANAGER_CLASS).kotlin
            val manager = managerClass.java.getField("INSTANCE").get(null) ?: return@runCatching emptyList<String>()
            managerClass.memberFunctions
                .firstOrNull { it.name == "getRepositories" && it.parameters.size == 1 }
                ?.call(manager)
                ?.let { it as? Array<*> }
                ?.mapNotNull { entry ->
                    val url = entry?.javaClass?.getMethod("getUrl")?.invoke(entry)?.toString()?.trim()
                    if (url.isNullOrBlank()) null else url
                }
                ?: emptyList()
        }.getOrElse { error ->
            log.d(error) { "[CS-DYN] native repository registry unavailable" }
            return NativeRepositorySyncResult(attemptedImports = 0, nativeKeys = emptySet())
        }
        RuntimeDiagnostics.updateCloudStreamNativeRepositories(nativeRepositories.size)
        RuntimeDiagnostics.recordLog("CloudStream native-repository-registry-count count=${nativeRepositories.size}")
        log.d { "[CS-DYN] native repository registry count=${nativeRepositories.size}" }

        val knownUrls = CloudStreamRepository.uiState.value.repositories
            .asSequence()
            .mapNotNull { cloudStreamRepositoryKey(it.manifest.sourceUrl) }
            .toHashSet()

        val nativeKeys = nativeRepositories.mapNotNull { cloudStreamRepositoryKey(it) }.distinct()
        var attemptedImports = 0
        for (key in nativeKeys) {
            if (!isNativeRepositorySyncGenerationCurrent(generation)) break
            // Check-and-record under the sync lock so overlapping passes cannot double-import.
            // The key is recorded BEFORE addRepository runs (see importDynamicRepository,
            // which releases the permanent memo slot only for transient failures).
            val shouldImport = synchronized(nativeRepositorySyncLock) {
                when {
                    key in knownUrls -> false
                    key in attemptedNativeRepoImports -> false
                    key in failedNativeRepoImports && !allowFailureRetry -> false
                    else -> {
                        failedNativeRepoImports.remove(key)
                        attemptedNativeRepoImports += key
                        true
                    }
                }
            }
            if (!shouldImport) continue
            attemptedImports += 1
            importDynamicRepository(key)
        }
        return NativeRepositorySyncResult(
            attemptedImports = attemptedImports,
            nativeKeys = nativeKeys.toSet(),
        )
    }

    private suspend fun importDynamicRepository(normalized: String) {
        if (normalized.isBlank()) return

        log.i { "[CS-DYN] repository-import-start url=$normalized" }
        RuntimeDiagnostics.recordLog("CloudStream repository-import-start url=" + normalized)
        val result = try {
            CloudStreamRepository.addRepository(normalized)
        } catch (error: CancellationException) {
            // The key was recorded before addRepository ran; move it to the timestamped
            // failure memo so poll passes do not retry it in a tight loop.
            recordNativeRepositoryImportFailure(normalized)
            throw error
        } catch (error: Throwable) {
            log.w(error) {
                "[CS-DYN] repository-import-failed url=$normalized error=" + error.message
            }
            recordNativeRepositoryImportFailure(normalized)
            return
        }

        when (result) {
            is AddCloudStreamRepositoryResult.Success -> {
                log.i { "[CS-DYN] repository-import-success url=$normalized" }
                RuntimeDiagnostics.recordLog("CloudStream repository-import-success url=" + normalized)
            }
            is AddCloudStreamRepositoryResult.AlreadyAdded -> {
                log.i { "[CS-DYN] repository-import-already-known url=$normalized" }
                RuntimeDiagnostics.recordLog("CloudStream repository-import-already-known url=" + normalized)
            }
            is AddCloudStreamRepositoryResult.Error -> {
                recordNativeRepositoryImportFailure(normalized)
                log.w {
                    "[CS-DYN] repository-import-failed url=$normalized error=" + result.message
                }
                RuntimeDiagnostics.recordLog(
                    "CloudStream repository-import-failed url=" + normalized + " error=" + result.message,
                    DiagnosticLogSeverity.Warn,
                )
            }
        }
        log.i {
            "[CS-DYN] repository-state-count count=" +
                CloudStreamRepository.uiState.value.repositories.size
        }
    }

    private fun recordNativeRepositoryImportFailure(key: String) {
        synchronized(nativeRepositorySyncLock) {
            attemptedNativeRepoImports -= key
            failedNativeRepoImports[key] = System.currentTimeMillis()
        }
    }

    /**
     * CineStream's optional Simkl catalogue eagerly constructs CloudStream account-sync APIs.
     * Those APIs are application services rather than extension APIs and are intentionally not
     * embedded in Nuvio. The catalogue does not participate in CineStream's source extraction;
     * disabling it lets the primary CineStream/TMDB catalogues and every built-in link provider
     * load exactly as configured by the extension.
     */
    private fun applyHostCompatibilityDefaults(pluginClassName: String) {
        if (pluginClassName != CINESTREAM_PLUGIN_CLASS) return
        val preferences = appContext?.getSharedPreferences(
            com.lagradost.cloudstream3.utils.PREFERENCES_NAME,
            Context.MODE_PRIVATE,
        ) ?: return
        if (preferences.getString(CINESTREAM_SIMKL_PROVIDER_KEY, null) != "false") {
            CloudStreamApp.setKey(CINESTREAM_SIMKL_PROVIDER_KEY, false)
        }
    }

    @Suppress("DEPRECATION")
    private fun BasePlugin.attachResources(context: Context, file: File) {
        val plugin = this as? Plugin ?: return
        val assets = AssetManager::class.java.getDeclaredConstructor().newInstance()
        AssetManager::class.java.getMethod("addAssetPath", String::class.java)
            .invoke(assets, file.absolutePath)
        plugin.resources = Resources(
            assets,
            context.resources.displayMetrics,
            context.resources.configuration,
        )
    }

    private const val DEFAULT_HTTP_TIMEOUT_SECONDS = 120L
    private const val NATIVE_REPOSITORY_SYNC_ATTEMPTS = 16
    private const val NATIVE_REPOSITORY_SYNC_DELAY_MS = 500L

    private const val CLOUDSTREAM_REPOSITORY_MANAGER_CLASS = "com.lagradost.cloudstream3.plugins.RepositoryManager"
    private const val CLOUDSTREAM_REPOSITORY_DATA_CLASS = "com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData"

    private const val CINESTREAM_PLUGIN_CLASS = "com.megix.CineStream"
    private const val CINESTREAM_SIMKL_PROVIDER_KEY = "ProviderSimkl"

    private data class NativeRepositorySyncResult(
        val attemptedImports: Int,
        val nativeKeys: Set<String>,
    )

    private data class PluginLoadFailure(
        val fingerprint: String,
        val message: String,
        val failedAtEpochMs: Long,
        val attemptCount: Int,
        val nextRetryAtEpochMs: Long,
    )

    private data class LoadedPlugin(
        val id: String,
        val path: String,
        @Suppress("unused") val context: Context,
        val instance: BasePlugin,
        val providers: List<MainAPI>,
        val extractors: List<com.lagradost.cloudstream3.utils.ExtractorApi>,
        val provider: CloudStreamProvider?,
    ) {
        fun unload() {
            runCatching { instance.beforeUnload() }
            // UPSTREAM: PluginManager.unloadPlugin removes everything whose sourcePlugin is this
            // file, not only what existed right after load(). Plugins may register MainAPIs or
            // extractors later from coroutines; those must not outlive the plugin.
            val ownedApis = (providers + APIHolder.apis.filter { it.sourcePlugin == path }).distinct()
            ownedApis.forEach { api ->
                APIHolder.allProviders.remove(api)
                APIHolder.removePluginMapping(api)
            }
            APIHolder.allProviders.removeAll { it.sourcePlugin == path }
            extractorApis.removeAll(extractors.toSet())
            extractorApis.removeAll { it.sourcePlugin == path }
            VideoClickActionHolder.allVideoClickActions.removeAll { it.sourcePlugin == path }
            PluginManager.unregister(path)
        }
    }
}

/**
 * Streaming equivalent of [CloudStreamFileHash.matches] for on-disk packages:
 * hashes the file in 64KB chunks instead of reading it wholly into memory.
 * Semantics match the pure-Kotlin check exactly (sha256 only, case-insensitive
 * hex comparison); the pure-Kotlin path remains for in-memory callers.
 */
private fun CloudStreamFileHash.matchesStreamingSha256(file: File): Boolean {
    if (!algorithm.equals("sha256", ignoreCase = true)) return false
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count > 0) digest.update(buffer, 0, count)
        }
    }
    val actualHex = digest.digest().joinToString("") { byte ->
        byte.toUByte().toString(16).padStart(2, '0')
    }
    return actualHex.equals(hex, ignoreCase = true)
}

private class CloudStreamIdentityContext(base: Context) : ContextWrapper(base) {
    override fun getPackageName(): String = CLOUDSTREAM_PACKAGE_NAME
    override fun getApplicationContext(): Context = this

    companion object {
        private const val CLOUDSTREAM_PACKAGE_NAME = "com.lagradost.cloudstream3"
    }
}

private class AndroidDexCloudStreamProvider(
    override val id: String,
    private val providers: List<MainAPI>,
) : CloudStreamProvider {
    private val log = Logger.withTag("CloudStreamProvider")

    override suspend fun getMainPage(
        page: Int,
    ): List<Pair<String, List<CloudStreamSearchItem>>> = withContext(Dispatchers.IO) {
        val apis = providers.filter(MainAPI::hasMainPage)
        val apiGate = Semaphore(CLOUDSTREAM_API_CONCURRENCY)
        // Extensions can declare dozens of MainPageData requests. Bound their fan-out
        // instead of issuing every request simultaneously and overwhelming provider hosts.
        val requestGate = Semaphore(CLOUDSTREAM_API_CONCURRENCY)
        val errorLock = Any()
        var lastError: Throwable? = null

        // awaitAll preserves the API and request declaration order. Do not append into a shared
        // list from concurrent callbacks: many extensions return identical "Raw Catalog" names,
        // and completion-order collection made category identity/order nondeterministic.
        val sections = coroutineScope {
            apis.map { api ->
                async {
                    // ONE overall deadline for this provider's whole getMainPage call,
                    // started BEFORE the apiGate permit so gate queueing also counts:
                    // every MainPageData request (parallel or sequential) runs with only
                    // the time remaining until the deadline, so N requests cannot
                    // compound into N x discoveryTimeoutMs.
                    val discoveryTimeoutMs = discoveryStageTimeout(api.getMainPageTimeoutMs)
                    RuntimeDiagnostics.recordLog(
                        "cs-discovery-timeout-config provider=${api.name} " +
                            "hintMs=${api.getMainPageTimeoutMs} effectiveMs=$discoveryTimeoutMs",
                    )
                    val deadlineNanos = System.nanoTime() +
                        TimeUnit.MILLISECONDS.toNanos(discoveryTimeoutMs)
                    apiGate.withPermit {
                        val requests = api.mainPage.ifEmpty {
                            listOf(com.lagradost.cloudstream3.MainPageData(api.name, api.mainUrl, false))
                        }

                        suspend fun loadRequest(
                            data: com.lagradost.cloudstream3.MainPageData,
                        ): List<Pair<String, List<CloudStreamSearchItem>>> {
                            val response = requestGate.withPermit {
                                val remainingMs = TimeUnit.NANOSECONDS.toMillis(
                                    deadlineNanos - System.nanoTime(),
                                )
                                if (remainingMs <= 0) {
                                    // TimeoutCancellationException's constructor is internal;
                                    // a plain failure here flows through the same per-request
                                    // failure path as a genuine withTimeout expiry below.
                                    runCatching {
                                        throw IllegalStateException(
                                            "CloudStream main page deadline exceeded api=${api.name} request=${data.name}",
                                        )
                                    }
                                } else {
                                    runCatching {
                                        withTimeout(remainingMs) {
                                            api.getMainPage(
                                                page.coerceAtLeast(1),
                                                MainPageRequest(data.name, data.data, data.horizontalImages),
                                            )
                                        }
                                    }
                                }
                            }
                            return response.fold(
                                onSuccess = { result ->
                                    result?.items.orEmpty().mapNotNull { section ->
                                        val items = section.list.map { it.toNuvioSearchItem(api) }
                                        if (items.isEmpty()) {
                                            null
                                        } else {
                                            cloudStreamMainPageSectionTitle(
                                                apiName = api.name,
                                                requestName = data.name,
                                                sectionName = section.name,
                                                multipleApis = apis.size > 1,
                                            ) to items
                                        }
                                    }
                                },
                                onFailure = { error ->
                                    if (error is CancellationException && error !is TimeoutCancellationException) {
                                        throw error
                                    }
                                    // A per-request timeout is recoverable; cancellation of the
                                    // parent operation (for example a profile switch) is not.
                                    currentCoroutineContext().ensureActive()
                                    synchronized(errorLock) {
                                        if (lastError == null) lastError = error
                                    }
                                    log.w(error) { "CloudStream main page failed api=${api.name} request=${data.name}" }
                                    emptyList()
                                },
                            )
                        }

                        if (api.sequentialMainPage) {
                            buildList {
                                requests.forEachIndexed { index, data ->
                                    if (index > 0 && api.sequentialMainPageDelay > 0) {
                                        delay(api.sequentialMainPageDelay)
                                    }
                                    addAll(loadRequest(data))
                                }
                            }
                        } else {
                            requests.map { data -> async { loadRequest(data) } }
                                .awaitAll()
                                .flatten()
                        }
                    }
                }
            }.awaitAll().flatten()
        }

        if (sections.isEmpty()) throw lastError ?: IllegalStateException("CloudStream provider returned no sections")
        sections
    }

    override suspend fun search(query: String): List<CloudStreamSearchItem> = withContext(Dispatchers.IO) {
        val results = Collections.synchronizedList(mutableListOf<CloudStreamSearchItem>())
        val apiGate = Semaphore(CLOUDSTREAM_API_CONCURRENCY)
        var lastError: Throwable? = null

        coroutineScope {
            providers.map { api ->
                async {
                    apiGate.withPermit {
                        val discoveryTimeoutMs = discoveryStageTimeout(api.searchTimeoutMs)
                        RuntimeDiagnostics.recordLog(
                            "cs-search-timeout-config provider=${api.name} " +
                                "hintMs=${api.searchTimeoutMs} effectiveMs=$discoveryTimeoutMs",
                        )
                        runCatching {
                            withTimeout(discoveryTimeoutMs) {
                                api.search(query, 1)?.items.orEmpty()
                            }
                        }.onSuccess { items ->
                            log.d {
                                "CloudStream search api=${api.name} query=$query returned=${items.size} " +
                                    "sample=${items.take(3).joinToString { it.name }}"
                            }
                            RuntimeDiagnostics.recordLog(
                                "cs-search provider=${api.name} query=${query.take(80)} returned=${items.size}",
                            )
                            results += items.map { it.toNuvioSearchItem(api) }
                        }.onFailure { error ->
                            synchronized(results) { lastError = error }
                            RuntimeDiagnostics.recordLog(
                                "cs-search-fail provider=${api.name} query=${query.take(80)} err=${error.javaClass.simpleName}:${(error.message ?: "").take(120)}",
                            )
                            log.w(error) { "CloudStream search failed api=${api.name}" }
                        }
                    }
                }
            }.awaitAll()
        }

        if (results.isEmpty()) {
            lastError?.let { log.w(it) { "CloudStream search empty apiCount=${providers.size} query=$query" } }
            return@withContext emptyList()
        }
        synchronized(results) { results.toList().distinctBy { it.data } }
    }
    override suspend fun loadByExternalId(externalId: String): CloudStreamLoadItem? = withContext(Dispatchers.IO) {
        val syncName = when {
            externalId.matches(IMDB_ID_REGEX) -> SyncIdName.Imdb
            else -> return@withContext null
        }
        providers.firstNotNullOfOrNull { api ->
            if (syncName !in api.supportedSyncNames) return@firstNotNullOfOrNull null
            runCatching {
                val effectiveTimeoutMs = loadStageTimeout(api.loadTimeoutMs)
                RuntimeDiagnostics.recordLog(
                    "cs-load-timeout-config provider=${api.name} hintMs=${api.loadTimeoutMs} effectiveMs=$effectiveTimeoutMs",
                )
                val url = withTimeout(effectiveTimeoutMs) {
                    api.getLoadUrl(syncName, externalId)
                }?.takeIf(String::isNotBlank) ?: return@runCatching null
                withTimeout(effectiveTimeoutMs) {
                    api.load(api.fixUrl(url))
                }?.toNuvioLoadItem(api)
            }.onFailure { error ->
                log.w(error) { "CloudStream external-id load failed api=${api.name} id=$externalId" }
            }.getOrNull()
        }
    }

    override suspend fun load(data: String): CloudStreamLoadItem = withContext(Dispatchers.IO) {
        val route = decodeAndroidDexRoute(data)
        val api = findProvider(route.providerClassName)
        val effectiveTimeoutMs = loadStageTimeout(api.loadTimeoutMs)
        RuntimeDiagnostics.recordLog(
            "cs-load-timeout-config provider=${api.name} hintMs=${api.loadTimeoutMs} effectiveMs=$effectiveTimeoutMs",
        )
        // UPSTREAM: APIRepository.load rejects placeholder data and passes api.fixUrl(url),
        // so providers may return relative or protocol-relative search URLs.
        // Discriminator logging only (no behaviour change): the invalid-data guard and
        // a null provider response used to raise the identical message, making series
        // "no details" failures indistinguishable on device. Kinds/lengths/host only.
        require(!isInvalidCloudStreamData(route.data)) {
            log.w {
                "CloudStream load invalid-data guard provider=${api.name} " +
                    "dataKind=${cloudStreamLoadDataKind(route.data)} dataLength=${route.data.length} " +
                    "responseNull=guard-rejected fixUrl=not-applied"
            }
            "CloudStream provider returned no details (invalid route data)"
        }
        val fixedData = api.fixUrl(route.data)
        // One timing line per load so a retest can tell a slow PROVIDER call
        // (providerMs) from slow episode mapping (mapMs) for the same title.
        val providerStartedAtMs = System.currentTimeMillis()
        var providerMs = -1L
        var episodeCount = -1
        try {
            val response = withTimeout(effectiveTimeoutMs) {
                api.load(fixedData)
            }
            providerMs = System.currentTimeMillis() - providerStartedAtMs
            val item = (response ?: run {
                log.w {
                    "CloudStream load provider returned null provider=${api.name} " +
                        "dataKind=${cloudStreamLoadDataKind(route.data)} dataLength=${route.data.length} " +
                        "responseNull=true fixedUrlHost=${cloudStreamFixedUrlHost(fixedData)} " +
                        "fixedUrlPathKind=${cloudStreamFixedUrlPathKind(fixedData)} fixedUrlLength=${fixedData.length}"
                }
                error("CloudStream provider returned no details (provider returned null)")
            }).toNuvioLoadItem(api)
            episodeCount = item.episodes.size
            item
        } finally {
            val elapsedMs = System.currentTimeMillis() - providerStartedAtMs
            log.d {
                "CloudStream load timing provider=${api.name} hintMs=${api.loadTimeoutMs} " +
                    "effectiveMs=$effectiveTimeoutMs providerMs=$providerMs " +
                    "mapMs=${if (providerMs >= 0) elapsedMs - providerMs else -1} elapsedMs=$elapsedMs " +
                    "episodes=$episodeCount dataKind=${cloudStreamLoadDataKind(route.data)} " +
                    "dataLength=${route.data.length}"
            }
        }
    }

    override suspend fun loadLinks(data: String): List<CloudStreamPlaybackSource> = withContext(Dispatchers.IO) {
        CloudStreamPlatformRuntime.installMewExtractorOverrides()
        val route = decodeAndroidDexRoute(data)
        val api = findProvider(route.providerClassName)
        // UPSTREAM: APIRepository.loadLinks returns false without calling the provider.
        if (isInvalidCloudStreamData(route.data)) {
            error("CloudStream provider returned no playable links (provider=${api.name}, invalid data)")
        }
        val subtitles = Collections.synchronizedList(mutableListOf<CloudStreamSubtitle>())
        val links = Collections.synchronizedList(mutableListOf<ExtractorLink>())
        // Match the real CloudStream/Nuvio execution contract: loadLinks() is allowed
        // to return false and/or finish after producing callbacks. The callback collection
        // is the authoritative result. A timeout must not discard links already emitted.
        val effectiveTimeoutMs = loadLinksStageTimeout(api.loadLinksTimeoutMs)
        RuntimeDiagnostics.recordLog(
            "cs-load-links-timeout-config provider=${api.name} hintMs=${api.loadLinksTimeoutMs} effectiveMs=$effectiveTimeoutMs",
        )
        val completed = withTimeoutOrNull(effectiveTimeoutMs) {
            try {
                api.loadLinks(
                    data = route.data,
                    isCasting = false,
                    subtitleCallback = { subtitle ->
                        subtitles += CloudStreamSubtitle(
                            url = subtitle.url,
                            // UPSTREAM: SubtitleFile.langTag is the IETF tag ("en", "pt-BR");
                            // lang is a display name. Match on the tag when the extension sets it.
                            language = subtitle.langTag?.takeIf(String::isNotBlank) ?: subtitle.lang,
                            name = subtitle.lang,
                            headers = subtitle.headers.orEmpty(),
                        )
                    },
                    callback = links::add,
                )
            } catch (error: CancellationException) {
                // Let the timeout (handled by withTimeoutOrNull) and caller cancellation
                // propagate instead of reporting them as a provider failure.
                throw error
            } catch (error: Throwable) {
                log.w(error) {
                    "CloudStream loadLinks threw provider=${api.name} " +
                        "links=${links.size} error=${error.javaClass.simpleName}: ${error.message}"
                }
                false
            }
        }

        // UPSTREAM: RepoLinkGenerator drops blank URLs and de-duplicates subtitles by URL.
        val subtitleSnapshot = synchronized(subtitles) { subtitles.toList() }
            .filter { it.url.isNotBlank() }
            .distinctBy { it.url }
        val emittedLinks = synchronized(links) { links.toList() }
        // ExtractorLinkPlayList has url = "" and DrmExtractorLink needs a DRM session; Mew's
        // player supports neither, so exposing them only produces streams that cannot start.
        val filteredLinks = emittedLinks.filter { link -> link.url.isNotBlank() && link !is DrmExtractorLink }
        if (filteredLinks.size != emittedLinks.size) {
            RuntimeDiagnostics.recordLog(
                "cs-load-links-unsupported provider=${api.name} dropped=${emittedLinks.size - filteredLinks.size}",
            )
        }
        val linkSnapshot = CloudStreamPlatformRuntime.resolveKnownPageLinks(filteredLinks)

        RuntimeDiagnostics.recordLog(
            "cs-load-links-result provider=${api.name} completed=${completed != null} " +
                "returned=${completed ?: "timeout"} links=${linkSnapshot.size} subtitles=${subtitleSnapshot.size}",
        )

        if (completed == true && linkSnapshot.isEmpty()) {
            // A provider that finished "successfully" with no links either had an
            // empty source list or swallowed an extractor exception. Snapshot the
            // registered extractors (names/URLs only, never raw route data) so one
            // device run can tell the two apart.
            val pluginExtractors = extractorApis
                .filter { it.sourcePlugin == api.sourcePlugin }
                .distinct()
            RuntimeDiagnostics.recordLog(
                "cs-load-links-empty provider=${api.name} " +
                    "dataKind=${cloudStreamLoadDataKind(route.data)} dataLength=${route.data.length} " +
                    "extractors=${pluginExtractors.size} " +
                    "extractorNames=${pluginExtractors.joinToString(",") { it.name }} " +
                    "extractorMainUrls=${pluginExtractors.map { it.mainUrl }.distinct().joinToString(",")} " +
                    "extractorSourcePlugins=${pluginExtractors.map { it.sourcePlugin }.distinct().size} " +
                    "callbacks=${emittedLinks.size} subtitles=${subtitleSnapshot.size}",
                DiagnosticLogSeverity.Warn,
            )
        }

        if (completed == null) {
            log.w {
                "CloudStream loadLinks timed out provider=${api.name} " +
                    "links=${linkSnapshot.size}; returning partial callbacks"
            }
        } else if (completed == false && linkSnapshot.isEmpty()) {
            log.w {
                "CloudStream loadLinks returned false with no links provider=${api.name}"
            }
        }

        linkSnapshot.distinctBy { link ->
            listOf(
                link.url,
                link.referer,
                link.quality.toString(),
                link.type.name,
                link.headers.toString(),
            )
        }.map { link ->
            CloudStreamPlaybackSource(
                name = link.name.ifBlank { link.source },
                url = link.url,
                quality = link.quality.takeIf { it > 0 },
                referer = link.referer.takeIf(String::isNotBlank),
                headers = link.headers,
                subtitles = subtitleSnapshot,
                isHls = link.type == ExtractorLinkType.M3U8,
                isDash = link.type == ExtractorLinkType.DASH,
            )
        }.also {
            if (it.isEmpty()) {
                error(
                    "CloudStream provider returned no playable links " +
                        "(provider=${api.name}, completed=${completed ?: "timeout"})",
                )
            }
        }
    }

    private fun findProvider(className: String): MainAPI =
        providers.firstOrNull { it.javaClass.name == className }
            ?: error("CloudStream provider is no longer registered")

    private fun SearchResponse.toNuvioSearchItem(api: MainAPI): CloudStreamSearchItem =
        CloudStreamSearchItem(
            providerId = this@AndroidDexCloudStreamProvider.id,
            data = encodeAndroidDexRoute(api.javaClass.name, url),
            name = name,
            type = type.toNuvioTvType(),
            posterUrl = posterUrl,
            year = when (this) {
                is AnimeSearchResponse -> year
                is MovieSearchResponse -> year
                is TvSeriesSearchResponse -> year
                is LiveSearchResponse -> null
                else -> null
            },
        )

    private fun LoadResponse.toNuvioLoadItem(api: MainAPI): CloudStreamLoadItem {
        val playbackData = when (this) {
            is MovieLoadResponse -> dataUrl
            is LiveStreamLoadResponse -> dataUrl
            // UPSTREAM: ResultViewModel2 uses `torrent ?: magnet` for TorrentLoadResponse.
            is TorrentLoadResponse -> torrent?.takeIf(String::isNotBlank) ?: magnet?.takeIf(String::isNotBlank) ?: url
            else -> url
        }
        val episodes = when (this) {
            is TvSeriesLoadResponse -> fillMissingCloudStreamEpisodeNumbers(
                episodes.map { episode -> episode.toNuvioEpisode(api) },
                sortBySeasonAndEpisode = true,
            ).map { episode -> episode.withDisplayName(variant = null) }
            is AnimeLoadResponse -> episodes.flatMap { (dubStatus, values) ->
                val variant = dubStatus.name.takeUnless { episodes.size == 1 }
                fillMissingCloudStreamEpisodeNumbers(
                    values.map { episode -> episode.toNuvioEpisode(api) },
                    sortBySeasonAndEpisode = false,
                ).map { episode -> episode.withDisplayName(variant) }
            }
            else -> emptyList()
        }
        return CloudStreamLoadItem(
            providerId = id,
            data = encodeAndroidDexRoute(api.javaClass.name, playbackData),
            name = name,
            type = type.toNuvioTvType(),
            posterUrl = posterUrl?.takeIf(String::isNotBlank),
            backgroundUrl = backgroundPosterUrl?.takeIf(String::isNotBlank),
            description = plot,
            year = year,
            ratingPercent = score?.toInt(100),
            // UPSTREAM: APIRepository.load drops blank tags.
            tags = tags.orEmpty().filter(String::isNotBlank),
            episodes = episodes,
            logoUrl = logoUrl?.takeIf(String::isNotBlank),
            durationMinutes = duration?.takeIf { it > 0 },
            contentRating = contentRating?.takeIf(String::isNotBlank),
            cast = nuvioCast(),
            imdbId = runCatching { getImdbId() }.getOrNull().let(::normalizeCloudStreamExternalId),
            tmdbId = runCatching { getTMDbId() }.getOrNull().let(::normalizeCloudStreamExternalId),
        )
    }

    /**
     * UPSTREAM: LoadResponse.actors carries the provider's cast with photos. Read it
     * defensively so one malformed entry never fails the whole details load.
     */
    private fun LoadResponse.nuvioCast(): List<CloudStreamCastMember> =
        runCatching {
            actors.orEmpty().mapNotNull { entry ->
                val name = entry.actor.name.trim().takeIf(String::isNotBlank) ?: return@mapNotNull null
                CloudStreamCastMember(
                    name = name,
                    character = entry.roleString?.trim()?.takeIf(String::isNotBlank),
                    photoUrl = entry.actor.image?.trim()?.takeIf(String::isNotBlank),
                )
            }.distinctBy { it.name.lowercase() }
        }.onFailure { error ->
            log.w(error) { "CloudStream cast mapping failed api=$apiName" }
        }.getOrDefault(emptyList())

    private fun com.lagradost.cloudstream3.Episode.toNuvioEpisode(
        api: MainAPI,
    ): CloudStreamEpisode = CloudStreamEpisode(
        data = encodeAndroidDexRoute(api.javaClass.name, data),
        // The display name is finalised by withDisplayName() once missing numbers are assigned.
        name = name?.trim().orEmpty(),
        season = season,
        episode = episode,
        posterUrl = posterUrl,
        description = description,
        runtimeMinutes = runTime?.takeIf { it > 0 },
    )

    private companion object {
        private val IMDB_ID_REGEX = Regex("^tt\\d{5,12}$", RegexOption.IGNORE_CASE)

        // Stage timeout policy lives in CloudStreamModels (pure, host-tested); these
        // thin wrappers keep the provider call sites unchanged in shape.
        private fun discoveryStageTimeout(providerHint: Long?): Long =
            cloudStreamDiscoveryStageTimeoutMs(providerHint)

        private fun loadStageTimeout(providerHint: Long?): Long =
            cloudStreamLoadStageTimeoutMs(providerHint)

        private fun loadLinksStageTimeout(providerHint: Long?): Long =
            cloudStreamLoadLinksStageTimeoutMs(providerHint)

        // Log-only classifiers for the load() discriminator lines: kind/length/host
        // only, never the raw route data or fixed URL (may carry tokens).
        private fun cloudStreamLoadDataKind(data: String): String = when {
            data.isEmpty() -> "empty"
            data == "[]" -> "[]"
            data == "about:blank" -> "about:blank"
            else -> "other"
        }

        private fun cloudStreamFixedUrlHost(url: String): String {
            val withoutScheme = if (url.startsWith("//")) {
                url.substring(2)
            } else {
                url.substringAfter("://", missingDelimiterValue = "")
            }
            val authority = withoutScheme
                .substringBefore('/')
                .substringBefore('?')
                .substringBefore('#')
            val host = authority.substringAfterLast('@').substringBefore(':')
            return host.takeIf { it.isNotBlank() } ?: "none"
        }

        private fun cloudStreamFixedUrlPathKind(url: String): String {
            val path = url.substringAfter("://", missingDelimiterValue = url)
                .substringAfter('/', missingDelimiterValue = "")
                .substringBefore('?')
                .substringBefore('#')
            return when {
                path.isBlank() -> "no-path"
                path.contains(".m3u8", ignoreCase = true) -> "hls-path"
                path.contains(".mpd", ignoreCase = true) -> "dash-path"
                path.contains('.') -> "file-path"
                else -> "path"
            }
        }

        private const val CLOUDSTREAM_API_CONCURRENCY = 4
    }
}

private fun CloudStreamEpisode.withDisplayName(variant: String?): CloudStreamEpisode {
    val base = name.ifBlank { "Episode ${episode ?: ""}".trim() }
    return copy(name = listOfNotNull(base, variant).joinToString(" · "))
}

private data class AndroidDexRoute(val providerClassName: String, val data: String)

private fun encodeAndroidDexRoute(providerClassName: String, data: String): String =
    "nuvio-cs-api:${providerClassName.length}:$providerClassName$data"

private fun decodeAndroidDexRoute(value: String): AndroidDexRoute {
    val payload = value.removePrefix("nuvio-cs-api:")
    require(payload != value) { "Invalid CloudStream provider route" }
    val separator = payload.indexOf(':')
    require(separator > 0) { "Invalid CloudStream provider route" }
    val providerLength = payload.substring(0, separator).toIntOrNull()
        ?: error("Invalid CloudStream provider route")
    val content = payload.substring(separator + 1)
    require(providerLength in 1..content.length) { "Invalid CloudStream provider route" }
    return AndroidDexRoute(
        providerClassName = content.substring(0, providerLength),
        data = content.substring(providerLength),
    )
}

private fun TvType?.toNuvioTvType(): CloudStreamTvType = when (this) {
    TvType.Movie -> CloudStreamTvType.Movie
    TvType.AnimeMovie -> CloudStreamTvType.AnimeMovie
    TvType.TvSeries -> CloudStreamTvType.TvSeries
    TvType.Cartoon -> CloudStreamTvType.Cartoon
    TvType.Anime -> CloudStreamTvType.Anime
    TvType.OVA -> CloudStreamTvType.Ova
    TvType.Torrent -> CloudStreamTvType.Torrent
    TvType.Documentary -> CloudStreamTvType.Documentary
    TvType.AsianDrama -> CloudStreamTvType.AsianDrama
    TvType.Live -> CloudStreamTvType.Live
    TvType.Music, TvType.Audio, TvType.AudioBook, TvType.Podcast -> CloudStreamTvType.Music
    TvType.NSFW -> CloudStreamTvType.Nsfw
    else -> CloudStreamTvType.Other
}
