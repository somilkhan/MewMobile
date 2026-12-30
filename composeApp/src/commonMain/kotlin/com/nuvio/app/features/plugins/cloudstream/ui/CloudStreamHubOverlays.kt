package com.nuvio.app.features.plugins.cloudstream.ui

// Mew: modal sheets of the CloudStream hub (add/edit repository, repository actions,
// confirmations, security warning, filters & advanced). Hosted next to the hub, not
// inside a lazy item, so they survive scrolling.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioBottomSheetActionRow
import com.nuvio.app.core.ui.NuvioBottomSheetDivider
import com.nuvio.app.core.ui.NuvioInputField
import com.nuvio.app.core.ui.NuvioModalBottomSheet
import com.nuvio.app.core.ui.dismissNuvioBottomSheet
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.nuvioSafeBottomPadding
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.home.HomeRepository
import com.nuvio.app.features.plugins.cloudstream.CloudStreamRepositoryInputKind
import com.nuvio.app.features.plugins.cloudstream.CloudStreamSort
import com.nuvio.app.features.plugins.cloudstream.classifyCloudStreamRepositoryInput
import com.nuvio.app.features.settings.NuvioCloudStreamHomeMode
import com.nuvio.app.features.settings.NuvioEnhancedSettingsRepository
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.nuvio_enhanced_cloudstream_home_always
import nuvio.composeapp.generated.resources.nuvio_enhanced_cloudstream_home_auto
import nuvio.composeapp.generated.resources.nuvio_enhanced_cloudstream_home_off
import nuvio.composeapp.generated.resources.nuvio_enhanced_cloudstream_home_title
import org.jetbrains.compose.resources.stringResource

internal const val CLOUDSTREAM_HUB_REPOSITORY_INPUT_TAG = "cloudstream_hub_repository_input"
internal const val CLOUDSTREAM_HUB_REPOSITORY_SUBMIT_TAG = "cloudstream_hub_repository_submit"
internal const val CLOUDSTREAM_HUB_CONFIRM_TAG = "cloudstream_hub_confirm"

@Composable
internal fun CloudStreamHubOverlays(model: CloudStreamHubModel, controller: CloudStreamHubController) {
    val modal = controller.modal ?: return
    val copy = model.copy
    val dismiss = { controller.modal = null }
    when (modal) {
        is CloudStreamHubModal.AddRepository -> RepositoryInputSheet(
            editingUrl = null,
            prefill = modal.prefill,
            model = model,
            controller = controller,
            onDismiss = dismiss,
        )
        is CloudStreamHubModal.EditRepository -> RepositoryInputSheet(
            editingUrl = modal.repositoryUrl,
            prefill = modal.repositoryUrl,
            model = model,
            controller = controller,
            onDismiss = dismiss,
        )
        is CloudStreamHubModal.RepositoryActions -> {
            val repository = model.state.repositories.firstOrNull { it.manifest.sourceUrl == modal.repositoryUrl }
            if (repository == null) {
                dismiss()
            } else {
                RepositoryActionsSheet(model, controller, repository.manifest.sourceUrl, repository.manifest.name, onDismiss = dismiss)
            }
        }
        is CloudStreamHubModal.RepositoryError -> HubSheet(onDismiss = dismiss) { close ->
            SheetTitle(modal.repositoryName.ifBlank { copy.repositoryErrorTitle })
            SheetBody(modal.message)
            SheetButtons {
                val url = modal.repositoryUrl
                if (url != null) {
                    CloudStreamPillButton(
                        text = copy.retry,
                        onClick = { controller.refreshRepository(url); close() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    CloudStreamPillButton(
                        text = copy.remove,
                        primary = false,
                        onClick = { controller.requestRemoveRepository(url, modal.repositoryName) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TextButton(onClick = close, modifier = Modifier.fillMaxWidth()) { Text(copy.cancel) }
            }
        }
        is CloudStreamHubModal.ConfirmRemoveRepository -> ConfirmSheet(
            title = modal.repositoryName,
            body = copy.removeRepositoryConfirmBody(modal.repositoryName),
            copy = copy,
            onConfirm = { controller.removeRepository(modal.repositoryUrl, modal.repositoryName) },
            onDismiss = dismiss,
        )
        is CloudStreamHubModal.ConfirmRemoveInstalled -> ConfirmSheet(
            title = modal.repositoryName,
            body = copy.removeInstalledPluginsConfirmBody(modal.repositoryName),
            copy = copy,
            onConfirm = { controller.removeInstalledInRepository(modal.repositoryUrl, modal.repositoryName) },
            onDismiss = dismiss,
        )
        is CloudStreamHubModal.ConfirmRemovePlugin -> ConfirmSheet(
            title = modal.pluginName,
            body = copy.removePluginConfirmBody(modal.pluginName),
            copy = copy,
            onConfirm = { controller.removePlugin(modal.pluginId) },
            onDismiss = dismiss,
        )
        is CloudStreamHubModal.SecurityWarning -> HubSheet(onDismiss = dismiss) { close ->
            SheetTitle(copy.securityWarningTitle, color = MaterialTheme.nuvio.colors.danger)
            SheetBody(copy.securityWarningBody)
            SheetButtons {
                CloudStreamPillButton(
                    text = copy.acceptAndContinue,
                    onClick = { controller.acceptSecurityWarning(modal.onAccepted) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "cloudstream_hub_security_accept",
                )
                TextButton(onClick = close, modifier = Modifier.fillMaxWidth()) { Text(copy.cancel) }
            }
        }
        CloudStreamHubModal.Advanced -> AdvancedSheet(model, controller, onDismiss = dismiss)
    }
}

// Shared Nuvio sheet/clipboard APIs; same as the rest of the app.
@Suppress("DEPRECATION")
/** Standard hub sheet; [content] receives an animated close action. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HubSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { dismissNuvioBottomSheet(sheetState, onDismiss) } }
    NuvioModalBottomSheet(onDismissRequest = close, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = nuvioSafeBottomPadding(16.dp))) {
            content(close)
        }
    }
}

@Composable
private fun SheetTitle(text: String, color: androidx.compose.ui.graphics.Color? = null) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = color ?: MaterialTheme.nuvio.colors.textPrimary,
    )
}

@Composable
private fun SheetBody(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 20.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.nuvio.colors.textSecondary,
    )
}

@Composable
private fun SheetButtons(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun ConfirmSheet(
    title: String,
    body: String,
    copy: CloudStreamHubCopy,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    HubSheet(onDismiss = onDismiss) { close ->
        SheetTitle(title)
        SheetBody(body)
        SheetButtons {
            CloudStreamPillButton(
                text = copy.remove,
                onClick = {
                    onConfirm()
                    close()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = CLOUDSTREAM_HUB_CONFIRM_TAG,
            )
            TextButton(onClick = close, modifier = Modifier.fillMaxWidth()) { Text(copy.cancel) }
        }
    }
}

// Shared Nuvio sheet/clipboard APIs; same as the rest of the app.
@Suppress("DEPRECATION")
@Composable
private fun RepositoryInputSheet(
    editingUrl: String?,
    prefill: String,
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
    onDismiss: () -> Unit,
) {
    val copy = model.copy
    val clipboard = LocalClipboardManager.current
    var text by remember(editingUrl, prefill) {
        mutableStateOf(
            when {
                editingUrl != null -> editingUrl
                prefill.isNotBlank() -> prefill
                // Prefill only what looks like a repository link, never arbitrary clipboard text.
                else -> clipboard.getText()?.text?.trim()?.takeIf { it.startsWith("http", ignoreCase = true) && !it.any(Char::isWhitespace) }.orEmpty()
            },
        )
    }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val kind = classifyCloudStreamRepositoryInput(text)
    HubSheet(onDismiss = onDismiss) { close ->
        fun submit() {
            if (busy || kind == CloudStreamRepositoryInputKind.Blank || kind == CloudStreamRepositoryInputKind.Invalid) return
            busy = true
            error = null
            controller.submitRepository(text, editingUrl) { result ->
                busy = false
                if (result == null) close() else error = result
            }
        }
        SheetTitle(if (editingUrl != null) copy.editRepositoryTitle else copy.addRepositoryTitle)
        if (editingUrl == null) SheetBody(copy.repositoryExplainer)
        Spacer(Modifier.height(12.dp))
        Column(Modifier.padding(horizontal = 20.dp)) {
            NuvioInputField(
                value = text,
                onValueChange = {
                    text = it
                    error = null
                },
                placeholder = copy.repositoryInputPlaceholder,
                modifier = Modifier.testTag(CLOUDSTREAM_HUB_REPOSITORY_INPUT_TAG),
                trailingContent = {
                    if (text.isEmpty()) {
                        IconButton(onClick = { text = clipboard.getText()?.text?.trim().orEmpty() }) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = copy.paste)
                        }
                    } else {
                        IconButton(onClick = { text = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = copy.clear)
                        }
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            val hint = when (kind) {
                CloudStreamRepositoryInputKind.Blank -> copy.inputHintBlank
                CloudStreamRepositoryInputKind.Discovery -> copy.inputHintDiscovery
                CloudStreamRepositoryInputKind.ShortCode -> copy.inputHintShortCode
                CloudStreamRepositoryInputKind.Url -> copy.inputHintUrl
                CloudStreamRepositoryInputKind.Invalid -> copy.inputHintInvalid
            }
            Text(
                text = error ?: hint,
                style = MaterialTheme.typography.bodySmall,
                color = if (error != null || kind == CloudStreamRepositoryInputKind.Invalid) {
                    MaterialTheme.nuvio.colors.danger
                } else {
                    MaterialTheme.nuvio.colors.textMuted
                },
                modifier = Modifier.testTag("cloudstream_hub_repository_hint"),
            )
        }
        SheetButtons {
            CloudStreamPillButton(
                text = when {
                    busy -> copy.repositoryLoading
                    editingUrl != null -> copy.applyRepositoryChange
                    kind == CloudStreamRepositoryInputKind.Discovery -> copy.findRepositories
                    else -> copy.addRepository
                },
                busy = busy,
                enabled = kind != CloudStreamRepositoryInputKind.Blank && kind != CloudStreamRepositoryInputKind.Invalid,
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth(),
                testTag = CLOUDSTREAM_HUB_REPOSITORY_SUBMIT_TAG,
            )
            if (editingUrl == null) {
                CloudStreamPillButton(
                    text = copy.findRepositories,
                    primary = false,
                    icon = Icons.Rounded.Search,
                    onClick = {
                        close()
                        controller.openFindRepositories()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// Shared Nuvio sheet/clipboard APIs; same as the rest of the app.
@Suppress("DEPRECATION")
@Composable
private fun RepositoryActionsSheet(
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
    url: String,
    name: String,
    onDismiss: () -> Unit,
) {
    val copy = model.copy
    val clipboard = LocalClipboardManager.current
    val installed = model.state.plugins.count { it.metadata.repositoryManifestUrl == url && it.isInstalled }
    HubSheet(onDismiss = onDismiss) { close ->
        SheetTitle(name)
        NuvioBottomSheetActionRow(
            title = copy.copyRepositoryLink,
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                clipboard.setText(AnnotatedString("$name : $url"))
                controller.notify(copy.repositoryLinkCopied)
                close()
            },
        )
        NuvioBottomSheetActionRow(
            title = copy.editRepositoryTitle,
            icon = Icons.Rounded.Edit,
            onClick = { controller.modal = CloudStreamHubModal.EditRepository(url) },
        )
        NuvioBottomSheetActionRow(
            title = copy.refreshRepositoryContentDescription,
            icon = Icons.Rounded.Refresh,
            onClick = {
                controller.refreshRepository(url)
                close()
            },
        )
        NuvioBottomSheetDivider()
        if (installed > 0) {
            NuvioBottomSheetActionRow(
                title = copy.removeInstalledPlugins,
                icon = Icons.Rounded.DeleteSweep,
                onClick = { controller.requestRemoveInstalled(url, name) },
            )
        }
        NuvioBottomSheetActionRow(
            title = copy.removeRepositoryContentDescription,
            icon = Icons.Rounded.Delete,
            onClick = { controller.requestRemoveRepository(url, name) },
            modifier = Modifier.testTag("cloudstream_hub_repository_remove"),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedSheet(
    model: CloudStreamHubModel,
    controller: CloudStreamHubController,
    onDismiss: () -> Unit,
) {
    val copy = model.copy
    val tokens = MaterialTheme.nuvio
    HubSheet(onDismiss = onDismiss) { close ->
        SheetTitle(copy.advancedTitle)
        AdvancedSection(copy.sortTitle)
        CloudStreamChipRow {
            CloudStreamSort.entries.forEach { sort ->
                CloudStreamCountChip(
                    label = copy.sort(sort),
                    count = null,
                    selected = controller.sort == sort,
                    onClick = { controller.sort = sort },
                )
            }
        }
        val languages = model.snapshot.languages
        if (languages.size > 1) {
            AdvancedSection(copy.languagesTitle)
            FlowRow(
                modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CloudStreamCountChip(
                    label = copy.allLanguages,
                    count = null,
                    selected = controller.filter.languages.isEmpty(),
                    onClick = { controller.filter = controller.filter.copy(languages = emptySet()) },
                )
                languages.forEach { language ->
                    val selected = language in controller.filter.languages
                    CloudStreamCountChip(
                        label = language.uppercase(),
                        count = null,
                        selected = selected,
                        onClick = {
                            val current = controller.filter.languages
                            controller.filter = controller.filter.copy(
                                languages = if (selected) current - language else current + language,
                            )
                        },
                    )
                }
            }
        }
        AdvancedSection(stringResource(Res.string.nuvio_enhanced_cloudstream_home_title))
        val modes = listOf(
            NuvioCloudStreamHomeMode.Always to stringResource(Res.string.nuvio_enhanced_cloudstream_home_always),
            NuvioCloudStreamHomeMode.Auto to stringResource(Res.string.nuvio_enhanced_cloudstream_home_auto),
            NuvioCloudStreamHomeMode.Off to stringResource(Res.string.nuvio_enhanced_cloudstream_home_off),
        )
        CloudStreamChipRow {
            modes.forEach { (mode, label) ->
                CloudStreamCountChip(
                    label = label,
                    count = null,
                    selected = model.homeMode == mode,
                    onClick = { NuvioEnhancedSettingsRepository.setCloudStreamOnHome(mode) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        AdvancedSwitchRow(copy.technicalDetails, copy.technicalDetailsDescription, controller.showTechnicalDetails) {
            controller.showTechnicalDetails = it
        }
        AdvancedSwitchRow(copy.autoUpdateTitle, copy.autoUpdateDescription, model.state.autoUpdatesEnabled) {
            CloudStreamRepository.setAutoUpdatesEnabled(it)
        }
        AdvancedSwitchRow(copy.hideNsfwTitle, copy.hideNsfwDescription, model.state.hideNsfw) {
            CloudStreamRepository.setHideNsfw(it)
        }
        AdvancedSection(copy.maintenanceTitle)
        NuvioBottomSheetActionRow(
            title = copy.checkUpdatesNow,
            icon = Icons.Rounded.SystemUpdate,
            onClick = {
                controller.checkForUpdatesNow()
                close()
            },
        )
        NuvioBottomSheetActionRow(
            title = copy.refreshAllRepositories,
            icon = Icons.Rounded.Refresh,
            onClick = {
                controller.refreshAll()
                close()
            },
        )
        NuvioBottomSheetActionRow(
            title = copy.findRepositories,
            icon = Icons.Rounded.Search,
            onClick = {
                close()
                controller.openFindRepositories()
            },
        )
        if (model.snapshot.homeSelection.checkedProviderId != null) {
            NuvioBottomSheetActionRow(
                title = copy.resetHomeSource,
                icon = Icons.Rounded.Home,
                onClick = {
                    close()
                    controller.selectHomeSource(null)
                },
            )
        }
        val openSettings = controller.onOpenSettings
        if (openSettings != null) {
            NuvioBottomSheetActionRow(
                title = copy.openInSettings,
                icon = Icons.Rounded.Settings,
                onClick = {
                    close()
                    openSettings()
                },
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(copy.sectionDescription, style = MaterialTheme.typography.bodySmall, color = tokens.colors.textMuted)
        }
    }
}

@Composable
private fun AdvancedSection(title: String) {
    CloudStreamHubSectionTitle(title, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
}

@Composable
private fun AdvancedSwitchRow(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.nuvio.colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = cloudStreamSwitchColors())
    }
}
