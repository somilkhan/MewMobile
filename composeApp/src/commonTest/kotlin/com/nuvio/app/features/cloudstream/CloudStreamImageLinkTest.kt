package com.nuvio.app.features.cloudstream

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CloudStreamImageLinkTest {
    private val poster = "https://img.example.com/p/a b.jpg?w=300"

    @Test
    fun posterHeadersRoundTripThroughTheImageLink() {
        val headers = mapOf("Referer" to "https://site.example/", "User-Agent" to "Mozilla/5.0 (X11; Linux)")
        val marked = CloudStreamImageLink.withHeaders(poster, headers)!!
        assertEquals(headers, CloudStreamImageLink.headers(marked))
        assertEquals(poster, CloudStreamImageLink.stripped(marked))
    }

    @Test
    fun linksWithoutHeadersAreUnchanged() {
        assertEquals(poster, CloudStreamImageLink.withHeaders(poster, null))
        assertEquals(poster, CloudStreamImageLink.withHeaders(poster, mapOf("Referer" to " ")))
        assertNull(CloudStreamImageLink.withHeaders(null, mapOf("Referer" to "x")))
        assertNull(CloudStreamImageLink.headers(poster))
        assertEquals(poster, CloudStreamImageLink.stripped(poster))
    }

    @Test
    fun existingFragmentIsKeptAndMarkIsNotDuplicated() {
        val withFragment = "https://img.example.com/p.jpg#crop"
        val marked = CloudStreamImageLink.withHeaders(withFragment, mapOf("Referer" to "https://r/"))!!
        assertEquals(marked, CloudStreamImageLink.withHeaders(marked, mapOf("Referer" to "https://other/")))
        assertEquals(withFragment, CloudStreamImageLink.stripped(marked))
        assertEquals(mapOf("Referer" to "https://r/"), CloudStreamImageLink.headers(marked))
    }
}
