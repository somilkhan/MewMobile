package com.nuvio.app.features.streams

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class StreamLinkCacheRepositoryTest {

    @Test
    fun `movie cache key keeps legacy type and video id shape`() {
        val key = StreamLinkCacheRepository.contentKey(
            type = "movie",
            videoId = "tt123",
        )

        assertEquals("movie|tt123", key)
    }

    @Test
    fun `episode cache key is scoped to parent show and episode`() {
        val firstEpisode = StreamLinkCacheRepository.contentKey(
            type = "series",
            videoId = "video-id",
            parentMetaId = "tt999",
            season = 1,
            episode = 1,
        )
        val secondEpisode = StreamLinkCacheRepository.contentKey(
            type = "series",
            videoId = "video-id",
            parentMetaId = "tt999",
            season = 1,
            episode = 2,
        )

        assertNotEquals(firstEpisode, secondEpisode)
        assertEquals("series|tt999|s1|e1|video-id", firstEpisode)
    }

    @Test
    fun `cached link keeps stream subtitles and decodes legacy entries`() {
        // Regression: reusing a cached link launched the player with externalSubtitles =
        // emptyList(), dropping the provider's own subtitle tracks on Resume.
        val json = Json { ignoreUnknownKeys = true }
        val subtitle = StreamSubtitle(
            url = "https://subs.example/en.srt",
            language = "English",
            headers = mapOf("Referer" to "https://provider.example/"),
        )
        val entry = CachedStreamLink(
            url = "https://cdn.example/video.mkv",
            streamName = "Provider 1080p",
            addonName = "Provider",
            addonId = "cloudstream:provider",
            cachedAtMs = 1L,
            externalSubtitles = listOf(subtitle),
        )
        val decoded = json.decodeFromString(
            CachedStreamLink.serializer(),
            json.encodeToString(CachedStreamLink.serializer(), entry),
        )
        assertEquals(listOf(subtitle), decoded.externalSubtitles)

        val legacy = json.decodeFromString(
            CachedStreamLink.serializer(),
            """{"url":"https://cdn.example/v.mkv","streamName":"s","addonName":"a","addonId":"id","cachedAtMs":1}""",
        )
        assertEquals(emptyList<StreamSubtitle>(), legacy.externalSubtitles)
    }
}
