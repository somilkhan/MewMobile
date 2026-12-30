package com.nuvio.app.features.details.components

import androidx.compose.ui.unit.dp
import com.nuvio.app.features.details.MewDetailsLook
import kotlin.test.Test
import kotlin.test.assertEquals

class MewBlurPolicyTest {
    @Test
    fun liteOrReduceTransparencyUsesGradient() {
        assertEquals(MewFrostedHalfMode.Frosted, mewFrostedHalfMode(MewDetailsLook()))
        assertEquals(MewFrostedHalfMode.Gradient, mewFrostedHalfMode(MewDetailsLook(liteEffects = true)))
        assertEquals(MewFrostedHalfMode.Gradient, mewFrostedHalfMode(MewDetailsLook(reduceTransparency = true)))
    }

    @Test
    fun dimRampsToSeventyPercent() {
        assertEquals(0f, mewFixedBackdropDim(0f, 400f))
        assertEquals(0.35f, mewFixedBackdropDim(200f, 400f), 0.0001f)
        assertEquals(0.7f, mewFixedBackdropDim(4000f, 400f), 0.0001f)
    }

    @Test
    fun heightIsClamped() {
        assertEquals(360.dp, mewFixedBackdropHeight(200.dp, 1f))
        assertEquals(900.dp, mewFixedBackdropHeight(2000.dp, 1.22f))
    }
}
