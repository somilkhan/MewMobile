package com.nuvio.app.features.details

import com.nuvio.app.features.cloudstream.CloudStreamEpisode
import com.nuvio.app.features.cloudstream.CloudStreamLoadItem
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import com.nuvio.app.features.cloudstream.cloudStreamRouteId
import com.nuvio.app.features.cloudstream.parseCloudStreamRouteId
import com.nuvio.app.features.cloudstream.toMetaDetails
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubCopy
import com.nuvio.app.features.settings.AppLanguage

class MewCloudStreamAddonMetadataTest {
    private val providerId = "https://example.com/repo.json#MoviesDrive"
    private val routeId = cloudStreamRouteId(providerId, "https://provider.example/show/42")

    private fun seriesItem(imdbId: String? = null, tmdbId: String? = null, name: String = "The.Example.Show.S01.1080p.WEB-DL") =
        CloudStreamLoadItem(
            providerId = providerId,
            data = "https://provider.example/show/42",
            name = name,
            type = CloudStreamTvType.TvSeries,
            posterUrl = "https://provider.example/poster.jpg",
            year = 2021,
            episodes = listOf(
                CloudStreamEpisode("ep:1", "Episode 1", season = 1, episode = 1),
                CloudStreamEpisode("ep:2", "Episode 2", season = 1, episode = 2),
            ),
            imdbId = imdbId,
            tmdbId = tmdbId,
        )

    private val addonMeta = MetaDetails(
        id = "tt1234567",
        type = "series",
        name = "The Example Show",
        poster = "https://addon.example/poster.jpg",
        background = "https://addon.example/bg.jpg",
        logo = "https://addon.example/logo.png",
        description = "A proper plot.",
        releaseInfo = "2021",
        imdbRating = "8.1",
        genres = listOf("Drama"),
        videos = listOf(
            MetaVideo("tt1234567:1:1", "Pilot", season = 1, episode = 1, thumbnail = "https://addon.example/e1.jpg"),
            MetaVideo("tt1234567:2:5", "Other season", season = 2, episode = 5, thumbnail = "https://addon.example/s2e5.jpg"),
        ),
    )

    private fun resolver(
        enabled: Boolean = true,
        search: suspend (String, Int, String) -> List<MewTmdbCandidate> = { _, _, _ -> emptyList() },
        tmdbToImdb: suspend (Int, String) -> String? = { _, _ -> null },
        fetch: suspend (String, MewCloudStreamExternalId) -> MewSourcedMeta?,
    ) = MewCloudStreamAddonMetaResolver(
        isEnabled = { enabled },
        searchTmdb = search,
        tmdbToImdb = tmdbToImdb,
        fetchMeta = fetch,
    )

    @Test
    fun toggleOffKeepsIdenticalCloudStreamMeta() = runTest {
        val item = seriesItem(imdbId = "tt1234567")
        val csMeta = item.toMetaDetails(routeId)
        var fetched = false
        val result = resolver(enabled = false) { _, _ -> fetched = true; MewSourcedMeta(addonMeta, "Cinemeta") }
            .enrich(item, csMeta)
        assertSame(csMeta, result.meta)
        assertNull(result.sourceName)
        assertTrue(!fetched)
        // Details entry point with the persisted default (OFF) is also a no-op.
        assertSame(csMeta, MewCloudStreamAddonMetadata.enrichForDetails(item, csMeta))
        assertNull(MewCloudStreamAddonMetadata.awaitLate(csMeta))
    }

    @Test
    fun idMatchMergesPresentationAndKeepsEpisodesAndRoute() = runTest {
        val item = seriesItem(imdbId = "tt1234567")
        val csMeta = item.toMetaDetails(routeId)
        var requestedId: MewCloudStreamExternalId? = null
        val result = resolver { type, id ->
            assertEquals("series", type)
            requestedId = id
            MewSourcedMeta(addonMeta, "Cinemeta")
        }.enrich(item, csMeta)

        assertEquals("tt1234567", requestedId?.lookupId)
        assertEquals("Cinemeta", result.sourceName)
        val meta = result.meta
        assertEquals(routeId, meta.id)
        assertEquals("series", meta.type)
        assertEquals("The Example Show", meta.name)
        assertEquals("https://addon.example/logo.png", meta.logo)
        assertEquals("https://addon.example/bg.jpg", meta.background)
        assertEquals("A proper plot.", meta.description)
        assertEquals(listOf("Drama"), meta.genres)
        assertNull(meta.imdbId)
        // Same CloudStream videos (ids = playback routes), only exact S/E overlaid.
        assertEquals(csMeta.videos.map { it.id }, meta.videos.map { it.id })
        assertEquals(csMeta.videos.map { parseCloudStreamRouteId(it.id) }, meta.videos.map { parseCloudStreamRouteId(it.id) })
        assertEquals("Pilot", meta.videos[0].title)
        assertEquals("https://addon.example/e1.jpg", meta.videos[0].thumbnail)
        assertEquals("Episode 2", meta.videos[1].title)
        assertNull(meta.videos[1].thumbnail)
        assertEquals(2, meta.videos.size)
    }

    @Test
    fun tmdbIdFromProviderIsConvertedForAddons() = runTest {
        val item = seriesItem(tmdbId = "9876")
        val csMeta = item.toMetaDetails(routeId)
        var requestedId: MewCloudStreamExternalId? = null
        resolver(tmdbToImdb = { id, _ -> if (id == 9876) "tt1234567" else null }) { _, id ->
            requestedId = id
            MewSourcedMeta(addonMeta, "Cinemeta")
        }.enrich(item, csMeta)
        assertEquals(MewCloudStreamExternalId(imdbId = "tt1234567", tmdbId = 9876), requestedId)
    }

    @Test
    fun noIdAndNoConfidentMatchKeepsCloudStreamData() = runTest {
        val item = seriesItem()
        val csMeta = item.toMetaDetails(routeId)
        var fetched = false
        val candidates = listOf(
            MewTmdbCandidate(1, "The Example Show", null, 2019), // wrong year
            MewTmdbCandidate(2, "The Example Show: Reborn", null, 2021), // not exact
        )
        val result = resolver(search = { title, year, _ ->
            assertEquals("The Example Show", title)
            assertEquals(2021, year)
            candidates
        }) { _, _ -> fetched = true; MewSourcedMeta(addonMeta, "Cinemeta") }.enrich(item, csMeta)
        assertSame(csMeta, result.meta)
        assertNull(result.sourceName)
        assertTrue(!fetched)
    }

    @Test
    fun confidentMatchRequiresExactTitleYearAndSingleCandidate() {
        val exact = MewTmdbCandidate(10, "Spider-Man: No Way Home", null, 2021)
        assertEquals(exact, pickConfidentTmdbMatch("Spider Man No Way Home", 2021, listOf(exact)))
        assertNull(pickConfidentTmdbMatch("Spider Man No Way Home", null, listOf(exact)))
        assertNull(pickConfidentTmdbMatch("Spider Man No Way Home", 2020, listOf(exact)))
        assertNull(pickConfidentTmdbMatch("Spider Man", 2021, listOf(exact)))
        val twin = MewTmdbCandidate(11, "Spider-Man - No Way Home", null, 2021)
        assertNull(pickConfidentTmdbMatch("Spider Man No Way Home", 2021, listOf(exact, twin)))
        val localized = exact.copy(title = "Localized", originalTitle = "Spider-Man: No Way Home")
        assertEquals(localized, pickConfidentTmdbMatch("Spider-Man: No Way Home", 2021, listOf(localized)))
    }

    @Test
    fun confidentMatchUsesCleanedReleaseName() = runTest {
        val item = CloudStreamLoadItem(
            providerId = providerId,
            data = "https://provider.example/movie/1",
            name = "Oppenheimer.2023.1080p.WEB-DL.x264",
            type = CloudStreamTvType.Movie,
        )
        val csMeta = item.toMetaDetails()
        var requestedId: MewCloudStreamExternalId? = null
        val result = resolver(
            search = { title, year, type ->
                assertEquals("Oppenheimer", title)
                assertEquals(2023, year)
                assertEquals("movie", type)
                listOf(MewTmdbCandidate(872585, "Oppenheimer", "Oppenheimer", 2023))
            },
            tmdbToImdb = { _, _ -> "tt15398776" },
        ) { _, id ->
            requestedId = id
            MewSourcedMeta(MetaDetails(id = "tt15398776", type = "movie", name = "Oppenheimer"), "Cinemeta")
        }.enrich(item, csMeta)
        assertEquals("tt15398776", requestedId?.imdbId)
        assertEquals("Oppenheimer", result.meta.name)
        assertEquals(csMeta.id, result.meta.id)
        assertEquals(csMeta.videos, result.meta.videos)
    }

    @Test
    fun addonTimeoutKeepsCloudStreamData() = runTest {
        val item = seriesItem(imdbId = "tt1234567")
        val csMeta = item.toMetaDetails(routeId)
        val result = resolver { _, _ ->
            delay(MewCloudStreamAddonMetaResolver.TOTAL_TIMEOUT_MS * 4)
            MewSourcedMeta(addonMeta, "Cinemeta")
        }.enrich(item, csMeta)
        assertSame(csMeta, result.meta)
        assertNull(result.sourceName)
    }

    @Test
    fun addonFailureKeepsCloudStreamData() = runTest {
        val item = seriesItem(imdbId = "tt1234567")
        val csMeta = item.toMetaDetails(routeId)
        val result = resolver { _, _ -> error("add-on down") }.enrich(item, csMeta)
        assertSame(csMeta, result.meta)
        assertNull(result.sourceName)
    }

    @Test
    fun liveAndOtherTypesAreNeverEnriched() = runTest {
        val item = CloudStreamLoadItem(providerId, "live", "News 24", CloudStreamTvType.Live, imdbId = "tt1234567")
        val csMeta = item.toMetaDetails()
        val result = resolver { _, _ -> MewSourcedMeta(addonMeta, "Cinemeta") }.enrich(item, csMeta)
        assertSame(csMeta, result.meta)
    }

    @Test
    fun movieMergeKeepsPlaybackVideo() {
        val item = CloudStreamLoadItem(providerId, "https://provider.example/m/1", "Movie.2020.720p", CloudStreamTvType.Movie)
        val csMeta = item.toMetaDetails()
        val merged = mergeCloudStreamMetaWithAddon(
            csMeta,
            MetaDetails(id = "tt1", type = "movie", name = "Movie", videos = listOf(MetaVideo("tt1", "Movie"))),
        )
        assertEquals(csMeta.videos, merged.videos)
        assertEquals("Movie", merged.name)
        // TMDB placeholder names never replace the CloudStream title.
        assertEquals(csMeta.name, mergeCloudStreamMetaWithAddon(csMeta, MetaDetails("tmdb:5", "movie", "TMDB 5")).name)
    }

    @Test
    fun externalIdsAreNormalized() {
        assertEquals(MewCloudStreamExternalId("tt0111161", null), cloudStreamExternalIdOf(" tt0111161 ", null))
        assertEquals(MewCloudStreamExternalId(null, 278), cloudStreamExternalIdOf("null", "278"))
        assertNull(cloudStreamExternalIdOf("", "abc"))
        assertEquals("tmdb:278", cloudStreamExternalIdOf(null, "tmdb:278")?.lookupId)
    }

    @Test
    fun metadataSourceLineIsLocalized() {
        assertEquals("Metadata: Cinemeta", CloudStreamHubCopy.forLanguage(AppLanguage.ENGLISH).addonMetadataSource("Cinemeta"))
        assertEquals("Meta veri: Cinemeta", CloudStreamHubCopy.forLanguage(AppLanguage.TURKISH).addonMetadataSource("Cinemeta"))
    }
}
