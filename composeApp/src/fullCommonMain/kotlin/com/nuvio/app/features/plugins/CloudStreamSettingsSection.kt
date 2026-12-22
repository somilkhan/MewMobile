package com.nuvio.app.features.plugins

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.NuvioBottomSheetActionRow
import com.nuvio.app.core.ui.NuvioBottomSheetDivider
import com.nuvio.app.core.ui.NuvioIconActionButton
import com.nuvio.app.core.ui.NuvioInfoBadge
import com.nuvio.app.core.ui.NuvioInputField
import com.nuvio.app.core.ui.NuvioModalBottomSheet
import com.nuvio.app.core.ui.NuvioPrimaryButton
import com.nuvio.app.core.ui.NuvioSectionLabel
import com.nuvio.app.core.ui.NuvioSurfaceCard
import com.nuvio.app.core.ui.NuvioToastController
import com.nuvio.app.core.ui.dismissNuvioBottomSheet
import com.nuvio.app.core.ui.nuvioSafeBottomPadding
import com.nuvio.app.features.cloudstream.AddCloudStreamRepositoryResult
import com.nuvio.app.features.cloudstream.CloudStreamBulkInstallResult
import com.nuvio.app.features.cloudstream.CloudStreamInstallResult
import com.nuvio.app.features.cloudstream.CloudStreamPlatformSupport
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import com.nuvio.app.features.cloudstream.CloudStreamUiState
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.cloudstream.isCloudStreamPackageIntegrityFailure
import com.nuvio.app.features.settings.AppLanguage
import com.nuvio.app.features.settings.CloudStreamSettingsContentParams
import com.nuvio.app.features.settings.SettingsPage
import com.nuvio.app.features.settings.ThemeSettingsRepository
import com.nuvio.app.features.streams.StreamSourcePreferencesRepository
import com.nuvio.app.features.tutorial.MewTutorialCloudStreamHook // Mew hook
import com.nuvio.app.features.streams.cloudStreamAddonId
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.cloudStreamSettingsItems(
    params: CloudStreamSettingsContentParams,
    page: SettingsPage,
    onPageChange: (SettingsPage) -> Unit,
) {
    val state = params.uiState
    val copy = CloudStreamSettingsCopy.forLanguage(params.selectedAppLanguage)
    val query = params.query.value
    val selectedLanguage = params.selectedLanguage.value
    val selectedType = params.selectedType.value

    val languages = state.plugins.mapNotNull { it.metadata.language }.distinct().sorted()
    val types = state.plugins.flatMap { it.metadata.rawTvTypes }.distinct().sorted()
    val normalizedQuery = query.trim().lowercase()
    val visiblePlugins = state.plugins.filter { item ->
        (normalizedQuery.isBlank() || listOf(
            item.metadata.name,
            item.metadata.internalName,
            item.metadata.description.orEmpty(),
            item.metadata.authors.joinToString(" "),
        ).any { it.lowercase().contains(normalizedQuery) }) &&
            (selectedLanguage == null || item.metadata.language == selectedLanguage) &&
            (selectedType == null || selectedType in item.metadata.rawTvTypes)
    }
    val bulkActionPlugins = visiblePlugins.filter { item ->
        !item.isInstalling &&
            item.metadata.status.canInstall &&
            item.compatibility.isRunnable &&
            (!item.isRunnable || item.hasUpdate || !item.isInstalled || !item.verified)
    }
    val pinnedSourceIds = params.sourcePreferences.pinnedSources.map { it.id }.toSet()
    val installedRepositoryUrls = state.repositories.map { it.manifest.sourceUrl }.toSet()
    val discoveredRepositories = state.discoveredRepositories.filterNot { it.sourceUrl in installedRepositoryUrls }

    val selectedPluginId = params.selectedPluginId.value
    val selectedRepositoryUrl = params.selectedRepositoryUrl.value
    // The rendered content is derived from the current SettingsPage, not from the
    // selection holders: the holders survive navigation (e.g. system back only changes
    // the page), so keying off them left the hub unreachable until a clearing handler ran.
    when (page) {
        SettingsPage.CloudStreamProviderDetail -> {
            cloudStreamProviderDetailItems(
                params = params,
                state = state,
                copy = copy,
                pluginId = selectedPluginId,
                selectedRepositoryUrl = selectedRepositoryUrl,
                onPageChange = onPageChange,
            )
            return
        }
        SettingsPage.CloudStreamRepositoryDetail -> {
            cloudStreamRepositoryDetailItems(
                params = params,
                state = state,
                copy = copy,
                requestedRepositoryUrl = selectedRepositoryUrl,
                onPageChange = onPageChange,
            )
            return
        }
        else -> Unit
    }

    item(key = "cloudstream_section_label") {
        MewTutorialCloudStreamHook() // Mew hook
        LaunchedEffect(Unit) {
            ThemeSettingsRepository.ensureLoaded()
            CloudStreamRepository.initializeInBackground()
        }
        NuvioSectionLabel(copy.sectionTitle)
    }

    item(key = "cloudstream_overview") {
        NuvioSurfaceCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NuvioInfoBadge(text = copy.repositoryCount(state.repositories.size))
                NuvioInfoBadge(text = copy.installedCount(state.plugins.count { it.isInstalled }))
                // isRunnable = installed + enabled + verified + compatible
                // (CloudStreamPluginItem.isRunnable), not merely "enabled".
                NuvioInfoBadge(text = copy.runnableProviderCount(state.plugins.count { it.isRunnable }))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = copy.sectionDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.repositories.any { it.isRefreshing }) {
                // A refresh can finish faster than a toast is noticed; this stays for
                // as long as the repository state says a refresh is still running.
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                    )
                    Text(
                        text = copy.refreshingBadge,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    item(key = "cloudstream_auto_update") {
        NuvioSurfaceCard {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = copy.autoUpdateTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(text = copy.autoUpdateDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = state.autoUpdatesEnabled, onCheckedChange = CloudStreamRepository::setAutoUpdatesEnabled)
            }
        }
    }

    item(key = "cloudstream_grouping_toggle") {
        val pluginsUiState by PluginRepository.uiState.collectAsState()
        NuvioSurfaceCard {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = copy.groupStreamsByRepositoryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(text = copy.groupStreamsByRepositoryBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = pluginsUiState.groupStreamsByRepository,
                    onCheckedChange = PluginRepository::setGroupStreamsByRepository,
                )
            }
        }
    }

    if (!state.securityWarningAccepted) {
        item(key = "cloudstream_security_warning") {
            NuvioSurfaceCard {
                Text(
                    text = copy.securityWarningTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = copy.securityWarningBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                NuvioPrimaryButton(
                    text = copy.acceptSecurityWarning,
                    onClick = CloudStreamRepository::acceptSecurityWarning,
                )
            }
        }
    }

    item(key = "cloudstream_add_repository") {
        var repositoryUrl by params.repositoryUrl
        var editingRepositoryUrl by params.editingRepositoryUrl
        var isAddingRepository by params.isAddingRepository
        var message by params.message
        val scope = rememberCoroutineScope()
        NuvioSurfaceCard {
            Text(
                text = if (editingRepositoryUrl == null) copy.addRepositoryTitle else copy.editRepositoryTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            NuvioInputField(
                value = repositoryUrl,
                onValueChange = {
                    repositoryUrl = it
                    message = null
                },
                placeholder = "Repository URL, MegaProvider, or MegaRepo",
            )
            Spacer(Modifier.height(12.dp))
            NuvioPrimaryButton(
                text = when {
                    isAddingRepository -> copy.repositoryLoading
                    editingRepositoryUrl != null -> copy.applyRepositoryChange
                    else -> copy.addRepository
                },
                enabled = repositoryUrl.isNotBlank() && !isAddingRepository,
                onClick = {
                    val requested = repositoryUrl.trim()
                    val previous = editingRepositoryUrl
                    isAddingRepository = true
                    message = null
                    scope.launch {
                        if (previous != null && requested == previous) {
                            CloudStreamRepository.refreshRepository(previous)
                            message = copy.repositoryRefreshing
                            NuvioToastController.show(copy.repositoryRefreshing)
                        } else if (
                            previous == null && (
                                requested.equals("MegaProvider", ignoreCase = true) ||
                                    requested.equals("MegaRepo", ignoreCase = true) ||
                                    requested.contains("self-similarity/MegaRepo", ignoreCase = true)
                                )
                        ) {
                            val result = CloudStreamRepository.discoverRepositories(requested)
                            message = if (result.isSuccess) {
                                copy.repositoriesDiscovered(result.getOrThrow())
                            } else {
                                result.exceptionOrNull()?.message ?: copy.repositoryDiscoveryFailed
                            }
                        } else {
                            when (val result = CloudStreamRepository.addRepository(requested)) {
                                is AddCloudStreamRepositoryResult.Success -> {
                                    previous?.let(CloudStreamRepository::removeRepository)
                                    repositoryUrl = ""
                                    editingRepositoryUrl = null
                                    message = copy.repositoryAdded(result.repository.name)
                                }
                                is AddCloudStreamRepositoryResult.AlreadyAdded -> message = copy.repositoryAlreadyAdded()
                                is AddCloudStreamRepositoryResult.Error -> message = result.message
                            }
                        }
                        isAddingRepository = false
                    }
                },
            )
            message?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (!state.isRestored) {
        item(key = "cloudstream_repositories_loading") {
            LaunchedEffect(Unit) { CloudStreamRepository.initializeInBackground() }
            CloudStreamLoadingCard(copy.repositoryLoading)
        }
    } else if (state.repositories.isNotEmpty()) {
        item(key = "cloudstream_repositories_header") {
            NuvioSectionLabel(copy.repositoriesSectionTitle)
        }
        items(state.repositories, key = { it.manifest.sourceUrl }) { repository ->
            var repositoryUrl by params.repositoryUrl
            var editingRepositoryUrl by params.editingRepositoryUrl
            var showRemoveRepositoryConfirm by remember(repository.manifest.sourceUrl) { mutableStateOf(false) }
            NuvioSurfaceCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            params.selectedRepositoryUrl.value = repository.manifest.sourceUrl
                            onPageChange(SettingsPage.CloudStreamRepositoryDetail)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(repository.manifest.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            repository.manifest.sourceUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        repository.errorMessage?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    IconButton(
                        enabled = !repository.isRefreshing,
                        onClick = {
                            repositoryUrl = repository.manifest.sourceUrl
                            editingRepositoryUrl = repository.manifest.sourceUrl
                        },
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = copy.editRepositoryContentDescription)
                    }
                    IconButton(
                        enabled = !repository.isRefreshing,
                        onClick = {
                            CloudStreamRepository.refreshRepository(repository.manifest.sourceUrl)
                            NuvioToastController.show(copy.repositoryRefreshing)
                        },
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = copy.refreshRepositoryContentDescription)
                    }
                    IconButton(
                        enabled = !repository.isRefreshing,
                        onClick = { showRemoveRepositoryConfirm = true },
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = copy.removeRepositoryContentDescription)
                    }
                }
                if (repository.isRefreshing) {
                    Spacer(Modifier.height(8.dp))
                    NuvioInfoBadge(text = copy.refreshingBadge)
                }
            }
            if (showRemoveRepositoryConfirm) {
                CloudStreamConfirmRemoveSheet(
                    title = repository.manifest.name,
                    body = copy.removeRepositoryConfirmBody(repository.manifest.name),
                    confirmText = copy.remove,
                    cancelText = copy.cancel,
                    onConfirm = {
                        CloudStreamRepository.removeRepository(repository.manifest.sourceUrl)
                        NuvioToastController.show(copy.repositoryRemoved(repository.manifest.name))
                    },
                    onDismiss = { showRemoveRepositoryConfirm = false },
                )
            }
        }
    } else {
        item(key = "cloudstream_empty_repositories") {
            NuvioSurfaceCard {
                Text(
                    text = copy.emptyRepositoriesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = copy.emptyRepositoriesBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (discoveredRepositories.isNotEmpty()) {
        item(key = "cloudstream_discovered_header") {
            NuvioSectionLabel(copy.discoveredRepositoriesSectionTitle)
        }
        items(discoveredRepositories, key = { it.sourceUrl }) { repository ->
            var isAddingRepository by params.isAddingRepository
            var message by params.message
            val scope = rememberCoroutineScope()
            NuvioSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = repository.iconUrl,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(repository.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            repository.sourceUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        enabled = !isAddingRepository,
                        onClick = {
                            isAddingRepository = true
                            message = null
                            scope.launch {
                                val resultMessage = when (val result = CloudStreamRepository.addRepository(repository.sourceUrl)) {
                                    is AddCloudStreamRepositoryResult.Success -> copy.repositoryAdded(result.repository.name)
                                    is AddCloudStreamRepositoryResult.AlreadyAdded -> copy.repositoryAlreadyAdded()
                                    is AddCloudStreamRepositoryResult.Error -> result.message
                                }
                                message = resultMessage
                                NuvioToastController.show(resultMessage)
                                isAddingRepository = false
                            }
                        },
                    ) {
                        Text(copy.installRepository)
                    }
                }
            }
        }
    }

    if (state.plugins.isNotEmpty()) {
        item(key = "cloudstream_providers_header") {
            NuvioSectionLabel(copy.providersSectionTitle)
        }
        item(key = "cloudstream_search_filter") {
            var query by params.query
            var selectedLanguage by params.selectedLanguage
            var selectedType by params.selectedType
            var message by params.message
            var bulkInstallMessage by params.bulkInstallMessage
            var isBulkInstalling by params.isBulkInstalling
            val scope = rememberCoroutineScope()
            NuvioSurfaceCard {
                Text(copy.searchAndFilterTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                NuvioInputField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = copy.searchPlaceholder,
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CloudStreamFilterChip(copy.allLanguages, selectedLanguage == null) { selectedLanguage = null }
                    languages.forEach { language ->
                        CloudStreamFilterChip(language.uppercase(), selectedLanguage == language) {
                            selectedLanguage = language.takeUnless { selectedLanguage == language }
                        }
                    }
                }
                if (types.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CloudStreamFilterChip(copy.allTypes, selectedType == null) { selectedType = null }
                        types.forEach { type ->
                            CloudStreamFilterChip(type, selectedType == type) {
                                selectedType = type.takeUnless { selectedType == type }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    enabled = state.securityWarningAccepted && !isBulkInstalling && bulkActionPlugins.isNotEmpty(),
                    onClick = {
                        val targetIds = bulkActionPlugins.map { it.metadata.id.value }
                        isBulkInstalling = true
                        bulkInstallMessage = null
                        message = null
                        scope.launch {
                            bulkInstallMessage = runCatching {
                                CloudStreamRepository.installAndEnablePlugins(targetIds).toUserMessage(copy)
                            }.getOrElse { error ->
                                error.message ?: copy.bulkInstallFailed
                            }
                            isBulkInstalling = false
                        }
                    },
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isBulkInstalling -> copy.bulkInstalling
                            bulkActionPlugins.isEmpty() -> copy.allInstalledAndActive
                            else -> copy.installAndEnableAll(bulkActionPlugins.size)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!state.securityWarningAccepted) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        copy.acceptSecurityWarningFailure,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                bulkInstallMessage?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (visiblePlugins.isEmpty()) {
            item(key = "cloudstream_no_matching_plugins") {
                var query by params.query
                var selectedLanguage by params.selectedLanguage
                var selectedType by params.selectedType
                NuvioSurfaceCard {
                    Text(
                        text = copy.noMatchingPluginsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = copy.noMatchingPluginsBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            query = ""
                            selectedLanguage = null
                            selectedType = null
                        },
                    ) {
                        Text(copy.clearSearchAndFilters)
                    }
                }
            }
        }
    } else if (!state.isRestored) {
        item(key = "cloudstream_providers_loading") {
            LaunchedEffect(Unit) { CloudStreamRepository.initializeInBackground() }
            CloudStreamLoadingCard(copy.providerLoading)
        }
    } else {
        item(key = "cloudstream_empty_providers") {
            NuvioSurfaceCard {
                Text(
                    text = copy.emptyProvidersTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = copy.emptyProvidersBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    items(visiblePlugins, key = { it.metadata.id.value }) { plugin ->
        CloudStreamPluginCard(
            plugin = plugin,
            securityWarningAccepted = state.securityWarningAccepted,
            pinnedSourceIds = pinnedSourceIds,
            copy = copy,
            onClick = {
                params.selectedPluginId.value = plugin.metadata.id.value
                // Opened from the hub: drop any stale repository selection so the
                // provider detail breadcrumb cannot point at an unrelated repository.
                params.selectedRepositoryUrl.value = null
                onPageChange(SettingsPage.CloudStreamProviderDetail)
            },
        )
    }
}

private fun CloudStreamBulkInstallResult.toUserMessage(copy: CloudStreamSettingsCopy): String {
    if (requestedCount == 0) return copy.noPluginsToInstall
    val enabledText = copy.enabledPluginCount(enabledCount)
    val installText = if (installedCount > 0) copy.installedOrUpdatedCount(installedCount) else ""
    val skippedText = if (skippedCount > 0) copy.pendingOperationCount(skippedCount) else ""
    val failureText = failures.firstOrNull()?.let { first ->
        copy.skippedFailureCount(failures.size, first.pluginName, first.message.localizedCloudStreamFailure(copy))
    }.orEmpty()
    return when {
        enabledCount > 0 -> "$enabledText$installText$skippedText$failureText."
        failures.isNotEmpty() -> {
            val first = failures.first()
            copy.noPluginEnabled(first.pluginName, first.message.localizedCloudStreamFailure(copy))
        }
        skippedCount > 0 -> copy.onlyPendingOperations(skippedCount)
        else -> copy.noPluginsToInstall
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.cloudStreamProviderDetailItems(
    params: CloudStreamSettingsContentParams,
    state: CloudStreamUiState,
    copy: CloudStreamSettingsCopy,
    pluginId: String?,
    selectedRepositoryUrl: String?,
    onPageChange: (SettingsPage) -> Unit,
) {
    // Repo detail and provider detail both have CloudStream as parentPage, so system back
    // from a provider opened inside a repository skips the repository. This breadcrumb
    // restores that step without changing parentPage semantics.
    if (selectedRepositoryUrl != null) {
        val repositoryName = state.repositories
            .firstOrNull { it.manifest.sourceUrl == selectedRepositoryUrl }
            ?.manifest?.name
        item(key = "cloudstream_provider_detail_repository_breadcrumb") {
            OutlinedButton(
                onClick = { onPageChange(SettingsPage.CloudStreamRepositoryDetail) },
            ) {
                Text(copy.backToRepository(repositoryName))
            }
        }
    }
    val plugin = pluginId?.let { id -> state.plugins.firstOrNull { it.metadata.id.value == id } }
    // Same restore race as repository detail: a provider detail entry can
    // compose before state is restored, and "not available" would then blame
    // the extension for a load that has not happened yet.
    if (plugin == null && !state.isRestored) {
        item(key = "cloudstream_provider_detail_loading") {
            LaunchedEffect(Unit) { CloudStreamRepository.initializeInBackground() }
            NuvioSurfaceCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = copy.providerLoading,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }
    if (plugin == null) {
        item(key = "cloudstream_provider_detail_missing") {
            NuvioSurfaceCard {
                Text(
                    text = copy.providerNotAvailableTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = copy.providerNotAvailableBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        params.selectedPluginId.value = null
                        onPageChange(SettingsPage.CloudStream)
                    },
                ) {
                    Text(copy.backToCloudStream)
                }
            }
        }
        return
    }
    item(key = "cloudstream_provider_detail_header") {
        NuvioSurfaceCard {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = plugin.metadata.iconUrl,
                    contentDescription = null,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        plugin.metadata.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        plugin.metadata.authors.joinToString().ifBlank { copy.unknownAuthor },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                plugin.metadata.description ?: copy.noDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (plugin.metadata.status) {
                    CloudStreamPluginStatus.Down -> NuvioInfoBadge(text = copy.statusDown)
                    CloudStreamPluginStatus.Slow -> NuvioInfoBadge(text = copy.statusSlow)
                    CloudStreamPluginStatus.BetaOnly -> NuvioInfoBadge(text = copy.statusBetaOnly)
                    CloudStreamPluginStatus.Ok, CloudStreamPluginStatus.Unknown -> Unit
                }
                NuvioInfoBadge(text = copy.currentVersion(plugin.metadata.version))
                plugin.installedVersion?.let { NuvioInfoBadge(text = copy.installedVersion(it)) }
                plugin.metadata.language?.let { NuvioInfoBadge(text = it.uppercase()) }
                plugin.metadata.rawTvTypes.forEach { NuvioInfoBadge(text = it) }
                val packageIntegrityFailed = isCloudStreamPackageIntegrityFailure(plugin.errorMessage)
                NuvioInfoBadge(
                    text = when {
                        packageIntegrityFailed -> copy.packageIntegrityFailure
                        plugin.metadata.fileHash != null && plugin.verified -> copy.sha256Verified
                        plugin.metadata.fileHash != null -> copy.hashUnverified
                        plugin.verified -> copy.packageChecked
                        else -> copy.packageUnchecked
                    },
                )
                NuvioInfoBadge(
                    text = when (plugin.compatibility.platformSupport) {
                        CloudStreamPlatformSupport.AndroidAndIos -> copy.androidAndIosCompatible
                        CloudStreamPlatformSupport.AndroidOnly -> copy.androidCompatible
                        CloudStreamPlatformSupport.Unsupported -> copy.runtimeIncompatible
                    },
                )
                plugin.metadata.fileSize?.let { NuvioInfoBadge(text = copy.fileSize(it)) }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = copy.compatibilityReason(plugin.compatibility.platformSupport),
                style = MaterialTheme.typography.bodySmall,
                color = if (plugin.compatibility.isRunnable) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            )
        }
    }
    item(key = "cloudstream_provider_detail_card") {
        CloudStreamPluginCard(
            plugin = plugin,
            securityWarningAccepted = state.securityWarningAccepted,
            pinnedSourceIds = params.sourcePreferences.pinnedSources.map { it.id }.toSet(),
            copy = copy,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.cloudStreamRepositoryDetailItems(
    params: CloudStreamSettingsContentParams,
    state: CloudStreamUiState,
    copy: CloudStreamSettingsCopy,
    requestedRepositoryUrl: String?,
    onPageChange: (SettingsPage) -> Unit,
) {
    val repository = requestedRepositoryUrl?.let { url -> state.repositories.firstOrNull { it.manifest.sourceUrl == url } }
    // A detail entry can compose before the process-wide repository state has been
    // restored (cold start / entry recreation). Showing "not available" then would
    // blame the repository for a load that has not happened yet.
    if (repository == null && !state.isRestored) {
        item(key = "cloudstream_repository_detail_loading") {
            LaunchedEffect(Unit) { CloudStreamRepository.initializeInBackground() }
            NuvioSurfaceCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = copy.repositoryLoading,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }
    if (repository == null) {
        item(key = "cloudstream_repository_detail_missing") {
            NuvioSurfaceCard {
                Text(
                    text = copy.repositoryNotAvailableTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = copy.repositoryNotAvailableBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        params.selectedRepositoryUrl.value = null
                        onPageChange(SettingsPage.CloudStream)
                    },
                ) {
                    Text(copy.backToCloudStream)
                }
            }
        }
        return
    }
    val manifest = repository.manifest
    // Non-null from here on: the detail body keys off the manifest URL it resolved.
    val repositoryUrl = manifest.sourceUrl
    val repositoryPlugins = state.plugins.filter { it.metadata.repositoryManifestUrl == repositoryUrl }
    val pinnedSourceIds = params.sourcePreferences.pinnedSources.map { it.id }.toSet()
    item(key = "cloudstream_repository_detail_header") {
        var showRemoveConfirm by remember(repositoryUrl) { mutableStateOf(false) }
        var editingUrl by remember(repositoryUrl) { mutableStateOf(repositoryUrl) }
        var isApplyingEdit by remember(repositoryUrl) { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        NuvioSurfaceCard {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = manifest.iconUrl,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        manifest.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        manifest.sourceUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            manifest.description?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NuvioInfoBadge(text = copy.repositoryPluginCount(repositoryPlugins.size))
                NuvioInfoBadge(text = copy.installedCount(repositoryPlugins.count { it.isInstalled }))
                NuvioInfoBadge(text = copy.runnableProviderCount(repositoryPlugins.count { it.isRunnable }))
                if (repository.isRefreshing) {
                    NuvioInfoBadge(text = copy.refreshingBadge)
                }
            }
            repository.errorMessage?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !repository.isRefreshing,
                    onClick = {
                        CloudStreamRepository.refreshRepository(repositoryUrl)
                        NuvioToastController.show(copy.repositoryRefreshing)
                    },
                ) {
                    Text(copy.refreshRepositoryContentDescription)
                }
                OutlinedButton(
                    enabled = !repository.isRefreshing,
                    onClick = { showRemoveConfirm = true },
                ) {
                    Text(copy.remove)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = copy.editRepositoryTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            NuvioInputField(
                value = editingUrl,
                onValueChange = { editingUrl = it },
                placeholder = "Repository URL, MegaProvider, or MegaRepo",
            )
            Spacer(Modifier.height(12.dp))
            NuvioPrimaryButton(
                text = if (isApplyingEdit) copy.repositoryLoading else copy.applyRepositoryChange,
                enabled = editingUrl.isNotBlank() && editingUrl.trim() != repositoryUrl && !isApplyingEdit,
                onClick = {
                    val requested = editingUrl.trim()
                    isApplyingEdit = true
                    scope.launch {
                        when (val result = CloudStreamRepository.addRepository(requested)) {
                            is AddCloudStreamRepositoryResult.Success -> {
                                CloudStreamRepository.removeRepository(repositoryUrl)
                                NuvioToastController.show(copy.repositoryAdded(result.repository.name))
                                params.selectedRepositoryUrl.value = null
                                onPageChange(SettingsPage.CloudStream)
                            }
                            is AddCloudStreamRepositoryResult.AlreadyAdded -> {
                                NuvioToastController.show(copy.repositoryAlreadyAdded())
                            }
                            is AddCloudStreamRepositoryResult.Error -> {
                                NuvioToastController.show(result.message)
                            }
                        }
                        isApplyingEdit = false
                    }
                },
            )
        }
        if (showRemoveConfirm) {
            CloudStreamConfirmRemoveSheet(
                title = manifest.name,
                body = copy.removeRepositoryConfirmBody(manifest.name),
                confirmText = copy.remove,
                cancelText = copy.cancel,
                onConfirm = {
                    CloudStreamRepository.removeRepository(repositoryUrl)
                    NuvioToastController.show(copy.repositoryRemoved(manifest.name))
                    params.selectedRepositoryUrl.value = null
                    onPageChange(SettingsPage.CloudStream)
                },
                onDismiss = { showRemoveConfirm = false },
            )
        }
    }
    if (repositoryPlugins.isEmpty()) {
        item(key = "cloudstream_repository_detail_empty") {
            NuvioSurfaceCard {
                Text(
                    text = copy.emptyRepositoryPluginsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = copy.emptyRepositoryPluginsBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        item(key = "cloudstream_repository_detail_plugins_header") {
            NuvioSectionLabel(copy.providersSectionTitle)
        }
        items(repositoryPlugins, key = { it.metadata.id.value }) { plugin ->
            CloudStreamPluginCard(
                plugin = plugin,
                securityWarningAccepted = state.securityWarningAccepted,
                pinnedSourceIds = pinnedSourceIds,
                copy = copy,
                onClick = {
                    params.selectedPluginId.value = plugin.metadata.id.value
                    onPageChange(SettingsPage.CloudStreamProviderDetail)
                },
            )
        }
    }
}

@Composable
private fun CloudStreamPluginCard(
    plugin: CloudStreamPluginItem,
    securityWarningAccepted: Boolean,
    pinnedSourceIds: Set<String>,
    copy: CloudStreamSettingsCopy,
    onClick: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val sourceId = remember(plugin.metadata.id.value) { cloudStreamAddonId(plugin.metadata.id.value) }
    val isPinnedSource = sourceId in pinnedSourceIds
    var showRemovePluginConfirm by remember(plugin.metadata.id.value) { mutableStateOf(false) }
    // Enable blockers mirror the repository gate in setPluginEnabled
    // (installed + verified + compatible + status.canInstall); the security
    // warning additionally gates installs. Incompatibility is already explained
    // by the compatibilityReason line below, so it is not repeated in the
    // disabled-reasons block under the buttons.
    val switchBlockers = buildList {
        if (!plugin.isInstalled) add(copy.notInstalledReason)
        if (plugin.isInstalled && !plugin.verified) add(copy.unverifiedReason)
        if (!plugin.metadata.status.canInstall) add(copy.pluginDownFailure)
        if (!plugin.compatibility.isRunnable) add(copy.compatibilityReason(plugin.compatibility.platformSupport))
    }
    val actionBlockers = buildList {
        if (!securityWarningAccepted) add(copy.acceptSecurityWarningFailure)
        if (!plugin.metadata.status.canInstall) add(copy.pluginDownFailure)
        // notInstalledReason is a switch blocker (see switchBlockers): for an
        // uninstalled plugin the Install button is enabled once the security
        // warning is accepted, so it must not be listed under the actions.
        if (plugin.isInstalled && !plugin.verified) add(copy.unverifiedReason)
    }
    NuvioSurfaceCard(
        modifier = if (onClick != null) {
            Modifier.clickable { onClick() }
        } else {
            Modifier
        },
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = plugin.metadata.iconUrl,
                contentDescription = null,
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(plugin.metadata.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    plugin.metadata.authors.joinToString().ifBlank { copy.unknownAuthor },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Pinning requires an installed plugin; an existing pin stays
                // removable after the package is removed.
                if (plugin.isInstalled || isPinnedSource) {
                    NuvioIconActionButton(
                        icon = Icons.Rounded.PushPin,
                        contentDescription = if (isPinnedSource) copy.unpinSource else copy.pinSource,
                        tint = if (isPinnedSource) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        onClick = {
                            if (isPinnedSource) {
                                StreamSourcePreferencesRepository.unpinSource(sourceId)
                                NuvioToastController.show(copy.sourceUnpinned(plugin.metadata.name))
                            } else {
                                StreamSourcePreferencesRepository.pinSource(sourceId, plugin.metadata.name)
                                NuvioToastController.show(copy.sourcePinned(plugin.metadata.name))
                            }
                        },
                    )
                }
                Switch(
                    checked = plugin.enabled,
                    // Include status.canInstall so a Down plugin cannot be toggled into
                    // the repository's silent-stay-off path; switchBlockers below
                    // explains why the switch is disabled. Disabled while installing so
                    // a late toggle cannot be overridden by the post-install re-enable.
                    enabled = plugin.isInstalled && plugin.verified && plugin.compatibility.isRunnable &&
                        plugin.metadata.status.canInstall && !plugin.isInstalling,
                    onCheckedChange = { targetEnabled ->
                        CloudStreamRepository.setPluginEnabled(plugin.metadata.id.value, targetEnabled)
                        val blockedReason = if (targetEnabled) switchBlockers.firstOrNull() else null
                        NuvioToastController.show(
                            blockedReason ?: if (targetEnabled) {
                                copy.pluginEnabledToast(plugin.metadata.name)
                            } else {
                                copy.pluginDisabledToast(plugin.metadata.name)
                            },
                        )
                    },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            plugin.metadata.description ?: copy.noDescription,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (plugin.metadata.status) {
                CloudStreamPluginStatus.Down -> NuvioInfoBadge(text = copy.statusDown)
                CloudStreamPluginStatus.Slow -> NuvioInfoBadge(text = copy.statusSlow)
                CloudStreamPluginStatus.BetaOnly -> NuvioInfoBadge(text = copy.statusBetaOnly)
                CloudStreamPluginStatus.Ok, CloudStreamPluginStatus.Unknown -> Unit
            }
            NuvioInfoBadge(text = copy.currentVersion(plugin.metadata.version))
            plugin.installedVersion?.let { NuvioInfoBadge(text = copy.installedVersion(it)) }
            plugin.metadata.language?.let { NuvioInfoBadge(text = it.uppercase()) }
            plugin.metadata.rawTvTypes.forEach { NuvioInfoBadge(text = it) }
            NuvioInfoBadge(
                text = when {
                    plugin.metadata.fileHash != null && plugin.verified -> copy.sha256Verified
                    plugin.metadata.fileHash != null -> copy.hashUnverified
                    plugin.verified -> copy.packageChecked
                    else -> copy.packageUnchecked
                },
            )
            NuvioInfoBadge(
                text = when (plugin.compatibility.platformSupport) {
                    CloudStreamPlatformSupport.AndroidAndIos -> copy.androidAndIosCompatible
                    CloudStreamPlatformSupport.AndroidOnly -> copy.androidCompatible
                    CloudStreamPlatformSupport.Unsupported -> copy.runtimeIncompatible
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = copy.compatibilityReason(plugin.compatibility.platformSupport),
            style = MaterialTheme.typography.bodySmall,
            color = if (plugin.compatibility.isRunnable) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        )
        plugin.errorMessage
            ?.takeUnless { isCloudStreamPackageIntegrityFailure(it) }
            ?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    it.localizedCloudStreamFailure(copy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        if (actionBlockers.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            actionBlockers.forEach { reason ->
                Text(reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                // Per-plugin Install/Update/Reinstall eligibility matches the bulk gate
                // (bulkActionPlugins above): canInstall + isRunnable, plus the security
                // warning accepted and not already installing.
                enabled = securityWarningAccepted && !plugin.isInstalling &&
                    plugin.metadata.status.canInstall && plugin.compatibility.isRunnable,
                onClick = {
                    scope.launch {
                        val wasEnabled = plugin.enabled
                        val result = if (plugin.hasUpdate) {
                            CloudStreamRepository.updatePlugin(plugin.metadata.id.value)
                        } else {
                            CloudStreamRepository.installPlugin(plugin.metadata.id.value)
                        }
                        // The install commit re-derives `enabled` from the current
                        // plugin entry (CloudStreamRepository.kt:1019), so a
                        // reinstall/update can silently drop a user-enabled
                        // plugin. The bulk path already re-enables explicitly
                        // (CloudStreamRepository.kt:587); do the same here.
                        if (result is CloudStreamInstallResult.Success && wasEnabled && !result.plugin.enabled) {
                            CloudStreamRepository.setPluginEnabled(plugin.metadata.id.value, true)
                        }
                        NuvioToastController.show(
                            when (result) {
                                is CloudStreamInstallResult.Success -> copy.pluginInstalled(result.plugin.metadata.name)
                                is CloudStreamInstallResult.Error -> result.message.localizedCloudStreamFailure(copy)
                            },
                        )
                    }
                },
            ) {
                Text(
                    when {
                        plugin.isInstalling -> copy.downloading
                        plugin.hasUpdate -> copy.update
                        plugin.isInstalled -> copy.reinstall
                        else -> copy.install
                    },
                )
            }
            if (plugin.isInstalled) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { showRemovePluginConfirm = true },
                ) {
                    Text(copy.remove)
                }
            }
        }
    }
    if (showRemovePluginConfirm) {
        CloudStreamConfirmRemoveSheet(
            title = plugin.metadata.name,
            body = copy.removePluginConfirmBody(plugin.metadata.name),
            confirmText = copy.remove,
            cancelText = copy.cancel,
            onConfirm = {
                CloudStreamRepository.removePlugin(plugin.metadata.id.value)
                NuvioToastController.show(copy.pluginRemoved(plugin.metadata.name))
            },
            onDismiss = { showRemovePluginConfirm = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CloudStreamConfirmRemoveSheet(
    title: String,
    body: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    NuvioModalBottomSheet(
        onDismissRequest = {
            coroutineScope.launch {
                dismissNuvioBottomSheet(sheetState = sheetState, onDismiss = onDismiss)
            }
        },
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = nuvioSafeBottomPadding(16.dp)),
        ) {
            Text(
                text = title,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = body,
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            NuvioBottomSheetDivider()
            NuvioBottomSheetActionRow(
                title = cancelText,
                onClick = {
                    coroutineScope.launch {
                        dismissNuvioBottomSheet(sheetState = sheetState, onDismiss = onDismiss)
                    }
                },
            )
            NuvioBottomSheetActionRow(
                icon = Icons.Rounded.Delete,
                title = confirmText,
                onClick = {
                    onConfirm()
                    coroutineScope.launch {
                        dismissNuvioBottomSheet(sheetState = sheetState, onDismiss = onDismiss)
                    }
                },
            )
        }
    }
}

private class CloudStreamSettingsCopy private constructor(
    private val turkish: Boolean,
) {
    val sectionTitle: String =
        if (turkish) "CloudStream / CS3" else "CloudStream / CS3"
    val repositoriesSectionTitle: String =
        if (turkish) "CS3 repositoryleri" else "CS3 repositories"
    val discoveredRepositoriesSectionTitle: String =
        if (turkish) "Bulunan repositoryler" else "Discovered repositories"
    val providersSectionTitle: String =
        if (turkish) "CS3 providerları" else "CS3 providers"
    val sectionDescription: String =
        if (turkish) {
            "Standart .cs3 paketleri indirilen üçüncü taraf kodudur. Android full sürümü bu paketleri CloudStream çalışma zamanı ile çalıştırabilir; iOS yalnızca uygulamaya derlenmiş uyumluluk adaptörlerini kullanabilir. Yalnızca güvendiğiniz depoları ve eklentileri kurun."
        } else {
            "Standard .cs3 packages are downloaded third-party code. Android full builds can run them with the embedded CloudStream runtime; iOS can only use compatibility adapters compiled into the app. Only install repositories and plugins you trust."
        }
    val autoUpdateTitle: String = if (turkish) "Kurulu eklentileri otomatik güncelle" else "Automatically update installed extensions"
    val autoUpdateDescription: String = if (turkish) {
        "Etkin olduğunda Mew, Ana Sayfa açılışında uyumlu yeni sürümleri denetler. Her etkin profil için denetim en fazla altı saatte bir yapılır."
    } else {
        "When enabled, Mew checks for newer compatible versions on Home startup, at most once every six hours per active profile."
    }
    val securityWarningTitle: String =
        if (turkish) "Üçüncü taraf kod güvenlik uyarısı" else "Third-party code security warning"
    val securityWarningBody: String =
        if (turkish) {
            "Repository ve eklentiler Mew tarafından yönetilmez. Yalnızca güvendiğiniz kaynakları ekleyin. Paket denetlenmeden provider etkinleştirilemez."
        } else {
            "Repositories and plugins are not managed by Mew. Only add sources you trust. A provider cannot be enabled until its package is checked."
        }
    val acceptSecurityWarning: String =
        if (turkish) "Uyarıyı okudum ve kabul ediyorum" else "I have read and accept the warning"
    val addRepositoryTitle: String =
        if (turkish) "CloudStream repository ekle" else "Add CloudStream repository"
    val editRepositoryTitle: String =
        if (turkish) "Repository bağlantısını düzenle" else "Edit repository link"
    val repositoryLoading: String =
        if (turkish) "Repository okunuyor…" else "Reading repository..."
    val providerLoading: String =
        if (turkish) "Uzantı okunuyor…" else "Reading extension..."
    val applyRepositoryChange: String =
        if (turkish) "Değişikliği uygula" else "Apply changes"
    val addRepository: String =
        if (turkish) "Repository ekle" else "Add repository"
    val repositoryRefreshing: String =
        if (turkish) "Repository yenileniyor." else "Refreshing repository."
    val refreshingBadge: String =
        if (turkish) "Yenileniyor" else "Refreshing"
    val repositoryDiscoveryFailed: String =
        if (turkish) "Repository listesi yüklenemedi." else "Repository list could not be loaded."
    val installRepository: String =
        if (turkish) "Kur" else "Install"
    val editRepositoryContentDescription: String =
        if (turkish) "Repository düzenle" else "Edit repository"
    val refreshRepositoryContentDescription: String =
        if (turkish) "Repository yenile" else "Refresh repository"
    val removeRepositoryContentDescription: String =
        if (turkish) "Repository kaldır" else "Remove repository"
    val searchAndFilterTitle: String =
        if (turkish) "Eklenti ara ve filtrele" else "Search and filter plugins"
    val searchPlaceholder: String =
        if (turkish) "Eklenti, açıklama veya yazar ara" else "Search plugin, description, or author"
    val allLanguages: String =
        if (turkish) "Tüm diller" else "All languages"
    val allTypes: String =
        if (turkish) "Tüm türler" else "All types"
    val bulkInstallFailed: String =
        if (turkish) "Toplu kurulum tamamlanamadı." else "Bulk install could not be completed."
    val bulkInstalling: String =
        if (turkish) "Toplu kurulum yapılıyor…" else "Bulk install in progress..."
    val allInstalledAndActive: String =
        if (turkish) "Tümü kurulu ve aktif" else "Everything is installed and active"
    val noPluginsToInstall: String =
        if (turkish) "Kurulacak eklenti bulunamadı." else "No plugins to install."
    val emptyRepositoriesTitle: String =
        if (turkish) "Henüz repository yok" else "No repositories yet"
    val emptyRepositoriesBody: String =
        if (turkish) {
            "CloudStream eklentilerine göz atmak ve kurmak için yukarıdan bir repository URL'si ekleyin."
        } else {
            "Add a repository URL above to browse and install CloudStream extensions."
        }
    val emptyProvidersTitle: String =
        if (turkish) "Henüz eklenti yok" else "No extensions yet"
    val emptyProvidersBody: String =
        if (turkish) {
            "Bir repository ekleyip kurduğunuzda CloudStream eklentileri burada görünecek."
        } else {
            "Install a repository and its CloudStream extensions will appear here."
        }
    val noMatchingPluginsTitle: String =
        if (turkish) "Aramanızla eşleşen eklenti yok" else "No extensions match your search"
    val noMatchingPluginsBody: String =
        if (turkish) {
            "Farklı bir arama terimi deneyin veya filtreleri temizleyin."
        } else {
            "Try a different search term or clear the filters."
        }
    val clearSearchAndFilters: String =
        if (turkish) "Aramayı ve filtreleri temizle" else "Clear search and filters"
    val groupStreamsByRepositoryTitle: String =
        if (turkish) "Akışları repository'ye göre grupla" else "Group streams by repository"
    val groupStreamsByRepositoryBody: String =
        if (turkish) {
            "CloudStream akış gruplamasını etkiler: sağlayıcıları repository'lerine göre birleştirir."
        } else {
            "Affects CloudStream stream grouping: merges providers by their repository."
        }
    val providerNotAvailableTitle: String =
        if (turkish) "Eklenti kullanılamıyor" else "Extension not available"
    val providerNotAvailableBody: String =
        if (turkish) {
            "Bu eklenti artık kurulu değil veya kaldırıldı."
        } else {
            "This extension is no longer installed or was removed."
        }
    val packageIntegrityFailure: String =
        if (turkish) "Paket bütünlüğü doğrulanamadı - Yeniden yükleyin" else "Package integrity failed - Reinstall"
    val repositoryNotAvailableTitle: String =
        if (turkish) "Repository kullanılamıyor" else "Repository not available"
    val repositoryNotAvailableBody: String =
        if (turkish) {
            "Bu repository artık ekli değil."
        } else {
            "This repository is no longer added."
        }
    val backToCloudStream: String =
        if (turkish) "CloudStream'e dön" else "Back to CloudStream"
    fun backToRepository(name: String?): String = when {
        name == null -> if (turkish) "Repository'e dön" else "Back to repository"
        turkish -> "$name deposuna dön"
        else -> "Back to $name"
    }
    val emptyRepositoryPluginsTitle: String =
        if (turkish) "Bu repository'de henüz eklenti yok" else "No extensions in this repository yet"
    val emptyRepositoryPluginsBody: String =
        if (turkish) {
            "Bu repository'den gelen eklentiler burada görünecek."
        } else {
            "Extensions from this repository will appear here."
        }

    fun repositoryPluginCount(count: Int): String =
        if (turkish) "$count eklenti" else "$count extensions"

    fun fileSize(bytes: Long): String =
        // >= 999_500 renders as "1.0 MB" because the KB branch rounds to the
        // nearest thousand: 999_500..999_999 would otherwise display "1000 KB".
        if (bytes >= 999_500L) {
            val tenths = (bytes + 50_000) / 100_000
            "${tenths / 10}.${tenths % 10} MB"
        } else {
            "${(bytes + 500) / 1_000} KB"
        }

    val unknownAuthor: String =
        if (turkish) "Yazar belirtilmemiş" else "Author not specified"
    val noDescription: String =
        if (turkish) "Açıklama yok." else "No description."
    val sha256Verified: String =
        if (turkish) "SHA-256 doğrulandı" else "SHA-256 verified"
    val hashUnverified: String =
        if (turkish) "Hash doğrulanmadı" else "Hash unverified"
    val packageChecked: String =
        if (turkish) "Paket denetlendi" else "Package checked"
    val packageUnchecked: String =
        if (turkish) "Paket denetlenmedi" else "Package unchecked"
    val androidAndIosCompatible: String =
        if (turkish) "Android + iOS uyumlu" else "Android + iOS compatible"
    val androidCompatible: String =
        if (turkish) "Android uyumlu" else "Android compatible"
    val runtimeIncompatible: String =
        if (turkish) "Runtime uyumsuz" else "Runtime incompatible"
    val statusDown: String =
        if (turkish) "Kapalı" else "Down"
    val statusSlow: String =
        if (turkish) "Yavaş" else "Slow"
    val statusBetaOnly: String =
        if (turkish) "Yalnızca beta" else "Beta only"
    val downloading: String =
        if (turkish) "İndiriliyor…" else "Downloading..."
    val update: String =
        if (turkish) "Güncelle" else "Update"
    val reinstall: String =
        if (turkish) "Yeniden kur" else "Reinstall"
    val install: String =
        if (turkish) "Kur" else "Install"
    val remove: String =
        if (turkish) "Kaldır" else "Remove"
    val cancel: String =
        if (turkish) "Vazgeç" else "Cancel"
    val notInstalledReason: String =
        if (turkish) {
            "Bu eklentiyi etkinleştirmeden veya sabitlemeden önce kurun."
        } else {
            "Install this plugin before enabling or pinning it."
        }
    val unverifiedReason: String =
        if (turkish) "Bu eklenti henüz doğrulanmadı." else "This plugin is not verified yet."
    val pinSource: String =
        if (turkish) "Kaynağı sabitle" else "Pin source"
    val unpinSource: String =
        if (turkish) "Kaynak sabitlemesini kaldır" else "Unpin source"
    val acceptSecurityWarningFailure: String =
        if (turkish) "Üçüncü taraf eklenti güvenlik uyarısını kabul edin." else "Accept the third-party plugin security warning."
    val pluginNotFoundFailure: String =
        if (turkish) "Eklenti bulunamadı." else "Plugin was not found."
    val pluginDownFailure: String =
        if (turkish) "Bu eklenti şu anda kapalı görünüyor." else "This plugin appears to be down."
    val packageEnableFailure: String =
        if (turkish) {
            "Paket kuruldu ama doğrulama/uyumluluk şartları nedeniyle aktif edilemedi."
        } else {
            "The package was installed, but could not be enabled because verification or compatibility checks failed."
        }

    fun repositoryCount(count: Int): String =
        if (turkish) "$count repository" else "$count repositories"

    fun installedCount(count: Int): String =
        if (turkish) "$count kurulu" else "$count installed"

    fun runnableProviderCount(count: Int): String =
        if (turkish) "$count çalışabilir provider" else "$count runnable providers"

    fun repositoryAdded(name: String): String =
        if (turkish) "$name eklendi." else "$name added."

    fun repositoryAlreadyAdded(): String =
        if (turkish) "Bu repository zaten eklendi." else "This repository is already added."

    fun repositoriesDiscovered(count: Int): String =
        if (turkish) "$count repository bulundu." else "Found $count repositories."

    fun installAndEnableAll(count: Int): String =
        if (turkish) "Tümünü kur ve aktif et ($count)" else "Install and enable all ($count)"

    fun enabledPluginCount(count: Int): String =
        if (turkish) "$count eklenti aktif edildi" else "$count plugins enabled"

    fun installedOrUpdatedCount(count: Int): String =
        if (turkish) ", $count paket kuruldu/güncellendi" else ", $count packages installed/updated"

    fun pendingOperationCount(count: Int): String =
        if (turkish) ", $count işlem zaten sürüyor" else ", $count operations already in progress"

    fun skippedFailureCount(count: Int, pluginName: String, message: String): String =
        if (turkish) {
            ". $count eklenti atlandı: $pluginName - $message"
        } else {
            ". $count plugins skipped: $pluginName - $message"
        }

    fun noPluginEnabled(pluginName: String, message: String): String =
        if (turkish) {
            "Hiçbir eklenti aktif edilemedi: $pluginName - $message"
        } else {
            "No plugins could be enabled: $pluginName - $message"
        }

    fun onlyPendingOperations(count: Int): String =
        if (turkish) "$count işlem zaten sürüyor." else "$count operations are already in progress."

    fun currentVersion(version: Int): String =
        if (turkish) "Güncel v$version" else "Current v$version"

    fun installedVersion(version: Int): String =
        if (turkish) "Kurulu v$version" else "Installed v$version"

    fun compatibilityReason(platformSupport: CloudStreamPlatformSupport): String =
        when (platformSupport) {
            CloudStreamPlatformSupport.AndroidAndIos -> {
                if (turkish) {
                    "Bu provider, Mew içine derlenmiş incelenmiş çapraz platform adaptörü kullanır."
                } else {
                    "This provider has a reviewed cross-platform adapter compiled into Mew."
                }
            }
            CloudStreamPlatformSupport.AndroidOnly -> {
                if (turkish) {
                    "Android full sürümü bu standart CloudStream .cs3 paketini gömülü CloudStream çalışma zamanı ile çalıştırır."
                } else {
                    "Android full builds execute this standard CloudStream .cs3 package with the embedded CloudStream runtime."
                }
            }
            CloudStreamPlatformSupport.Unsupported -> {
                if (turkish) {
                    "Bu standart .cs3 paketi Android DEX kodu içerir ve iOS üzerinde çalışamaz."
                } else {
                    "This standard .cs3 package contains Android DEX code, which cannot run on iOS."
                }
            }
        }

    fun pluginInstalled(name: String): String =
        if (turkish) "$name paketi denetlendi ve kuruldu." else "$name package was checked and installed."

    fun repositoryRemoved(name: String): String =
        if (turkish) "$name repositoryu kaldırıldı." else "$name repository removed."

    fun removeRepositoryConfirmBody(name: String): String =
        if (turkish) {
            "$name repositoryu kaldırılsın mı? Eklentileri ve kurulu paketleri de kaldırılacak."
        } else {
            "Remove the $name repository? Its plugins and their installed packages will also be removed."
        }

    fun removePluginConfirmBody(name: String): String =
        if (turkish) {
            "$name kaldırılsın mı? Kurulu paket silinecek; repository kaydı kalır ve yeniden kurabilirsiniz."
        } else {
            "Remove $name? The installed package will be deleted; the repository entry stays and you can install it again."
        }

    fun pluginRemoved(name: String): String =
        if (turkish) "$name kaldırıldı." else "$name removed."

    fun sourcePinned(name: String): String =
        if (turkish) "$name sabitlendi." else "$name pinned."

    fun sourceUnpinned(name: String): String =
        if (turkish) "$name sabitlemesi kaldırıldı." else "$name unpinned."

    fun pluginEnabledToast(name: String): String =
        if (turkish) "$name etkinleştirildi." else "$name enabled."

    fun pluginDisabledToast(name: String): String =
        if (turkish) "$name devre dışı bırakıldı." else "$name disabled."

    companion object {
        fun forLanguage(language: AppLanguage): CloudStreamSettingsCopy =
            CloudStreamSettingsCopy(turkish = language == AppLanguage.TURKISH)
    }
}

private fun String.localizedCloudStreamFailure(copy: CloudStreamSettingsCopy): String =
    if (isCloudStreamPackageIntegrityFailure(this)) {
        copy.packageIntegrityFailure
    } else when (this) {
        "Accept the third-party plugin security warning before installation",
        "Accept the third-party plugin security warning.",
        "Üçüncü taraf eklenti güvenlik uyarısını kabul edin." -> copy.acceptSecurityWarningFailure
        "CloudStream plugin was not found",
        "Plugin was not found.",
        "Eklenti bulunamadı." -> copy.pluginNotFoundFailure
        "This CloudStream plugin is marked as down",
        "This plugin appears to be down.",
        "Bu eklenti şu anda kapalı görünüyor." -> copy.pluginDownFailure
        "The package was installed, but could not be enabled because verification or compatibility checks failed.",
        "Paket kuruldu ama doğrulama/uyumluluk şartları nedeniyle aktif edilemedi." -> copy.packageEnableFailure
        else -> this
    }

@Composable
private fun CloudStreamLoadingCard(label: String) {
    NuvioSurfaceCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CloudStreamFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .selectable(
                selected = selected,
                role = Role.Checkbox,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
