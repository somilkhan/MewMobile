package com.nuvio.app.features.home

import com.nuvio.app.core.ui.MewMetaFormat
import com.nuvio.app.core.ui.mewStatusScrimVisible
import com.nuvio.app.features.cloudstream.cloudStreamRouteId
import com.nuvio.app.features.settings.MewHeroHeight
import com.nuvio.app.features.settings.MewHeroSelection
import com.nuvio.app.features.settings.MewHeroStyle
import com.nuvio.app.features.settings.MewHeroStyleSerializer
import com.nuvio.app.features.settings.canonical
import com.nuvio.app.features.settings.resolveMewHeroSelection
import com.nuvio.app.features.settings.toWrite
import kotlinx.serialization.json.Json
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Design review cycle 1 (docs/review/VERDICTS.md on notes/design-review): hero REMOVE + X1/X2/X3/X5 rules. */
class MewReviewCycle1HeroTest {

    // ------------------------------------------------------------ REMOVE: Feature card → 3D carousel

    @Test
    fun storedSplitSpotlightMigratesToPeekCarousel() {
        val stored = Json.decodeFromString(MewHeroStyleSerializer, "\"split_spotlight\"")
        assertEquals(MewHeroStyle.SplitSpotlight, stored) // the id still decodes (no lost settings)
        assertEquals(MewHeroStyle.PeekCarousel, stored.canonical())
        assertEquals(MewHeroSelection.Mew(MewHeroStyle.PeekCarousel), resolveMewHeroSelection(stored, upstreamHeroEnabled = false))
        // The next save writes the successor id.
        val write = resolveMewHeroSelection(stored, upstreamHeroEnabled = true).toWrite()
        assertEquals("\"peek_carousel\"", Json.encodeToString(MewHeroStyleSerializer, write.style))
    }

    @Test
    fun splitSpotlightIsNoLongerOffered() {
        assertFalse(MewHeroStyle.SplitSpotlight in MEW_STUDIO_HERO_STYLES)
        assertEquals(listOf(MewHeroStyle.Marquee, MewHeroStyle.PeekCarousel, MewHeroStyle.Filmstrip), MEW_STUDIO_HERO_STYLES)
    }

    // ------------------------------------------------------------ X1: real type, never a default "Movie"

    @Test
    fun cloudStreamListTypeIsNotTrusted() {
        val id = cloudStreamRouteId("bollyflix", "https://example.invalid/shrinking")
        assertFalse(mewPreviewTypeTrusted(id))
        assertNull(mewHeroKind(previewType = "movie", detailsType = null, previewTypeTrusted = false))
        assertEquals(MewHeroKind.Series, mewHeroKind(previewType = "movie", detailsType = "series", previewTypeTrusted = false))
    }

    @Test
    fun trustedPreviewTypeAndUnknownTypes() {
        assertTrue(mewPreviewTypeTrusted("tt0903747"))
        assertEquals(MewHeroKind.Movie, mewHeroKind("movie", null, true))
        assertEquals(MewHeroKind.Series, mewHeroKind("tv", null, true))
        assertNull(mewHeroKind("other", null, true))
        assertNull(mewHeroKind("", null, true))
        assertNull(mewHeroKind(null, "live", true))
    }

    // ------------------------------------------------------------ X2 / X3: one fact row, "·", en-dash ranges

    @Test
    fun factRowDropsNullFactsWithoutDanglingSeparators() {
        assertEquals("2008–2013 · Series · Drama · IMDb 9.5", mewHeroFactLine(mewHeroFactParts("2008-2013", "Series", listOf("Drama", "Crime"), "9.5")))
        assertEquals("2026 · IMDb 6.5", mewHeroFactLine(mewHeroFactParts("2026", null, emptyList(), "6.5")))
        assertEquals("Drama", mewHeroFactLine(mewHeroFactParts(null, null, listOf(" Drama "), null)))
        assertEquals("", mewHeroFactLine(mewHeroFactParts(null, " ", emptyList(), "0")))
        assertFalse(mewHeroFactLine(mewHeroFactParts("2015 - -", "Series", emptyList(), null)).contains("- "))
    }

    @Test
    fun yearRanges() {
        assertEquals("2008–2013", MewMetaFormat.yearRange("2008 - 2013"))
        assertEquals("2019–", MewMetaFormat.yearRange("2019-"))
        assertEquals("2015–", MewMetaFormat.yearRange("2015 - -"))
        assertEquals("2024", MewMetaFormat.yearRange("2024-05-12"))
        assertEquals("2024", MewMetaFormat.yearRange("2024–2024"))
        assertEquals("1999", MewMetaFormat.yearRange("1999"))
        assertNull(MewMetaFormat.yearRange("  "))
        assertNull(MewMetaFormat.yearRange("TBA"))
    }

    // ------------------------------------------------------------ X5: logo first, no duplicate titles

    // X7 (cycle 2): one test per title-resolution branch.

    @Test
    fun titleBranch1LogoWinsWhenPreferred() {
        assertEquals(MewHeroTitleMode.Logo, mewHeroTitleMode(hasLogo = true, preferLogo = true, artCarriesTitle = true, paintedTitleClear = true))
        assertEquals(MewHeroTitleMode.Logo, mewHeroTitleMode(hasLogo = true, preferLogo = true, artCarriesTitle = false))
    }

    @Test
    fun titleBranch2TextlessBackdropDrawsText() {
        val withBanner = MetaPreview(id = "a", type = "movie", name = "Off Campus", poster = "p.jpg", banner = "b.jpg")
        assertFalse(withBanner.mewBackdropCarriesTitle())
        assertEquals(MewHeroTitleMode.Text, mewHeroTitleMode(hasLogo = false, preferLogo = true, artCarriesTitle = false, paintedTitleClear = true))
        // Logo present but the Text knob is chosen: text, never nothing.
        assertEquals(MewHeroTitleMode.Text, mewHeroTitleMode(hasLogo = true, preferLogo = false, artCarriesTitle = false))
    }

    @Test
    fun titleBranch3PosterTitleSuppressedOnlyWhenClear() {
        val posterOnly = MetaPreview(id = "a", type = "movie", name = "Off Campus", poster = "p.jpg")
        assertTrue(posterOnly.mewBackdropCarriesTitle())
        assertEquals(MewHeroTitleMode.None, mewHeroTitleMode(hasLogo = false, preferLogo = true, artCarriesTitle = true, paintedTitleClear = true))
        // Geometry: a band ending at 0.35 with copy starting at 0.70 is clear; the same band under copy at 0.30 is not.
        assertTrue(mewPaintedTitleClearForBand(0.20f..0.35f, copyTopFraction = 0.70f))
        assertFalse(mewPaintedTitleClearForBand(0.20f..0.35f, copyTopFraction = 0.30f))
        assertFalse(mewPaintedTitleClearForBand(0.30f..0.45f, copyTopFraction = 0.90f)) // under the scrim start 0.40
    }

    @Test
    fun titleBranch4CoveredPosterTitleDrawsText() {
        // 75e79eaa4 phone marquee 411×531dp: painted band ≈0.73–1.0, under scrim + facts + CTA, so text is drawn.
        val band = mewPaintedTitleBand(411f, 531f)!!
        assertTrue(band.start > 0.70f && band.endInclusive >= 0.99f, "band=$band")
        assertFalse(mewPaintedTitleClear(411f, 531f, copyTopFraction = 0.72f))
        assertEquals(
            MewHeroTitleMode.Text,
            mewHeroTitleMode(hasLogo = false, preferLogo = true, artCarriesTitle = true, paintedTitleClear = mewPaintedTitleClear(411f, 531f, 0.72f)),
        )
        // Tablet 800×380dp: the band is cropped away entirely, so it is not "clear" either, text again.
        assertNull(mewPaintedTitleBand(800f, 380f))
        assertFalse(mewPaintedTitleClear(800f, 380f, 0.6f))
        assertFalse(mewPaintedTitleClear(411f, 0f, 0.6f))
    }

    @Test
    fun cinematicDotsSitSixteenDpUnderTheCta() {
        assertEquals(48f, (MewCinematicDotsBottom + MewCinematicDotsLane + 16.dp).value)
    }

    // ------------------------------------------------------------ Marquee sizing

    @Test
    fun marqueeTypeScaleAndShortViewportHeight() {
        assertEquals(24f, mewHeroTitleSp(360f))
        assertEquals(28f, mewHeroTitleSp(411f))
        assertEquals(34f, mewHeroTitleSp(800f))
        // 360×640: min(0.62 × 640, 360 × 9/16 + 120) = min(396.8, 322.5)
        assertEquals(322.5f, mewHomeHeroHeightDp(MewHeroStyle.Marquee, MewHeroHeight.VariantDefault, 640f, 360f))
        // Tall phones keep the existing proportion.
        assertEquals(914f * 0.72f, mewHomeHeroHeightDp(MewHeroStyle.Marquee, MewHeroHeight.VariantDefault, 914f, 411f))
    }

    @Test
    fun statusScrimShowsOnceContentMoves() {
        assertFalse(mewStatusScrimVisible(0, 0))
        assertTrue(mewStatusScrimVisible(0, 1))
        assertTrue(mewStatusScrimVisible(3, 0))
    }
}
