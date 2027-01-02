package com.nuvio.app.features.details.components

import com.nuvio.app.features.details.MewDetailsLook
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MewMarqueeMotionTest {
    @Test
    fun marqueeIsStaticUnderReducedMotionOrLite() {
        assertTrue(mewMarqueeAnimated(MewDetailsLook()))
        assertFalse(mewMarqueeAnimated(MewDetailsLook(reducedMotion = true)))
        assertFalse(mewMarqueeAnimated(MewDetailsLook(liteEffects = true)))
    }
}
