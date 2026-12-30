package com.nuvio.app.features.home

import com.nuvio.app.core.ui.NuvioPosterShape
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
    fun unknownStorageKeysFallBackToDefault() {
        assertEquals(MewHomeHeroVariant.Default, MewHomeHeroVariant.fromStorage(null))
        assertEquals(MewHomeHeroVariant.Default, MewHomeHeroVariant.fromStorage("reel"))
        assertEquals(MewHomeHeroVariant.Marquee, MewHomeHeroVariant.fromStorage("marquee"))
    }

    @Test
    fun storageKeysAreUnique() {
        assertEquals(MewHomeHeroVariant.entries.size, MewHomeHeroVariant.entries.map { it.storageKey }.toSet().size)
        assertEquals(MewHomeRowStyle.entries.size, MewHomeRowStyle.entries.map { it.storageKey }.toSet().size)
        assertEquals(MewHomeNavStyle.entries.size, MewHomeNavStyle.entries.map { it.storageKey }.toSet().size)
        assertEquals(MewHomeCardStyle.entries.size, MewHomeCardStyle.entries.map { it.storageKey }.toSet().size)
    }

    @Test
    fun atLeastFiveNewVariantsPerCategory() {
        assertTrue(MewHomeHeroVariant.entries.count { it != MewHomeHeroVariant.Default } >= 5)
        assertTrue(MewHomeCardStyle.entries.count { it != MewHomeCardStyle.Default } >= 5)
        assertTrue(MewHomeRowStyle.entries.count { it != MewHomeRowStyle.Default } >= 5)
        assertTrue(MewHomeNavStyle.entries.count { it != MewHomeNavStyle.Default } >= 5)
    }

    @Test
    fun compactVariantsCapMetadataToOneLine() {
        val knobs = MewHomeHeroKnobs(meta = MewHomeMetaStyle.TwoTier)
        assertEquals(MewHomeMetaStyle.Minimal, knobs.resolvedMetaStyle(MewHomeHeroVariant.PeekCarousel))
        assertEquals(MewHomeMetaStyle.Minimal, knobs.resolvedMetaStyle(MewHomeHeroVariant.Mosaic))
        assertEquals(MewHomeMetaStyle.TwoTier, knobs.resolvedMetaStyle(MewHomeHeroVariant.Marquee))
        assertEquals(MewHomeMetaStyle.DotLine, MewHomeHeroKnobs().resolvedMetaStyle(MewHomeHeroVariant.Marquee))
    }

    @Test
    fun indicatorFollowsVariantUnlessOverridden() {
        assertEquals(MewHomeHeroIndicator.Counter, MewHomeHeroKnobs().resolvedIndicator(MewHomeHeroVariant.Editorial))
        assertEquals(MewHomeHeroIndicator.None, MewHomeHeroKnobs(indicator = MewHomeHeroIndicator.None).resolvedIndicator(MewHomeHeroVariant.Marquee))
    }

    @Test
    fun heroHeightRespectsKnobAndClamps() {
        val normal = mewHomeHeroHeightDp(MewHomeHeroVariant.Marquee, MewHomeHeroHeight.Variant, 800f, 400f)
        val short = mewHomeHeroHeightDp(MewHomeHeroVariant.Marquee, MewHomeHeroHeight.Short, 800f, 400f)
        val tall = mewHomeHeroHeightDp(MewHomeHeroVariant.Marquee, MewHomeHeroHeight.Tall, 800f, 400f)
        assertTrue(short < normal && normal < tall)
        assertTrue(mewHomeHeroHeightDp(MewHomeHeroVariant.Mosaic, MewHomeHeroHeight.Short, 300f, 400f) >= 300f)
    }

    @Test
    fun itemCountLimitsHeroItems() {
        val items = (1..8).toList()
        assertEquals(3, items.mewHeroLimited(MewHomeHeroItemCount.Three).size)
        assertEquals(8, items.mewHeroLimited(MewHomeHeroItemCount.All).size)
    }

    @Test
    fun metaTokensComeFromRealPreviewFields() {
        val tokens = preview().mewMetaTokens()
        assertEquals(listOf("7.8", "2021"), tokens.take(2).map { it.label })
        assertTrue(tokens.any { it.kind == MewHomeMetaToken.Kind.Age && it.label == "PG-13" })
        assertEquals(2, tokens.count { it.kind == MewHomeMetaToken.Kind.Genre })
    }

    @Test
    fun scoreFirstNeedsTwoScores() {
        assertEquals(MewHomeMetaStyle.TwoTier, MewHomeMetaStyle.ScoreFirst.effectiveFor(preview()))
        val rich = preview(ratings = listOf(MetaExternalRating(source = "tomatoes", value = 91.0)))
        assertEquals(MewHomeMetaStyle.ScoreFirst, MewHomeMetaStyle.ScoreFirst.effectiveFor(rich))
    }

    @Test
    fun noRatingMeansNoRatingToken() {
        assertFalse(preview(imdb = null).mewMetaTokens().any { it.kind == MewHomeMetaToken.Kind.Rating })
    }

    @Test
    fun perRowOverrideWinsOverGlobal() {
        val map = mapOf("addon:movie:top" to MewHomeRowStyle.RankedTop10)
        assertEquals(MewHomeRowStyle.RankedTop10, resolveMewRowStyle("addon:movie:top", MewHomeRowStyle.Default, map))
        assertEquals(MewHomeRowStyle.Wall, resolveMewRowStyle("other", MewHomeRowStyle.Wall, map))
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
        assertEquals(MewHomeNavScroll.Pinned, resolveMewNavScroll(MewHomeNavStyle.RadialOrb, MewHomeNavScroll.MinimizeToOrb))
        assertEquals(MewHomeNavScroll.MinimizeToOrb, resolveMewNavScroll(MewHomeNavStyle.IconDock, MewHomeNavScroll.MinimizeToOrb))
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
