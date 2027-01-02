package com.nuvio.app.features.home.components

import com.nuvio.app.features.cloudstream.cloudStreamRouteId
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.settings.NuvioEnhancedSettingsRepository
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Owner parity (2027-01): the Default Mew hero shows what upstream's hero shows. */
class MewDefaultHeroMetaRowsTest {
    @AfterTest
    fun reset() {
        NuvioEnhancedSettingsRepository.importPayload("{}")
    }

    private val friscoKing = MetaPreview(
        id = "tt0000001",
        type = "series",
        name = "Frisco King",
        releaseInfo = "2026-",
        imdbRating = "7.1",
        genres = listOf("Crime", "Drama"),
        status = "Returning Series",
        ageRating = "TV-MA",
        language = "en",
    )

    @Test
    fun rowsItemKeepsAgeRatingStatusAndLanguage() {
        val rows = mewDefaultHeroRowsItem(friscoKing, null, "series", listOf("Crime"), friscoKing.releaseInfo, "7.1")
        assertEquals("TV-MA", rows.ageRating)
        assertEquals("Returning Series", rows.status)
        assertEquals("en", rows.language)
        assertEquals("7.1", rows.imdbRating)
        assertEquals(listOf("Crime"), rows.genres)
        assertEquals("2026", rows.releaseInfo)
    }

    @Test
    fun rowsItemFillsGapsFromDetails() {
        val bare = friscoKing.copy(status = null, ageRating = null, language = null)
        val details = MetaDetails(
            id = bare.id,
            type = "series",
            name = bare.name,
            status = "Ended",
            ageRating = "TV-14",
            language = "ja",
            lastAirDate = "2013-09-29",
        )
        val rows = mewDefaultHeroRowsItem(bare, details, "series", listOf("Crime"), "2008", "9.5")
        assertEquals("TV-14", rows.ageRating)
        assertEquals("Ended", rows.status)
        assertEquals("ja", rows.language)
        assertEquals("2008–2013", rows.releaseInfo)
    }

    @Test
    fun yearRangeFormat() {
        assertEquals("2026", mewHeroReleaseLabel("2026-", "Returning Series", null))
        assertEquals("2026", mewHeroReleaseLabel("2026–", null, null))
        assertEquals("2008–2013", mewHeroReleaseLabel("2008 - 2013", "Ended", null))
        assertEquals("2008–2013", mewHeroReleaseLabel("2008-2013", null, null))
        assertEquals("2008–2013", mewHeroReleaseLabel("2008", "Ended", "2013-09-29"))
        assertEquals("2019", mewHeroReleaseLabel("2019-2019", null, null))
        assertEquals("2026-05-01", mewHeroReleaseLabel("2026-05-01", "Released", null))
        assertEquals("2026", mewHeroReleaseLabel("2026", null, null))
        assertEquals(null, mewHeroReleaseLabel("  ", null, null))
        assertFalse(mewHeroReleaseLabel("2026-", null, null)!!.endsWith("-"))
    }

    // Review cycle 2 (75e79eaa4 phone/default_full_meta_p2): the season count was a third grey line below
    // 4.5:1 over bright art. It now sits in row 1 after the year, and Compact hero metadata still hides it.
    @Test
    fun seasonCountMovesIntoRowOneOnlyWhenCompactMetadataIsOff() {
        assertEquals(null, mewDefaultHeroRowOneSeasons(true, "2 seasons"))
        assertEquals("2 seasons", mewDefaultHeroRowOneSeasons(false, "2 seasons"))
        assertEquals(null, mewDefaultHeroRowOneSeasons(false, null))
        assertEquals(null, mewDefaultHeroRowOneSeasons(false, "  "))
    }

    // Review cycle 2: Bosch read "2015" and never showed ENDED / the language because the add-on meta has
    // no status, language or last air date; the TMDB enrichment now fills exactly those gaps.
    @Test
    fun tmdbFallbackFillsStatusLanguageAndLastAirDateOnly() {
        val base = MetaDetails(
            id = "tt3502248", type = "series", name = "Bosch", releaseInfo = "2014",
            description = "Detective", imdbRating = "8.5", ageRating = "TV-MA",
        )
        val enriched = base.copy(
            name = "Bosch (TMDB)", description = "TMDB text", imdbRating = "8.0",
            status = "Ended", language = "en", lastAirDate = "2021-06-25", ageRating = "TV-14",
        )
        val merged = mewMergeHeroFallback(base, enriched, needsOverview = false, needsRating = false, fillFacts = true)
        assertEquals("Ended", merged.status)
        assertEquals("en", merged.language)
        assertEquals("2021-06-25", merged.lastAirDate)
        assertEquals("Bosch", merged.name)
        assertEquals("Detective", merged.description)
        assertEquals("8.5", merged.imdbRating)
        assertEquals("TV-MA", merged.ageRating)
        val rows = mewDefaultHeroRowsItem(
            MetaPreview(id = base.id, type = "series", name = "Bosch", releaseInfo = "2014"),
            merged, "series", listOf("Crime"), merged.releaseInfo, merged.imdbRating,
        )
        assertEquals("2014–2021", rows.releaseInfo)
        assertEquals("Ended", rows.status)
        assertEquals("en", rows.language)
    }

    @Test
    fun tmdbFallbackKeepsOwnFactsAndRespectsDetailsSetting() {
        val base = MetaDetails(id = "tt1", type = "series", name = "A", status = "Returning Series", language = "ko")
        val enriched = base.copy(status = "Ended", language = "en", lastAirDate = "2020-01-01")
        val kept = mewMergeHeroFallback(base, enriched, needsOverview = false, needsRating = false, fillFacts = true)
        assertEquals("Returning Series", kept.status)
        assertEquals("ko", kept.language)
        val off = mewMergeHeroFallback(
            base.copy(status = null, language = null), enriched,
            needsOverview = false, needsRating = false, fillFacts = false,
        )
        assertEquals(null, off.status)
        assertEquals(null, off.language)
        assertEquals(null, off.lastAirDate)
    }

    @Test
    fun ongoingSeriesPrintsStartYearAndEndedPrintsRange() {
        assertEquals("2026", mewHeroReleaseLabel("2026", "Returning Series", "2026-05-01"))
        assertEquals("2008–2013", mewHeroReleaseLabel("2008", "Ended", "2013-09-29"))
    }

    @Test
    fun heroOverviewDefaultsOnAndKeepsUserChoice() {
        assertTrue(NuvioEnhancedSettingsRepository.importPayload("{}"))
        assertTrue(NuvioEnhancedSettingsRepository.uiState.value.showHeroOverview)
        assertTrue(
            NuvioEnhancedSettingsRepository.importPayload(
                """{"showHeroOverview": false, "heroOverviewUserConfigured": true}""",
            ),
        )
        assertFalse(NuvioEnhancedSettingsRepository.uiState.value.showHeroOverview)
    }

    // ec5b577f5 phone default_full_meta_p1: "Sacred Jewel (Season 1)" read "Movie" (CloudStream list type)
    // until its details arrived, then "Series" (default_p4).
    private val sacredJewelId = cloudStreamRouteId("Bollyflix", "https://example.invalid/sacred-jewel-season-1")

    @Test
    fun cloudStreamListTypeIsNeverPrintedBeforeDetails() {
        assertEquals("", mewTrustedHeroType("movie", sacredJewelId, null))
        assertEquals("", mewTrustedHeroType("movie", sacredJewelId, "  "))
        assertEquals("series", mewTrustedHeroType("movie", sacredJewelId, "series"))
    }

    @Test
    fun trustedListTypeAndDetailsTypeStillShow() {
        assertEquals("series", mewTrustedHeroType("series", "tt0000001", null))
        assertEquals("movie", mewTrustedHeroType("movie", "tt0000002", null))
        assertEquals("series", mewTrustedHeroType("movie", "tt0000003", "series"))
    }

    @Test
    fun untypedFactsDropTheTypeAndKeepKnownFacts() {
        val rows = mewDefaultHeroRowsItem(
            MetaPreview(id = sacredJewelId, type = "movie", name = "Sacred Jewel", releaseInfo = "2026-", imdbRating = "7.3"),
            null, "", emptyList(), "2026-", "7.3",
        )
        assertEquals(listOf("2026", "IMDb 7.3"), mewUntypedHeroFacts(rows, showImdb = true))
        assertEquals(listOf("2026"), mewUntypedHeroFacts(rows, showImdb = false))
        assertTrue(mewUntypedHeroFacts(rows, showImdb = true).none { it.equals("Movie", ignoreCase = true) })
    }

    // X8 at read time: #108's CloudStream hero presentation and cached previews carry the raw value.
    @Test
    fun rowsItemDropsSourceNameAgeRatingAndGenre() {
        val raw = friscoKing.copy(ageRating = "IMDB", genres = listOf("Kitsu", "Comedy"))
        val rows = mewDefaultHeroRowsItem(raw, null, "series", emptyList(), "2014", "8.3")
        assertEquals(null, rows.ageRating)
        assertEquals(listOf("Comedy"), rows.genres)
        val details = MetaDetails(id = raw.id, type = "series", name = raw.name, ageRating = "TV-14")
        assertEquals("TV-14", mewDefaultHeroRowsItem(raw, details, "series", emptyList(), "2014", "8.3").ageRating)
        assertEquals("2017–2020", mewHeroReleaseLabel("2017–2020", "Ended", null))
    }
}
