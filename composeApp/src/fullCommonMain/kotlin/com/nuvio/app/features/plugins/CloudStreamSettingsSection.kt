package com.nuvio.app.features.plugins

// Mew: Settings > CloudStream. A thin adapter over the shared CloudStream hub
// (features/plugins/cloudstream/ui): the same items the Home "Browse source" sheet
// renders, routed through the Settings pages so repository/extension taps open the
// detail pages and the system back button returns to the hub.

import androidx.compose.foundation.lazy.LazyListScope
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
        item(key = CLOUDSTREAM_ADDON_METADATA_TOGGLE_KEY) { CloudStreamAddonMetadataToggle(copy = params.model.copy) } // Mew hook
    }
    cloudStreamHubItems(
        model = params.model,
        controller = controller,
        route = route,
        includeTabs = true,
    )
}
