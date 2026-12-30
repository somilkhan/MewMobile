package com.nuvio.app.features.settings

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Guards that every repository-management action stays reachable in the hub. */
class CloudStreamRepositoryMenuTest {
    private val hub: String by lazy { CloudStreamHubSources.all() }
    private val overlays: String by lazy { CloudStreamHubSources.file("CloudStreamHubOverlays.kt") }
    private val items: String by lazy { CloudStreamHubSources.file("CloudStreamHubItems.kt") }

    @Test
    fun hubExposesAddFindRefreshAndUpdateAll() {
        assertTrue(hub.contains("copy.addRepository"))
        assertTrue(hub.contains("copy.findRepositories"))
        assertTrue(overlays.contains("copy.refreshAllRepositories"))
        assertTrue(overlays.contains("copy.checkUpdatesNow"))
        assertTrue(items.contains("copy.updateAll"))
    }

    @Test
    fun repositoryActionsSheetOffersCopyEditRefreshRemove() {
        val block = overlays.substringAfter("private fun RepositoryActionsSheet(")
            .substringBefore("private fun AdvancedSheet(")
        assertTrue(block.contains("copy.copyRepositoryLink"))
        assertTrue(block.contains("CloudStreamHubModal.EditRepository(url)"))
        assertTrue(block.contains("controller.refreshRepository(url)"))
        assertTrue(block.contains("controller.requestRemoveInstalled("))
        assertTrue(block.contains("controller.requestRemoveRepository("))
    }

    @Test
    fun editSheetIsTheSharedRepositoryInputSheet() {
        assertTrue(overlays.contains("is CloudStreamHubModal.EditRepository -> RepositoryInputSheet("))
        assertTrue(overlays.contains("is CloudStreamHubModal.AddRepository -> RepositoryInputSheet("))
        assertFalse(hub.contains("editingRepositoryUrl"))
    }

    @Test
    fun noGlobalModalStoresRemain() {
        assertFalse(hub.contains("CloudStreamModalStore"))
        assertFalse(hub.contains("RepositoryDetailActionsState"))
    }

    @Test
    fun destructiveActionsConfirmAndOfferUndo() {
        assertTrue(overlays.contains("CloudStreamHubModal.ConfirmRemoveRepository ->"))
        assertTrue(overlays.contains("CloudStreamHubModal.ConfirmRemoveInstalled ->"))
        assertTrue(overlays.contains("CloudStreamHubModal.ConfirmRemovePlugin ->"))
        val controller = CloudStreamHubSources.file("CloudStreamHubController.kt")
        assertTrue(Regex("""copy\.undo""").findAll(controller).count() >= 3, "remove plugin/repository/installed must offer Undo")
    }

    @Test
    fun settingsAdapterRoutesDetailPagesAndKeepsTutorialHook() {
        val adapter = CloudStreamHubSources.pluginsDirectory().resolve("CloudStreamSettingsSection.kt").readText()
        assertTrue(adapter.contains("SettingsPage.CloudStreamRepositoryDetail ->"))
        assertTrue(adapter.contains("SettingsPage.CloudStreamProviderDetail ->"))
        assertTrue(adapter.contains("MewTutorialCloudStreamHook()"))
        assertTrue(adapter.contains("cloudStreamHubItems("), "Settings must reuse the shared hub items")
    }
}
