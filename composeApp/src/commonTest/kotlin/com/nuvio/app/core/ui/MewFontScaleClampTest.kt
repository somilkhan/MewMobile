package com.nuvio.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/** Design review X10: the app follows the system font scale up to 130% instead of pinning 1f. */
class MewFontScaleClampTest {
    @Test
    fun followsSystemUpToThirtyPercent() {
        assertEquals(1f, mewClampedFontScale(1f))
        assertEquals(0.85f, mewClampedFontScale(0.85f))
        assertEquals(1.15f, mewClampedFontScale(1.15f))
        assertEquals(1.3f, mewClampedFontScale(1.3f))
        assertEquals(1.3f, mewClampedFontScale(2f))
    }

    @Test
    fun invalidScaleFallsBackToOne() {
        assertEquals(1f, mewClampedFontScale(0f))
        assertEquals(1f, mewClampedFontScale(Float.NaN))
    }
}
