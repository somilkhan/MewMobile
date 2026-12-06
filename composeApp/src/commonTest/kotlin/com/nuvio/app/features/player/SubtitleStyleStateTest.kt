package com.nuvio.app.features.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SubtitleStyleStateTest {
    @Test
    fun defaultOutlineIsThin() {
        assertEquals(1, SubtitleStyleState.DEFAULT.outlineWidth)
    }

    @Test
    fun subtitleOutlineWidthIsBoundedToTheSupportedRange() {
        assertEquals(subtitleOutlineWidthRange.first, Int.MIN_VALUE.coerceIn(subtitleOutlineWidthRange))
        assertEquals(subtitleOutlineWidthRange.last, Int.MAX_VALUE.coerceIn(subtitleOutlineWidthRange))
        assertEquals(3, 3.coerceIn(subtitleOutlineWidthRange))
    }

    @Test
    fun subtitleShadowDefaultsToDisabledWithBoundedSize() {
        assertFalse(SubtitleStyleState.DEFAULT.appearance.shadowEnabled)
        assertEquals(2, SubtitleStyleState.DEFAULT.appearance.shadowSize)
    }

    @Test
    fun customFontIdSetsAppearance() {
        val style = SubtitleStyleState(appearance = SubtitleAppearance(fontId = "custom"))
        assertTrue(style.appearance.fontId == "custom")
    }
}
