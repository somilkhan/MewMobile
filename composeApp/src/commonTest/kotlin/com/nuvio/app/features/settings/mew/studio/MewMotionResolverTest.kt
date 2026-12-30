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
    private val scaleZero = SystemMotionSignals(animatorScale = 0f)
    private val reduced = SystemMotionSignals(reduceMotion = true)

    @Test
    fun normalDeviceRunsUserChoiceAndClassicAsStandard() {
        assertEquals(Standard, resolveMewIntensity(Classic, normal, lite = false))
        listOf(Off, Reduced, Standard, Expressive).forEach { assertEquals(it, resolveMewIntensity(it, normal, lite = false)) }
    }

    @Test
    fun animatorScaleOtherThanZeroChangesNothing() {
        listOf(0.5f, 2f, 10f).forEach { scale ->
            val signals = SystemMotionSignals(animatorScale = scale)
            assertEquals(Expressive, resolveMewIntensity(Expressive, signals, lite = false))
            assertEquals(Standard, resolveMewIntensity(Classic, signals, lite = false))
        }
    }

    @Test
    fun animationsDisabledAlwaysWinsEvenWhenNotFollowingSystem() {
        listOf(disabled, scaleZero).forEach { signals ->
            MewMotionIntensity.entries.forEach {
                assertEquals(Off, resolveMewIntensity(it, signals, lite = false))
                assertEquals(Off, resolveMewIntensity(it, signals, lite = false, followSystem = false))
            }
        }
    }

    @Test
    fun reduceMotionClampsToReducedWhileFollowingSystem() {
        assertEquals(Reduced, resolveMewIntensity(Classic, reduced, lite = false))
        assertEquals(Off, resolveMewIntensity(Off, reduced, lite = false))
        assertEquals(Reduced, resolveMewIntensity(Standard, reduced, lite = false))
        assertEquals(Reduced, resolveMewIntensity(Expressive, reduced, lite = false))
        assertEquals(Expressive, resolveMewIntensity(Expressive, reduced, lite = false, followSystem = false))
    }

    @Test
    fun liteCapsAtStandard() {
        assertEquals(Standard, resolveMewIntensity(Expressive, normal, lite = true))
        assertEquals(Standard, resolveMewIntensity(Classic, normal, lite = true))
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
    fun classicUserKeepsClassicIntensityWhileLevelIsClamped() {
        val resolved = resolveMewStudio(
            MewStudioSettings(),
            NuvioEnhancedSettingsUiState(),
            MewStudioContext(signals = disabled),
        )
        assertEquals(Classic, resolved.motion.intensity)
        assertTrue(resolved.motion.isClassic)
        assertEquals(Off, resolved.motion.level)
    }

    @Test
    fun screenReaderIsExposed() {
        val resolved = resolveMewStudio(
            MewStudioSettings(),
            NuvioEnhancedSettingsUiState(),
            MewStudioContext(signals = SystemMotionSignals(screenReader = true), screenReaderEnabled = true),
        )
        assertTrue(resolved.motion.screenReader)
        assertTrue(resolved.context.screenReaderEnabled)
    }

    @Test
    fun schemeLevelsAndStaticPreview() {
        val resolved = resolveMewStudio(
            MewStudioSettings(motion = MewMotionPrefs(intensity = Expressive)),
            NuvioEnhancedSettingsUiState(),
            MewStudioContext(),
        )
        assertTrue(resolved.motion.isExpressive)
        assertFalse(resolved.motion.isClassic)
        val tile = resolved.forStaticPreview()
        assertTrue(tile.motion.isOff)
        assertFalse(tile.motion.variants.sharedElements)
        assertEquals(Standard, MewStudioResolved.Classic.motion.level)
    }
}
