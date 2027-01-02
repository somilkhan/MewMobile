package com.nuvio.app.features.details.mew

import com.nuvio.app.features.cloudstream.CloudStreamLoadItem
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import com.nuvio.app.features.cloudstream.toMetaDetails
import com.nuvio.app.features.details.MetaDetailsParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Design review cycle 2, X8 + X9 (75e79eaa4): CineStream stores "IMDB" / "Kitsu" as the content rating, so
 * the Default hero badge, the Mew fact rows and the details Certification row printed a source name.
 */
class MewMetadataSanitizerTest {
    @Test
    fun ratingSourceNamesAreNotCertifications() {
        listOf("IMDB", "IMDb", "imdb", "TMDB", "TMDb", "MDBList", "Kitsu", "AniList", "Trakt", "Rotten Tomatoes", "  ")
            .forEach { assertNull(mewCertificationOrNull(it), it) }
        assertNull(mewCertificationOrNull(null))
        assertNull(mewCertificationOrNull("Comedy"))
    }

    @Test
    fun realCertificationsAreKept() {
        listOf(
            "G", "PG", "PG-13", "R", "NC-17", "NR", "TV-Y", "TV-Y7", "TV-G", "TV-PG", "TV-14", "TV-MA",
            "U", "UA", "U/A", "A", "12A", "15", "18", "16", "7+", "18+", "M", "MA15+", "R18+", "FSK 12",
            "PEGI 16", "K-12", "R16", "Unrated", "Not Rated",
        ).forEach { assertEquals(it, mewCertificationOrNull(it), it) }
        assertEquals("TV-MA", mewCertificationOrNull(" TV-MA "))
        assertEquals("R", mewCertificationOrNull("Rated R"))
    }

    @Test
    fun sourceAndProviderNamesAreNotGenres() {
        assertEquals(listOf("Comedy", "Sports"), mewCleanGenres(listOf("Comedy", "Kitsu", " ", "Sports", "comedy")))
        assertEquals(listOf("Drama"), mewCleanGenres(listOf("IMDB", "Drama", "TMDB", "MDBList")))
        assertEquals(listOf("Action"), mewCleanGenres(listOf("CineStream", "Action"), listOf("CineStream")))
        assertTrue(mewIsMetadataSourceName("MyAnimeList"))
        assertFalse(mewIsMetadataSourceName("Animation"))
    }

    @Test
    fun cloudStreamDetailsDropSourceNameRatingAndGenre() {
        val details = CloudStreamLoadItem(
            providerId = "https://example.com/repo.json#CineStream",
            data = "series:1",
            name = "Haikyu!!",
            type = CloudStreamTvType.TvSeries,
            tags = listOf("Comedy", "Kitsu", "CineStream", "Sports"),
            contentRating = "Kitsu",
        ).toMetaDetails()
        assertNull(details.ageRating)
        assertEquals(listOf("Comedy", "Sports"), details.genres)

        val rated = CloudStreamLoadItem(
            providerId = "p#X", data = "m", name = "M", type = CloudStreamTvType.Movie, contentRating = "IMDB",
        ).toMetaDetails()
        assertNull(rated.ageRating)
    }

    @Test
    fun addonMetaSkipsSourceNameAndKeepsNextCertification() {
        val result = MetaDetailsParser.parse(
            """
            {"meta": {"id": "tt1", "type": "series", "name": "Show", "ageRating": "IMDB",
              "genres": ["Drama", "TMDB"], "app_extras": {"certification": "TV-MA"}}}
            """.trimIndent(),
        )
        assertEquals("TV-MA", result.ageRating)
        assertEquals(listOf("Drama"), result.genres)

        val none = MetaDetailsParser.parse("""{"meta": {"id": "tt2", "type": "movie", "name": "M", "ageRating": "IMDB"}}""")
        assertNull(none.ageRating)
    }
}
