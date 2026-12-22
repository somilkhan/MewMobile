package com.nuvio.app.features.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NuvioEnhancedSettingsRepositoryTest {
    @Test
    fun cinematicDetailHeaderAndNuvioReadAreMutuallyExclusive() {
        NuvioEnhancedSettingsRepository.setNuvioReadEnabled(true)
        assertTrue(NuvioEnhancedSettingsRepository.uiState.value.nuvioReadEnabled)
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.cinematicDetailHeaderEnabled)

        NuvioEnhancedSettingsRepository.setCinematicDetailHeaderEnabled(true)
        assertTrue(NuvioEnhancedSettingsRepository.uiState.value.cinematicDetailHeaderEnabled)
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.nuvioReadEnabled)

        NuvioEnhancedSettingsRepository.setNuvioReadEnabled(true)
        assertTrue(NuvioEnhancedSettingsRepository.uiState.value.nuvioReadEnabled)
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.cinematicDetailHeaderEnabled)
    }

    @Test
    fun posterArtAndStreamingShowcaseHeroAreMutuallyExclusive() {
        NuvioEnhancedSettingsRepository.setPosterArtHeroEnabled(true)
        assertTrue(NuvioEnhancedSettingsRepository.uiState.value.posterArtHeroEnabled)
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.streamingShowcaseHeroEnabled)

        NuvioEnhancedSettingsRepository.setStreamingShowcaseHeroEnabled(true)
        assertTrue(NuvioEnhancedSettingsRepository.uiState.value.streamingShowcaseHeroEnabled)
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.posterArtHeroEnabled)
    }

    @Test
    fun markFeatureSeenAndMarkAllSeenUpdateBadgeState() {
        NuvioEnhancedSettingsRepository.setSeasonBatchDownloadEnabled(false)
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.seasonBatchDownloadEnabled)
        NuvioEnhancedSettingsRepository.setSeasonBatchDownloadEnabled(true)
        assertTrue(NuvioEnhancedSettingsRepository.uiState.value.seasonBatchDownloadEnabled)

        NuvioEnhancedSettingsRepository.markAllFeaturesSeen()
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.hasNewFeatures)
        assertEquals(false, NuvioEnhancedSettingsRepository.uiState.value.isNew(NuvioEnhancedFeature.HeroControlsV2))
    }

    @Test
    fun markAllSeenZeroesEveryHubCount() {
        NuvioEnhancedSettingsRepository.markAllFeaturesSeen()
        val groups = MewHubModel.groups(
            NuvioEnhancedSettingsRepository.uiState.value,
            diagnosticsAvailable = true,
        )
        assertTrue(groups.all { it.newCount == 0 })
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.hasNewFeatures)
    }

    @Test
    fun highlightsOffZeroesEveryHubCount() {
        NuvioEnhancedSettingsRepository.setFeatureHighlightsEnabled(false)
        try {
            val groups = MewHubModel.groups(
                NuvioEnhancedSettingsRepository.uiState.value,
                diagnosticsAvailable = true,
            )
            assertTrue(groups.all { it.newCount == 0 })
        } finally {
            NuvioEnhancedSettingsRepository.setFeatureHighlightsEnabled(true)
        }
    }
}
