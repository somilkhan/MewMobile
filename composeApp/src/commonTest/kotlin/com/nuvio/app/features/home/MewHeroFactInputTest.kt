package com.nuvio.app.features.home

import com.nuvio.app.features.cloudstream.cloudStreamRouteId
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.MetaLookupOutcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * Device pass c740972fe (ci/emu-out3 design_20270102/c740972fe/phone, a0_filmstrip_*, hero_*): every Mew hero
 * fact row was empty on a CloudStream Home because list previews carry no genres, rating or trusted type.
 * The row now fills the gaps from the item's details, the way Default's meta rows do.
 */
class MewHeroFactInputTest {
    private val csId = cloudStreamRouteId("MoviesDrive", "https://example.org/dune-part-two")
    private val bare = MetaPreview(id = csId, type = "movie", name = "Dune: Part Two (2024) Dual Audio 1080p")
    private val details = MetaDetails(
        id = csId,
        type = "movie",
        name = "Dune: Part Two",
        releaseInfo = "2024",
        imdbRating = "8.5",
        genres = listOf("Science Fiction", "Adventure"),
    )

    @Test
    fun bareCloudStreamPreviewFillsFactsFromDetails() {
        val input = mewHeroFactInput(bare, details)
        assertEquals("2024", input.release)
        assertEquals(listOf("Science Fiction", "Adventure"), input.genres)
        assertEquals("8.5", input.imdb)
        val kind = mewHeroKindOf(input.detailsType) ?: mewHeroKind(bare.type, null, mewPreviewTypeTrusted(bare.id))
        assertEquals(MewHeroKind.Movie, kind) // details type wins over the untrusted list type
        assertEquals(
            "2024 · Movie · Science Fiction · IMDb 8.5",
            mewHeroFactLine(mewHeroFactParts(input.release, "Movie", input.genres, input.imdb)),
        )
    }

    @Test
    fun sourceNamesNeverReachTheFactRow() {
        // X8/X9 (cycle 2): small/log_fs.txt HERO "2014 · Series · Comedy · Kitsu · IMDb 8.3".
        val dirty = bare.copy(genres = listOf("Kitsu", "Comedy"), ageRating = "Kitsu")
        val input = mewHeroFactInput(dirty, details.copy(ageRating = "IMDB"))
        assertEquals(listOf("Comedy"), input.genres)
        assertNull(input.age)
        val certified = mewHeroFactInput(bare.copy(ageRating = "IMDB"), details.copy(ageRating = "PG-13"))
        assertEquals("PG-13", certified.age) // the certification from details wins over a source name
        val sourceOnly = mewHeroFactInput(bare.copy(genres = listOf("Kitsu")), details)
        assertEquals(listOf("Science Fiction", "Adventure"), sourceOnly.genres)
    }

    @Test
    fun previewValuesWinOverDetails() {
        val rich = bare.copy(releaseInfo = "2023", genres = listOf("Drama"), imdbRating = "7.0")
        val input = mewHeroFactInput(rich, details)
        assertEquals("2023", input.release)
        assertEquals(listOf("Drama"), input.genres)
        assertEquals("7.0", input.imdb)
    }

    @Test
    fun withoutDetailsTheRowStaysEmptyAndNeverGuessesMovie() {
        val input = mewHeroFactInput(bare, null)
        val kind = mewHeroKindOf(input.detailsType) ?: mewHeroKind(bare.type, null, mewPreviewTypeTrusted(bare.id))
        assertEquals(null, kind)
        assertEquals("", mewHeroFactLine(mewHeroFactParts(input.release, null, input.genres, input.imdb)))
    }

    @Test
    fun mewHeroesCarryDefaultsAgeRatingLanguageAndYearRules() {
        val ongoing = details.copy(type = "series", releaseInfo = "2026-", status = "Returning Series", ageRating = "TV-MA", language = "en")
        val input = mewHeroFactInput(bare, ongoing)
        assertEquals("2026", mewHeroFactParts(input.release, "Series", input.genres, input.imdb, input.age, input.language).first())
        assertEquals(
            "2026 · Series · Science Fiction · TV-MA · IMDb 8.5 · EN",
            mewHeroFactLine(mewHeroFactParts(input.release, "Series", input.genres, input.imdb, input.age, input.language)),
        )
        val ended = details.copy(type = "series", releaseInfo = "2008", status = "Ended", lastAirDate = "2013-09-29")
        assertEquals("2008–2013", mewHeroFactParts(mewHeroFactInput(bare, ended).release, null, emptyList(), null).first())
        assertEquals("2019", mewHeroFactParts("2019-", null, emptyList(), null).first())
    }

    /** 43eae108a facts chunk: Default showed Series · 2017 · IMDb 8.7, the Mew row nothing (fetch() is null for CloudStream). */
    @Test
    fun mewHeroDetailsUseTheLightweightLookupFirstLikeDefault() = runTest {
        var fullCalls = 0
        val viaLightweight = mewHeroDetailsLookup(lightweight = { MetaLookupOutcome.Loaded(details) }, full = { fullCalls++; null })
        assertSame(details, viaLightweight)
        assertEquals(0, fullCalls)
        assertSame(details, mewHeroDetailsLookup(lightweight = { MetaLookupOutcome.Unavailable }, full = { details }))
        assertSame(details, mewHeroDetailsLookup(lightweight = { null }, full = { details }))
        assertNull(mewHeroDetailsLookup(lightweight = { error("network") }, full = { details }))
        assertEquals("2024", mewHeroFactInput(bare, viaLightweight).release)
    }
}
