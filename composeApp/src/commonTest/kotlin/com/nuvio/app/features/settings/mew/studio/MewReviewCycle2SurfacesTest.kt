package com.nuvio.app.features.settings

import androidx.compose.ui.unit.dp
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.components.MewMagazineTitleToPlay
import com.nuvio.app.features.details.components.mewDetailActionCaps
import com.nuvio.app.features.details.components.mewMagazineTitleBottomPadding
import com.nuvio.app.features.home.MEW_CENTRE_PEEK_DAMPING
import com.nuvio.app.features.home.MEW_CENTRE_PEEK_STIFFNESS
import com.nuvio.app.features.home.MEW_STUDIO_CARD_STYLES
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.home.MewLabelledNavBarHeight
import com.nuvio.app.features.home.MewLabelledNavItemMinWidth
import com.nuvio.app.features.home.MewRowHeaderSeeAllGap
import com.nuvio.app.features.home.mewCentrePeekAlpha
import com.nuvio.app.features.home.mewCentrePeekPadding
import com.nuvio.app.features.home.mewCentrePeekScale
import com.nuvio.app.features.home.mewMetaLineCardLine
import com.nuvio.app.features.home.mewNavShortLabel
import com.nuvio.app.features.home.mewYearInName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Design review cycle 2 (docs/review/VERDICTS_CYCLE2.md on notes/design-review): surfaces cycle-3 list. */
class MewReviewCycle2SurfacesTest {

    // ------------------------------------------------------------ REMOVE: Caption overlay + Glass → Art only

    @Test
    fun captionOverlayAndGlassMigrateToArtOnly() {
        for (old in listOf(MewCardStyle.CaptionOverlay, MewCardStyle.Ambient)) {
            val before = MewStudioSettings().let { it.copy(cards = it.cards.copy(style = old), ui = it.ui.copy(migrationLevel = MewStudioMigrations.REVIEW_CYCLE_1)) }
            assertTrue(MewStudioMigrations.needsMigration(before))
            val after = MewStudioMigrations.migrate(before, NuvioEnhancedSettingsUiState())
            assertEquals(MewCardStyle.ArtOnly, after.cards.style)
            assertEquals(MewStudioMigrations.REVIEW_CYCLE_2, after.ui.migrationLevel)
            assertEquals(MewCardStyle.ArtOnly, old.canonical())
            assertFalse(MewStudioMigrations.needsMigration(after))
        }
        assertFalse(MewCardStyle.CaptionOverlay in MEW_STUDIO_CARD_STYLES)
        assertFalse(MewCardStyle.Ambient in MEW_STUDIO_CARD_STYLES)
    }

    @Test
    fun migrationLeavesOtherCardStylesAlone() {
        for (kept in MEW_STUDIO_CARD_STYLES) {
            val s = MewStudioSettings().let { it.copy(cards = it.cards.copy(style = kept)) }
            assertEquals(kept, MewStudioMigrations.migrateReviewCycle2(s).cards.style)
        }
    }

    // ------------------------------------------------------------ Meta line card: year · IMDb, fallback type

    private fun preview(name: String, release: String? = null, imdb: String? = null) =
        MetaPreview(id = "tt1", type = "movie", name = name, releaseInfo = release, imdbRating = imdb)

    @Test
    fun metaLineUsesPreviewTokens() {
        assertEquals("2026 · IMDb 6.5", mewMetaLineCardLine(preview("X", "2026", "6.5"), null, true, true, "Movie"))
    }

    @Test
    fun metaLineFallsBackToDetailsThenNameYear() {
        val details = MetaDetails(id = "tt1", type = "movie", name = "X", releaseInfo = "2024", imdbRating = "8.5")
        assertEquals("2024 · IMDb 8.5", mewMetaLineCardLine(preview("X"), details, true, true, "Movie"))
        assertEquals("2024", mewMetaLineCardLine(preview("Dune: Part Two (2024) Dual Audio"), null, true, true, "Movie"))
        assertEquals("2024", mewYearInName("Dune: Part Two (2024) Dual Audio"))
        assertNull(mewYearInName("Episode 12345"))
    }

    @Test
    fun metaLineFallsBackToTypeNeverEmpty() {
        assertEquals("Series", mewMetaLineCardLine(preview("No facts"), null, true, true, "Series"))
        assertEquals("Series", mewMetaLineCardLine(preview("X", "2026", "6.5"), null, false, false, "Series"))
    }

    // ------------------------------------------------------------ Centre peek: true snap-to-centre

    @Test
    fun centrePeekCentresTheFocusedCard() {
        assertEquals(120.dp, mewCentrePeekPadding(400.dp, 160.dp))
        assertEquals(0.dp, mewCentrePeekPadding(100.dp, 160.dp))
        assertEquals(1f, mewCentrePeekScale(0f))
        assertEquals(0.92f, mewCentrePeekScale(1f))
        assertEquals(0.92f, mewCentrePeekScale(3f))
        assertEquals(1f, mewCentrePeekAlpha(0f))
        assertEquals(0.70f, mewCentrePeekAlpha(1f))
        assertEquals(0.9f, MEW_CENTRE_PEEK_DAMPING)
        assertEquals(700f, MEW_CENTRE_PEEK_STIFFNESS)
    }

    // ------------------------------------------------------------ Magazine details tablet

    @Test
    fun magazineTabletAnchorsTitleAndCapsActions() {
        assertEquals(24.dp, MewMagazineTitleToPlay)
        assertEquals(24.dp, mewMagazineTitleBottomPadding(800.dp, 500.dp))
        assertTrue(mewMagazineTitleBottomPadding(411.dp, 500.dp) > 24.dp)
        assertEquals(360.dp, mewDetailActionCaps(800.dp).play)
        assertEquals(480.dp, mewDetailActionCaps(800.dp).actions)
        assertEquals(560.dp, mewDetailActionCaps(411.dp).play)
    }

    // ------------------------------------------------------------ Row headers + Split search labels

    @Test
    fun rowHeaderAndNavLabelTokens() {
        assertEquals(16.dp, MewRowHeaderSeeAllGap)
        assertEquals(64.dp, MewLabelledNavBarHeight)
        assertEquals(64.dp, MewLabelledNavItemMinWidth)
        assertEquals("Sports", mewNavShortLabel("SportsHub"))
        assertEquals("Home", mewNavShortLabel("Home"))
    }
}
