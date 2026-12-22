package com.nuvio.app.features.downloads

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DownloadStreamTypeTest {
    @Test
    fun `hls and dash are not downloadable as a single file`() {
        assertFalse(isDownloadableStreamType("hls"))
        assertFalse(isDownloadableStreamType("HLS"))
        assertFalse(isDownloadableStreamType(" dash "))
        assertFalse(isDownloadableStreamType("Dash"))
        // Alias type names used by some add-ons.
        assertFalse(isDownloadableStreamType("m3u8"))
        assertFalse(isDownloadableStreamType("MPD"))
    }

    @Test
    fun `direct torrent and unknown types stay downloadable`() {
        assertTrue(isDownloadableStreamType("direct"))
        assertTrue(isDownloadableStreamType("mp4"))
        assertTrue(isDownloadableStreamType("torrent"))
        assertTrue(isDownloadableStreamType(null))
    }
}
