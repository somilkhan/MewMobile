package com.nuvio.app.features.sources

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.features.addons.ManagedAddon
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryItem
import com.nuvio.app.features.plugins.PluginRepositoryItem
import com.nuvio.app.features.plugins.PluginScraper
import com.nuvio.app.features.settings.SettingsGroup
import com.nuvio.app.features.settings.SettingsSection
import com.nuvio.app.features.sources.adapters.CloudStreamSourceAdapter
import com.nuvio.app.features.sources.adapters.NuvioPluginSourceAdapter
import com.nuvio.app.features.sources.adapters.StremioAddonSourceAdapter
import com.nuvio.app.features.sources.catalog.SourceCatalogEntry
import com.nuvio.app.features.sources.catalog.SourceCatalogKinds
import com.nuvio.app.features.sources.catalog.SourcesCatalogRepository
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.sources_hub_action_failed
import nuvio.composeapp.generated.resources.sources_hub_add
import nuvio.composeapp.generated.resources.sources_hub_add_addon
import nuvio.composeapp.generated.resources.sources_hub_add_cloudstream_repo
import nuvio.composeapp.generated.resources.sources_hub_add_plugin_repo
import nuvio.composeapp.generated.resources.sources_hub_add_url_hint
import nuvio.composeapp.generated.resources.sources_hub_add_url_label
import nuvio.composeapp.generated.resources.sources_hub_disable
import nuvio.composeapp.generated.resources.sources_hub_discover_note
import nuvio.composeapp.generated.resources.sources_hub_dismiss
import nuvio.composeapp.generated.resources.sources_hub_enable
import nuvio.composeapp.generated.resources.sources_hub_install
import nuvio.composeapp.generated.resources.sources_hub_installed
import nuvio.composeapp.generated.resources.sources_hub_last_checked
import nuvio.composeapp.generated.resources.sources_hub_never_checked
import nuvio.composeapp.generated.resources.sources_hub_no_results
import nuvio.composeapp.generated.resources.sources_hub_no_sources
import nuvio.composeapp.generated.resources.sources_hub_not_supported_desc
import nuvio.composeapp.generated.resources.sources_hub_not_supported_title
import nuvio.composeapp.generated.resources.sources_hub_open_details
import nuvio.composeapp.generated.resources.sources_hub_recommended_empty
import nuvio.composeapp.generated.resources.sources_hub_refresh
import nuvio.composeapp.generated.resources.sources_hub_refresh_catalog
import nuvio.composeapp.generated.resources.sources_hub_remove
import nuvio.composeapp.generated.resources.sources_hub_restore
import nuvio.composeapp.generated.resources.sources_hub_search
import nuvio.composeapp.generated.resources.sources_hub_section_addons
import nuvio.composeapp.generated.resources.sources_hub_section_cloudstream
import nuvio.composeapp.generated.resources.sources_hub_section_plugins
import nuvio.composeapp.generated.resources.sources_hub_section_recommended
import nuvio.composeapp.generated.resources.sources_hub_unknown_type
import nuvio.composeapp.generated.resources.sources_hub_url_required
import org.jetbrains.compose.resources.stringResource

internal fun LazyListScope.sourcesHubSettingsContent(
    isTablet: Boolean,
    onOpenCloudStreamRepository: (String) -> Unit = {},
    onOpenCloudStreamPlugin: (String) -> Unit = {},
) {
    item(key = "sources_hub_root") {
        SourcesHubScreen(
            isTablet = isTablet,
            onOpenCloudStreamRepository = onOpenCloudStreamRepository,
            onOpenCloudStreamPlugin = onOpenCloudStreamPlugin,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourcesHubScreen(
    isTablet: Boolean,
    onOpenCloudStreamRepository: (String) -> Unit,
    onOpenCloudStreamPlugin: (String) -> Unit,
) {
    val catalogRepository = remember { SourcesCatalogRepository() }
    val stremioAdapter = remember { StremioAddonSourceAdapter() }
    val nuvioAdapter = remember { NuvioPluginSourceAdapter(isSupported = AppFeaturePolicy.pluginsEnabled) }
    val cloudStreamAdapter = remember { CloudStreamSourceAdapter() }
    val viewModel = remember(catalogRepository, stremioAdapter, nuvioAdapter, cloudStreamAdapter) {
        SourcesHubViewModel(
            catalogRepository = catalogRepository,
            stremioAdapter = stremioAdapter,
            nuvioAdapter = nuvioAdapter,
            cloudStreamAdapter = cloudStreamAdapter,
            capabilities = SourcesHubCapabilities(
                stremioAddons = stremioAdapter.isSupported,
                nuvioPlugins = nuvioAdapter.isSupported && AppFeaturePolicy.pluginsEnabled,
                cloudStream = cloudStreamAdapter.isSupported && AppFeaturePolicy.pluginsEnabled,
            ),
        )
    }

    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val requestedSection by SourcesHubFocus.requestedSection.collectAsStateWithLifecycle()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var urlInput by rememberSaveable { mutableStateOf("") }
    var localNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.syncInstalledStates()
        viewModel.loadBundledCatalog()
    }
    DisposableEffect(viewModel) {
        viewModel.startObserving(scope)
        onDispose { viewModel.stopObserving() }
    }
    LaunchedEffect(requestedSection) {
        if (requestedSection != null) {
            SourcesHubFocus.clear()
        }
    }

    val actionFailedText = stringResource(Res.string.sources_hub_action_failed)
    val urlRequiredText = stringResource(Res.string.sources_hub_url_required)
    val notice = localNotice ?: uiState.lastActionMessage ?: uiState.lastActionError?.let {
        "$actionFailedText: ${it.message}"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (!notice.isNullOrBlank()) {
            SettingsSection(title = "", isTablet = isTablet) {
                SettingsGroup(isTablet = isTablet) {
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.lastActionError != null || localNotice != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(16.dp),
                    )
                    TextButton(onClick = {
                        localNotice = null
                        viewModel.clearActionFeedback()
                    }) { Text("OK") }
                }
            }
        }

        SettingsSection(title = stringResource(Res.string.sources_hub_search), isTablet = isTablet) {
            SettingsGroup(isTablet = isTablet) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    singleLine = true,
                    label = { Text(stringResource(Res.string.sources_hub_search)) },
                )
            }
        }

        SettingsSection(title = stringResource(Res.string.sources_hub_add), isTablet = isTablet) {
            SettingsGroup(isTablet = isTablet) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    singleLine = true,
                    label = { Text(stringResource(Res.string.sources_hub_add_url_label)) },
                    placeholder = { Text(stringResource(Res.string.sources_hub_add_url_hint)) },
                )
                Text(
                    text = stringResource(Res.string.sources_hub_unknown_type),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (uiState.capabilities.stremioAddons) {
                        TextButton(onClick = {
                            val url = urlInput.trim()
                            if (url.isEmpty()) { localNotice = urlRequiredText; return@TextButton }
                            scope.launch {
                                viewModel.addUrl(url, SourceEcosystem.STREMIO_ADDON)
                                urlInput = ""
                            }
                        }) { Text(stringResource(Res.string.sources_hub_add_addon)) }
                    }
                    if (uiState.capabilities.nuvioPlugins) {
                        TextButton(onClick = {
                            val url = urlInput.trim()
                            if (url.isEmpty()) { localNotice = urlRequiredText; return@TextButton }
                            scope.launch {
                                viewModel.addUrl(url, SourceEcosystem.NUVIO_PLUGIN)
                                urlInput = ""
                            }
                        }) { Text(stringResource(Res.string.sources_hub_add_plugin_repo)) }
                    }
                    if (uiState.capabilities.cloudStream) {
                        TextButton(onClick = {
                            val url = urlInput.trim()
                            if (url.isEmpty()) { localNotice = urlRequiredText; return@TextButton }
                            scope.launch {
                                viewModel.addUrl(url, SourceEcosystem.CLOUDSTREAM)
                                urlInput = ""
                            }
                        }) { Text(stringResource(Res.string.sources_hub_add_cloudstream_repo)) }
                    }
                }
            }
        }

        RecommendedSection(
            isTablet = isTablet,
            uiState = uiState,
            searchQuery = searchQuery,
            onRefresh = { scope.launch { viewModel.refreshCatalog() } },
            onInstall = { entry -> scope.launch { viewModel.installCatalogEntry(entry) } },
            onDismiss = { viewModel.dismissRecommendation(it) },
        )

        AddonsSection(
            isTablet = isTablet,
            uiState = uiState,
            searchQuery = searchQuery,
            onRefresh = { viewModel.refreshSource(SourceEcosystem.STREMIO_ADDON, it) },
            onRemove = { viewModel.removeSource(SourceEcosystem.STREMIO_ADDON, it) },
            onToggle = { url, enabled -> viewModel.setSourceEnabled(SourceEcosystem.STREMIO_ADDON, url, enabled) },
        )

        PluginReposSection(
            isTablet = isTablet,
            uiState = uiState,
            searchQuery = searchQuery,
            onRefresh = { viewModel.refreshSource(SourceEcosystem.NUVIO_PLUGIN, it) },
            onRemove = { viewModel.removeSource(SourceEcosystem.NUVIO_PLUGIN, it) },
            onToggleScraper = { id, enabled -> viewModel.setSourceEnabled(SourceEcosystem.NUVIO_PLUGIN, id, enabled) },
        )

        CloudStreamSection(
            isTablet = isTablet,
            uiState = uiState,
            searchQuery = searchQuery,
            onRefreshRepo = { viewModel.refreshSource(SourceEcosystem.CLOUDSTREAM, it) },
            onRemoveRepo = { viewModel.removeSource(SourceEcosystem.CLOUDSTREAM, it) },
            onTogglePlugin = { id, enabled -> viewModel.setSourceEnabled(SourceEcosystem.CLOUDSTREAM, id, enabled) },
            onRemovePlugin = { viewModel.removeCloudStreamPlugin(it) },
            onOpenRepository = onOpenCloudStreamRepository,
            onOpenPlugin = onOpenCloudStreamPlugin,
        )
    }
}

@Composable
private fun RecommendedSection(
    isTablet: Boolean,
    uiState: SourcesHubUiState,
    searchQuery: String,
    onRefresh: () -> Unit,
    onInstall: (SourceCatalogEntry) -> Unit,
    onDismiss: (String) -> Unit,
) {
    val q = searchQuery.trim().lowercase()
    val entries = uiState.visibleCatalogEntries.filter { entry ->
        q.isEmpty() || entry.name.lowercase().contains(q) || entry.description.lowercase().contains(q)
    }
    SettingsSection(title = stringResource(Res.string.sources_hub_section_recommended), isTablet = isTablet) {
        SettingsGroup(isTablet = isTablet) {
            Text(
                text = stringResource(Res.string.sources_hub_discover_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onRefresh) { Text(stringResource(Res.string.sources_hub_refresh_catalog)) }
            }
            val lastChecked = uiState.catalog.snapshot?.fetchedAtMillis
            Text(
                text = stringResource(Res.string.sources_hub_last_checked) + ": " +
                    (lastChecked?.toString() ?: stringResource(Res.string.sources_hub_never_checked)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            if (entries.isEmpty()) {
                Text(
                    text = stringResource(Res.string.sources_hub_recommended_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                entries.forEach { entry ->
                    val installed = isCatalogEntryInstalled(entry, uiState.installed)
                    CatalogEntryRow(
                        entry = entry,
                        installed = installed,
                        onInstall = { onInstall(entry) },
                        onDismiss = { onDismiss(entry.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogEntryRow(
    entry: SourceCatalogEntry,
    installed: Boolean,
    onInstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(text = entry.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        val meta = listOf(entry.kindLabel(), entry.provenance.maintainer.takeIf { it.isNotBlank() }).filterNotNull().joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(text = meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (entry.description.isNotBlank()) {
            Text(text = entry.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onInstall, enabled = !installed) {
                Text(if (installed) stringResource(Res.string.sources_hub_installed) else stringResource(Res.string.sources_hub_install))
            }
            if (entry.defaultSeed) {
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.sources_hub_dismiss)) }
            }
        }
    }
}

private fun SourceCatalogEntry.kindLabel(): String = when (kind) {
    SourceCatalogKinds.STREMIO_ADDON -> "Addon"
    SourceCatalogKinds.NUVIO_PLUGIN_REPO -> "Plugin repo"
    SourceCatalogKinds.CLOUDSTREAM_REPO -> "Extension repo"
    else -> kind
}

private fun isCatalogEntryInstalled(entry: SourceCatalogEntry, installed: SourcesHubInstalledState): Boolean {
    val url = entry.manifestUrl?.trim()?.trimEnd('/') ?: return false
    return when (entry.kind) {
        SourceCatalogKinds.STREMIO_ADDON -> installed.addons.any { it.manifestUrl.trim().trimEnd('/') == url }
        SourceCatalogKinds.NUVIO_PLUGIN_REPO -> installed.pluginRepositories.any { it.manifestUrl.trim().trimEnd('/') == url }
        SourceCatalogKinds.CLOUDSTREAM_REPO -> installed.cloudStreamRepositories.any {
            it.manifest.sourceUrl.trim().trimEnd('/') == url || it.manifest.name.equals(entry.name, true)
        }
        else -> false
    }
}

@Composable
private fun AddonsSection(
    isTablet: Boolean,
    uiState: SourcesHubUiState,
    searchQuery: String,
    onRefresh: (String) -> Unit,
    onRemove: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
) {
    SettingsSection(title = stringResource(Res.string.sources_hub_section_addons), isTablet = isTablet) {
        SettingsGroup(isTablet = isTablet) {
            if (!uiState.capabilities.stremioAddons) {
                UnsupportedSection()
                return@SettingsGroup
            }
            val q = searchQuery.trim().lowercase()
            val items = uiState.installed.addons.filter { addon ->
                q.isEmpty() || addon.displayTitle.lowercase().contains(q) || addon.manifestUrl.lowercase().contains(q)
            }
            if (items.isEmpty()) {
                EmptyOrNoResults(searchQuery = searchQuery)
            } else {
                items.forEach { addon ->
                    AddonRow(addon = addon, onRefresh = onRefresh, onRemove = onRemove, onToggle = onToggle)
                }
            }
        }
    }
}

@Composable
private fun AddonRow(
    addon: ManagedAddon,
    onRefresh: (String) -> Unit,
    onRemove: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
) {
    val addonUrl = addon.manifest?.transportUrl ?: addon.manifestUrl
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(text = addon.displayTitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(text = addonUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onToggle(addon.manifestUrl, !addon.enabled) }) {
                Text(if (addon.enabled) stringResource(Res.string.sources_hub_disable) else stringResource(Res.string.sources_hub_enable))
            }
            TextButton(onClick = { onRefresh(addon.manifestUrl) }) { Text(stringResource(Res.string.sources_hub_refresh)) }
            TextButton(onClick = { onRemove(addon.manifestUrl) }) { Text(stringResource(Res.string.sources_hub_remove)) }
        }
    }
}

@Composable
private fun PluginReposSection(
    isTablet: Boolean,
    uiState: SourcesHubUiState,
    searchQuery: String,
    onRefresh: (String) -> Unit,
    onRemove: (String) -> Unit,
    onToggleScraper: (String, Boolean) -> Unit,
) {
    SettingsSection(title = stringResource(Res.string.sources_hub_section_plugins), isTablet = isTablet) {
        SettingsGroup(isTablet = isTablet) {
            if (!uiState.capabilities.nuvioPlugins) {
                UnsupportedSection()
                return@SettingsGroup
            }
            val q = searchQuery.trim().lowercase()
            val repos = uiState.installed.pluginRepositories.filter { repo ->
                q.isEmpty() || repo.name.lowercase().contains(q) || repo.manifestUrl.lowercase().contains(q) ||
                    uiState.installed.pluginScrapers.any { it.repositoryUrl == repo.manifestUrl && it.name.lowercase().contains(q) }
            }
            if (repos.isEmpty()) {
                EmptyOrNoResults(searchQuery = searchQuery)
            } else {
                repos.forEach { repo ->
                    PluginRepoRow(repo = repo, scrapers = uiState.installed.pluginScrapers.filter { it.repositoryUrl == repo.manifestUrl }, onRefresh = onRefresh, onRemove = onRemove, onToggleScraper = onToggleScraper, searchQuery = q)
                }
            }
        }
    }
}

@Composable
private fun PluginRepoRow(
    repo: PluginRepositoryItem,
    scrapers: List<PluginScraper>,
    onRefresh: (String) -> Unit,
    onRemove: (String) -> Unit,
    onToggleScraper: (String, Boolean) -> Unit,
    searchQuery: String,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(text = repo.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(text = repo.manifestUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onRefresh(repo.manifestUrl) }) { Text(stringResource(Res.string.sources_hub_refresh)) }
            TextButton(onClick = { onRemove(repo.manifestUrl) }) { Text(stringResource(Res.string.sources_hub_remove)) }
        }
        val visibleScrapers = scrapers.filter { searchQuery.isEmpty() || it.name.lowercase().contains(searchQuery) || repo.name.lowercase().contains(searchQuery) }
        visibleScrapers.forEach { scraper ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = scraper.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                TextButton(onClick = { onToggleScraper(scraper.id, !scraper.enabled) }) {
                    Text(if (scraper.enabled) stringResource(Res.string.sources_hub_disable) else stringResource(Res.string.sources_hub_enable))
                }
            }
        }
    }
}

@Composable
private fun CloudStreamSection(
    isTablet: Boolean,
    uiState: SourcesHubUiState,
    searchQuery: String,
    onRefreshRepo: (String) -> Unit,
    onRemoveRepo: (String) -> Unit,
    onTogglePlugin: (String, Boolean) -> Unit,
    onRemovePlugin: (String) -> Unit,
    onOpenRepository: (String) -> Unit,
    onOpenPlugin: (String) -> Unit,
) {
    SettingsSection(title = stringResource(Res.string.sources_hub_section_cloudstream), isTablet = isTablet) {
        SettingsGroup(isTablet = isTablet) {
            if (!uiState.capabilities.cloudStream) {
                UnsupportedSection()
                return@SettingsGroup
            }
            val q = searchQuery.trim().lowercase()
            val repos = uiState.installed.cloudStreamRepositories.filter { repo ->
                q.isEmpty() || repo.manifest.name.lowercase().contains(q) || repo.manifest.sourceUrl.lowercase().contains(q)
            }
            val plugins = uiState.installed.cloudStreamPlugins.filter { plugin ->
                q.isEmpty() || plugin.metadata.name.lowercase().contains(q) || plugin.metadata.internalName.lowercase().contains(q)
            }
            if (repos.isEmpty() && plugins.isEmpty()) {
                EmptyOrNoResults(searchQuery = searchQuery)
            } else {
                repos.forEach { repo ->
                    CloudStreamRepoRow(repo = repo, onRefresh = onRefreshRepo, onRemove = onRemoveRepo, onOpen = onOpenRepository)
                }
                plugins.forEach { plugin ->
                    CloudStreamPluginRow(plugin = plugin, onToggle = onTogglePlugin, onRemove = onRemovePlugin, onOpen = onOpenPlugin)
                }
            }
        }
    }
}

@Composable
private fun CloudStreamRepoRow(
    repo: CloudStreamRepositoryItem,
    onRefresh: (String) -> Unit,
    onRemove: (String) -> Unit,
    onOpen: (String) -> Unit,
) {
    val repoUrl = repo.manifest.sourceUrl
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(text = repo.manifest.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(text = repoUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onOpen(repoUrl) }) { Text(stringResource(Res.string.sources_hub_open_details)) }
            TextButton(onClick = { onRefresh(repoUrl) }) { Text(stringResource(Res.string.sources_hub_refresh)) }
            TextButton(onClick = { onRemove(repoUrl) }) { Text(stringResource(Res.string.sources_hub_remove)) }
        }
    }
}

@Composable
private fun CloudStreamPluginRow(
    plugin: CloudStreamPluginItem,
    onToggle: (String, Boolean) -> Unit,
    onRemove: (String) -> Unit,
    onOpen: (String) -> Unit,
) {
    val pluginId = plugin.metadata.id.value
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(text = plugin.metadata.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(text = plugin.metadata.internalName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onOpen(pluginId) }) { Text(stringResource(Res.string.sources_hub_open_details)) }
            TextButton(onClick = { onToggle(pluginId, !plugin.enabled) }) {
                Text(if (plugin.enabled) stringResource(Res.string.sources_hub_disable) else stringResource(Res.string.sources_hub_enable))
            }
            TextButton(onClick = { onRemove(pluginId) }) { Text(stringResource(Res.string.sources_hub_remove)) }
        }
    }
}

@Composable
private fun UnsupportedSection() {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text(
            text = stringResource(Res.string.sources_hub_not_supported_title),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(Res.string.sources_hub_not_supported_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EmptyOrNoResults(searchQuery: String) {
    Text(
        text = if (searchQuery.isBlank()) stringResource(Res.string.sources_hub_no_sources) else stringResource(Res.string.sources_hub_no_results),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(16.dp),
    )
}
