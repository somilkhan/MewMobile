package com.nuvio.app.features.settings

import com.nuvio.app.features.details.MetaScreenSettingsUiState
import com.nuvio.app.features.home.HomeCatalogSettingsUiState
import com.nuvio.app.features.player.PlayerSettingsUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MewPreviewSummaryTest {
    private val state = MewLivePreviewState(
        enhanced = NuvioEnhancedSettingsUiState(),
        home = HomeCatalogSettingsUiState(),
        details = MetaScreenSettingsUiState(),
        player = PlayerSettingsUiState(),
    )

    private val previewSections = listOf(
        MewSettingsSection.Home,
        MewSettingsSection.Hero,
        MewSettingsSection.Details,
        MewSettingsSection.Player,
        MewSettingsSection.App,
    )

    @Test
    fun previewSectionsHaveNonEmptyStableSummaries() {
        previewSections.forEach { section ->
            val summary = sectionPreviewSummary(section, state)
            assertTrue(summary.isNotBlank(), "${section.name} has an empty preview summary")
            assertEquals(summary, sectionPreviewSummary(section, state), "${section.name} is not stable")
        }
    }

    @Test
    fun nonPreviewSectionsHaveNoSummary() {
        assertEquals("", sectionPreviewSummary(MewSettingsSection.Hub, state))
        assertEquals("", sectionPreviewSummary(MewSettingsSection.Downloads, state))
    }
}
