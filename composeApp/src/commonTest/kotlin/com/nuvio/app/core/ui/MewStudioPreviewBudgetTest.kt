package com.nuvio.app.core.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.nuvio.app.features.home.mewHeroArtLayers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Regression for the Studio "Hero banner" emulator crash (design_20270102): preview render budget. */
class MewStudioPreviewBudgetTest {

    @Test
    fun previewPagersKeepNoOffscreenPages() {
        assertEquals(0, mewPreviewBeyondCount(preview = true, count = 2))
        assertEquals(0, mewPreviewBeyondCount(preview = true, count = 1))
        assertEquals(2, mewPreviewBeyondCount(preview = false, count = 2))
    }

    @Test
    fun previewArtStackComposesOnlyTheSettledLayer() {
        assertEquals(listOf(3), mewHeroArtLayers(base = 3, lastIndex = 7, preview = true))
        assertEquals(listOf(3, 2, 4), mewHeroArtLayers(base = 3, lastIndex = 7, preview = false))
        assertEquals(listOf(0, 1), mewHeroArtLayers(base = 0, lastIndex = 7, preview = false))
        assertEquals(listOf(7), mewHeroArtLayers(base = 9, lastIndex = 7, preview = true))
        assertEquals(emptyList(), mewHeroArtLayers(base = 0, lastIndex = -1, preview = true))
    }

    @Test
    fun tileBoundIsTheTilesOnScreenPixels() {
        // Portrait picker tile: 112×200 dp showing a 360×640 dp screen, at 420 dpi (2.625).
        val density = 2.625f
        val scale = 112f / 360f
        val bound = mewPreviewBound(360f * density, 640f * density, scale)
        assertEquals(IntSize(294, 523), bound)
        // A 3840×2160 TMDB original would be ~33 MB; the bound keeps a tile decode near its own size.
        assertTrue(bound.width * bound.height * 4 < 1_000_000)
    }

    @Test
    fun nestedScalesMultiplyAndStayPositive() {
        assertEquals(IntSize(180, 320), mewPreviewBound(360f, 640f, 0.5f))
        assertEquals(IntSize(360, 640), mewPreviewBound(360f, 640f, 3f)) // never upscaled
        assertEquals(IntSize(4, 6), mewPreviewBound(360f, 640f, 0f)) // clamped, never zero
    }

    @Test
    fun tilesOffScreenDoNotComposeTheirPreview() {
        assertFalse(mewTileOnScreen(Rect.Zero))
        assertFalse(mewTileOnScreen(Rect(0f, 900f, 294f, 900f)))
        assertTrue(mewTileOnScreen(Rect(0f, 700f, 294f, 720f)))
    }
}
