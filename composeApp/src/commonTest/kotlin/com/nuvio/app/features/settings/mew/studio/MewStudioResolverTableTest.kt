package com.nuvio.app.features.settings

import com.nuvio.app.core.ui.MewMotionIntensity
import com.nuvio.app.core.ui.MewPerformanceMode
import com.nuvio.app.core.ui.SystemMotionSignals
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** OPTION_MATRIX G-T4 for the foundation rules (Comfort > Lite > platform/RM). */
class MewStudioResolverTableTest {
    private val modern = MewStudioContext(signals = SystemMotionSignals(sdkInt = 34))
    private fun resolve(settings: MewStudioSettings, context: MewStudioContext = modern) =
        resolveMewStudio(settings, NuvioEnhancedSettingsUiState(), context)

    private val blur = MewStudioSettings(
        effects = MewEffectsStudio(textScrim = MewTextScrim.ProgressiveBlur),
        motion = MewMotionPrefs(intensity = MewMotionIntensity.Standard),
    )

    @Test
    fun progressiveBlurKeptOnCapableDevice() {
        val r = resolve(blur)
        assertEquals(MewTextScrim.ProgressiveBlur, r.effects.textScrim)
        assertNull(r.adjustmentFor("EF-04"))
    }

    @Test
    fun progressiveBlurNeedsApi31() {
        val r = resolve(blur, MewStudioContext(signals = SystemMotionSignals(sdkInt = 29)))
        assertEquals(MewTextScrim.Auto, r.effects.textScrim)
        assertNotNull(r.adjustmentFor("EF-04"))
        // Stored value is never rewritten.
        assertEquals(MewTextScrim.ProgressiveBlur, r.stored.effects.textScrim)
    }

    @Test
    fun progressiveBlurOffInLiteAndReducedMotion() {
        val lite = resolve(blur.copy(motion = blur.motion.copy(performance = MewPerformanceMode.Lite)))
        assertEquals(MewTextScrim.Auto, lite.effects.textScrim)
        val rm = resolve(blur, MewStudioContext(signals = SystemMotionSignals(sdkInt = 34, reduceMotion = true)))
        assertEquals(MewTextScrim.Auto, rm.effects.textScrim)
    }

    @Test
    fun comfortWinsOverEffects() {
        val solid = resolve(blur.copy(comfort = MewComfortStudio(reduceTransparency = true)))
        assertEquals(MewTextScrim.Always, solid.effects.textScrim)
        val contrast = resolve(
            MewStudioSettings(
                effects = MewEffectsStudio(textScrim = MewTextScrim.Off),
                comfort = MewComfortStudio(highContrastText = true),
            ),
        )
        assertEquals(MewTextScrim.Always, contrast.effects.textScrim)
        assertNotNull(contrast.adjustmentFor("EF-04"))
    }

    @Test
    fun liteTurnsOffFilmGrain() {
        val r = resolve(
            MewStudioSettings(
                effects = MewEffectsStudio(filmGrain = true),
                motion = MewMotionPrefs(performance = MewPerformanceMode.Lite),
            ),
        )
        assertEquals(false, r.effects.filmGrain)
        assertNotNull(r.adjustmentFor("EF-02"))
    }
}
