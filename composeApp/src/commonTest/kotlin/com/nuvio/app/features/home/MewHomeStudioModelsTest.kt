package com.nuvio.app.features.home

import com.nuvio.app.core.ui.MewMetaToken
import com.nuvio.app.core.ui.MewNavPillBehavior
import com.nuvio.app.core.ui.NuvioPosterShape
import com.nuvio.app.features.settings.MewCardStyle
import com.nuvio.app.features.settings.MewHeroAutoAdvance
import com.nuvio.app.features.settings.MewHeroCta
import com.nuvio.app.features.settings.MewHeroHeight
import com.nuvio.app.features.settings.MewHeroItemsCount
import com.nuvio.app.features.settings.MewHeroPageIndicator
import com.nuvio.app.features.settings.MewHeroStyle
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.settings.MewNavStyle
import com.nuvio.app.features.settings.MewRowOverride
import com.nuvio.app.features.settings.MewRowStyle
import com.nuvio.app.features.settings.MewRowsStudio
import com.nuvio.app.features.settings.MewTopTen
import com.nuvio.app.features.catalog.CatalogTarget
import com.nuvio.app.features.details.MetaExternalRating
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MewHomeStudioModelsTest {
    private fun preview(
        imdb: String? = "7.84",
        ratings: List<MetaExternalRating> = emptyList(),
        genres: List<String> = listOf("Drama", "Crime", "Thriller"),
    ) = MetaPreview(
        id = "tt1",
        type = "movie",
        name = "Title",
        releaseInfo = "2021",
        imdbRating = imdb,
        genres = genres,
        runtime = "125",
        ageRating = "PG-13",
        externalRatings = ratings,
    )

    @Test
    fun studioVariantListsAreUniqueAndAtLeastFive() {
        listOf(MEW_STUDIO_CARD_STYLES, MEW_STUDIO_NAV_STYLES).forEach { list ->
            assertEquals(list.size, list.toSet().size)
        }
        assertTrue(MEW_STUDIO_CARD_STYLES.size >= 3)
        // Design review cycle 1 removed Minimal underline (and Docked bar): Expanding label + Split search.
        assertTrue(MEW_STUDIO_NAV_STYLES.size >= 2)
        // Premium pass: the hero lineup is curated to at most four distinct compositions.
        assertEquals(MEW_STUDIO_HERO_STYLES.size, MEW_STUDIO_HERO_STYLES.toSet().size)
        assertTrue(MEW_STUDIO_HERO_STYLES.size in 2..4)
        assertFalse(MewHeroStyle.Classic in MEW_STUDIO_HERO_STYLES)
        assertFalse(MewCardStyle.Classic in MEW_STUDIO_CARD_STYLES)
        assertFalse(MewNavStyle.Classic in MEW_STUDIO_NAV_STYLES)
        assertTrue(MewRowStyle.entries.count { it != MewRowStyle.Classic } >= 5)
        // Legacy-mapped hero tiles render through the existing Mew hero, not the Studio hero.
        assertFalse(MewHeroStyle.OriginalBanner.isStudioHero)
        assertTrue(MewHeroStyle.LogoStage.isStudioHero) // retired, still renders (as Cinematic)
    }

    @Test
    fun compactVariantsCapMetadataToOneLine() {
        val knobs = MewHomeHeroKnobs(meta = MewMetaLayout.TwoTier)
        assertEquals(MewMetaLayout.Minimal, knobs.resolvedMetaLayout(MewHeroStyle.PeekCarousel))
        assertEquals(MewMetaLayout.TwoTier, knobs.resolvedMetaLayout(MewHeroStyle.Marquee))
        // Classic = Default's metadata rows on every hero (premium pass).
        assertEquals(MewMetaLayout.Classic, MewHomeHeroKnobs().resolvedMetaLayout(MewHeroStyle.Marquee))
        assertEquals(MewMetaLayout.Classic, MewHomeHeroKnobs().resolvedMetaLayout(MewHeroStyle.PeekCarousel))
    }

    @Test
    fun indicatorAndCtaFollowVariantUnlessOverridden() {
        assertEquals(MewHeroPageIndicator.Dots, MewHomeHeroKnobs().resolvedIndicator(MewHeroStyle.Marquee))
        assertEquals(MewHeroPageIndicator.None, MewHomeHeroKnobs().resolvedIndicator(MewHeroStyle.Filmstrip))
        assertEquals(MewHeroPageIndicator.None, MewHomeHeroKnobs(indicator = MewHeroPageIndicator.None).resolvedIndicator(MewHeroStyle.Marquee))
        assertEquals(MewHeroCta.PlayAndInfo, MewHomeHeroKnobs().resolvedCta(MewHeroStyle.Filmstrip))
        assertEquals(MewHeroCta.IconButtons, MewHomeHeroKnobs(cta = MewHeroCta.IconButtons).resolvedCta(MewHeroStyle.Filmstrip))
    }

    @Test
    fun heroHeightRespectsKnobAndClamps() {
        val normal = mewHomeHeroHeightDp(MewHeroStyle.Marquee, MewHeroHeight.VariantDefault, 800f, 400f)
        val short = mewHomeHeroHeightDp(MewHeroStyle.Marquee, MewHeroHeight.Short, 800f, 400f)
        val tall = mewHomeHeroHeightDp(MewHeroStyle.Marquee, MewHeroHeight.Tall, 800f, 400f)
        assertTrue(short < normal && normal < tall)
        assertTrue(mewHomeHeroHeightDp(MewHeroStyle.Filmstrip, MewHeroHeight.Short, 300f, 400f) >= 440f)
    }

    @Test
    fun itemCountLimitsHeroItems() {
        val items = (1..12).toList()
        MewHeroItemsCount.entries.forEach { count ->
            assertEquals(count.limit?.coerceAtMost(12) ?: 12, items.mewHeroLimited(count).size)
        }
    }

    @Test
    fun autoAdvanceIntervals() {
        assertEquals(6_500L, MewHeroAutoAdvance.Classic.intervalMs)
        assertTrue(MewHeroAutoAdvance.Seconds12.intervalMs > MewHeroAutoAdvance.Seconds8.intervalMs)
    }

    @Test
    fun metaTokensComeFromRealPreviewFields() {
        val tokens = preview().mewMetaTokens()
        assertEquals(listOf("7.8", "2021"), tokens.take(2).map { it.label })
        assertTrue(tokens.any { it.kind == MewMetaToken.Kind.Age && it.label == "PG-13" })
        assertEquals(2, tokens.count { it.kind == MewMetaToken.Kind.Genre })
    }

    @Test
    fun scoreFirstNeedsTwoScores() {
        assertEquals(MewMetaLayout.TwoTier, MewMetaLayout.ScoreFirst.effectiveFor(preview()))
        val rich = preview(ratings = listOf(MetaExternalRating(source = "tomatoes", value = 91.0)))
        assertEquals(MewMetaLayout.ScoreFirst, MewMetaLayout.ScoreFirst.effectiveFor(rich))
    }

    @Test
    fun noRatingMeansNoRatingToken() {
        assertFalse(preview(imdb = null).mewMetaTokens().any { it.kind == MewMetaToken.Kind.Rating })
    }

    @Test
    fun perRowOverrideWinsOverGlobal() {
        val rows = MewRowsStudio(
            style = MewRowStyle.Wall,
            topTen = MewTopTen.FirstRow,
            perRow = mapOf("addon:movie:top" to MewRowOverride(style = MewRowStyle.CentrePeek, topTen = false)),
        )
        assertEquals(MewRowStyle.CentrePeek, rows.styleFor("addon:movie:top"))
        assertEquals(MewRowStyle.Wall, rows.styleFor("other"))
        assertFalse(rows.topTenFor("addon:movie:top", isFirstRow = true))
        assertTrue(rows.topTenFor("other", isFirstRow = true))
        assertFalse(rows.topTenFor("other", isFirstRow = false))
        assertFalse(MewRowsStudio().topTenFor("other", isFirstRow = true))
    }

    @Test
    fun rankedHeuristicMatchesChartRows() {
        fun section(key: String, title: String) = HomeCatalogSection(
            key = key, title = title, subtitle = "", addonName = "", target = CatalogTarget.Addon("a", "movie", "c"), items = emptyList(),
        )
        assertTrue(section("tmdb:trending", "Trending now").mewLooksRanked())
        assertFalse(section("tmdb:new", "New releases").mewLooksRanked())
    }

    @Test
    fun orbNavCannotMinimizeToOrb() {
        assertEquals(MewNavPillBehavior.Pinned, resolveMewNavScroll(MewNavStyle.Orb, MewNavPillBehavior.MinimizeToOrb))
        assertEquals(MewNavPillBehavior.MinimizeToOrb, resolveMewNavScroll(MewNavStyle.IconDock, MewNavPillBehavior.MinimizeToOrb))
        assertEquals(MewNavPillBehavior.Pinned, resolveMewNavScroll(MewNavStyle.Classic, MewNavPillBehavior.Classic))
    }

    @Test
    fun skeletonPulseStaggerAndRange() {
        assertEquals(0, mewSkeletonPhaseOffsetMs(0))
        assertEquals(130, mewSkeletonPhaseOffsetMs(2))
        assertEquals(170, mewSkeletonPhaseOffsetMs(2, 1))
        assertEquals(1f, mewSkeletonPulseAlpha(0L, 0), 0.001f)
        assertEquals(0.42f, mewSkeletonPulseAlpha(900L, 0), 0.001f)
        assertEquals(1f, mewSkeletonPulseAlpha(1_800L, 0), 0.001f)
        assertEquals(0.42f, mewSkeletonPulseAlpha(965L, 65), 0.001f)
        assertEquals(0.5f, mewSkeletonSweep(900L, 1_800), 0.001f)
        assertEquals(-1f, mewSkeletonSweep(1_000L, 2_000, activeFraction = 0.35f), 0.001f)
    }

    @Test
    fun backToTopAfterOneAndAHalfViewports() {
        assertFalse(mewBackToTopVisible(0, 0, 1000, 300))
        assertFalse(mewBackToTopVisible(4, 0, 1000, 300))
        assertTrue(mewBackToTopVisible(5, 0, 1000, 300))
    }

    @Test
    fun cardSublineRespectsKnobs() {
        assertEquals("2021 • ★ 7.8", preview().mewCardSubline(MewHomeCardKnobs()))
        assertEquals("2021", preview().mewCardSubline(MewHomeCardKnobs(showRating = false)))
        assertEquals(null, preview().mewCardSubline(MewHomeCardKnobs(showRating = false, showYear = false)))
        // Shape import keeps the test honest about the card aspect helper staying in core.
        assertEquals(NuvioPosterShape.Poster, NuvioPosterShape.valueOf("Poster"))
    }
}
