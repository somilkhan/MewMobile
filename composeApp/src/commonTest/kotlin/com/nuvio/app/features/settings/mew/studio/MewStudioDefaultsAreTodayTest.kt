package com.nuvio.app.features.settings

import com.nuvio.app.core.ui.MewMotionIntensity
import com.nuvio.app.core.ui.MewMotionScheme
import com.nuvio.app.core.ui.MewMotionVariants
import com.nuvio.app.core.ui.SystemMotionSignals
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** OPTION_MATRIX G-T1: empty Studio blob resolves to Classic everywhere, whatever the device says. */
class MewStudioDefaultsAreTodayTest {
    private val contexts = listOf(
        MewStudioContext(),
        MewStudioContext(signals = SystemMotionSignals(animatorScale = 0f, animationsDisabled = true)),
        MewStudioContext(signals = SystemMotionSignals(reduceMotion = true, lowRam = true, powerSave = true, sdkInt = 24)),
        MewStudioContext(isTablet = true, isLandscape = true, upstreamHeroActive = true, floatingBottomBar = false),
    )

    @Test
    fun defaultSettingsResolveToClassic() {
        contexts.forEach { context ->
            val resolved = resolveMewStudio(MewStudioSettings(), NuvioEnhancedSettingsUiState(), context)
            assertEquals(MewStudioSettings(), resolved.settings, "context=$context")
            assertTrue(resolved.adjustments.isEmpty(), "context=$context adjustments=${resolved.adjustments}")
            assertTrue(resolved.isClassic)
            assertEquals(MewMotionVariants(), resolved.motion.variants)
            assertEquals(MewMotionIntensity.Classic, resolved.motion.intensity)
            assertTrue(resolved.motion.isClassic)
            // Everything but the effective level / device facts equals the Classic scheme.
            assertEquals(
                MewMotionScheme.Classic.copy(level = resolved.motion.level),
                resolved.motion.copy(
                    systemAnimatorScale = 1f,
                    sdkInt = 0,
                    screenReader = false,
                    lite = false,
                ),
            )
        }
    }

    @Test
    fun classicConstantMatchesDefaults() {
        assertEquals(MewStudioSettings(), MewStudioResolved.Classic.settings)
        assertTrue(MewStudioResolved.Classic.adjustments.isEmpty())
    }

    @Test
    fun everySectionDefaultIsItsFirstOrClassicValue() {
        val d = MewStudioSettings()
        assertEquals(MewDensity.Comfortable, d.type.density)
        assertEquals(MewDisplayFace.Classic, d.type.displayFace)
        assertEquals(MewVignette.Off, d.effects.vignette)
        assertEquals(MewTextScrim.Auto, d.effects.textScrim)
        assertEquals(MewAccentSource.Theme, d.effects.accentSource)
        assertTrue(d.comfort.followDeviceMotion)
        assertEquals(false, d.type.respectSystemTextSize)
    }
}
