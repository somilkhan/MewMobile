package com.nuvio.app.features.library

import com.nuvio.app.features.settings.NuvioEnhancedSettingsUiState
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MewLibraryEnhancedGatesTest {
    @Test
    fun defaultsShowNothingAndSkipScan() {
        val s = NuvioEnhancedSettingsUiState()
        assertFalse(s.libraryHealthVisible())
        assertFalse(s.libraryReleaseRadarVisible())
        assertFalse(s.libraryEnhancedSurfacesActive())
    }

    @Test
    fun healthAndDigestAreIndependent() {
        val health = NuvioEnhancedSettingsUiState(libraryHealthEnabled = true)
        assertTrue(health.libraryHealthVisible())
        assertFalse(health.libraryReleaseRadarVisible())
        assertTrue(health.libraryEnhancedSurfacesActive())
        val digest = NuvioEnhancedSettingsUiState(releaseRadarDigestEnabled = true)
        assertTrue(digest.libraryReleaseRadarVisible())
        assertFalse(digest.libraryHealthVisible())
    }

    @Test
    fun masterSwitchDisablesLibrarySurfaces() {
        val s = NuvioEnhancedSettingsUiState(
            enhancedHomeFeaturesEnabled = false,
            libraryHealthEnabled = true,
            releaseRadarDigestEnabled = true,
        )
        assertFalse(s.libraryEnhancedSurfacesActive())
    }
}
