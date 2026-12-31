package com.nuvio.app.features.plugins

import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubRoute
import com.nuvio.app.features.settings.CloudStreamSettingsSelection
import com.nuvio.app.features.settings.SettingsPage
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Review P0-1: repository and provider detail pages were unreachable because the Settings
 * adapter ignored `page`. A card tap must open the detail page and that page must render the
 * matching hub route.
 */
class CloudStreamSettingsRouteTest {
    @Test
    fun repositoryTapOpensRepositoryDetailPage() {
        val page = cloudStreamSettingsPageFor(CloudStreamHubRoute.Repository("https://repo.example/repo.json"))
        assertEquals(SettingsPage.CloudStreamRepositoryDetail, page)
        assertEquals("https://repo.example/repo.json", CloudStreamSettingsSelection.repositoryUrl.value)
        assertEquals(
            CloudStreamHubRoute.Repository("https://repo.example/repo.json"),
            cloudStreamSettingsRoute(page, CloudStreamSettingsSelection.repositoryUrl.value, null),
        )
    }

    @Test
    fun providerTapOpensProviderDetailPage() {
        val page = cloudStreamSettingsPageFor(CloudStreamHubRoute.Plugin("repo#CineStream"))
        assertEquals(SettingsPage.CloudStreamProviderDetail, page)
        assertEquals(
            CloudStreamHubRoute.Plugin("repo#CineStream"),
            cloudStreamSettingsRoute(page, null, CloudStreamSettingsSelection.pluginId.value),
        )
    }

    @Test
    fun hubPageRendersMainRoute() {
        assertEquals(SettingsPage.CloudStream, cloudStreamSettingsPageFor(CloudStreamHubRoute.Main))
        assertEquals(CloudStreamHubRoute.Main, cloudStreamSettingsRoute(SettingsPage.CloudStream, "x", "y"))
    }
}
