package com.nuvio.app.features.settings

// Mew: Sources Hub. Settings > Content & Discovery starts with one "Add a source link"
// box that sends any pasted link to the right page, and each source row shows a live
// count of what is added there.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.builtinsources.BuiltInSourcesRepository
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.plugins.PluginRepository
import com.nuvio.app.features.sources.SourceLinkAddResult
import com.nuvio.app.features.sources.SourceLinkAdder
import com.nuvio.app.features.sources.SourceLinkKind
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.sources_hub_add_button
import nuvio.composeapp.generated.resources.sources_hub_add_field
import nuvio.composeapp.generated.resources.sources_hub_add_help
import nuvio.composeapp.generated.resources.sources_hub_add_title
import nuvio.composeapp.generated.resources.sources_hub_added_addon
import nuvio.composeapp.generated.resources.sources_hub_added_cloudstream
import nuvio.composeapp.generated.resources.sources_hub_added_plugins
import nuvio.composeapp.generated.resources.sources_hub_adding
import nuvio.composeapp.generated.resources.sources_hub_already_added
import nuvio.composeapp.generated.resources.sources_hub_count
import nuvio.composeapp.generated.resources.sources_hub_count_on
import nuvio.composeapp.generated.resources.sources_hub_failed
import nuvio.composeapp.generated.resources.sources_hub_needs_addons_page
import nuvio.composeapp.generated.resources.sources_hub_not_in_build
import nuvio.composeapp.generated.resources.sources_hub_not_recognised
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SourcesHubAddLinkCard(isTablet: Boolean) {
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val padding = if (isTablet) 20.dp else 16.dp

    SettingsSection(title = stringResource(Res.string.sources_hub_add_title), isTablet = isTablet) {
        SettingsGroup(isTablet = isTablet) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = padding, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(Res.string.sources_hub_add_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.nuvio.colors.textMuted,
                )
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it; message = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy,
                    label = { Text(stringResource(Res.string.sources_hub_add_field)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                )
                Button(
                    enabled = !busy && link.isNotBlank(),
                    onClick = {
                        busy = true
                        message = null
                        scope.launch {
                            val result = runCatching { SourceLinkAdder.add(link) }
                                .getOrElse { SourceLinkAddResult.Failed(SourceLinkKind.Addon, it.message ?: "error") }
                            message = describe(result)
                            if (result is SourceLinkAddResult.Added || result is SourceLinkAddResult.AlreadyAdded) link = ""
                            busy = false
                        }
                    },
                ) {
                    Text(stringResource(Res.string.sources_hub_add_button))
                }
                val status = if (busy) stringResource(Res.string.sources_hub_adding) else message
                if (status != null) {
                    Text(text = status, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

private suspend fun describe(result: SourceLinkAddResult): String = when (result) {
    is SourceLinkAddResult.Added -> when (result.kind) {
        SourceLinkKind.Addon -> getString(Res.string.sources_hub_added_addon, result.name)
        SourceLinkKind.PluginRepository -> getString(Res.string.sources_hub_added_plugins, result.name)
        SourceLinkKind.CloudStreamRepository -> getString(Res.string.sources_hub_added_cloudstream, result.name)
    }
    SourceLinkAddResult.AlreadyAdded -> getString(Res.string.sources_hub_already_added)
    SourceLinkAddResult.NeedsAddonsPage -> getString(Res.string.sources_hub_needs_addons_page)
    is SourceLinkAddResult.NotInThisBuild -> getString(Res.string.sources_hub_not_in_build)
    SourceLinkAddResult.NotRecognised -> getString(Res.string.sources_hub_not_recognised)
    is SourceLinkAddResult.Failed -> getString(Res.string.sources_hub_failed, result.message.take(160))
}

/** Live counts shown next to each source row. */
internal data class SourcesHubCounts(
    val addons: Int,
    val pluginRepos: Int,
    val cloudStreamRepos: Int,
    val builtInOn: Int,
    val builtInTotal: Int,
)

@Composable
internal fun rememberSourcesHubCounts(): SourcesHubCounts {
    val addons by remember { AddonRepository.uiState }.collectAsStateWithLifecycle()
    val plugins by remember { PluginRepository.initialize(); PluginRepository.uiState }.collectAsStateWithLifecycle()
    val cloudStream by remember { CloudStreamRepository.initializeInBackground(); CloudStreamRepository.uiState }.collectAsStateWithLifecycle()
    val builtIn by remember { BuiltInSourcesRepository.uiState }.collectAsStateWithLifecycle()
    val builtInOn = if (builtIn.preferences.enabled) {
        builtIn.sources.count { builtIn.preferences.isSourceEnabled(it) }
    } else {
        0
    }
    return SourcesHubCounts(
        addons = addons.addons.size,
        pluginRepos = plugins.repositories.size,
        cloudStreamRepos = cloudStream.repositories.size,
        builtInOn = builtInOn,
        builtInTotal = builtIn.sources.size,
    )
}

@Composable
internal fun sourcesHubCountText(count: Int): String = stringResource(Res.string.sources_hub_count, count)

@Composable
internal fun sourcesHubOnText(on: Int, total: Int): String = stringResource(Res.string.sources_hub_count_on, on, total)
