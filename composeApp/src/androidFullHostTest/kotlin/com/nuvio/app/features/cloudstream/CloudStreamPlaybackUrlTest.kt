package com.nuvio.app.features.cloudstream

import org.junit.Test
import org.junit.Assert.assertEquals

class CloudStreamPlaybackUrlTest {
    @Test
    fun rawSpacesInExtensionFileUrlsAreEncodedForNonOkHttpPlayers() {
        val raw = "https://x.workers.dev/a::b/1398024870/[[ moviesdrives.com ]] Inception.2010.1080p.mkv"
        val canonical = raw.toCanonicalPlaybackUrl()
        assertEquals(false, canonical.contains(' '))
        assertEquals(
            "https://x.workers.dev/a::b/1398024870/[[%20moviesdrives.com%20]]%20Inception.2010.1080p.mkv",
            canonical,
        )
    }

    @Test
    fun validAndAlreadyEncodedUrlsAreUnchanged() {
        val hls = "https://cdn.example.com/hls/master.m3u8?token=a%2Fb%3D&e=123"
        assertEquals(hls, hls.toCanonicalPlaybackUrl())
        val encoded = "https://cdn.example.com/file%20name.mkv"
        assertEquals(encoded, encoded.toCanonicalPlaybackUrl())
    }

    @Test
    fun nonHttpUrlsArePassedThrough() {
        val magnet = "magnet:?xt=urn:btih:abc&dn=Some Name"
        assertEquals(magnet, magnet.toCanonicalPlaybackUrl())
    }
}
