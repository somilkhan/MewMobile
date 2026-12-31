package com.nuvio.app.core.media

import kotlin.test.Test
import kotlin.test.assertEquals

class HighResArtworkTest {
    @Test
    fun catalogThumbnailsUpgradeToLargestVariant() {
        // Regression: the Home hero rendered Cinemeta's 300x450 poster full screen.
        assertEquals(
            "https://images.metahub.space/poster/large/tt10838180/img",
            upgradeArtworkUrl("https://images.metahub.space/poster/small/tt10838180/img"),
        )
        assertEquals(
            "https://images.metahub.space/background/large/tt10838180/img",
            upgradeArtworkUrl("https://images.metahub.space/background/medium/tt10838180/img"),
        )
        assertEquals(
            "https://image.tmdb.org/t/p/original/abc.jpg",
            upgradeArtworkUrl("https://image.tmdb.org/t/p/w500/abc.jpg"),
        )
        assertEquals(
            "https://m.media-amazon.com/images/M/MV5BMTk@._V1_.jpg",
            upgradeArtworkUrl("https://m.media-amazon.com/images/M/MV5BMTk@._V1_SX300.jpg"),
        )
        assertEquals(
            "https://i.ytimg.com/vi/abc123/maxresdefault.jpg",
            upgradeArtworkUrl("https://i.ytimg.com/vi/abc123/hqdefault.jpg"),
        )
    }

    @Test
    fun cloudStreamProviderThumbnailsUpgrade() {
        // CloudStream providers often scrape WordPress resized thumbnails.
        assertEquals(
            "https://cdn.example/wp-content/uploads/2026/12/matrix.jpg",
            upgradeArtworkUrl("https://cdn.example/wp-content/uploads/2026/12/matrix-200x300.jpg"),
        )
        assertEquals(
            "https://i0.wp.com/site.example/wp-content/uploads/a.jpg?ssl=1",
            upgradeArtworkUrl("https://i0.wp.com/site.example/wp-content/uploads/a-150x225.jpg?resize=150%2C225&ssl=1"),
        )
    }

    @Test
    fun unknownOrAlreadyLargeUrlsAreUnchanged() {
        listOf(
            "https://bflixcdn.xyz/wp-content/uploads/2026/12/king-2026-hindi-movie.jpg",
            "https://image.tmdb.org/t/p/original/abc.jpg",
            "https://images.metahub.space/poster/large/tt1/img",
            "https://example.com/poster-2049x1.jpg?w=300",
            "https://example.com/images/blade-runner-2049.jpg",
        ).forEach { url -> assertEquals(url, upgradeArtworkUrl(url)) }
    }
}
