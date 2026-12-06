package com.nuvio.app.features.player

import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerOrientationPreferenceTest {
    @Test
    fun toggleChangesPortraitStateAndCanToggleBack() {
        PlayerOrientationPreference.reset()
        assertEquals(false, PlayerOrientationPreference.portrait.value)
        PlayerOrientationPreference.toggle()
        assertEquals(true, PlayerOrientationPreference.portrait.value)
        PlayerOrientationPreference.toggle()
        assertEquals(false, PlayerOrientationPreference.portrait.value)
        PlayerOrientationPreference.reset()
    }

    @Test
    fun resetClearsToggleSession() {
        PlayerOrientationPreference.reset()
        PlayerOrientationPreference.toggle()
        PlayerOrientationPreference.reset()
        assertEquals(false, PlayerOrientationPreference.portrait.value)
    }
}
