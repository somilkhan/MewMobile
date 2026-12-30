package com.nuvio.app.features.settings

import com.nuvio.app.core.ui.MewMotionIntensity
import com.nuvio.app.core.ui.MewMotionIntensity.Classic
import com.nuvio.app.core.ui.MewMotionIntensity.Expressive
import com.nuvio.app.core.ui.MewMotionIntensity.Off
import com.nuvio.app.core.ui.MewMotionIntensity.Reduced
import com.nuvio.app.core.ui.MewMotionIntensity.Standard
import com.nuvio.app.core.ui.MewPerformanceMode
import com.nuvio.app.core.ui.SystemMotionSignals
import com.nuvio.app.core.ui.resolveLite
import com.nuvio.app.core.ui.resolveMewIntensity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** OPTION_MATRIX MO-01 / CF-06 / EF-07. */
class MewMotionResolverTest {
    private val normal = SystemMotionSignals()
    private val disabled = SystemMotionSignals(animatorScale = 0f, animationsDisabled = true)
    private val reduced = SystemMotionSignals(reduceMotion = true)
    private val slowScale = SystemMotionSignals(animatorScale = 0.5f)

    @Test
    fun normalDevicePassesUserChoiceThrough() {
        MewMotionIntensity.entries.forEach { assertEquals(it, resolveMewIntensity(it, normal, lite = false)) }
    }

    @Test
    fun animationsDisabledAlwaysWinsEvenWhenNotFollowingSystem() {
        MewMotionIntensity.entries.forEach {
            assertEquals(Off, resolveMewIntensity(it, disabled, lite = false))
            assertEquals(Off, resolveMewIntensity(it, disabled, lite = false, followSystem = false))
        }
    }

    @Test
    fun reduceMotionClampsToReducedWhileFollowingSystem() {
        listOf(reduced, slowScale).forEach { signals ->
            assertEquals(Reduced, resolveMewIntensity(Classic, signals, lite = false))
            assertEquals(Off, resolveMewIntensity(Off, signals, lite = false))
            assertEquals(Reduced, resolveMewIntensity(Standard, signals, lite = false))
            assertEquals(Reduced, resolveMewIntensity(Expressive, signals, lite = false))
            assertEquals(Expressive, resolveMewIntensity(Expressive, signals, lite = false, followSystem = false))
        }
    }

    @Test
    fun liteCapsAtStandardButKeepsClassic() {
        assertEquals(Standard, resolveMewIntensity(Expressive, normal, lite = true))
        assertEquals(Classic, resolveMewIntensity(Classic, normal, lite = true))
        assertEquals(Reduced, resolveMewIntensity(Reduced, normal, lite = true))
    }

    @Test
    fun performanceModeAuto() {
        assertFalse(resolveLite(MewPerformanceMode.Auto, normal))
        assertTrue(resolveLite(MewPerformanceMode.Auto, SystemMotionSignals(lowRam = true)))
        assertTrue(resolveLite(MewPerformanceMode.Auto, SystemMotionSignals(powerSave = true)))
        assertFalse(resolveLite(MewPerformanceMode.Full, SystemMotionSignals(lowRam = true)))
        assertTrue(resolveLite(MewPerformanceMode.Lite, normal))
    }

    @Test
    fun schemeLevelsAndStaticPreview() {
        val resolved = resolveMewStudio(
            MewStudioSettings(motion = MewMotionPrefs(intensity = Expressive)),
            NuvioEnhancedSettingsUiState(),
            MewStudioContext(),
        )
        assertTrue(resolved.motion.isExpressive)
        val tile = resolved.forStaticPreview()
        assertTrue(tile.motion.isOff)
        assertFalse(tile.motion.variants.sharedElements)
        // Classic intensity runs opted-in variants at Standard.
        assertEquals(Standard, MewStudioResolved.Classic.motion.level)
    }
}
