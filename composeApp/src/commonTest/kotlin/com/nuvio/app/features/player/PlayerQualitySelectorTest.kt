package com.nuvio.app.features.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerQualitySelectorTest {

    @Test
    fun `hasSelectableQualities is false for 0 or 1 and true for 2`() {
        val none = PlayerQualitySelectionState(
            sourceUrl = "https://example.com/video.m3u8",
            variants = emptyList(),
        )
        val one = PlayerQualitySelectionState(
            sourceUrl = "https://example.com/video.m3u8",
            variants = listOf(variant("720p", 1280, 720)),
        )
        val two = PlayerQualitySelectionState(
            sourceUrl = "https://example.com/video.m3u8",
            variants = listOf(variant("720p", 1280, 720), variant("1080p", 1920, 1080)),
        )

        assertFalse(none.hasSelectableQualities)
        assertFalse(one.hasSelectableQualities)
        assertTrue(two.hasSelectableQualities)
    }

    @Test
    fun `quality gate accepts opaque hls type and mpd urls`() {
        assertTrue(shouldInspectPlayerQualityManifest("https://cdn.example.com/stream?id=abc", streamType = "hls"))
        assertTrue(shouldInspectPlayerQualityManifest("https://cdn.example.com/manifest", streamType = "dash"))
        assertTrue(shouldInspectPlayerQualityManifest("https://cdn.example.com/video.mpd", streamType = null))
        assertTrue(shouldInspectPlayerQualityManifest("https://cdn.example.com/video.m3u8?token=1", streamType = null))
        assertFalse(shouldInspectPlayerQualityManifest("https://cdn.example.com/video.mp4", streamType = "mp4"))
    }

    @Test
    fun `parse master playlist extracts variants`() {
        val playlist = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=800000,RESOLUTION=640x360,CODECS="avc1.4d401e,mp4a.40.2"
            low.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2800000,RESOLUTION=1280x720,CODECS="avc1.4d401f,mp4a.40.2"
            mid.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=5000000,RESOLUTION=1920x1080,CODECS="avc1.640028,mp4a.40.2"
            hi.m3u8
        """.trimIndent()

        val parsed = HlsMasterPlaylist.parse("https://cdn.example.com/master.m3u8", playlist)
        assertEquals(3, parsed.variants.size)
        assertEquals(1080, parsed.variants.maxBy { it.height ?: 0 }.height)
        assertTrue(parsed.variants.all { it.absoluteUri.startsWith("https://cdn.example.com/") })
        assertTrue(parsed.variants.any { it.absoluteUri.endsWith("/low.m3u8") })
    }

    private fun variant(name: String, width: Int, height: Int): PlayerQualityVariant =
        PlayerQualityVariant(
            id = name,
            name = name,
            width = width,
            height = height,
            bandwidth = null,
            codecs = "",
            audioGroupId = null,
            absoluteUri = "https://example.com/$name.m3u8",
            playbackUrl = "https://example.com/$name.m3u8",
        )
}
