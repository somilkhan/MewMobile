package com.nuvio.app.features.sources

import com.nuvio.app.features.addons.ManagedAddon
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryItem
import com.nuvio.app.features.plugins.PluginRepositoryItem
import com.nuvio.app.features.plugins.PluginScraper
import com.nuvio.app.features.sources.catalog.SourceCatalogEntry
import com.nuvio.app.features.sources.catalog.SourcesCatalogSnapshot
import com.nuvio.app.features.sources.catalog.SourcesCatalogSource

enum class SourceEcosystem {
    STREMIO_ADDON,
    NUVIO_PLUGIN,
    CLOUDSTREAM,
}

data class SourcesHubCapabilities(
    val stremioAddons: Boolean = true,
    val nuvioPlugins: Boolean = false,
    val cloudStream: Boolean = false,
)

data class SourcesHubCatalogState(
    val snapshot: SourcesCatalogSnapshot? = null,
    val isLoadingBundled: Boolean = false,
    val isRefreshingRemote: Boolean = false,
    val error: NormalizedSourceError? = null,
) {
    val entries: List<SourceCatalogEntry>
        get() = snapshot?.catalog?.entries.orEmpty()

    val source: SourcesCatalogSource?
        get() = snapshot?.source
}

data class SourcesHubInstalledState(
    val addons: List<ManagedAddon> = emptyList(),
    val pluginRepositories: List<PluginRepositoryItem> = emptyList(),
    val pluginScrapers: List<PluginScraper> = emptyList(),
    val cloudStreamRepositories: List<CloudStreamRepositoryItem> = emptyList(),
    val cloudStreamPlugins: List<CloudStreamPluginItem> = emptyList(),
)

data class SourcesHubUiState(
    val capabilities: SourcesHubCapabilities = SourcesHubCapabilities(),
    val catalog: SourcesHubCatalogState = SourcesHubCatalogState(),
    val installed: SourcesHubInstalledState = SourcesHubInstalledState(),
    val dismissedDefaultIds: Set<String> = emptySet(),
    /** Most recently dismissed recommendation, while its Undo action is still offered. */
    val lastDismissedRecommendationId: String? = null,
    val lastActionMessage: String? = null,
    val lastActionError: NormalizedSourceError? = null,
) {
    val visibleCatalogEntries: List<SourceCatalogEntry>
        get() = catalog.entries.filterNot { it.id in dismissedDefaultIds }

    val visibleRecommendedEntries: List<SourceCatalogEntry>
        get() = visibleCatalogEntries.filter { it.defaultSeed }
}

data class NormalizedSourceError(
    val code: String,
    val message: String,
    val ecosystem: SourceEcosystem? = null,
)

sealed interface SourceActionResult {
    data class Success(
        val message: String? = null,
        val ecosystem: SourceEcosystem? = null,
    ) : SourceActionResult

    data class Failure(
        val error: NormalizedSourceError,
    ) : SourceActionResult
}

enum class CatalogInstallAction {
    INSTALL,
}

data class AddUrlResult(
    val result: SourceActionResult,
    val routedTo: SourceEcosystem? = null,
)
