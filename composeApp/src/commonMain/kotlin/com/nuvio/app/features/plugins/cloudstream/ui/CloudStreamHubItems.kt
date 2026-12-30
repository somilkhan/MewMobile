package com.nuvio.app.features.plugins.cloudstream.ui

// Mew: lazy-list content of the CloudStream hub. The same items are emitted into the
// Home "Browse source" sheet and the Settings > CloudStream LazyColumn.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioInputField
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.cloudstream.CloudStreamPlatformSupport
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryItem
import com.nuvio.app.features.cloudstream.CloudStreamPackageCheck
import com.nuvio.app.features.cloudstream.cloudStreamPackageCheck
import com.nuvio.app.features.home.shouldShowCloudStreamPickerSearch
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubFilter
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubRoute
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubTab
import com.nuvio.app.features.plugins.cloudstream.CloudStreamPluginAction
import com.nuvio.app.features.plugins.cloudstream.CloudStreamPluginState
import com.nuvio.app.features.plugins.cloudstream.CloudStreamStatusFilter
import com.nuvio.app.features.plugins.cloudstream.cloudStreamPendingDiscoveredRepositories
import com.nuvio.app.features.plugins.cloudstream.cloudStreamRepositoryPlugins
import com.nuvio.app.features.plugins.cloudstream.cloudStreamStatusCounts
import com.nuvio.app.features.plugins.cloudstream.filterCloudStreamHubPlugins
import com.nuvio.app.features.plugins.cloudstream.formatCloudStreamFileSize
import com.nuvio.app.features.plugins.cloudstream.isNoteworthy

internal const val CLOUDSTREAM_HUB_LIST_TAG = "cloudstream_hub_list"
internal const val CLOUDSTREAM_HUB_ALL_EXTENSIONS_TAG = "cloudstream_hub_all_extensions"
internal const val CLOUDSTREAM_HUB_TUNE_TAG = "cloudstream_hub_tune"
internal const val CLOUDSTREAM_HUB_ADD_REPOSITORY_TAG = "cloudstream_hub_add_repository"
internal const val CLOUDSTREAM_HUB_FIND_REPOSITORIES_TAG = "cloudstream_hub_find_repositories"
internal const val CLOUDSTREAM_HUB_UPDATE_ALL_TAG = "cloudstream_hub_update_all"
internal const val CLOUDSTREAM_HUB_SEARCH_TAG = "cloudstream_hub_search"

internal fun cloudStreamHubTabLabels(copy: CloudStreamHubCopy): List<String> =
    listOf(copy.tabHome, copy.tabExtensions, copy.tabRepositories)

/**
 * Emits the hub for [route]. [includeTabs] adds the tab switcher as the first item
 * (Settings); the Home sheet renders its own fixed header instead.
 */
internal fun LazyListScope.cloudStreamHubItems(
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
    route: CloudStreamHubRoute,
    includeTabs: Boolean,
) {
    when (route) {
        CloudStreamHubRoute.Main -> {
            if (includeTabs) {
                item(key = "cs_hub_tabs") {
                    CloudStreamSettingsHubHeader(model, controller)
                }
            }
            when (controller.tab) {
                CloudStreamHubTab.Home -> homeSourceItems(model, controller)
                CloudStreamHubTab.Extensions -> extensionItems(model, controller)
                CloudStreamHubTab.Repositories -> repositoryItems(model, controller)
            }
        }
        is CloudStreamHubRoute.Repository -> repositoryDetailItems(model, controller, route.repositoryUrl)
        is CloudStreamHubRoute.Plugin -> pluginDetailItems(model, controller, route.pluginId)
    }
    item(key = "cs_hub_bottom_space") { Spacer(Modifier.height(24.dp)) }
}

@Composable
private fun CloudStreamSettingsHubHeader(model: CloudStreamHubModel, controller: CloudStreamHubController) {
    val copy = model.copy
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = CloudStreamHubHorizontalPadding + 4.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = copy.activeSubtitle(model.activeHomeLabel),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.nuvio.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            CloudStreamTuneButton(copy) { controller.modal = CloudStreamHubModal.Advanced }
        }
        CloudStreamSegmentedTabs(
            labels = cloudStreamHubTabLabels(copy),
            selectedIndex = controller.tab.ordinal,
            onSelect = { controller.openTab(CloudStreamHubTab.entries[it]) },
        )
    }
}

@Composable
internal fun CloudStreamTuneButton(copy: CloudStreamHubCopy, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).testTag(CLOUDSTREAM_HUB_TUNE_TAG),
    ) {
        Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = copy.tuneContentDescription,
            tint = MaterialTheme.nuvio.colors.textPrimary,
        )
    }
}

// ---- Shared items --------------------------------------------------------------

private fun LazyListScope.restoringItem(model: CloudStreamHubModel): Boolean {
    if (model.state.isRestored) return false
    item(key = "cs_hub_restoring") {
        LaunchedEffect(Unit) { CloudStreamRepository.initializeInBackground() }
        CloudStreamHubLoadingRow(model.copy.repositoryLoading)
    }
    return true
}

private fun LazyListScope.securityItem(model: CloudStreamHubModel, controller: CloudStreamHubController) {
    if (model.state.securityWarningAccepted) return
    item(key = "cs_hub_security") {
        val copy = model.copy
        CloudStreamHubStateCard(
            title = copy.securityWarningTitle,
            body = copy.securityWarningBody,
            icon = Icons.Rounded.Warning,
            isError = true,
            modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
        ) {
            CloudStreamPillButton(
                text = copy.acceptSecurityWarning,
                onClick = { controller.acceptSecurityWarning() },
                modifier = Modifier.fillMaxWidth(),
                testTag = "cloudstream_hub_accept_security",
            )
        }
    }
}

private fun LazyListScope.onboardingItem(model: CloudStreamHubModel, controller: CloudStreamHubController) {
    item(key = "cs_hub_onboarding") {
        val copy = model.copy
        CloudStreamHubStateCard(
            title = copy.onboardingTitle,
            body = copy.repositoryExplainer,
            modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
        ) {
            CloudStreamPillButton(
                text = copy.addRepository,
                icon = Icons.Rounded.Add,
                onClick = { controller.openAddRepository() },
                modifier = Modifier.fillMaxWidth(),
                testTag = CLOUDSTREAM_HUB_ADD_REPOSITORY_TAG,
            )
            CloudStreamPillButton(
                text = copy.findRepositories,
                icon = Icons.Rounded.Search,
                primary = false,
                busy = controller.isDiscovering,
                onClick = { controller.openFindRepositories() },
                modifier = Modifier.fillMaxWidth(),
                testTag = CLOUDSTREAM_HUB_FIND_REPOSITORIES_TAG,
            )
        }
    }
}

@Composable
private fun CloudStreamSearchField(
    value: String,
    placeholder: String,
    clearLabel: String,
    onValueChange: (String) -> Unit,
) {
    NuvioInputField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding).testTag(CLOUDSTREAM_HUB_SEARCH_TAG),
        shape = CloudStreamHubCardShape,
        trailingContent = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = clearLabel)
                }
            } else {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.nuvio.colors.textMuted)
            }
        },
    )
}

// ---- Home source tab -----------------------------------------------------------

private fun LazyListScope.homeSourceItems(model: CloudStreamHubModel, controller: CloudStreamHubController) {
    if (restoringItem(model)) return
    val copy = model.copy
    val snapshot = model.snapshot
    if (snapshot.installedCount == 0) {
        if (model.state.repositories.isEmpty()) {
            onboardingItem(model, controller)
        } else {
            item(key = "cs_hub_home_none_installed") {
                CloudStreamHubStateCard(
                    title = copy.noInstalledTitle,
                    body = copy.noInstalledBody(model.visiblePlugins.size),
                    icon = Icons.Rounded.CloudDownload,
                    modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
                ) {
                    CloudStreamPillButton(
                        text = copy.browseExtensions,
                        onClick = { controller.openTab(CloudStreamHubTab.Extensions, CloudStreamStatusFilter.All) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "cloudstream_hub_browse_extensions",
                    )
                }
            }
        }
        return
    }
    if (snapshot.homeCategoryCounts.size > 1) {
        item(key = "cs_hub_home_categories") {
            CloudStreamChipRow {
                CloudStreamCountChip(
                    label = copy.allCategory,
                    count = null,
                    selected = controller.homeCategory == null,
                    onClick = { controller.homeCategory = null },
                )
                snapshot.homeCategoryCounts.forEach { entry ->
                    CloudStreamCountChip(
                        label = copy.category(entry.category),
                        count = entry.count,
                        selected = controller.homeCategory == entry.category,
                        onClick = {
                            controller.homeCategory = if (controller.homeCategory == entry.category) null else entry.category
                        },
                        testTag = "cloudstream_hub_home_category_${entry.category.name}",
                    )
                }
            }
        }
    }
    if (shouldShowCloudStreamPickerSearch(snapshot.installedCount)) {
        item(key = "cs_hub_home_search") {
            CloudStreamSearchField(
                value = controller.homeQuery,
                placeholder = copy.searchExtensions,
                clearLabel = copy.clear,
                onValueChange = { controller.homeQuery = it },
            )
        }
    }
    item(key = "cs_hub_home_all") {
        val active = snapshot.homeSelection.checkedProviderId == null
        CloudStreamHubCard(
            modifier = Modifier
                .padding(horizontal = CloudStreamHubHorizontalPadding)
                .testTag(CLOUDSTREAM_HUB_ALL_EXTENSIONS_TAG)
                .cloudStreamSelectedSemantics(active),
            active = active,
            onClick = { controller.selectHomeSource(null) },
        ) {
            HomeSourceRowContent(
                title = copy.allExtensions,
                subtitle = if (active) copy.activeOnHome else copy.allExtensionsSubtitle(snapshot.runnableCount),
                active = active,
                iconUrl = null,
                fallbackIcon = Icons.Rounded.Apps,
            )
        }
    }
    if (snapshot.homeGroups.isEmpty()) {
        item(key = "cs_hub_home_no_match") {
            CloudStreamHubStateCard(
                title = copy.noMatchingPluginsTitle,
                body = copy.noMatchingPluginsBody,
                icon = Icons.Rounded.Search,
                modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
            ) {
                CloudStreamPillButton(
                    text = copy.clearSearchAndFilters,
                    primary = false,
                    onClick = {
                        controller.homeQuery = ""
                        controller.homeCategory = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    snapshot.homeGroups.forEach { group ->
        item(key = "cs_hub_home_group_${group.repositoryUrl}") {
            CloudStreamHubSectionTitle(copy.groupHeader(group.displayName, group.plugins.size))
        }
        items(group.plugins, key = { "cs_hub_home_${it.metadata.id.value}" }) { plugin ->
            HomeSourceCard(plugin, model, controller)
        }
    }
}

@Composable
private fun HomeSourceCard(
    plugin: CloudStreamPluginItem,
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
) {
    val copy = model.copy
    val presentation = model.presentation(plugin)
    val active = model.snapshot.homeSelection.checkedProviderId == plugin.metadata.id.value
    val subtitle = when {
        active -> copy.homeSourceActive
        plugin.isRunnable -> copy.homeSourceTap
        presentation.canToggle && !plugin.enabled -> copy.homeSourceDisabled
        else -> copy.homeSourceBlocked
    }
    CloudStreamHubCard(
        modifier = Modifier
            .padding(horizontal = CloudStreamHubHorizontalPadding)
            .testTag("cloudstream_hub_home_source_${plugin.metadata.id.value}")
            .cloudStreamSelectedSemantics(active),
        active = active,
        onClick = { controller.onHomeSourceTap(plugin) },
    ) {
        HomeSourceRowContent(
            title = plugin.metadata.name,
            subtitle = subtitle,
            active = active,
            iconUrl = plugin.metadata.iconUrl,
            warning = !plugin.isRunnable && !(presentation.canToggle && !plugin.enabled),
            trailing = {
                if (plugin.isInstalling) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Switch(
                        colors = cloudStreamSwitchColors(),
                        checked = plugin.enabled,
                        enabled = presentation.canToggle || plugin.enabled,
                        onCheckedChange = { controller.setEnabled(plugin, it) },
                        modifier = Modifier.semantics {
                            contentDescription = copy.toggleContentDescription(plugin.metadata.name)
                        },
                    )
                }
            },
        )
    }
}

@Composable
private fun HomeSourceRowContent(
    title: String,
    subtitle: String,
    active: Boolean,
    iconUrl: String?,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.Apps,
    warning: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val tokens = MaterialTheme.nuvio
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (iconUrl == null && trailing == null) {
            CloudStreamHubIcon(iconUrl = null, size = 48.dp, fallback = fallbackIcon)
        } else {
            CloudStreamHubIcon(iconUrl = iconUrl, size = 48.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    subtitle,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        active -> tokens.colors.accent
                        warning -> tokens.colors.warning
                        else -> tokens.colors.textSecondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (active) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.CheckCircle, null, tint = tokens.colors.accent, modifier = Modifier.size(14.dp))
                }
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

// ---- Extensions tab ------------------------------------------------------------

private fun LazyListScope.extensionItems(model: CloudStreamHubModel, controller: CloudStreamHubController) {
    if (restoringItem(model)) return
    val copy = model.copy
    val snapshot = model.snapshot
    val filter = controller.filter
    if (model.visiblePlugins.isEmpty()) {
        if (model.state.repositories.isEmpty()) {
            onboardingItem(model, controller)
        } else {
            item(key = "cs_hub_ext_empty") {
                CloudStreamHubStateCard(
                    title = copy.emptyProvidersTitle,
                    body = copy.emptyProvidersBody,
                    modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
                ) {
                    CloudStreamPillButton(
                        text = copy.refreshAllRepositories,
                        primary = false,
                        onClick = { controller.refreshAll() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            nsfwHiddenItem(model, controller, snapshot.hiddenNsfwCount, "cs_hub_ext_nsfw_hidden")
        }
        return
    }
    securityItem(model, controller)
    item(key = "cs_hub_ext_search") {
        CloudStreamSearchField(
            value = filter.query,
            placeholder = copy.searchExtensions,
            clearLabel = copy.clear,
            onValueChange = { controller.filter = controller.filter.copy(query = it) },
        )
    }
    item(key = "cs_hub_ext_status") {
        CloudStreamChipRow {
            CloudStreamStatusFilter.entries.forEach { status ->
                val count = snapshot.statusCounts[status]
                if (status == CloudStreamStatusFilter.All || count > 0 || filter.status == status) {
                    CloudStreamCountChip(
                        label = copy.statusFilter(status),
                        count = count,
                        selected = filter.status == status,
                        onClick = { controller.filter = controller.filter.copy(status = status) },
                        testTag = "cloudstream_hub_status_${status.name}",
                    )
                }
            }
        }
    }
    if (snapshot.categoryCounts.size > 1 || filter.category != null) {
        item(key = "cs_hub_ext_categories") {
            CloudStreamChipRow {
                CloudStreamCountChip(
                    label = copy.allCategory,
                    count = null,
                    selected = filter.category == null,
                    onClick = { controller.filter = controller.filter.copy(category = null) },
                )
                snapshot.categoryCounts.forEach { entry ->
                    CloudStreamCountChip(
                        label = copy.category(entry.category),
                        count = entry.count,
                        selected = filter.category == entry.category,
                        onClick = {
                            controller.filter = controller.filter.copy(
                                category = if (filter.category == entry.category) null else entry.category,
                            )
                        },
                        testTag = "cloudstream_hub_category_${entry.category.name}",
                    )
                }
            }
        }
    }
    if (filter.languages.isNotEmpty()) {
        item(key = "cs_hub_ext_languages") {
            CloudStreamChipRow {
                filter.languages.sorted().forEach { language ->
                    CloudStreamCountChip(
                        label = "${language.uppercase()}  ✕",
                        count = null,
                        selected = true,
                        onClick = { controller.filter = controller.filter.copy(languages = filter.languages - language) },
                    )
                }
            }
        }
    }
    if (snapshot.updateTargets.isNotEmpty()) {
        item(key = "cs_hub_ext_updates") {
            CloudStreamBanner(
                icon = Icons.Rounded.SystemUpdate,
                text = copy.updatesBanner(snapshot.updateTargets.size),
                actionText = if (controller.isUpdatingAll) copy.updatingAll else copy.updateAll(snapshot.updateTargets.size),
                busy = controller.isUpdatingAll,
                onAction = { controller.updateAll(snapshot.updateTargets) },
                actionTag = CLOUDSTREAM_HUB_UPDATE_ALL_TAG,
            )
        }
    }
    if (snapshot.problemCount > 0 && filter.status != CloudStreamStatusFilter.Errors) {
        item(key = "cs_hub_ext_problems") {
            CloudStreamBanner(
                icon = Icons.Rounded.ErrorOutline,
                text = copy.problemsBanner(snapshot.problemCount),
                actionText = copy.show,
                isError = true,
                onAction = { controller.filter = controller.filter.copy(status = CloudStreamStatusFilter.Errors) },
            )
        }
    }
    if (snapshot.bulkTargets.isNotEmpty()) {
        item(key = "cs_hub_ext_bulk") {
            val busy = BULK_VISIBLE_SCOPE in controller.bulkInstallingScopes
            CloudStreamPillButton(
                text = if (busy) copy.bulkInstalling else copy.installAndEnableAll(snapshot.bulkTargets.size),
                primary = false,
                busy = busy,
                icon = Icons.Rounded.CloudDownload,
                onClick = { controller.installAndEnableAll(BULK_VISIBLE_SCOPE, snapshot.bulkTargets) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = CloudStreamHubHorizontalPadding),
                testTag = "cloudstream_hub_install_all",
            )
        }
    }
    if (snapshot.visibleExtensions.isEmpty()) {
        item(key = "cs_hub_ext_no_match") {
            CloudStreamHubStateCard(
                title = copy.noMatchingPluginsTitle,
                body = copy.noMatchingPluginsBody,
                icon = Icons.Rounded.Search,
                modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
            ) {
                CloudStreamPillButton(
                    text = copy.clearSearchAndFilters,
                    primary = false,
                    onClick = { controller.clearFilters() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    items(snapshot.visibleExtensions, key = { "cs_hub_ext_${it.metadata.id.value}" }) { plugin ->
        CloudStreamPluginRow(plugin, model, controller, showRepository = true)
    }
    nsfwHiddenItem(model, controller, snapshot.hiddenNsfwCount, "cs_hub_ext_nsfw_hidden")
}

/** "N hidden by NSFW filter" note; Change opens the advanced sheet that owns the toggle. */
private fun LazyListScope.nsfwHiddenItem(
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
    count: Int,
    key: String,
) {
    if (count <= 0) return
    item(key = key) {
        CloudStreamBanner(
            icon = Icons.Rounded.VisibilityOff,
            text = model.copy.hiddenByNsfwFilter(count),
            actionText = model.copy.change,
            onAction = { controller.modal = CloudStreamHubModal.Advanced },
            actionTag = CLOUDSTREAM_HUB_NSFW_NOTE_TAG,
        )
    }
}

internal const val CLOUDSTREAM_HUB_NSFW_NOTE_TAG = "cloudstream_hub_nsfw_hidden"
internal const val CLOUDSTREAM_HUB_HIDE_NSFW_TAG = "cloudstream_hub_hide_nsfw"

internal const val BULK_VISIBLE_SCOPE = "visible"

@Composable
private fun CloudStreamBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    actionText: String,
    onAction: () -> Unit,
    isError: Boolean = false,
    busy: Boolean = false,
    actionTag: String? = null,
) {
    val tokens = MaterialTheme.nuvio
    val tint = if (isError) tokens.colors.danger else tokens.colors.info
    CloudStreamHubCard(modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            CloudStreamPillButton(
                text = actionText,
                onClick = onAction,
                busy = busy,
                primary = !isError,
                testTag = actionTag,
            )
        }
    }
}

/** One extension in a list: icon, name, origin, state, inline action and switch. */
@Composable
internal fun CloudStreamPluginRow(
    plugin: CloudStreamPluginItem,
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
    showRepository: Boolean,
) {
    val copy = model.copy
    val tokens = MaterialTheme.nuvio
    val presentation = model.presentation(plugin)
    val id = plugin.metadata.id.value
    val stateLabel = copy.pluginState(presentation.state)
    val origin = buildList {
        if (showRepository) add(model.repositoryName(plugin.metadata.repositoryManifestUrl))
        plugin.metadata.language?.takeIf { it.isNotBlank() }?.let { add(it.uppercase()) }
        if (controller.showTechnicalDetails) {
            add("v${plugin.installedVersion ?: plugin.metadata.version}")
            add("API ${plugin.metadata.apiVersion}")
            plugin.metadata.fileSize?.let { add(formatCloudStreamFileSize(it)) }
        }
    }.joinToString(" · ")
    CloudStreamHubCard(
        modifier = Modifier
            .padding(horizontal = CloudStreamHubHorizontalPadding)
            .testTag("cloudstream_plugin_card_$id")
            .semantics { stateDescription = stateLabel },
        onClick = { controller.navigate(CloudStreamHubRoute.Plugin(id)) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CloudStreamHubIcon(plugin.metadata.iconUrl)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        plugin.metadata.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (model.isPinned(plugin)) {
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.PushPin, copy.pinned, tint = tokens.colors.accent, modifier = Modifier.size(14.dp))
                    }
                }
                if (origin.isNotEmpty()) {
                    Text(
                        origin,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CloudStreamStatusPill(stateLabel, cloudStreamStateColor(presentation.state))
                    if (plugin.delisted) {
                        CloudStreamStatusPill(copy.delisted, tokens.colors.textMuted)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            when {
                plugin.isInstalling -> CircularProgressIndicator(
                    modifier = Modifier.size(24.dp).semantics { contentDescription = copy.downloading },
                    strokeWidth = 2.dp,
                )
                presentation.primaryAction != null -> CloudStreamRowAction(
                    text = copy.actionLabel(presentation.primaryAction),
                    onClick = { controller.runPrimaryAction(plugin, presentation.primaryAction) },
                    contentDescription = "${copy.actionLabel(presentation.primaryAction)} ${plugin.metadata.name}",
                    modifier = Modifier.testTag("cloudstream_plugin_action_$id"),
                )
            }
            if (plugin.isInstalled && !plugin.isInstalling) {
                Spacer(Modifier.width(4.dp))
                Switch(
                    colors = cloudStreamSwitchColors(),
                    checked = plugin.enabled,
                    enabled = presentation.canToggle || plugin.enabled,
                    onCheckedChange = { controller.setEnabled(plugin, it) },
                    modifier = Modifier
                        .testTag("cloudstream_plugin_switch_$id")
                        .semantics { contentDescription = copy.toggleContentDescription(plugin.metadata.name) },
                )
            }
        }
    }
}

internal fun CloudStreamHubCopy.actionLabel(action: CloudStreamPluginAction): String = when (action) {
    CloudStreamPluginAction.Install -> install
    CloudStreamPluginAction.Update -> update
    CloudStreamPluginAction.Reinstall -> reinstall
    CloudStreamPluginAction.Retry -> retry
}

// ---- Repositories tab ----------------------------------------------------------

private fun LazyListScope.repositoryItems(model: CloudStreamHubModel, controller: CloudStreamHubController) {
    val copy = model.copy
    val state = model.state
    item(key = "cs_hub_repo_explainer") {
        CloudStreamHubCard(modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding)) {
            Text(copy.repositoryExplainer, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.nuvio.colors.textSecondary)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CloudStreamPillButton(
                    text = copy.addRepository,
                    icon = Icons.Rounded.Add,
                    onClick = { controller.openAddRepository() },
                    modifier = Modifier.weight(1f),
                    testTag = CLOUDSTREAM_HUB_ADD_REPOSITORY_TAG,
                )
                CloudStreamPillButton(
                    text = copy.findRepositories,
                    icon = Icons.Rounded.Search,
                    primary = false,
                    busy = controller.isDiscovering,
                    onClick = { controller.openFindRepositories() },
                    modifier = Modifier.weight(1f),
                    testTag = CLOUDSTREAM_HUB_FIND_REPOSITORIES_TAG,
                )
            }
        }
    }
    securityItem(model, controller)
    if (restoringItem(model)) return
    if (state.repositories.isNotEmpty()) {
        item(key = "cs_hub_repo_header") {
            CloudStreamHubSectionTitle("${copy.repositoriesSectionTitle} (${state.repositories.size})")
        }
        items(state.repositories, key = { "cs_hub_repo_${it.manifest.sourceUrl}" }) { repository ->
            RepositoryCard(repository, model, controller)
        }
        item(key = "cs_hub_repo_auto_update") {
            CloudStreamHubCard(modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(copy.autoUpdateTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(copy.autoUpdateDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.nuvio.colors.textSecondary)
                    }
                    Switch(
                        colors = cloudStreamSwitchColors(),
                        checked = state.autoUpdatesEnabled,
                        onCheckedChange = CloudStreamRepository::setAutoUpdatesEnabled,
                        modifier = Modifier.semantics { contentDescription = copy.autoUpdateTitle },
                    )
                }
            }
        }
        item(key = "cs_hub_repo_hide_nsfw") {
            CloudStreamHubCard(modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(copy.hideNsfwTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(copy.hideNsfwDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.nuvio.colors.textSecondary)
                    }
                    Switch(
                        colors = cloudStreamSwitchColors(),
                        checked = state.hideNsfw,
                        onCheckedChange = CloudStreamRepository::setHideNsfw,
                        modifier = Modifier
                            .testTag(CLOUDSTREAM_HUB_HIDE_NSFW_TAG)
                            .semantics { contentDescription = copy.hideNsfwTitle },
                    )
                }
            }
        }
    }
    if (controller.isDiscovering) {
        item(key = "cs_hub_repo_discovering") { CloudStreamHubLoadingRow(copy.findingRepositories) }
    }
    val discovered = cloudStreamPendingDiscoveredRepositories(state)
    if (discovered.isNotEmpty()) {
        item(key = "cs_hub_repo_discovered_header") {
            Column {
                CloudStreamHubSectionTitle(copy.discoveredRepositoriesSectionTitle)
                Text(
                    copy.discoveredHint,
                    modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding + 4.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.nuvio.colors.textSecondary,
                )
            }
        }
        items(discovered, key = { "cs_hub_discovered_${it.sourceUrl}" }) { repository ->
            val busy = repository.sourceUrl in controller.addingDiscoveredUrls
            CloudStreamHubCard(modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CloudStreamHubIcon(repository.iconUrl, fallback = Icons.Rounded.Folder)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(repository.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            repository.description?.takeIf { it.isNotBlank() } ?: repository.sourceUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.nuvio.colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    CloudStreamPillButton(
                        text = if (busy) copy.adding else copy.add,
                        busy = busy,
                        onClick = { controller.addDiscoveredRepository(repository.sourceUrl) },
                        testTag = "cloudstream_hub_discovered_add_${repository.sourceUrl}",
                    )
                }
            }
        }
    }
    if (state.repositories.isEmpty() && discovered.isEmpty() && !controller.isDiscovering) {
        item(key = "cs_hub_repo_empty") {
            CloudStreamHubStateCard(
                title = copy.emptyRepositoriesTitle,
                body = copy.inputHintBlank,
                icon = Icons.Rounded.Folder,
                modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
            )
        }
    }
}

@Composable
private fun RepositoryCard(
    repository: CloudStreamRepositoryItem,
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
) {
    val copy = model.copy
    val tokens = MaterialTheme.nuvio
    val url = repository.manifest.sourceUrl
    val name = repository.manifest.name
    val plugins = model.visiblePlugins.filter { it.metadata.repositoryManifestUrl == url }
    val enabled = plugins.count { it.isInstalled && it.enabled }
    CloudStreamHubCard(
        modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding).testTag("cloudstream_repository_card_$url"),
        onClick = { controller.navigate(CloudStreamHubRoute.Repository(url)) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CloudStreamHubIcon(repository.manifest.iconUrl, fallback = Icons.Rounded.Folder)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    copy.repositorySubtitle(plugins.size, enabled),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.colors.textSecondary,
                    maxLines = 1,
                )
                if (repository.isRefreshing) {
                    Spacer(Modifier.height(4.dp))
                    CloudStreamStatusPill(copy.refreshingBadge, tokens.colors.info)
                }
            }
            IconButton(
                onClick = { controller.modal = CloudStreamHubModal.RepositoryActions(url) },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Rounded.MoreVert, copy.repositoryActionsContentDescription(name), tint = tokens.colors.textSecondary)
            }
        }
        repository.errorMessage?.let { error ->
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ErrorOutline, null, tint = tokens.colors.danger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    error.localizedCloudStreamRepositoryFailure(copy),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.colors.danger,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                CloudStreamRowAction(
                    text = copy.details,
                    onClick = { controller.modal = CloudStreamHubModal.RepositoryError(url, name, error) },
                )
            }
        }
    }
}

// ---- Repository detail ---------------------------------------------------------

private fun LazyListScope.repositoryDetailItems(
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
    repositoryUrl: String,
) {
    val copy = model.copy
    val repository = model.state.repositories.firstOrNull { it.manifest.sourceUrl == repositoryUrl }
    if (repository == null) {
        if (restoringItem(model)) return
        item(key = "cs_hub_repo_missing") {
            CloudStreamHubStateCard(
                title = copy.repositoryNotAvailableTitle,
                body = copy.repositoryNotAvailableBody,
                icon = Icons.Rounded.ErrorOutline,
                isError = true,
                modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
            ) {
                CloudStreamPillButton(
                    text = copy.backToCloudStream,
                    onClick = { controller.navigate(CloudStreamHubRoute.Main) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        return
    }
    val name = repository.manifest.name
    val filter = controller.repositoryFilter
    val all = model.visiblePlugins.filter { it.metadata.repositoryManifestUrl == repositoryUrl }
    val visible = cloudStreamRepositoryPlugins(model.state, repositoryUrl, filter, controller.sort)
    val counts = cloudStreamStatusCounts(filterCloudStreamHubPlugins(all, filter.copy(status = CloudStreamStatusFilter.All)))
    val bulkTargets = com.nuvio.app.features.plugins.cloudstream.cloudStreamBulkInstallTargets(visible)
    val installedCount = all.count { it.isInstalled }
    item(key = "cs_hub_repo_detail_header") {
        val tokens = MaterialTheme.nuvio
        CloudStreamHubCard(modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CloudStreamHubIcon(repository.manifest.iconUrl, size = 56.dp, fallback = Icons.Rounded.Folder)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        copy.repositorySubtitle(all.size, all.count { it.isInstalled && it.enabled }),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.colors.textSecondary,
                    )
                }
                IconButton(
                    onClick = { controller.modal = CloudStreamHubModal.RepositoryActions(repositoryUrl) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Rounded.MoreVert, copy.repositoryActionsContentDescription(name))
                }
            }
            repository.manifest.description?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = tokens.colors.textSecondary)
            }
            Spacer(Modifier.height(6.dp))
            Text(repositoryUrl, style = MaterialTheme.typography.bodySmall, color = tokens.colors.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (repository.isRefreshing) {
                Spacer(Modifier.height(8.dp))
                CloudStreamStatusPill(copy.refreshingBadge, tokens.colors.info)
            }
            repository.errorMessage?.let { error ->
                Spacer(Modifier.height(10.dp))
                Text(error.localizedCloudStreamRepositoryFailure(copy), style = MaterialTheme.typography.bodySmall, color = tokens.colors.danger)
                Spacer(Modifier.height(8.dp))
                CloudStreamPillButton(text = copy.retry, primary = false, onClick = { controller.refreshRepository(repositoryUrl) })
            }
        }
    }
    securityItem(model, controller)
    if (all.isEmpty()) {
        item(key = "cs_hub_repo_detail_empty") {
            CloudStreamHubStateCard(
                title = copy.emptyRepositoryPluginsTitle,
                body = copy.emptyRepositoryPluginsBody,
                modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
            ) {
                CloudStreamPillButton(text = copy.retry, primary = false, onClick = { controller.refreshRepository(repositoryUrl) }, modifier = Modifier.fillMaxWidth())
            }
        }
        return
    }
    item(key = "cs_hub_repo_detail_search") {
        CloudStreamSearchField(
            value = filter.query,
            placeholder = copy.searchExtensions,
            clearLabel = copy.clear,
            onValueChange = { controller.repositoryFilter = controller.repositoryFilter.copy(query = it) },
        )
    }
    item(key = "cs_hub_repo_detail_status") {
        CloudStreamChipRow {
            CloudStreamStatusFilter.entries.forEach { status ->
                val count = counts[status]
                if (status == CloudStreamStatusFilter.All || count > 0 || filter.status == status) {
                    CloudStreamCountChip(
                        label = copy.statusFilter(status),
                        count = count,
                        selected = filter.status == status,
                        onClick = { controller.repositoryFilter = controller.repositoryFilter.copy(status = status) },
                    )
                }
            }
        }
    }
    item(key = "cs_hub_repo_detail_actions") {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = CloudStreamHubHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (bulkTargets.isNotEmpty()) {
                val busy = repositoryUrl in controller.bulkInstallingScopes
                CloudStreamPillButton(
                    text = if (busy) copy.bulkInstalling else copy.installAndEnableAll(bulkTargets.size),
                    busy = busy,
                    onClick = { controller.installAndEnableAll(repositoryUrl, bulkTargets) },
                    modifier = Modifier.weight(1f),
                    testTag = "cloudstream_hub_repo_install_all",
                )
            }
            if (installedCount > 0) {
                CloudStreamPillButton(
                    text = copy.removeInstalledPlugins,
                    primary = false,
                    onClick = { controller.requestRemoveInstalled(repositoryUrl, name) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
    if (visible.isEmpty()) {
        item(key = "cs_hub_repo_detail_no_match") {
            CloudStreamHubStateCard(
                title = copy.noMatchingPluginsTitle,
                body = copy.noMatchingPluginsBody,
                icon = Icons.Rounded.Search,
                modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
            ) {
                CloudStreamPillButton(
                    text = copy.clearSearchAndFilters,
                    primary = false,
                    onClick = { controller.repositoryFilter = CloudStreamHubFilter() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    items(visible, key = { "cs_hub_repo_plugin_${it.metadata.id.value}" }) { plugin ->
        CloudStreamPluginRow(plugin, model, controller, showRepository = false)
    }
    nsfwHiddenItem(
        model,
        controller,
        com.nuvio.app.features.plugins.cloudstream.cloudStreamHiddenNsfwCount(model.state, repositoryUrl),
        "cs_hub_repo_nsfw_hidden",
    )
}

// ---- Plugin detail -------------------------------------------------------------

private fun LazyListScope.pluginDetailItems(
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
    pluginId: String,
) {
    val copy = model.copy
    val plugin = model.plugin(pluginId)
    if (plugin == null) {
        if (restoringItem(model)) return
        item(key = "cs_hub_plugin_missing") {
            CloudStreamHubStateCard(
                title = copy.providerNotAvailableTitle,
                body = copy.providerNotAvailableBody,
                icon = Icons.Rounded.ErrorOutline,
                isError = true,
                modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
            ) {
                CloudStreamPillButton(
                    text = copy.backToCloudStream,
                    onClick = { controller.navigate(CloudStreamHubRoute.Main) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        return
    }
    item(key = "cs_hub_plugin_header") { PluginDetailHeader(plugin, model, controller) }
    securityItem(model, controller)
    item(key = "cs_hub_plugin_controls") { PluginDetailControls(plugin, model, controller) }
    item(key = "cs_hub_plugin_details") { PluginDetailFacts(plugin, model, controller) }
}

@Composable
private fun PluginDetailHeader(
    plugin: CloudStreamPluginItem,
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
) {
    val copy = model.copy
    val tokens = MaterialTheme.nuvio
    val presentation = model.presentation(plugin)
    CloudStreamHubCard(modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CloudStreamHubIcon(plugin.metadata.iconUrl, size = 64.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(plugin.metadata.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    plugin.metadata.authors.joinToString().ifBlank { copy.unknownAuthor },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.colors.textSecondary,
                )
                Spacer(Modifier.height(6.dp))
                CloudStreamStatusPill(copy.pluginState(presentation.state), cloudStreamStateColor(presentation.state))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(plugin.metadata.description ?: copy.noDescription, style = MaterialTheme.typography.bodyMedium, color = tokens.colors.textSecondary)
        if (plugin.delisted) {
            Spacer(Modifier.height(10.dp))
            CloudStreamStatusPill(copy.delisted, tokens.colors.textMuted)
            Spacer(Modifier.height(4.dp))
            Text(copy.delistedDescription, style = MaterialTheme.typography.bodySmall, color = tokens.colors.textMuted)
        }
        val error = plugin.errorMessage
        val blockers = (presentation.toggleBlockers + presentation.installBlockers)
            .distinct()
            .filterNot { it == com.nuvio.app.features.plugins.cloudstream.CloudStreamPluginBlocker.NotInstalled }
        if (error != null || blockers.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
            ) {
                Text(copy.problemTitle, style = MaterialTheme.typography.labelLarge, color = tokens.colors.danger, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                if (error != null) {
                    Text(
                        error.localizedCloudStreamFailure(copy),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.colors.danger,
                    )
                }
                blockers.forEach { blocker ->
                    Text("• ${copy.blocker(blocker)}", style = MaterialTheme.typography.bodySmall, color = tokens.colors.danger)
                }
            }
        }
        val showReinstallNextToError = error != null && plugin.isInstalled && !plugin.isInstalling &&
            presentation.primaryAction != CloudStreamPluginAction.Reinstall &&
            (presentation.canInstall || presentation.installBlockers == listOf(com.nuvio.app.features.plugins.cloudstream.CloudStreamPluginBlocker.SecurityWarning))
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val action = presentation.primaryAction
                ?: if (plugin.isInstalled && presentation.canInstall) CloudStreamPluginAction.Reinstall else null
            if (plugin.isInstalling) {
                // Retry may only reload an installed package, so don't claim a download.
                CloudStreamPillButton(
                    text = if (plugin.isInstalled) copy.working else copy.downloading,
                    busy = true,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                )
            } else if (action != null) {
                CloudStreamPillButton(
                    text = copy.actionLabel(action),
                    onClick = { controller.runPrimaryAction(plugin, action) },
                    modifier = Modifier.weight(1f),
                    testTag = "cloudstream_plugin_detail_action",
                )
            }
            if (showReinstallNextToError) {
                CloudStreamPillButton(
                    text = copy.reinstall,
                    primary = false,
                    onClick = { controller.reinstall(plugin) },
                    modifier = Modifier.weight(1f),
                    testTag = "cloudstream_plugin_detail_reinstall",
                )
            }
            if (plugin.isInstalled) {
                CloudStreamPillButton(
                    text = copy.remove,
                    primary = false,
                    enabled = !plugin.isInstalling,
                    onClick = { controller.requestRemovePlugin(plugin) },
                    modifier = Modifier.weight(1f),
                    testTag = "cloudstream_plugin_detail_remove",
                )
            }
        }
    }
}

@Composable
private fun PluginDetailControls(
    plugin: CloudStreamPluginItem,
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
) {
    if (!plugin.isInstalled && !model.isPinned(plugin)) return
    val copy = model.copy
    val tokens = MaterialTheme.nuvio
    val presentation = model.presentation(plugin)
    val isHomeSource = model.snapshot.homeSelection.checkedProviderId == plugin.metadata.id.value
    CloudStreamHubCard(modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding)) {
        if (plugin.isInstalled) {
            ControlRow(title = copy.enabledLabel, description = copy.enabledDescription) {
                Switch(
                    colors = cloudStreamSwitchColors(),
                    checked = plugin.enabled,
                    enabled = !plugin.isInstalling && (presentation.canToggle || plugin.enabled),
                    onCheckedChange = { controller.setEnabled(plugin, it) },
                    modifier = Modifier.testTag("cloudstream_plugin_detail_switch").semantics {
                        contentDescription = copy.toggleContentDescription(plugin.metadata.name)
                    },
                )
            }
        }
        ControlRow(title = copy.pinLabel, description = copy.pinDescription) {
            Switch(
                colors = cloudStreamSwitchColors(),
                checked = model.isPinned(plugin),
                onCheckedChange = { controller.togglePinned(plugin, it) },
                modifier = Modifier.semantics { contentDescription = copy.pinLabel },
            )
        }
        if (plugin.isInstalled) {
            Spacer(Modifier.height(6.dp))
            if (isHomeSource) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = tokens.colors.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(copy.activeOnHome, color = tokens.colors.accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            } else {
                CloudStreamPillButton(
                    text = copy.useOnHome,
                    primary = false,
                    enabled = plugin.isRunnable || (presentation.canToggle && !plugin.enabled),
                    onClick = { controller.onHomeSourceTap(plugin) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "cloudstream_plugin_detail_use_on_home",
                )
            }
        }
    }
}

@Composable
private fun ControlRow(title: String, description: String, control: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.nuvio.colors.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        control()
    }
}

@Composable
private fun PluginDetailFacts(
    plugin: CloudStreamPluginItem,
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
) {
    val copy = model.copy
    val tokens = MaterialTheme.nuvio
    val metadata = plugin.metadata
    CloudStreamHubCard(modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding)) {
        Text(copy.details, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        CloudStreamDetailLine(copy.versionLabel, "v${metadata.version}")
        CloudStreamDetailLine(copy.installedVersionLabel, plugin.installedVersion?.let { "v$it" } ?: copy.notInstalledValue)
        metadata.fileSize?.let { CloudStreamDetailLine(copy.fileSizeLabel, formatCloudStreamFileSize(it)) }
        CloudStreamDetailLine(copy.apiVersionLabel, metadata.apiVersion.toString())
        metadata.language?.takeIf { it.isNotBlank() }?.let { CloudStreamDetailLine(copy.languageLabel, it.uppercase()) }
        if (metadata.rawTvTypes.isNotEmpty()) CloudStreamDetailLine(copy.contentLabel, metadata.rawTvTypes.joinToString())
        CloudStreamDetailLine(
            copy.statusLabel,
            when (metadata.status) {
                CloudStreamPluginStatus.Down -> copy.statusDown
                CloudStreamPluginStatus.Slow -> copy.statusSlow
                CloudStreamPluginStatus.BetaOnly -> copy.statusBetaOnly
                CloudStreamPluginStatus.Ok -> copy.statusOk
                CloudStreamPluginStatus.Unknown -> copy.statusUnknown
            },
            valueColor = if (metadata.status.isNoteworthy()) tokens.colors.warning else null,
        )
        val packageCheck = cloudStreamPackageCheck(plugin)
        CloudStreamDetailLine(
            copy.packageLabel,
            copy.packageCheck(packageCheck),
            valueColor = when (packageCheck) {
                CloudStreamPackageCheck.IntegrityFailed, CloudStreamPackageCheck.Unverified -> tokens.colors.danger
                CloudStreamPackageCheck.RepositoryBuildChanged -> tokens.colors.warning
                else -> null
            },
        )
        if (packageCheck == CloudStreamPackageCheck.RepositoryBuildChanged) {
            Text(copy.repositoryBuildChangedDescription, style = MaterialTheme.typography.bodySmall, color = tokens.colors.textMuted)
        }
        CloudStreamDetailLine(
            copy.compatibilityLabel,
            when (plugin.compatibility.platformSupport) {
                CloudStreamPlatformSupport.AndroidAndIos -> copy.androidAndIosCompatible
                CloudStreamPlatformSupport.AndroidOnly -> copy.androidCompatible
                CloudStreamPlatformSupport.Unsupported -> copy.runtimeIncompatible
            },
            valueColor = if (plugin.compatibility.isRunnable) null else tokens.colors.danger,
        )
        Text(
            copy.compatibilityReason(plugin.compatibility.platformSupport),
            style = MaterialTheme.typography.bodySmall,
            color = if (plugin.compatibility.isRunnable) tokens.colors.textMuted else tokens.colors.danger,
        )
        Spacer(Modifier.height(10.dp))
        CloudStreamPillButton(
            text = "${copy.openRepository}: ${model.repositoryName(metadata.repositoryManifestUrl)}",
            primary = false,
            icon = Icons.Rounded.Folder,
            onClick = { controller.navigate(CloudStreamHubRoute.Repository(metadata.repositoryManifestUrl)) },
            modifier = Modifier.fillMaxWidth(),
        )
        val presentation = model.presentation(plugin)
        if (plugin.isInstalled && !plugin.isInstalling && plugin.errorMessage == null &&
            presentation.primaryAction != CloudStreamPluginAction.Reinstall &&
            (presentation.canInstall || presentation.installBlockers == listOf(com.nuvio.app.features.plugins.cloudstream.CloudStreamPluginBlocker.SecurityWarning))
        ) {
            Spacer(Modifier.height(8.dp))
            CloudStreamPillButton(
                text = copy.reinstall,
                primary = false,
                icon = Icons.Rounded.Refresh,
                onClick = { controller.reinstall(plugin) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "cloudstream_plugin_detail_reinstall_advanced",
            )
        }
    }
}
