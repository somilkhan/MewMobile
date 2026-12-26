package com.nuvio.app.features.settings

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamRepositoryMenuTest {
    private val sectionSource: String by lazy { pluginsDir().resolve("CloudStreamSettingsSection.kt").readText() }

    @Test
    fun managementMenuExposesAddRefreshUpdateDiscover() {
        assertTrue(sectionSource.contains("copy.addRepository"))
        assertTrue(sectionSource.contains("copy.discoverRepositories"))
        assertTrue(sectionSource.contains("copy.refreshAllRepositories"))
        assertTrue(sectionSource.contains("copy.updateAllPlugins"))
    }

    @Test
    fun editSheetOpensFromRepositoryRowAndCloses() {
        assertTrue(sectionSource.contains("CloudStreamRepositoryEditSheet("))
        assertTrue(sectionSource.contains("CloudStreamModal.EditRepository("))
        assertFalse(sectionSource.contains("editingRepositoryUrl"))
    }

    @Test
    fun repositoryDetailHasNoDuplicateRefreshOrRemoveActionControls() {
        val detailBlock = sectionSource.substringAfter("private fun LazyListScope.cloudStreamRepositoryDetailItems(")
            .substringBefore("private fun CloudStreamPluginCard(")
        assertFalse(detailBlock.contains("copy.editRepositoryTitle"), "detail must not render edit title")
        assertFalse(detailBlock.contains("CloudStreamRepository.refreshRepository(repositoryUrl)"), "detail must not render refresh action")
        assertFalse(detailBlock.contains("copy.removeRepositoryContentDescription"), "detail must not render remove icon action")
        assertTrue(detailBlock.contains("removeInstalledPlugins"), "detail must expose remove installed plugins action")
    }

    @Test
    fun providerDetailHasSinglePluginCard() {
        val providerBlock = sectionSource.substringAfter("private fun LazyListScope.cloudStreamProviderDetailItems(")
            .substringBefore("private fun LazyListScope.cloudStreamRepositoryDetailItems(")
        val cardCalls = Regex("""CloudStreamPluginCard\(""").findAll(providerBlock).count()
        assertTrue(cardCalls == 1, "expected one plugin card, found $cardCalls")
        assertFalse(providerBlock.contains("cloudstream_provider_detail_header"))
    }

    private fun pluginsDir(): File {
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { it.resolve("composeApp/src/fullCommonMain/kotlin/com/nuvio/app/features/plugins") }
            .firstOrNull { it.isDirectory }
            ?.let { return it }
        error("Could not find plugins source directory from ${File("").absolutePath}")
    }
}
