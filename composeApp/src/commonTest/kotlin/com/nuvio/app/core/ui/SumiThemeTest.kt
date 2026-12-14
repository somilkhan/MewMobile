package com.nuvio.app.core.ui

import com.nuvio.app.features.profiles.ProfileBackgroundPreset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SumiThemeTest {
    @Test
    fun sumiBackdropRoundTripsForStorage() {
        assertEquals(ProfileBackgroundPreset.SUMI, ProfileBackgroundPreset.fromStoredValue("enhanced-mesh://sumi"))
        assertTrue(AppTheme.entries.isNotEmpty())
    }
}
