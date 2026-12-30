package com.nuvio.app.features.details

import com.nuvio.app.features.cloudstream.CloudStreamLoadItem
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import com.nuvio.app.features.cloudstream.cloudStreamRouteId
import com.nuvio.app.features.cloudstream.toMetaDetails
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Regression: the Home hero drew CloudStream titles from the SearchResponse thumbnail because
 * the lightweight meta lookup never handled CloudStream routes. The lookup now goes through the
 * provider's load(), whose LoadResponse artwork (backgroundPosterUrl, posterUrl) the hero uses.
 */
class CloudStreamLightweightMetaTest {
    @Test
    fun nonCloudStreamIdsAreLeftToTheStremioAndTmdbLookup() = runTest {
        assertNull(fetchLightweightCloudStreamMeta(type = "movie", id = "tt1375666"))
        assertNull(fetchLightweightCloudStreamMeta(type = "series", id = "tmdb:1396"))
    }

    @Test
    fun loadResponseBackgroundBecomesTheHeroBackdrop() {
        val item = CloudStreamLoadItem(
            providerId = "repo#Provider",
            data = "https://example.org/watch/matrix",
            name = "The Matrix Resurrections",
            type = CloudStreamTvType.Movie,
            posterUrl = "https://example.org/poster.jpg",
            backgroundUrl = "https://image.tmdb.org/t/p/original/backdrop.jpg",
        )
        val routeId = cloudStreamRouteId("repo#Provider", "https://example.org/movie/matrix")

        val meta = item.toMetaDetails(requestedRouteId = routeId)

        assertEquals(routeId, meta.id)
        assertEquals("https://image.tmdb.org/t/p/original/backdrop.jpg", meta.background)
        assertEquals("https://example.org/poster.jpg", meta.poster)
    }
}
