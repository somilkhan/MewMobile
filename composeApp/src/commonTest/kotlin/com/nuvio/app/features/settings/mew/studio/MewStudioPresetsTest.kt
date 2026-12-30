package com.nuvio.app.features.settings

import com.nuvio.app.core.ui.MewMotionIntensity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class MewStudioPresetsTest {
    private val legacyOff = NuvioEnhancedSettingsUiState()

    @Test
    fun classicIsTheDefaultLook() {
        assertEquals(MewStudioSettings(), MewStudioPreset.Classic.applyTo(MewStudioSettings()))
        val changed = MewStudioSettings(effects = MewEffectsStudio(ambientGlow = true), ui = MewStudioUiPrefs(pickerAsList = true))
        val reset = MewStudioPreset.Classic.applyTo(changed)
        assertTrue(reset.isDefaultLook)
        assertTrue(reset.ui.pickerAsList)
    }

    @Test
    fun everyPresetSetsMotionIntensityAndRoundTrips() {
        MewStudioPreset.entries.forEach { preset ->
            val applied = preset.applyTo(MewStudioSettings())
            if (preset != MewStudioPreset.Classic) {
                assertNotEquals(MewMotionIntensity.Classic, applied.motion.intensity, preset.name)
                assertNotEquals(MewStudioSettings(), applied, preset.name)
            }
            assertEquals(applied, MewStudioCodec.decode(MewStudioCodec.encode(applied)), preset.name)
            assertTrue(preset.isApplied(applied, legacyOff), preset.name)
        }
    }

    @Test
    fun presetsAreDistinct() {
        val looks = MewStudioPreset.entries.map { it.applyTo(MewStudioSettings()) }
        assertEquals(looks.size, looks.toSet().size)
    }
}
