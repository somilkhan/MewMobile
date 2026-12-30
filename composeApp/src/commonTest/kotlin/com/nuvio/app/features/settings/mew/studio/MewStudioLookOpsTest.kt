package com.nuvio.app.features.settings

import com.nuvio.app.core.ui.MewMotionIntensity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MewStudioLookOpsTest {
    private val changed = MewStudioSettings(
        type = MewTypeStudio(density = MewDensity.Compact),
        effects = MewEffectsStudio(ambientGlow = true),
        motion = MewMotionPrefs(intensity = MewMotionIntensity.Reduced),
        ui = MewStudioUiPrefs(pickerAsList = true),
    )

    @Test
    fun changedKeysListsOnlyNonDefaultSections() {
        assertEquals(listOf("type", "effects", "motion"), MewStudioLookOps.changedKeys(changed, MewStudioSettings.LookKeys))
        assertTrue(MewStudioLookOps.changedKeys(MewStudioSettings(), MewStudioSettings.LookKeys).isEmpty())
        assertEquals(3, MewStudioLookOps.changedCount(changed))
    }

    @Test
    fun resetTouchesOnlyTheGivenSections() {
        val reset = MewStudioLookOps.reset(changed, listOf("effects"))
        assertEquals(MewEffectsStudio(), reset.effects)
        assertEquals(MewDensity.Compact, reset.type.density)
        assertEquals(MewMotionIntensity.Reduced, reset.motion.intensity)
        assertTrue(reset.ui.pickerAsList)
    }

    @Test
    fun withoutLookKeepsUiPresetsSnapshots() {
        val withPreset = changed.copy(presets = listOf(MewStudioSavedLook(id = "a", name = "A")))
        val cleared = withPreset.withoutLook()
        assertTrue(cleared.isDefaultLook)
        assertEquals(withPreset.presets, cleared.presets)
        assertTrue(cleared.ui.pickerAsList)
    }

    @Test
    fun foundationPagesRegisterUniqueOptionIds() {
        val ids = MewStudioCategories.allOptions().map { it.second.id }
        assertEquals(ids.size, ids.toSet().size, "duplicate option ids: $ids")
        MewStudioCategories.foundation.forEach { page ->
            assertTrue(page.options.size >= 5, "${page.page} has fewer than 5 options")
            assertTrue(page.page.isMewStudioPage)
            page.options.forEach { option -> assertTrue(!option.isChanged(MewStudioSettings()), "${option.id} changed at default") }
        }
    }
}
