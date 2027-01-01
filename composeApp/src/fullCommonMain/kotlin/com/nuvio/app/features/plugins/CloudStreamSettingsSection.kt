package com.nuvio.app.features.plugins

// Mew: Settings > CloudStream. A thin adapter over the shared CloudStream hub
// (features/plugins/cloudstream/ui): the same items the Home "Browse source" sheet
// renders, routed through the Settings pages so repository/extension taps open the
// detail pages and the system back button returns to the hub.

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.details.MewCloudStreamAddonMetadataSettings
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubCard
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubCopy
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubHorizontalPadding
import com.nuvio.app.features.plugins.cloudstream.ui.cloudStreamSwitchColors
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubRoute
import com.nuvio.app.features.plugins.cloudstream.ui.cloudStreamHubItems
import com.nuvio.app.features.settings.CloudStreamSettingsContentParams
import com.nuvio.app.features.settings.CloudStreamSettingsSelection
import com.nuvio.app.features.settings.SettingsPage
import com.nuvio.app.features.tutorial.MewTutorialCloudStreamHook // Mew hook

/** Maps a Settings page (plus the process-wide selection) to the hub route it shows. */
internal fun cloudStreamSettingsRoute(
    page: SettingsPage,
    selectedRepositoryUrl: String?,
    selectedPluginId: String?,
): CloudStreamHubRoute = when (page) {
    SettingsPage.CloudStreamRepositoryDetail -> CloudStreamHubRoute.Repository(selectedRepositoryUrl.orEmpty())
    SettingsPage.CloudStreamProviderDetail -> CloudStreamHubRoute.Plugin(selectedPluginId.orEmpty())
    else -> CloudStreamHubRoute.Main
}

/** The Settings page a hub navigation request opens; also records the selection. */
internal fun cloudStreamSettingsPageFor(route: CloudStreamHubRoute): SettingsPage = when (route) {
    CloudStreamHubRoute.Main -> SettingsPage.CloudStream
    is CloudStreamHubRoute.Repository -> {
        CloudStreamSettingsSelection.repositoryUrl.value = route.repositoryUrl
        SettingsPage.CloudStreamRepositoryDetail
    }
    is CloudStreamHubRoute.Plugin -> {
        CloudStreamSettingsSelection.pluginId.value = route.pluginId
        SettingsPage.CloudStreamProviderDetail
    }
}

internal fun LazyListScope.cloudStreamSettingsItems(
    params: CloudStreamSettingsContentParams,
    page: SettingsPage,
    onPageChange: (SettingsPage) -> Unit,
) {
    val controller = params.controller
    controller.externalNavigator = { route -> onPageChange(cloudStreamSettingsPageFor(route)) }
    val route = cloudStreamSettingsRoute(
        page = page,
        selectedRepositoryUrl = params.selectedRepositoryUrl,
        selectedPluginId = params.selectedPluginId,
    )
    if (page == SettingsPage.CloudStream) {
        item(key = "cloudstream_tutorial_hook") {
            MewTutorialCloudStreamHook() // Mew hook
        }
        item(key = CLOUDSTREAM_ADDON_METADATA_TOGGLE_KEY) {
            CloudStreamAddonMetadataToggle(copy = params.model.copy)
        }
    }
    cloudStreamHubItems(
        model = params.model,
        controller = controller,
        route = route,
        includeTabs = true,
    )
}

internal const val CLOUDSTREAM_ADDON_METADATA_TOGGLE_KEY = "cs_hub_addon_metadata"
internal const val CLOUDSTREAM_ADDON_METADATA_TOGGLE_TAG = "cloudstream_addon_metadata_toggle"

/** Mew: opt-in add-on metadata for CloudStream titles (default OFF, persisted). */
@Composable
private fun CloudStreamAddonMetadataToggle(copy: CloudStreamHubCopy) {
    val enabled by remember {
        MewCloudStreamAddonMetadataSettings.ensureLoaded()
        MewCloudStreamAddonMetadataSettings.enabled
    }.collectAsStateWithLifecycle()
    CloudStreamHubCard(modifier = Modifier.padding(horizontal = CloudStreamHubHorizontalPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(copy.addonMetadataTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    copy.addonMetadataDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.nuvio.colors.textSecondary,
                )
            }
            Switch(
                colors = cloudStreamSwitchColors(),
                checked = enabled,
                onCheckedChange = MewCloudStreamAddonMetadataSettings::setEnabled,
                modifier = Modifier
                    .testTag(CLOUDSTREAM_ADDON_METADATA_TOGGLE_TAG)
                    .semantics { contentDescription = copy.addonMetadataTitle },
            )
        }
    }
}
