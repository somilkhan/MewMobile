package com.nuvio.app.features.sources

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.core.ui.SurfaceEdge
import com.nuvio.app.core.ui.nuvio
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.action_cancel
import nuvio.composeapp.generated.resources.sources_hub_action_failed
import nuvio.composeapp.generated.resources.sources_hub_add
import nuvio.composeapp.generated.resources.sources_hub_add_addon
import nuvio.composeapp.generated.resources.sources_hub_add_cloudstream_repo
import nuvio.composeapp.generated.resources.sources_hub_add_plugin_repo
import nuvio.composeapp.generated.resources.sources_hub_add_url_hint
import nuvio.composeapp.generated.resources.sources_hub_add_url_label
import nuvio.composeapp.generated.resources.sources_hub_clear_search_filter
import nuvio.composeapp.generated.resources.sources_hub_disable
import nuvio.composeapp.generated.resources.sources_hub_discover_note
import nuvio.composeapp.generated.resources.sources_hub_dismiss
import nuvio.composeapp.generated.resources.sources_hub_empty_hint
import nuvio.composeapp.generated.resources.sources_hub_enable
import nuvio.composeapp.generated.resources.sources_hub_filter_all
import nuvio.composeapp.generated.resources.sources_hub_filter_available
import nuvio.composeapp.generated.resources.sources_hub_filter_installed
import nuvio.composeapp.generated.resources.sources_hub_filter_needs_attention
import nuvio.composeapp.generated.resources.sources_hub_hidden_recommendations
import nuvio.composeapp.generated.resources.sources_hub_install
import nuvio.composeapp.generated.resources.sources_hub_install_confirm_body
import nuvio.composeapp.generated.resources.sources_hub_install_confirm_title
import nuvio.composeapp.generated.resources.sources_hub_installed
import nuvio.composeapp.generated.resources.sources_hub_last_checked
import nuvio.composeapp.generated.resources.sources_hub_more
import nuvio.composeapp.generated.resources.sources_hub_never_checked
import nuvio.composeapp.generated.resources.sources_hub_no_results
import nuvio.composeapp.generated.resources.sources_hub_no_sources
import nuvio.composeapp.generated.resources.sources_hub_not_supported_desc
import nuvio.composeapp.generated.resources.sources_hub_not_supported_title
import nuvio.composeapp.generated.resources.sources_hub_nothing_needs_attention
import nuvio.composeapp.generated.resources.sources_hub_open_details
import nuvio.composeapp.generated.resources.sources_hub_recommendation_hidden
import nuvio.composeapp.generated.resources.sources_hub_refresh
import nuvio.composeapp.generated.resources.sources_hub_refresh_catalog
import nuvio.composeapp.generated.resources.sources_hub_remove
import nuvio.composeapp.generated.resources.sources_hub_remove_confirm_body
import nuvio.composeapp.generated.resources.sources_hub_remove_confirm_title
import nuvio.composeapp.generated.resources.sources_hub_restore
import nuvio.composeapp.generated.resources.sources_hub_search
import nuvio.composeapp.generated.resources.sources_hub_section_addons
import nuvio.composeapp.generated.resources.sources_hub_section_cloudstream
import nuvio.composeapp.generated.resources.sources_hub_section_plugins
import nuvio.composeapp.generated.resources.sources_hub_section_recommended
import nuvio.composeapp.generated.resources.sources_hub_status_available
import nuvio.composeapp.generated.resources.sources_hub_status_checking
import nuvio.composeapp.generated.resources.sources_hub_status_couldnt_check
import nuvio.composeapp.generated.resources.sources_hub_status_disabled
import nuvio.composeapp.generated.resources.sources_hub_status_enabled
import nuvio.composeapp.generated.resources.sources_hub_status_error
import nuvio.composeapp.generated.resources.sources_hub_status_needs_refresh
import nuvio.composeapp.generated.resources.sources_hub_undo
import nuvio.composeapp.generated.resources.sources_hub_unknown_type
import nuvio.composeapp.generated.resources.sources_hub_url_required
import nuvio.composeapp.generated.resources.sources_hub_what_to_try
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    var filterName by rememberSaveable { mutableStateOf(SourceListFilter.ALL.name) }
    val filter = runCatching { SourceListFilter.valueOf(filterName) }.getOrDefault(SourceListFilter.ALL)
    var urlInput by rememberSaveable { mutableStateOf("") }
    var localNotice by remember { mutableStateOf<String?>(null) }
    val nowEpochMs = Clock.System.now().toEpochMilliseconds()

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
    // Dismissal stays restorable from Hidden recommendations; only the Undo banner expires.
    LaunchedEffect(uiState.lastDismissedRecommendationId) {
        if (uiState.lastDismissedRecommendationId != null) {
            delay(sourcesUndoBannerMillis)
            viewModel.clearDismissUndo()
        }
    }

    val actionFailedText = stringResource(Res.string.sources_hub_action_failed)
    val urlRequiredText = stringResource(Res.string.sources_hub_url_required)
    val notice = localNotice ?: uiState.lastActionMessage ?: uiState.lastActionError?.let {
        "$actionFailedText: ${it.message}"
    }
    val onClearFilters: () -> Unit = {
        searchQuery = ""
        filterName = SourceListFilter.ALL.name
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
                    if (uiState.lastActionError != null) {
                        Text(
                            text = stringResource(Res.string.sources_hub_what_to_try),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    TextButton(onClick = {
                        localNotice = null
                        viewModel.clearActionFeedback()
                    }) { Text("OK") }
                }
            }
        }

        uiState.lastDismissedRecommendationId?.let { dismissedId ->
            SettingsSection(title = "", isTablet = isTablet) {
                SettingsGroup(isTablet = isTablet) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.sources_hub_recommendation_hidden),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { viewModel.clearDismissUndo() }) { Text("OK") }
                            TextButton(onClick = { viewModel.restoreRecommendation(dismissedId) }) {
                                Text(stringResource(Res.string.sources_hub_undo))
                            }
                        }
                    }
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
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HubFilterChip(
                        selected = filter == SourceListFilter.ALL,
                        label = stringResource(Res.string.sources_hub_filter_all),
                        onClick = { filterName = SourceListFilter.ALL.name },
                    )
                    HubFilterChip(
                        selected = filter == SourceListFilter.INSTALLED,
                        label = stringResource(Res.string.sources_hub_filter_installed),
                        onClick = { filterName = SourceListFilter.INSTALLED.name },
                    )
                    HubFilterChip(
                        selected = filter == SourceListFilter.AVAILABLE,
                        label = stringResource(Res.string.sources_hub_filter_available),
                        onClick = { filterName = SourceListFilter.AVAILABLE.name },
                    )
                    HubFilterChip(
                        selected = filter == SourceListFilter.NEEDS_ATTENTION,
                        label = stringResource(Res.string.sources_hub_filter_needs_attention),
                        onClick = { filterName = SourceListFilter.NEEDS_ATTENTION.name },
                    )
                }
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
            filter = filter,
            onRefresh = { scope.launch { viewModel.refreshCatalog() } },
            onInstall = { entry -> scope.launch { viewModel.installCatalogEntry(entry) } },
            onDismiss = { viewModel.dismissRecommendation(it) },
            onRestore = { viewModel.restoreRecommendation(it) },
            onClearFilters = onClearFilters,
        )

        if (filter != SourceListFilter.AVAILABLE) {
            AddonsSection(
                isTablet = isTablet,
                uiState = uiState,
                searchQuery = searchQuery,
                filter = filter,
                onRefresh = { viewModel.refreshSource(SourceEcosystem.STREMIO_ADDON, it) },
                onRemove = { viewModel.removeSource(SourceEcosystem.STREMIO_ADDON, it) },
                onToggle = { url, enabled -> viewModel.setSourceEnabled(SourceEcosystem.STREMIO_ADDON, url, enabled) },
                onClearFilters = onClearFilters,
            )

            PluginReposSection(
                isTablet = isTablet,
                uiState = uiState,
                searchQuery = searchQuery,
                filter = filter,
                nowEpochMs = nowEpochMs,
                onRefresh = { viewModel.refreshSource(SourceEcosystem.NUVIO_PLUGIN, it) },
                onRemove = { viewModel.removeSource(SourceEcosystem.NUVIO_PLUGIN, it) },
                onToggleScraper = { id, enabled -> viewModel.setSourceEnabled(SourceEcosystem.NUVIO_PLUGIN, id, enabled) },
                onClearFilters = onClearFilters,
            )

            CloudStreamSection(
                isTablet = isTablet,
                uiState = uiState,
                searchQuery = searchQuery,
                filter = filter,
                onRefreshRepo = { viewModel.refreshSource(SourceEcosystem.CLOUDSTREAM, it) },
                onRemoveRepo = { viewModel.removeSource(SourceEcosystem.CLOUDSTREAM, it) },
                onTogglePlugin = { id, enabled -> viewModel.setSourceEnabled(SourceEcosystem.CLOUDSTREAM, id, enabled) },
                onRemovePlugin = { viewModel.removeCloudStreamPlugin(it) },
                onOpenRepository = onOpenCloudStreamRepository,
                onOpenPlugin = onOpenCloudStreamPlugin,
                onClearFilters = onClearFilters,
            )
        }
    }
}

private const val sourcesUndoBannerMillis = 8_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HubFilterChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

/** Plain status badge: text conveys the state, color only reinforces it. */
@Composable
private fun StatusBadge(info: SourceStatusInfo) {
    val (label, isAttention) = when (info.status) {
        SourceStatus.ENABLED -> stringResource(Res.string.sources_hub_status_enabled) to false
        SourceStatus.DISABLED -> stringResource(Res.string.sources_hub_status_disabled) to false
        SourceStatus.NEEDS_REFRESH -> stringResource(Res.string.sources_hub_status_needs_refresh) to true
        SourceStatus.COULDNT_CHECK -> stringResource(Res.string.sources_hub_status_couldnt_check) to true
        SourceStatus.ERROR -> stringResource(Res.string.sources_hub_status_error) to true
        SourceStatus.CHECKING -> stringResource(Res.string.sources_hub_status_checking) to false
        SourceStatus.INSTALLED -> stringResource(Res.string.sources_hub_installed) to false
        SourceStatus.AVAILABLE -> stringResource(Res.string.sources_hub_status_available) to false
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (isAttention) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun StatusReason(info: SourceStatusInfo) {
    val reason = info.reason?.takeIf { it.isNotBlank() }
        ?: if (info.status.needsAttention) stringResource(Res.string.sources_hub_what_to_try) else null
    if (reason != null) {
        Text(
            text = reason,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LastCheckedLine(info: SourceStatusInfo) {
    val lastChecked = info.lastCheckedEpochMs
    val text = when {
        lastChecked != null ->
            "${stringResource(Res.string.sources_hub_last_checked)}: ${formatSourceCheckedAt(lastChecked)}"
        info.status == SourceStatus.COULDNT_CHECK ->
            "${stringResource(Res.string.sources_hub_last_checked)}: ${stringResource(Res.string.sources_hub_never_checked)}"
        else -> null
    }
    if (text != null) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SourcesConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = tokens.components.dialogMaxWidth),
            shape = tokens.shapes.dialog,
            color = tokens.colors.surfaceDialog,
            border = BorderStroke(tokens.borders.thin, SurfaceEdge),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
                    TextButton(onClick = onConfirm) { Text(confirmLabel) }
                }
            }
        }
    }
}

/** Secondary actions live behind "More" so the default row stays uncluttered. */
@Composable
private fun MoreToggle(expanded: Boolean, onToggle: () -> Unit) {
    TextButton(onClick = onToggle) { Text(stringResource(Res.string.sources_hub_more)) }
}

@Composable
private fun RecommendedSection(
    isTablet: Boolean,
    uiState: SourcesHubUiState,
    searchQuery: String,
    filter: SourceListFilter,
    onRefresh: () -> Unit,
    onInstall: (SourceCatalogEntry) -> Unit,
    onDismiss: (String) -> Unit,
    onRestore: (String) -> Unit,
    onClearFilters: () -> Unit,
) {
    val q = searchQuery.trim().lowercase()
    val entries = uiState.visibleCatalogEntries.filter { entry ->
        val info = catalogStatusInfo(entry, isCatalogEntryInstalled(entry, uiState.installed))
        matchesCatalogFilter(info.status, filter) &&
            (q.isEmpty() || entry.name.lowercase().contains(q) || entry.description.lowercase().contains(q) ||
                (entry.manifestUrl?.lowercase()?.contains(q) == true))
    }
    if (filter == SourceListFilter.NEEDS_ATTENTION && entries.isEmpty()) return
    val hiddenEntries = uiState.catalog.entries.filter { it.id in uiState.dismissedDefaultIds }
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
            val lastChecked = uiState.catalog.snapshot?.fetchedAtMillis?.takeIf { it > 0L }
            Text(
                text = stringResource(Res.string.sources_hub_last_checked) + ": " +
                    (lastChecked?.let { formatSourceCheckedAt(it) } ?: stringResource(Res.string.sources_hub_never_checked)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            if (entries.isEmpty()) {
                EmptyOrNoResults(searchQuery = searchQuery, filter = filter, onClearFilters = onClearFilters)
                if (uiState.catalog.error != null) {
                    Text(
                        text = "${stringResource(Res.string.sources_hub_status_error)}: ${uiState.catalog.error?.message.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Text(
                        text = stringResource(Res.string.sources_hub_what_to_try),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            } else {
                entries.forEach { entry ->
                    val installed = isCatalogEntryInstalled(entry, uiState.installed)
                    CatalogEntryRow(
                        entry = entry,
                        info = catalogStatusInfo(entry, installed),
                        onInstall = { onInstall(entry) },
                        onDismiss = { onDismiss(entry.id) },
                    )
                }
            }
            if (hiddenEntries.isNotEmpty() && filter != SourceListFilter.INSTALLED && filter != SourceListFilter.NEEDS_ATTENTION) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.sources_hub_hidden_recommendations),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                hiddenEntries.forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = entry.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onRestore(entry.id) }) {
                            Text(stringResource(Res.string.sources_hub_restore))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogEntryRow(
    entry: SourceCatalogEntry,
    info: SourceStatusInfo,
    onInstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showMore by remember(entry.id) { mutableStateOf(false) }
    var showInstallConfirm by remember(entry.id) { mutableStateOf(false) }
    val installed = info.status == SourceStatus.INSTALLED
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(text = entry.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            StatusBadge(info)
        }
        val host = sourceUrlHost(entry.manifestUrl)
        val provenance = catalogProvenanceLabel(entry)
        val meta = listOf(
            entry.kindLabel(),
            provenance.takeIf { it.isNotBlank() && !it.equals(host, ignoreCase = true) },
            host.takeIf { it.isNotBlank() },
        ).filterNotNull().joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(text = meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (entry.description.isNotBlank()) {
            Text(text = entry.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StatusReason(info)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { showInstallConfirm = true }, enabled = !installed && info.status != SourceStatus.ERROR) {
                Text(if (installed) stringResource(Res.string.sources_hub_installed) else stringResource(Res.string.sources_hub_install))
            }
            if (entry.defaultSeed) {
                MoreToggle(expanded = showMore, onToggle = { showMore = !showMore })
            }
        }
        if (showMore && entry.defaultSeed) {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.sources_hub_dismiss)) }
        }
    }
    if (showInstallConfirm) {
        SourcesConfirmDialog(
            title = stringResource(Res.string.sources_hub_install_confirm_title),
            body = stringResource(Res.string.sources_hub_install_confirm_body),
            confirmLabel = stringResource(Res.string.sources_hub_install),
            onConfirm = {
                showInstallConfirm = false
                onInstall()
            },
            onDismiss = { showInstallConfirm = false },
        )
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
    filter: SourceListFilter,
    onRefresh: (String) -> Unit,
    onRemove: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onClearFilters: () -> Unit,
) {
    SettingsSection(title = stringResource(Res.string.sources_hub_section_addons), isTablet = isTablet) {
        SettingsGroup(isTablet = isTablet) {
            if (!uiState.capabilities.stremioAddons) {
                UnsupportedSection()
                return@SettingsGroup
            }
            val q = searchQuery.trim().lowercase()
            val items = uiState.installed.addons.filter { addon ->
                matchesInstalledFilter(addonStatusInfo(addon).status, filter) &&
                    (q.isEmpty() || addon.displayTitle.lowercase().contains(q) || addon.manifestUrl.lowercase().contains(q))
            }
            if (items.isEmpty()) {
                EmptyOrNoResults(searchQuery = searchQuery, filter = filter, onClearFilters = onClearFilters)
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
    val info = addonStatusInfo(addon)
    var showMore by remember(addon.manifestUrl) { mutableStateOf(false) }
    var showRemoveConfirm by remember(addon.manifestUrl) { mutableStateOf(false) }
    val addonUrl = addon.manifest?.transportUrl ?: addon.manifestUrl
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(text = addon.displayTitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            StatusBadge(info)
        }
        Text(text = addonUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        StatusReason(info)
        LastCheckedLine(info)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onToggle(addon.manifestUrl, !addon.enabled) }) {
                Text(if (addon.enabled) stringResource(Res.string.sources_hub_disable) else stringResource(Res.string.sources_hub_enable))
            }
            TextButton(onClick = { onRefresh(addon.manifestUrl) }) { Text(stringResource(Res.string.sources_hub_refresh)) }
            MoreToggle(expanded = showMore, onToggle = { showMore = !showMore })
        }
        if (showMore) {
            TextButton(onClick = { showRemoveConfirm = true }) { Text(stringResource(Res.string.sources_hub_remove)) }
        }
    }
    if (showRemoveConfirm) {
        SourcesConfirmDialog(
            title = stringResource(Res.string.sources_hub_remove_confirm_title),
            body = stringResource(Res.string.sources_hub_remove_confirm_body),
            confirmLabel = stringResource(Res.string.sources_hub_remove),
            onConfirm = {
                showRemoveConfirm = false
                onRemove(addon.manifestUrl)
            },
            onDismiss = { showRemoveConfirm = false },
        )
    }
}

@Composable
private fun PluginReposSection(
    isTablet: Boolean,
    uiState: SourcesHubUiState,
    searchQuery: String,
    filter: SourceListFilter,
    nowEpochMs: Long,
    onRefresh: (String) -> Unit,
    onRemove: (String) -> Unit,
    onToggleScraper: (String, Boolean) -> Unit,
    onClearFilters: () -> Unit,
) {
    SettingsSection(title = stringResource(Res.string.sources_hub_section_plugins), isTablet = isTablet) {
        SettingsGroup(isTablet = isTablet) {
            if (!uiState.capabilities.nuvioPlugins) {
                UnsupportedSection()
                return@SettingsGroup
            }
            val q = searchQuery.trim().lowercase()
            val repos = uiState.installed.pluginRepositories.filter { repo ->
                val repoScrapers = uiState.installed.pluginScrapers.filter { it.repositoryUrl == repo.manifestUrl }
                val repoInfo = pluginRepoStatusInfo(repo, repoScrapers, nowEpochMs)
                matchesInstalledFilter(repoInfo.status, filter) &&
                    (q.isEmpty() || repo.name.lowercase().contains(q) || repo.manifestUrl.lowercase().contains(q) ||
                        repoScrapers.any { it.name.lowercase().contains(q) })
            }
            if (repos.isEmpty()) {
                EmptyOrNoResults(searchQuery = searchQuery, filter = filter, onClearFilters = onClearFilters)
            } else {
                repos.forEach { repo ->
                    PluginRepoRow(
                        repo = repo,
                        scrapers = uiState.installed.pluginScrapers.filter { it.repositoryUrl == repo.manifestUrl },
                        info = pluginRepoStatusInfo(repo, uiState.installed.pluginScrapers.filter { it.repositoryUrl == repo.manifestUrl }, nowEpochMs),
                        onRefresh = onRefresh,
                        onRemove = onRemove,
                        onToggleScraper = onToggleScraper,
                        searchQuery = q,
                        filter = filter,
                    )
                }
            }
        }
    }
}

@Composable
private fun PluginRepoRow(
    repo: PluginRepositoryItem,
    scrapers: List<PluginScraper>,
    info: SourceStatusInfo,
    onRefresh: (String) -> Unit,
    onRemove: (String) -> Unit,
    onToggleScraper: (String, Boolean) -> Unit,
    searchQuery: String,
    filter: SourceListFilter,
) {
    var showMore by remember(repo.manifestUrl) { mutableStateOf(false) }
    var showRemoveConfirm by remember(repo.manifestUrl) { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(text = repo.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            StatusBadge(info)
        }
        Text(text = repo.manifestUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        StatusReason(info)
        LastCheckedLine(info)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onRefresh(repo.manifestUrl) }) { Text(stringResource(Res.string.sources_hub_refresh)) }
            MoreToggle(expanded = showMore, onToggle = { showMore = !showMore })
        }
        if (showMore) {
            TextButton(onClick = { showRemoveConfirm = true }) { Text(stringResource(Res.string.sources_hub_remove)) }
        }
        val visibleScrapers = scrapers.filter { scraper ->
            matchesInstalledFilter(scraperStatusInfo(scraper).status, filter) &&
                (searchQuery.isEmpty() || scraper.name.lowercase().contains(searchQuery) || repo.name.lowercase().contains(searchQuery))
        }
        visibleScrapers.forEach { scraper ->
            val scraperInfo = scraperStatusInfo(scraper)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = scraper.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    StatusBadge(scraperInfo)
                    StatusReason(scraperInfo)
                }
                TextButton(onClick = { onToggleScraper(scraper.id, !scraper.enabled) }) {
                    Text(if (scraper.enabled) stringResource(Res.string.sources_hub_disable) else stringResource(Res.string.sources_hub_enable))
                }
            }
        }
    }
    if (showRemoveConfirm) {
        SourcesConfirmDialog(
            title = stringResource(Res.string.sources_hub_remove_confirm_title),
            body = stringResource(Res.string.sources_hub_remove_confirm_body),
            confirmLabel = stringResource(Res.string.sources_hub_remove),
            onConfirm = {
                showRemoveConfirm = false
                onRemove(repo.manifestUrl)
            },
            onDismiss = { showRemoveConfirm = false },
        )
    }
}

@Composable
private fun CloudStreamSection(
    isTablet: Boolean,
    uiState: SourcesHubUiState,
    searchQuery: String,
    filter: SourceListFilter,
    onRefreshRepo: (String) -> Unit,
    onRemoveRepo: (String) -> Unit,
    onTogglePlugin: (String, Boolean) -> Unit,
    onRemovePlugin: (String) -> Unit,
    onOpenRepository: (String) -> Unit,
    onOpenPlugin: (String) -> Unit,
    onClearFilters: () -> Unit,
) {
    SettingsSection(title = stringResource(Res.string.sources_hub_section_cloudstream), isTablet = isTablet) {
        SettingsGroup(isTablet = isTablet) {
            if (!uiState.capabilities.cloudStream) {
                UnsupportedSection()
                return@SettingsGroup
            }
            val q = searchQuery.trim().lowercase()
            val repos = uiState.installed.cloudStreamRepositories.filter { repo ->
                matchesInstalledFilter(cloudRepoStatusInfo(repo).status, filter) &&
                    (q.isEmpty() || repo.manifest.name.lowercase().contains(q) || repo.manifest.sourceUrl.lowercase().contains(q))
            }
            val plugins = uiState.installed.cloudStreamPlugins.filter { plugin ->
                matchesInstalledFilter(cloudPluginStatusInfo(plugin).status, filter) &&
                    (q.isEmpty() || plugin.metadata.name.lowercase().contains(q) || plugin.metadata.internalName.lowercase().contains(q))
            }
            if (repos.isEmpty() && plugins.isEmpty()) {
                EmptyOrNoResults(searchQuery = searchQuery, filter = filter, onClearFilters = onClearFilters)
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
    val info = cloudRepoStatusInfo(repo)
    var showMore by remember(repo.manifest.sourceUrl) { mutableStateOf(false) }
    var showRemoveConfirm by remember(repo.manifest.sourceUrl) { mutableStateOf(false) }
    val repoUrl = repo.manifest.sourceUrl
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(text = repo.manifest.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            StatusBadge(info)
        }
        Text(text = repoUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        StatusReason(info)
        LastCheckedLine(info)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onOpen(repoUrl) }) { Text(stringResource(Res.string.sources_hub_open_details)) }
            TextButton(onClick = { onRefresh(repoUrl) }) { Text(stringResource(Res.string.sources_hub_refresh)) }
            MoreToggle(expanded = showMore, onToggle = { showMore = !showMore })
        }
        if (showMore) {
            TextButton(onClick = { showRemoveConfirm = true }) { Text(stringResource(Res.string.sources_hub_remove)) }
        }
    }
    if (showRemoveConfirm) {
        SourcesConfirmDialog(
            title = stringResource(Res.string.sources_hub_remove_confirm_title),
            body = stringResource(Res.string.sources_hub_remove_confirm_body),
            confirmLabel = stringResource(Res.string.sources_hub_remove),
            onConfirm = {
                showRemoveConfirm = false
                onRemove(repoUrl)
            },
            onDismiss = { showRemoveConfirm = false },
        )
    }
}

@Composable
private fun CloudStreamPluginRow(
    plugin: CloudStreamPluginItem,
    onToggle: (String, Boolean) -> Unit,
    onRemove: (String) -> Unit,
    onOpen: (String) -> Unit,
) {
    val info = cloudPluginStatusInfo(plugin)
    var showMore by remember(plugin.metadata.id.value) { mutableStateOf(false) }
    var showRemoveConfirm by remember(plugin.metadata.id.value) { mutableStateOf(false) }
    val pluginId = plugin.metadata.id.value
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(text = plugin.metadata.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            StatusBadge(info)
        }
        Text(text = plugin.metadata.internalName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        StatusReason(info)
        LastCheckedLine(info)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onToggle(pluginId, !plugin.enabled) }) {
                Text(if (plugin.enabled) stringResource(Res.string.sources_hub_disable) else stringResource(Res.string.sources_hub_enable))
            }
            MoreToggle(expanded = showMore, onToggle = { showMore = !showMore })
        }
        if (showMore) {
            TextButton(onClick = { onOpen(pluginId) }) { Text(stringResource(Res.string.sources_hub_open_details)) }
            TextButton(onClick = { showRemoveConfirm = true }) { Text(stringResource(Res.string.sources_hub_remove)) }
        }
    }
    if (showRemoveConfirm) {
        SourcesConfirmDialog(
            title = stringResource(Res.string.sources_hub_remove_confirm_title),
            body = stringResource(Res.string.sources_hub_remove_confirm_body),
            confirmLabel = stringResource(Res.string.sources_hub_remove),
            onConfirm = {
                showRemoveConfirm = false
                onRemove(pluginId)
            },
            onDismiss = { showRemoveConfirm = false },
        )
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
private fun EmptyOrNoResults(
    searchQuery: String,
    filter: SourceListFilter = SourceListFilter.ALL,
    onClearFilters: (() -> Unit)? = null,
) {
    val hasActiveSearchOrFilter = searchQuery.isNotBlank() || filter != SourceListFilter.ALL
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        when {
            filter == SourceListFilter.NEEDS_ATTENTION && searchQuery.isBlank() -> Text(
                text = stringResource(Res.string.sources_hub_nothing_needs_attention),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            hasActiveSearchOrFilter -> Text(
                text = stringResource(Res.string.sources_hub_no_results),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> {
                Text(
                    text = stringResource(Res.string.sources_hub_no_sources),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(Res.string.sources_hub_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (hasActiveSearchOrFilter && onClearFilters != null) {
            TextButton(onClick = onClearFilters) {
                Text(stringResource(Res.string.sources_hub_clear_search_filter))
            }
        }
    }
}
