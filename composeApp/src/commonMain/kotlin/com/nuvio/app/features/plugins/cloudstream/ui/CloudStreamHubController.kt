package com.nuvio.app.features.plugins.cloudstream.ui

// Mew: UI state holder + action handlers of the CloudStream extension hub. One
// instance backs the Home "Browse source" sheet and one backs Settings > CloudStream;
// both render the same composables (CloudStreamHubContent.kt). Work is launched on a
// process-lifetime scope so an install keeps going when the sheet is closed.

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nuvio.app.core.ui.NuvioToastController
import com.nuvio.app.features.cloudstream.AddCloudStreamRepositoryResult
import com.nuvio.app.features.cloudstream.CloudStreamInstallResult
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.home.HomeRepository
import com.nuvio.app.features.plugins.cloudstream.CLOUDSTREAM_DISCOVERY_INPUT
import com.nuvio.app.features.plugins.cloudstream.CloudStreamCategory
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHomeSourceTap
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubFilter
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubRoute
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubTab
import com.nuvio.app.features.plugins.cloudstream.CloudStreamPluginAction
import com.nuvio.app.features.plugins.cloudstream.CloudStreamRepositoryRemovalSnapshot
import com.nuvio.app.features.plugins.cloudstream.CloudStreamSort
import com.nuvio.app.features.plugins.cloudstream.CloudStreamStatusFilter
import com.nuvio.app.features.plugins.cloudstream.cloudStreamHomeSourceTap
import com.nuvio.app.features.plugins.cloudstream.cloudStreamPluginPresentation
import com.nuvio.app.features.plugins.cloudstream.cloudStreamRepositoryRemovalSnapshot
import com.nuvio.app.features.plugins.cloudstream.isCloudStreamDiscoveryInput
import com.nuvio.app.features.settings.AppLanguage
import com.nuvio.app.features.streams.StreamSourcePreferencesRepository
import com.nuvio.app.features.streams.cloudStreamAddonId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Where the hub is rendered; decides navigation and what selecting a Home source does. */
internal enum class CloudStreamHubSurface { HomeSheet, Settings }

/** Sheets/dialogs layered over the hub. Rendered by [CloudStreamHubOverlays], never inside lazy items. */
internal sealed interface CloudStreamHubModal {
    data class AddRepository(val prefill: String = "") : CloudStreamHubModal
    data class EditRepository(val repositoryUrl: String) : CloudStreamHubModal
    data class RepositoryActions(val repositoryUrl: String) : CloudStreamHubModal
    data class RepositoryError(
        val repositoryUrl: String?,
        val repositoryName: String,
        val message: String,
    ) : CloudStreamHubModal
    data class ConfirmRemoveRepository(val repositoryUrl: String, val repositoryName: String) : CloudStreamHubModal
    data class ConfirmRemoveInstalled(val repositoryUrl: String, val repositoryName: String) : CloudStreamHubModal
    data class ConfirmRemovePlugin(val pluginId: String, val pluginName: String) : CloudStreamHubModal
    class SecurityWarning(val onAccepted: () -> Unit) : CloudStreamHubModal
    data object Advanced : CloudStreamHubModal
}

/** A message shown in the hub's bottom bar (with an optional action such as Undo). */
internal class CloudStreamHubMessage(
    val id: Long,
    val text: String,
    val actionLabel: String? = null,
    val action: (() -> Unit)? = null,
    val isError: Boolean = false,
)

@Stable
internal class CloudStreamHubController(val surface: CloudStreamHubSurface) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** Refreshed by the host on every composition so messages follow the app language. */
    var copy: CloudStreamHubCopy by mutableStateOf(CloudStreamHubCopy.forLanguage(AppLanguage.ENGLISH))

    var tab by mutableStateOf(CloudStreamHubTab.Home)
    var filter by mutableStateOf(CloudStreamHubFilter())
    var repositoryFilter by mutableStateOf(CloudStreamHubFilter())
    var sort by mutableStateOf(CloudStreamSort.Recommended)
    var showTechnicalDetails by mutableStateOf(false)
    var homeCategory by mutableStateOf<CloudStreamCategory?>(null)
    var homeQuery by mutableStateOf("")
    var modal by mutableStateOf<CloudStreamHubModal?>(null)
    var isUpdatingAll by mutableStateOf(false)
        private set
    var bulkInstallingScopes by mutableStateOf(emptySet<String>())
        private set
    var addingDiscoveredUrls by mutableStateOf(emptySet<String>())
        private set
    var message by mutableStateOf<CloudStreamHubMessage?>(null)
        private set

    /** Sheet-only back stack; Settings navigates through its own pages instead. */
    val routeStack = mutableStateListOf<CloudStreamHubRoute>()
    val route: CloudStreamHubRoute get() = routeStack.lastOrNull() ?: CloudStreamHubRoute.Main

    /** Set by the Settings host so plugin/repository taps open the matching settings page. */
    var externalNavigator: ((CloudStreamHubRoute) -> Unit)? = null

    /** Set by the Home sheet so choosing a Home source can close it. */
    var onHomeSourceChosen: (() -> Unit)? = null

    /** Set by the Home sheet: opens Settings > CloudStream. */
    var onOpenSettings: (() -> Unit)? = null

    private var visibleHosts by mutableIntStateOf(0)
    private var nextMessageId = 0L
    private var messageJob: Job? = null

    fun onHostVisible() { visibleHosts += 1 }
    fun onHostHidden() { visibleHosts = (visibleHosts - 1).coerceAtLeast(0) }

    // ---- Messages --------------------------------------------------------------

    fun notify(
        text: String,
        actionLabel: String? = null,
        isError: Boolean = false,
        action: (() -> Unit)? = null,
    ) {
        if (visibleHosts == 0) {
            // Nothing of the hub is on screen (sheet closed mid-install): fall back to the app toast.
            NuvioToastController.show(text)
            return
        }
        nextMessageId += 1
        val next = CloudStreamHubMessage(nextMessageId, text, actionLabel, action, isError)
        message = next
        messageJob?.cancel()
        messageJob = scope.launch {
            delay(if (action != null) UNDO_MESSAGE_MILLIS else MESSAGE_MILLIS)
            if (message?.id == next.id) message = null
        }
    }

    fun dismissMessage() {
        messageJob?.cancel()
        message = null
    }

    fun runMessageAction(message: CloudStreamHubMessage) {
        dismissMessage()
        message.action?.invoke()
    }

    // ---- Navigation ------------------------------------------------------------

    fun navigate(route: CloudStreamHubRoute) {
        if (route is CloudStreamHubRoute.Repository) repositoryFilter = CloudStreamHubFilter()
        val external = externalNavigator
        if (external != null) {
            external(route)
        } else if (route == CloudStreamHubRoute.Main) {
            routeStack.clear()
        } else {
            routeStack.add(route)
        }
    }

    /** Returns true when a sheet-internal page was popped. */
    fun back(): Boolean {
        if (routeStack.isEmpty()) return false
        routeStack.removeAt(routeStack.lastIndex)
        return true
    }

    fun openTab(tab: CloudStreamHubTab, status: CloudStreamStatusFilter? = null) {
        routeStack.clear()
        this.tab = tab
        if (status != null) filter = filter.copy(status = status)
    }

    fun clearFilters() {
        filter = CloudStreamHubFilter()
    }

    // ---- Security gate ---------------------------------------------------------

    private fun requireSecurityAccepted(action: () -> Unit) {
        if (CloudStreamRepository.uiState.value.securityWarningAccepted) {
            action()
        } else {
            modal = CloudStreamHubModal.SecurityWarning(onAccepted = action)
        }
    }

    fun acceptSecurityWarning(then: (() -> Unit)? = null) {
        CloudStreamRepository.acceptSecurityWarning()
        modal = null
        then?.invoke()
    }

    // ---- Extensions ------------------------------------------------------------

    fun runPrimaryAction(plugin: CloudStreamPluginItem, action: CloudStreamPluginAction) {
        when (action) {
            CloudStreamPluginAction.Retry -> retry(plugin)
            CloudStreamPluginAction.Reinstall -> reinstall(plugin)
            CloudStreamPluginAction.Install,
            CloudStreamPluginAction.Update,
            -> install(plugin)
        }
    }

    /** Install, update or reinstall. The repository keeps the user's enable choice across updates. */
    fun install(
        plugin: CloudStreamPluginItem,
        successText: ((String) -> String)? = null,
        onInstalled: ((CloudStreamPluginItem) -> Unit)? = null,
    ) {
        requireSecurityAccepted {
            val id = plugin.metadata.id.value
            val isUpdate = plugin.hasUpdate
            scope.launch {
                val result = CloudStreamRepository.installPlugin(id)
                when (result) {
                    is CloudStreamInstallResult.Success -> {
                        val name = result.plugin.metadata.name
                        notify(
                            successText?.invoke(name)
                                ?: if (isUpdate) copy.pluginUpdated(name) else copy.pluginInstalled(name),
                        )
                        onInstalled?.invoke(result.plugin)
                    }
                    is CloudStreamInstallResult.Error -> notify(
                        result.message.localizedCloudStreamFailure(copy),
                        isError = true,
                        actionLabel = copy.retry,
                        action = { install(currentPlugin(id) ?: plugin, successText, onInstalled) },
                    )
                }
            }
        }
    }

    /**
     * Downloads, verifies and loads the package again over the installed one. The
     * repository replaces the file atomically and keeps the enable choice; pins live
     * in a separate store and are untouched.
     */
    fun reinstall(plugin: CloudStreamPluginItem) {
        install(plugin, successText = copy::pluginReinstalled)
    }

    /**
     * Re-runs the failing step (reload, or re-download + verify + load when the package
     * is the problem). The row shows progress while it runs; the result is a success
     * message or the real error with another Retry.
     */
    fun retry(plugin: CloudStreamPluginItem) {
        requireSecurityAccepted {
            val id = plugin.metadata.id.value
            scope.launch {
                when (val result = CloudStreamRepository.retryPlugin(id)) {
                    is CloudStreamInstallResult.Success -> notify(copy.retrySucceeded(result.plugin.metadata.name))
                    is CloudStreamInstallResult.Error -> notify(
                        result.message.localizedCloudStreamFailure(copy),
                        isError = true,
                        actionLabel = copy.retry,
                        action = { retry(currentPlugin(id) ?: plugin) },
                    )
                }
            }
        }
    }

    /** Toggles the profile's NSFW filter and drops an 18+ category selection it would empty. */
    fun setHideNsfw(hide: Boolean) {
        if (hide) {
            if (filter.category == CloudStreamCategory.Nsfw) filter = filter.copy(category = null)
            if (repositoryFilter.category == CloudStreamCategory.Nsfw) repositoryFilter = repositoryFilter.copy(category = null)
            if (homeCategory == CloudStreamCategory.Nsfw) homeCategory = null
        }
        CloudStreamRepository.setHideNsfw(hide)
    }

    fun setEnabled(plugin: CloudStreamPluginItem, enabled: Boolean) {
        val presentation = cloudStreamPluginPresentation(plugin, CloudStreamRepository.uiState.value.securityWarningAccepted)
        if (enabled && !presentation.canToggle) {
            presentation.toggleBlockers.firstOrNull()?.let { notify(copy.blocker(it), isError = true) }
            return
        }
        CloudStreamRepository.setPluginEnabled(plugin.metadata.id.value, enabled)
        notify(
            if (enabled) copy.pluginEnabledToast(plugin.metadata.name) else copy.pluginDisabledToast(plugin.metadata.name),
        )
    }

    fun requestRemovePlugin(plugin: CloudStreamPluginItem) {
        modal = CloudStreamHubModal.ConfirmRemovePlugin(plugin.metadata.id.value, plugin.metadata.name)
    }

    fun removePlugin(pluginId: String) {
        val plugin = currentPlugin(pluginId) ?: return
        val wasEnabled = plugin.enabled
        val name = plugin.metadata.name
        CloudStreamRepository.removePlugin(pluginId)
        notify(copy.pluginRemoved(name), actionLabel = copy.undo) {
            notify(copy.restoring(name))
            scope.launch {
                when (val result = CloudStreamRepository.installPlugin(pluginId)) {
                    is CloudStreamInstallResult.Success -> {
                        // Undo restores the user's previous on/off choice, not the install default.
                        if (result.plugin.enabled != wasEnabled) CloudStreamRepository.setPluginEnabled(pluginId, wasEnabled)
                        notify(copy.restored(name))
                    }
                    is CloudStreamInstallResult.Error ->
                        notify(copy.restoreFailed(name, result.message.localizedCloudStreamFailure(copy)), isError = true)
                }
            }
        }
    }

    fun togglePinned(plugin: CloudStreamPluginItem, pinned: Boolean) {
        val sourceId = cloudStreamAddonId(plugin.metadata.id.value)
        if (pinned) {
            StreamSourcePreferencesRepository.pinSource(sourceId, plugin.metadata.name)
            notify(copy.sourcePinned(plugin.metadata.name))
        } else {
            StreamSourcePreferencesRepository.unpinSource(sourceId)
            notify(copy.sourceUnpinned(plugin.metadata.name))
        }
    }

    fun updateAll(targets: List<CloudStreamPluginItem>) {
        if (isUpdatingAll || targets.isEmpty()) return
        requireSecurityAccepted {
            isUpdatingAll = true
            scope.launch {
                var updated = 0
                var failed = 0
                targets.forEach { plugin ->
                    val id = plugin.metadata.id.value
                    when (val result = CloudStreamRepository.updatePlugin(id)) {
                        is CloudStreamInstallResult.Success -> {
                            updated++
                            if (plugin.enabled && !result.plugin.enabled) CloudStreamRepository.setPluginEnabled(id, true)
                        }
                        is CloudStreamInstallResult.Error -> failed++
                    }
                }
                isUpdatingAll = false
                notify(copy.updatesFinished(updated, failed), isError = failed > 0)
            }
        }
    }

    /** "Install & enable all" over [targets]; [scopeKey] identifies the button that shows progress. */
    fun installAndEnableAll(scopeKey: String, targets: List<CloudStreamPluginItem>) {
        if (scopeKey in bulkInstallingScopes) return
        requireSecurityAccepted {
            bulkInstallingScopes = bulkInstallingScopes + scopeKey
            scope.launch {
                val result = CloudStreamRepository.installAndEnablePlugins(targets.map { it.metadata.id.value })
                bulkInstallingScopes = bulkInstallingScopes - scopeKey
                notify(result.toUserMessage(copy), isError = result.failures.isNotEmpty())
            }
        }
    }

    fun checkForUpdatesNow() {
        val started = CloudStreamRepository.checkForUpdates(force = true)
        notify(if (started) copy.updateCheckStarted else copy.updateCheckInProgress)
    }

    // ---- Home source -----------------------------------------------------------

    fun selectHomeSource(pluginId: String?) {
        HomeRepository.setSelectedCloudStreamProvider(pluginId)
        val name = pluginId?.let { currentPlugin(it)?.metadata?.name }
        val text = if (name == null) copy.showingAll else copy.showingProvider(name)
        val close = onHomeSourceChosen
        if (surface == CloudStreamHubSurface.HomeSheet && close != null) {
            close()
            NuvioToastController.show(text)
        } else {
            notify(text)
        }
    }

    fun onHomeSourceTap(plugin: CloudStreamPluginItem) {
        val accepted = CloudStreamRepository.uiState.value.securityWarningAccepted
        when (cloudStreamHomeSourceTap(plugin, accepted)) {
            CloudStreamHomeSourceTap.Select -> selectHomeSource(plugin.metadata.id.value)
            CloudStreamHomeSourceTap.EnableAndSelect -> {
                CloudStreamRepository.setPluginEnabled(plugin.metadata.id.value, true)
                if (currentPlugin(plugin.metadata.id.value)?.isRunnable == true) {
                    selectHomeSource(plugin.metadata.id.value)
                } else {
                    navigate(CloudStreamHubRoute.Plugin(plugin.metadata.id.value))
                }
            }
            CloudStreamHomeSourceTap.OpenDetails -> navigate(CloudStreamHubRoute.Plugin(plugin.metadata.id.value))
        }
    }

    // ---- Repositories ----------------------------------------------------------

    fun openAddRepository(prefill: String = "") {
        modal = CloudStreamHubModal.AddRepository(prefill)
    }

    fun openFindRepositories() {
        modal = null
        discover(CLOUDSTREAM_DISCOVERY_INPUT)
    }

    var isDiscovering by mutableStateOf(false)
        private set

    private fun discover(input: String, onDone: ((String?) -> Unit)? = null) {
        if (isDiscovering) return
        isDiscovering = true
        tab = CloudStreamHubTab.Repositories
        routeStack.clear()
        scope.launch {
            val result = CloudStreamRepository.discoverRepositories(input)
            isDiscovering = false
            if (result.isSuccess) {
                notify(copy.repositoriesDiscovered(result.getOrThrow()))
                onDone?.invoke(null)
            } else {
                val error = result.exceptionOrNull()?.message ?: copy.repositoryDiscoveryFailed
                notify(error, isError = true, actionLabel = copy.retry) { discover(input) }
                onDone?.invoke(error)
            }
        }
    }

    /**
     * Submits the add/edit sheet. [onResult] receives null on success (the sheet closes)
     * or an inline error message.
     */
    fun submitRepository(input: String, editingUrl: String?, onResult: (String?) -> Unit) {
        val requested = input.trim()
        if (requested.isBlank()) {
            onResult(copy.inputHintBlank)
            return
        }
        if (isCloudStreamDiscoveryInput(requested)) {
            if (editingUrl != null) {
                onResult(copy.discoveryOnlyWhenAdding)
            } else {
                discover(requested) { error -> onResult(error) }
            }
            return
        }
        if (editingUrl != null && requested == editingUrl) {
            refreshRepository(editingUrl)
            onResult(null)
            return
        }
        scope.launch {
            val result = if (editingUrl != null) {
                CloudStreamRepository.replaceRepository(editingUrl, requested)
            } else {
                CloudStreamRepository.addRepository(requested)
            }
            when (result) {
                is AddCloudStreamRepositoryResult.Success -> {
                    notify(copy.repositoryAdded(result.repository.name))
                    tab = CloudStreamHubTab.Repositories
                    onResult(null)
                }
                is AddCloudStreamRepositoryResult.AlreadyAdded -> onResult(copy.repositoryAlreadyAdded())
                is AddCloudStreamRepositoryResult.Error -> onResult(result.message.localizedCloudStreamRepositoryFailure(copy))
            }
        }
    }

    fun addDiscoveredRepository(url: String) {
        if (url in addingDiscoveredUrls) return
        addingDiscoveredUrls = addingDiscoveredUrls + url
        scope.launch {
            val result = CloudStreamRepository.addRepository(url)
            addingDiscoveredUrls = addingDiscoveredUrls - url
            when (result) {
                is AddCloudStreamRepositoryResult.Success -> notify(copy.repositoryAdded(result.repository.name))
                is AddCloudStreamRepositoryResult.AlreadyAdded -> notify(copy.repositoryAlreadyAdded())
                is AddCloudStreamRepositoryResult.Error ->
                    notify(
                        result.message.localizedCloudStreamRepositoryFailure(copy),
                        isError = true,
                        actionLabel = copy.retry,
                    ) { addDiscoveredRepository(url) }
            }
        }
    }

    fun refreshRepository(url: String) {
        CloudStreamRepository.refreshRepository(url)
        notify(copy.repositoryRefreshing)
    }

    fun refreshAll() {
        CloudStreamRepository.refreshAll()
        notify(copy.refreshingRepositories)
    }

    fun requestRemoveRepository(url: String, name: String) {
        modal = CloudStreamHubModal.ConfirmRemoveRepository(url, name)
    }

    fun removeRepository(url: String, name: String) {
        val snapshot = cloudStreamRepositoryRemovalSnapshot(url, name, CloudStreamRepository.uiState.value.plugins)
        CloudStreamRepository.removeRepository(url)
        if (route.let { it is CloudStreamHubRoute.Repository && it.repositoryUrl == url }) back()
        notify(copy.repositoryRemoved(name), actionLabel = copy.undo) { restoreRepository(snapshot) }
    }

    private fun restoreRepository(snapshot: CloudStreamRepositoryRemovalSnapshot) {
        notify(copy.restoring(snapshot.repositoryName))
        scope.launch {
            when (val result = CloudStreamRepository.addRepository(snapshot.repositoryUrl)) {
                is AddCloudStreamRepositoryResult.Error -> {
                    notify(copy.restoreFailed(snapshot.repositoryName, result.message), isError = true)
                    return@launch
                }
                else -> Unit
            }
            reinstall(snapshot)
            notify(copy.restored(snapshot.repositoryName))
        }
    }

    private suspend fun reinstall(snapshot: CloudStreamRepositoryRemovalSnapshot) {
        if (snapshot.enabledPluginIds.isNotEmpty()) {
            CloudStreamRepository.installAndEnablePlugins(snapshot.enabledPluginIds)
        }
        snapshot.disabledInstalledPluginIds.forEach { CloudStreamRepository.installPlugin(it) }
    }

    fun requestRemoveInstalled(url: String, name: String) {
        modal = CloudStreamHubModal.ConfirmRemoveInstalled(url, name)
    }

    fun removeInstalledInRepository(url: String, name: String) {
        val snapshot = cloudStreamRepositoryRemovalSnapshot(url, name, CloudStreamRepository.uiState.value.plugins)
        CloudStreamRepository.removePluginsInRepository(url)
        notify(copy.installedPluginsRemoved(name), actionLabel = copy.undo) {
            notify(copy.restoring(name))
            scope.launch {
                reinstall(snapshot)
                notify(copy.restored(name))
            }
        }
    }

    private fun currentPlugin(id: String): CloudStreamPluginItem? =
        CloudStreamRepository.uiState.value.plugins.firstOrNull { it.metadata.id.value == id }

    companion object {
        private const val MESSAGE_MILLIS = 3_000L
        private const val UNDO_MESSAGE_MILLIS = 6_000L

        /** Home "Browse source" sheet. */
        val home: CloudStreamHubController by lazy { CloudStreamHubController(CloudStreamHubSurface.HomeSheet) }

        /** Settings > CloudStream. */
        val settings: CloudStreamHubController by lazy { CloudStreamHubController(CloudStreamHubSurface.Settings) }
    }
}
