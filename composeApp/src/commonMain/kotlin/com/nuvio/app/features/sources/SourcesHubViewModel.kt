package com.nuvio.app.features.sources

import com.nuvio.app.features.sources.adapters.CloudStreamSourceAdapterContract
import com.nuvio.app.features.sources.adapters.NuvioPluginSourceAdapterContract
import com.nuvio.app.features.sources.adapters.StremioAddonSourceAdapterContract
import com.nuvio.app.features.sources.catalog.RecommendedSourceStateStore
import com.nuvio.app.features.sources.catalog.SourceCatalogEntry
import com.nuvio.app.features.sources.catalog.SourceCatalogKinds
import com.nuvio.app.features.sources.catalog.SourcesCatalogRepository
import com.nuvio.app.features.sources.catalog.SourcesCatalogSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SourcesHubViewModel(
    private val catalogRepository: SourcesCatalogRepository,
    private val recommendedStateStore: RecommendedSourceStateStore = RecommendedSourceStateStore(),
    private val stremioAdapter: StremioAddonSourceAdapterContract,
    private val nuvioAdapter: NuvioPluginSourceAdapterContract,
    private val cloudStreamAdapter: CloudStreamSourceAdapterContract,
    capabilities: SourcesHubCapabilities = SourcesHubCapabilities(
        stremioAddons = stremioAdapter.isSupported,
        nuvioPlugins = nuvioAdapter.isSupported,
        cloudStream = cloudStreamAdapter.isSupported,
    ),
) {
    private val _uiState = MutableStateFlow(
        SourcesHubUiState(
            capabilities = capabilities,
            dismissedDefaultIds = recommendedStateStore.getState().dismissedDefaultIds,
        ),
    )
    val uiState: StateFlow<SourcesHubUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    /**
     * Explicit observation binding. Call from UI when the screen is active.
     * Does not trigger catalog/network refresh or source installation.
     */
    fun startObserving(scope: CoroutineScope) {
        if (observeJob?.isActive == true) return
        observeJob = scope.launch {
            launch {
                stremioAdapter.observeUiState().collectLatest { addonsState ->
                    _uiState.update { state ->
                        state.copy(installed = state.installed.copy(addons = addonsState.addons))
                    }
                }
            }
            launch {
                nuvioAdapter.observeUiState().collectLatest { pluginState ->
                    _uiState.update { state ->
                        state.copy(
                            installed = state.installed.copy(
                                pluginRepositories = pluginState.repositories,
                                pluginScrapers = pluginState.scrapers,
                            ),
                        )
                    }
                }
            }
            launch {
                cloudStreamAdapter.observeUiState().collectLatest { cloudState ->
                    _uiState.update { state ->
                        state.copy(
                            installed = state.installed.copy(
                                cloudStreamRepositories = cloudState.repositories,
                                cloudStreamPlugins = cloudState.plugins,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun stopObserving() {
        observeJob?.cancel()
        observeJob = null
    }

    fun syncInstalledStates() {
        _uiState.update { state ->
            state.copy(
                installed = state.installed.copy(
                    addons = stremioAdapter.observeUiState().value.addons,
                    pluginRepositories = nuvioAdapter.observeUiState().value.repositories,
                    pluginScrapers = nuvioAdapter.observeUiState().value.scrapers,
                    cloudStreamRepositories = cloudStreamAdapter.observeUiState().value.repositories,
                    cloudStreamPlugins = cloudStreamAdapter.observeUiState().value.plugins,
                ),
                dismissedDefaultIds = recommendedStateStore.getState().dismissedDefaultIds,
            )
        }
    }

    /**
     * Explicit local/catalog load. No remote fetch.
     */
    suspend fun loadBundledCatalog() {
        if (_uiState.value.catalog.isLoadingBundled) return
        _uiState.update { it.copy(catalog = it.catalog.copy(isLoadingBundled = true, error = null)) }
        val result = catalogRepository.loadCatalogForDisplay()
        _uiState.update { state ->
            result.fold(
                onSuccess = { snapshot ->
                    state.copy(
                        catalog = state.catalog.copy(
                            snapshot = snapshot,
                            isLoadingBundled = false,
                            error = null,
                        ),
                        dismissedDefaultIds = recommendedStateStore.getState().dismissedDefaultIds,
                    )
                },
                onFailure = { error ->
                    state.copy(
                        catalog = state.catalog.copy(
                            isLoadingBundled = false,
                            error = normalizeCatalogError(error),
                        ),
                    )
                },
            )
        }
    }

    /**
     * Explicit remote refresh only. Never called from init.
     */
    suspend fun refreshCatalog() {
        if (_uiState.value.catalog.isRefreshingRemote) return
        _uiState.update { it.copy(catalog = it.catalog.copy(isRefreshingRemote = true, error = null)) }
        val result = catalogRepository.refreshRemoteCatalog(force = true)
        _uiState.update { state ->
            result.fold(
                onSuccess = { snapshot ->
                    if (snapshot == null) {
                        state.copy(catalog = state.catalog.copy(isRefreshingRemote = false))
                    } else {
                        state.copy(
                            catalog = state.catalog.copy(
                                snapshot = snapshot,
                                isRefreshingRemote = false,
                                error = null,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    state.copy(
                        catalog = state.catalog.copy(
                            isRefreshingRemote = false,
                            error = normalizeCatalogError(error),
                        ),
                    )
                },
            )
        }
    }

    fun dismissRecommendation(sourceId: String) {
        val updated = recommendedStateStore.dismiss(sourceId)
        _uiState.update {
            it.copy(
                dismissedDefaultIds = updated.dismissedDefaultIds,
                // Dismissal is safely reversible via restoreRecommendation, so offer Undo.
                lastDismissedRecommendationId = sourceId.trim().takeIf { id -> id.isNotEmpty() },
            )
        }
    }

    fun restoreRecommendation(sourceId: String) {
        val updated = recommendedStateStore.restore(sourceId)
        _uiState.update { state ->
            state.copy(
                dismissedDefaultIds = updated.dismissedDefaultIds,
                lastDismissedRecommendationId = state.lastDismissedRecommendationId
                    ?.takeUnless { it == sourceId.trim() },
            )
        }
    }

    /** Drops the transient Undo offer (e.g. after its timeout). The dismissal itself stays. */
    fun clearDismissUndo() {
        _uiState.update { it.copy(lastDismissedRecommendationId = null) }
    }

    suspend fun installCatalogEntry(entry: SourceCatalogEntry): SourceActionResult {
        val manifestUrl = entry.manifestUrl?.trim().orEmpty()
        if (manifestUrl.isEmpty()) {
            return recordResult(
                SourceActionResult.Failure(
                    NormalizedSourceError(
                        code = "invalid_manifest_url",
                        message = "Catalog entry is missing a manifest URL",
                        ecosystem = ecosystemForKind(entry.kind),
                    ),
                ),
            )
        }
        return when (entry.kind) {
            SourceCatalogKinds.STREMIO_ADDON -> recordResult(stremioAdapter.addByUrl(manifestUrl))
            SourceCatalogKinds.NUVIO_PLUGIN_REPO -> recordResult(nuvioAdapter.addRepositoryByUrl(manifestUrl))
            SourceCatalogKinds.CLOUDSTREAM_REPO -> recordResult(cloudStreamAdapter.addRepositoryByUrl(manifestUrl))
            else -> recordResult(
                SourceActionResult.Failure(
                    NormalizedSourceError(
                        code = "unsupported_kind",
                        message = "Catalog entry type is not supported",
                        ecosystem = null,
                    ),
                ),
            )
        }
    }

    suspend fun addUrl(url: String, ecosystem: SourceEcosystem): SourceActionResult {
        val result = when (ecosystem) {
            SourceEcosystem.STREMIO_ADDON -> stremioAdapter.addByUrl(url)
            SourceEcosystem.NUVIO_PLUGIN -> nuvioAdapter.addRepositoryByUrl(url)
            SourceEcosystem.CLOUDSTREAM -> cloudStreamAdapter.addRepositoryByUrl(url)
        }
        return recordResult(result)
    }

    fun refreshSource(ecosystem: SourceEcosystem, identifier: String): SourceActionResult {
        val result = when (ecosystem) {
            SourceEcosystem.STREMIO_ADDON -> stremioAdapter.refresh(identifier)
            SourceEcosystem.NUVIO_PLUGIN -> nuvioAdapter.refreshRepository(identifier)
            SourceEcosystem.CLOUDSTREAM -> cloudStreamAdapter.refreshRepository(identifier)
        }
        return recordResult(result)
    }

    fun removeSource(ecosystem: SourceEcosystem, identifier: String): SourceActionResult {
        val result = when (ecosystem) {
            SourceEcosystem.STREMIO_ADDON -> stremioAdapter.remove(identifier)
            SourceEcosystem.NUVIO_PLUGIN -> nuvioAdapter.removeRepository(identifier)
            SourceEcosystem.CLOUDSTREAM -> cloudStreamAdapter.removeRepository(identifier)
        }
        return recordResult(result)
    }

    fun setSourceEnabled(
        ecosystem: SourceEcosystem,
        identifier: String,
        enabled: Boolean,
    ): SourceActionResult {
        val result = when (ecosystem) {
            SourceEcosystem.STREMIO_ADDON -> stremioAdapter.setEnabled(identifier, enabled)
            SourceEcosystem.NUVIO_PLUGIN -> nuvioAdapter.setScraperEnabled(identifier, enabled)
            SourceEcosystem.CLOUDSTREAM -> cloudStreamAdapter.setPluginEnabled(identifier, enabled)
        }
        return recordResult(result)
    }

    fun reorderSource(ecosystem: SourceEcosystem, fromIndex: Int, toIndex: Int): SourceActionResult {
        val result = when (ecosystem) {
            SourceEcosystem.STREMIO_ADDON -> stremioAdapter.reorder(fromIndex, toIndex)
            SourceEcosystem.NUVIO_PLUGIN -> nuvioAdapter.reorder(fromIndex, toIndex)
            SourceEcosystem.CLOUDSTREAM -> cloudStreamAdapter.reorder(fromIndex, toIndex)
        }
        return recordResult(result)
    }

    fun removeCloudStreamPlugin(pluginId: String): SourceActionResult {
        return recordResult(cloudStreamAdapter.removePlugin(pluginId))
    }

    fun clearActionFeedback() {
        _uiState.update { it.copy(lastActionMessage = null, lastActionError = null) }
    }

    private fun recordResult(result: SourceActionResult): SourceActionResult {
        _uiState.update { state ->
            when (result) {
                is SourceActionResult.Success -> state.copy(
                    lastActionMessage = result.message,
                    lastActionError = null,
                )
                is SourceActionResult.Failure -> state.copy(
                    lastActionMessage = null,
                    lastActionError = result.error,
                )
            }
        }
        return result
    }

    private fun normalizeCatalogError(error: Throwable): NormalizedSourceError {
        return NormalizedSourceError(
            code = "catalog_load_failed",
            message = error.message?.takeIf { it.isNotBlank() } ?: "Failed to load sources catalog",
            ecosystem = null,
        )
    }

    private fun ecosystemForKind(kind: String): SourceEcosystem? = when (kind) {
        SourceCatalogKinds.STREMIO_ADDON -> SourceEcosystem.STREMIO_ADDON
        SourceCatalogKinds.NUVIO_PLUGIN_REPO -> SourceEcosystem.NUVIO_PLUGIN
        SourceCatalogKinds.CLOUDSTREAM_REPO -> SourceEcosystem.CLOUDSTREAM
        else -> null
    }
}
