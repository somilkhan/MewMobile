package com.nuvio.app.features.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MewHubModelTest {
    private fun groups(
        settings: NuvioEnhancedSettingsUiState = NuvioEnhancedSettingsUiState(),
        diagnosticsAvailable: Boolean = true,
    ): List<MewHubGroup> = MewHubModel.groups(settings, diagnosticsAvailable)

    @Test
    fun groupsFollowDirectionAOrder() {
        assertEquals(
            listOf(
                MewHubGroupId.Experience,
                MewHubGroupId.AppAndData,
                MewHubGroupId.HelpAndCommunity,
            ),
            groups().map { it.id },
        )
    }

    @Test
    fun everySectionIsOneDestination() {
        val destinations = groups()
            .flatMap { it.entries }
            .filterIsInstance<MewHubEntry.SectionEntry>()
            .map { it.section }

        assertEquals(8, destinations.size)
        assertEquals(MewSettingsSection.entries.filter { it != MewSettingsSection.Hub }.toSet(), destinations.toSet())
        assertEquals(destinations.size, destinations.distinct().size)
    }

    @Test
    fun diagnosticsIsFilteredWhenUnsupported() {
        val destinations = groups(diagnosticsAvailable = false)
            .flatMap { it.entries }
            .filterIsInstance<MewHubEntry.SectionEntry>()
            .map { it.section }

        assertEquals(7, destinations.size)
        assertTrue(MewSettingsSection.Diagnostics !in destinations)
    }

    @Test
    fun newCountsFollowHighlightsAndSharedFeaturesCountOnce() {
        val fresh = NuvioEnhancedSettingsUiState()
        val freshGroups = groups(fresh)
        assertTrue(freshGroups.first { it.id == MewHubGroupId.Experience }.newCount > 0)

        // GitHub and Telegram both represent CommunityLinks: one new feature, one count.
        val help = freshGroups.first { it.id == MewHubGroupId.HelpAndCommunity }
        assertEquals(1, help.newCount)

        val allSeen = fresh.copy(
            seenFeatureIds = NuvioEnhancedFeature.entries.mapTo(mutableSetOf()) { it.id },
        )
        assertEquals(0, groups(allSeen).sumOf { it.newCount })
        assertEquals(0, groups(fresh.copy(featureHighlightsEnabled = false)).sumOf { it.newCount })
    }

    @Test
    fun everyNavigableSectionHasAStateSummary() {
        val settings = NuvioEnhancedSettingsUiState()
        MewSettingsSection.entries
            .filter { it != MewSettingsSection.Hub }
            .forEach { section ->
                assertNotNull(section.summary(settings), "${section.name} has no hub summary")
            }
    }
}
