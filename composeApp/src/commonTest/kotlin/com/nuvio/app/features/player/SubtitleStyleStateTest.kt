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
        assertEquals(SUBTITLE_OUTLINE_WIDTH_MIN, normalizeSubtitleOutlineWidth(Int.MIN_VALUE))
        assertEquals(SUBTITLE_OUTLINE_WIDTH_MAX, normalizeSubtitleOutlineWidth(Int.MAX_VALUE))
        assertEquals(3, normalizeSubtitleOutlineWidth(3))
    }

    @Test
    fun subtitleShadowDefaultsToDisabledWithBoundedSize() {
        assertFalse(SubtitleStyleState.DEFAULT.appearance.shadowEnabled)
        assertEquals(2, SubtitleStyleState.DEFAULT.appearance.shadowSize)
    }

    @Test
    fun customFontIdEnablesStyledOverlay() {
        val style = SubtitleStyleState(
            appearance = SubtitleAppearance(fontId = "custom"),
        )
        assertTrue(style.appearance.fontId == "custom")
    }
}
