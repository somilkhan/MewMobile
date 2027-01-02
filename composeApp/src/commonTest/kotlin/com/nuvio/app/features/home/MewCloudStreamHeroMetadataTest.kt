package com.nuvio.app.features.home

import com.nuvio.app.features.cloudstream.cloudStreamRouteId
import com.nuvio.app.features.details.MetaDetails
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class MewCloudStreamHeroMetadataTest {
    private val csId = cloudStreamRouteId("https://example.com/repo.json#CineStream", "https://provider.example/m/1")
    private val csItem = MetaPreview(
        id = csId,
        type = "movie",
        name = "Oppenheimer.2023.1080p.WEB-DL",
        poster = "https://provider.example/p.jpg",
        posterShape = PosterShape.Poster,
        releaseInfo = "2023",
    )
    private val addonItem = MetaPreview(id = "tt0111161", type = "movie", name = "The Shawshank Redemption")
    private val presentation = MewHeroPresentation(
        name = "Oppenheimer",
        logo = "https://addon.example/logo.png",
        poster = "https://addon.example/poster.jpg",
        background = "https://addon.example/bg.jpg",
        description = "The story of J. Robert Oppenheimer.",
        releaseInfo = "2023",
        genres = listOf("Drama", "History"),
        imdbRating = "8.3",
        source = "Cinemeta",
    )

    private fun enricher(enabled: Boolean, resolve: suspend (MetaPreview) -> MewHeroPresentation?) =
        MewCloudStreamHeroEnricher(isEnabled = { enabled }, resolve = resolve, nowMs = { 1_000L })

    @Test
    fun toggleOffKeepsHeroListUnchanged() = runTest {
        val items = listOf(csItem, addonItem)
        var calls = 0
        val enricher = enricher(enabled = false) { calls += 1; presentation }
        assertEquals(0, enricher.enrich(items))
        assertSame(items, enricher.apply(items))
        assertEquals(0, calls)
        assertSame(items, applyCloudStreamHeroPresentations(items, mapOf(csId to presentation), enabled = false))
        // Persisted default is OFF: the HomeRepository hooks are no-ops.
        assertSame(items, mewCloudStreamHeroItems(items))
    }

    @Test
    fun matchEnrichesWithSameRouteId() = runTest {
        val items = listOf(csItem, addonItem)
        var updates = 0
        val enricher = enricher(enabled = true) { item -> if (item.id == csId) presentation else null }
        assertSame(items, enricher.apply(items)) // first paint: nothing cached yet
        assertEquals(1, enricher.enrich(items) { updates += 1 })
        assertEquals(1, updates)

        val enriched = enricher.apply(items)
        val hero = enriched.first()
        assertEquals(csId, hero.id)
        assertEquals("movie", hero.type)
        assertEquals(PosterShape.Poster, hero.posterShape)
        assertEquals("Oppenheimer", hero.name)
        assertEquals("https://addon.example/logo.png", hero.logo)
        assertEquals("https://addon.example/bg.jpg", hero.banner)
        assertEquals("https://addon.example/poster.jpg", hero.poster)
        assertEquals("The story of J. Robert Oppenheimer.", hero.description)
        assertEquals(listOf("Drama", "History"), hero.genres)
        assertEquals("8.3", hero.imdbRating)
        assertSame(addonItem, enriched[1]) // non-CloudStream items untouched
        assertEquals(enriched, enricher.apply(enriched)) // idempotent on republish
    }

    @Test
    fun noMatchKeepsHeroListAndIsNotRetriedImmediately() = runTest {
        val items = listOf(csItem)
        var calls = 0
        val enricher = enricher(enabled = true) { calls += 1; null }
        assertEquals(0, enricher.enrich(items))
        assertSame(items, enricher.apply(items))
        assertEquals(0, enricher.enrich(items))
        assertEquals(1, calls)
    }

    @Test
    fun failingLookupKeepsHeroList() = runTest {
        val items = listOf(csItem)
        val enricher = enricher(enabled = true) { error("provider down") }
        assertEquals(0, enricher.enrich(items))
        assertSame(items, enricher.apply(items))
    }

    @Test
    fun onlyCloudStreamItemsAreLookedUp() = runTest {
        val seen = mutableListOf<String>()
        val enricher = enricher(enabled = true) { item -> seen += item.id; null }
        enricher.enrich(listOf(addonItem, csItem, csItem))
        assertEquals(listOf(csId), seen)
    }

    // Accessibility during the extension -> add-on swap. The hero reads its announced
    // title/contentDescription from MetaPreview.name and keys pages by stableKey().

    @Test
    fun swapKeepsStableKeySoAccessibilityNodeIsUpdatedInPlace() = runTest {
        val items = listOf(csItem, addonItem)
        val enricher = enricher(enabled = true) { item -> if (item.id == csId) presentation else null }
        val before = enricher.apply(items)
        enricher.enrich(items)
        val after = enricher.apply(items)
        assertEquals(before.map { it.stableKey() }, after.map { it.stableKey() })
        assertEquals("Oppenheimer.2023.1080p.WEB-DL", before.first().name)
        assertEquals("Oppenheimer", after.first().name)
        assertEquals("The story of J. Robert Oppenheimer.", after.first().description)
    }

    @Test
    fun swapAnnouncesOnceAndRepeatedPublishesDoNotChangeTitleAgain() = runTest {
        val items = listOf(csItem)
        var updates = 0
        var calls = 0
        val enricher = enricher(enabled = true) { calls += 1; presentation }
        enricher.enrich(items) { updates += 1 }
        val first = enricher.apply(items)
        enricher.enrich(items) { updates += 1 }
        enricher.enrich(first) { updates += 1 }
        assertEquals(1, updates)
        assertEquals(1, calls)
        assertEquals(first, enricher.apply(items))
    }

    @Test
    fun blankAddonTitleKeepsExtensionTitleForAccessibility() {
        val blank = MetaDetails(id = "tt1", type = "movie", name = "  ").toHeroPresentation(source = "Cinemeta", savedAtMs = 0L)
        val hero = applyCloudStreamHeroPresentations(listOf(csItem), mapOf(csId to blank), enabled = true).single()
        assertEquals("Oppenheimer.2023.1080p.WEB-DL", hero.name)
        assertEquals(csId, hero.id)
    }

    @Test
    fun presentationCarriesStatusLanguageAgeRatingAndItemValueWinsOnlyWhenMissing() {
        val item = csItem.copy(status = "Ended", language = "hi", ageRating = "UA")
        val full = presentation.copy(status = "Released", language = "en", ageRating = "R")
        val swapped = item.withHeroPresentation(full)
        assertEquals("Released", swapped.status)
        assertEquals("en", swapped.language)
        assertEquals("R", swapped.ageRating)
        assertEquals(csId, swapped.id)
        val partial = item.withHeroPresentation(presentation) // add-on lacks all three
        assertEquals("Ended", partial.status)
        assertEquals("hi", partial.language)
        assertEquals("UA", partial.ageRating)
    }

    @Test
    fun presentationAgeRatingAndGenresGoThroughTheX8X9Sanitizer() {
        val item = csItem.copy(ageRating = "UA", genres = listOf("Action"))
        val dirty = presentation.copy(ageRating = "IMDB", genres = listOf("Drama", "Kitsu", "TMDB"))
        val swapped = item.withHeroPresentation(dirty)
        assertEquals("UA", swapped.ageRating) // source name is not a certification: item value kept
        assertEquals(listOf("Drama"), swapped.genres)
        assertEquals("PG-13", item.withHeroPresentation(dirty.copy(ageRating = "Rated PG-13")).ageRating)
        val onlySources = item.withHeroPresentation(dirty.copy(genres = listOf("Kitsu")))
        assertEquals(listOf("Action"), onlySources.genres)
    }

    @Test
    fun detailsFieldsReachPresentationAndBlankValuesAreDropped() {
        val meta = MetaDetails(
            id = "tt1", type = "series", name = "Dark", releaseInfo = "2017", lastAirDate = "2020-06-27",
            status = "Ended", language = "de", ageRating = " ",
        )
        val p = meta.toHeroPresentation("TMDB", 1L)
        assertEquals("Ended", p.status)
        assertEquals("de", p.language)
        assertEquals(null, p.ageRating)
        assertEquals("2020-06-27", p.lastAirDate)
    }

    @Test
    fun endedSeriesGetsYearRangeOtherwiseReleaseInfoUnchanged() {
        val series = csItem.copy(type = "series")
        val ended = presentation.copy(releaseInfo = "2017", status = "Ended", lastAirDate = "2020-06-27")
        assertEquals("2017\u20132020", series.withHeroPresentation(ended).releaseInfo)
        assertEquals("2017", series.withHeroPresentation(ended.copy(status = "Returning Series")).releaseInfo)
        assertEquals("2017", series.withHeroPresentation(ended.copy(lastAirDate = "2017-12-01")).releaseInfo)
        assertEquals("2017\u20132020", series.withHeroPresentation(ended.copy(releaseInfo = "2017\u20132020")).releaseInfo)
        assertEquals("2017", csItem.withHeroPresentation(ended).releaseInfo) // movie: never a range
    }

    @Test
    fun cacheWrittenBeforeNewFieldsStillDecodes() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val old = """{"name":"Oppenheimer","genres":["Drama"],"source":"Cinemeta","savedAtMs":5}"""
        val p = json.decodeFromString(MewHeroPresentation.serializer(), old)
        assertEquals("Oppenheimer", p.name)
        assertEquals(null, p.status)
        assertEquals(null, p.lastAirDate)
    }
}
