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
        NuvioEnhancedSettingsRepository.setDownloadsWifiOnly(false)
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.downloadsWifiOnly)
        NuvioEnhancedSettingsRepository.setDownloadsWifiOnly(true)
        assertTrue(NuvioEnhancedSettingsRepository.uiState.value.downloadsWifiOnly)

        NuvioEnhancedSettingsRepository.markAllFeaturesSeen()
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.hasNewFeatures)
        assertEquals(false, NuvioEnhancedSettingsRepository.uiState.value.isNew(NuvioEnhancedFeature.HeroControlsV2))
    }
}
