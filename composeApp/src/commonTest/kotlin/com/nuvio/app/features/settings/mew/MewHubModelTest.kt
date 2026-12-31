package com.nuvio.app.features.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MewHubModelTest {
    private val studioPages = listOf(
        SettingsPage.MewHero,
        SettingsPage.MewDetails,
        SettingsPage.MewStudioRows,
        SettingsPage.MewStudioNav,
        SettingsPage.MewStudioTypography,
        SettingsPage.MewStudioPresets,
    )

    private fun groups(
        settings: NuvioEnhancedSettingsUiState = NuvioEnhancedSettingsUiState(),
        diagnosticsAvailable: Boolean = true,
        sourcesAvailable: Boolean = true,
        pages: List<SettingsPage> = studioPages,
    ): List<MewHubGroup> = MewHubModel.groups(settings, diagnosticsAvailable, sourcesAvailable, pages)

    @Test
    fun oneHubWithLookFirst() {
        assertEquals(
            listOf(
                MewHubGroupId.Look,
                MewHubGroupId.Features,
                MewHubGroupId.Sources,
                MewHubGroupId.Presets,
                MewHubGroupId.Data,
                MewHubGroupId.Community,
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
    fun studioPagesAreListedOnceAndHeroDetailsStayInTheirSections() {
        val all = MewHubModel.destinations(groups())
        assertEquals(all.size, all.distinct().size, "duplicate hub destinations: $all")
        studioPages.forEach { assertTrue(it in all, "$it missing from hub") }
        val look = groups().first { it.id == MewHubGroupId.Look }.entries
        assertTrue(look.none { it is MewHubEntry.StudioEntry && it.page in MewHubModel.HostedBySections })
        val presets = groups().first { it.id == MewHubGroupId.Presets }.entries
        assertTrue(MewHubEntry.StudioEntry(SettingsPage.MewStudioPresets) in presets)
        assertTrue(MewHubEntry.ActionEntry(MewHubAction.ResetLook) in presets)
    }

    @Test
    fun sourcesOnlyWhenTheBuildShipsThem() {
        val withSources = groups(sourcesAvailable = true)
        assertTrue(SettingsPage.CloudStream in MewHubModel.destinations(withSources))
        val without = groups(sourcesAvailable = false)
        assertFalse(without.any { it.id == MewHubGroupId.Sources })
        assertFalse(SettingsPage.CloudStream in MewHubModel.destinations(without))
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
        assertTrue(freshGroups.first { it.id == MewHubGroupId.Look }.newCount > 0)

        // GitHub and Telegram both represent CommunityLinks: one new feature, one count.
        val help = freshGroups.first { it.id == MewHubGroupId.Community }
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
