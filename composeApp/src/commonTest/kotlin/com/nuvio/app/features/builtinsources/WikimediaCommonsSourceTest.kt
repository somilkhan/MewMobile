package com.nuvio.app.features.builtinsources

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WikimediaCommonsSourceTest {
    private val request = BuiltInSourceRequest(title = "Night of the Living Dead", type = "movie", year = 1968)

    private fun page(id: Int, title: String, mime: String, size: Long, height: Int, seconds: Double, url: String? = null) = """
        "$id":{"pageid":$id,"ns":6,"title":"File:$title","imageinfo":[{"size":$size,"width":1440,"height":$height,
          "url":"${url ?: "https://upload.wikimedia.org/wikipedia/commons/x/xx/$id.webm"}","mime":"$mime",
          "metadata":[{"name":"playtime_seconds","value":$seconds}],
          "extmetadata":{"LicenseShortName":{"value":"Public domain"}}}]}
    """.trimIndent()

    // Shaped like the live Commons API answer for this film (December 2026).
    private val payload = """
        {"query":{"pages":{
          ${page(1, "Night Of The Living Dead (1968) - trailer.webm", "video/webm", 49031583, 1080, 109.0)},
          ${page(2, "Night of the Living Dead (1968).webm", "video/webm", 4093040711, 1080, 5752.8)},
          ${page(3, "Night of the Living Dead (1968) End Credits.webm", "video/webm", 41960408, 1080, 128.6)},
          ${page(4, "Night of the Living Dead (1968 film).webm", "video/webm", 793674889, 576, 5752.8)},
          ${page(5, "Night of the Living Dead (1 of 10) Movie CLIP (1968) HD.webm", "video/webm", 28296320, 1080, 203.5)},
          ${page(6, "Night of the Living Dead (1990).webm", "video/webm", 900000000, 720, 5300.0)},
          ${page(7, "Night of the Living Dead (1968).ogv", "video/ogg", 700000000, 480, 5752.0)},
          ${page(8, "Night of the Living Dead (1968) mirror.webm", "video/webm", 1, 2160, 5752.0, url = "https://evil.example/x.webm")}
        }}}
    """.trimIndent()

    @Test
    fun keepsOnlyFullMatchingFilmsBestFirst() {
        val streams = parseCommonsSearch(payload, request)
        assertEquals(
            listOf("Night of the Living Dead (1968)", "Night of the Living Dead (1968 film)"),
            streams.map { it.title },
        )
        assertEquals("1080p · 3.8 GB · Public domain", streams.first().description)
        assertTrue(streams.all { it.url.startsWith("https://upload.wikimedia.org/") })
    }

    @Test
    fun noYearMeansNoSearch() = runTest {
        val source = WikimediaCommonsSource(fetchText = { error("should not fetch") })
        assertEquals(emptyList(), source.resolve(request.copy(year = null)))
        assertEquals(emptyList(), source.resolve(request.copy(type = "series")))
    }

    @Test
    fun resolveUsesSearchUrl() = runTest {
        var asked = ""
        val source = WikimediaCommonsSource(fetchText = { url -> asked = url; payload })
        val streams = source.resolve(request)
        assertEquals(2, streams.size)
        assertTrue(asked.startsWith("https://commons.wikimedia.org/w/api.php?"))
        assertTrue("intitle%3A%22Night%20of%20the%20Living%20Dead%22" in asked)
    }

    @Test
    fun badPayloadIsEmpty() {
        assertEquals(emptyList(), parseCommonsSearch("not json", request))
        assertEquals(emptyList(), parseCommonsSearch("""{"batchcomplete":""}""", request))
    }
}
