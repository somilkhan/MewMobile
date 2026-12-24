package com.nuvio.app.features.builtinsources

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InternetArchiveSourceTest {
    private val request = BuiltInSourceRequest(title = "Night of the Living Dead", type = "movie", year = 1968)

    private val search = """
        {"response":{"docs":[
          {"identifier":"notld_pd","title":"Night of the Living Dead","year":"1968","licenseurl":"http://creativecommons.org/licenses/publicdomain/"},
          {"identifier":"notld_nolicense","title":"Night of the Living Dead","year":"1968"},
          {"identifier":"notld_1990","title":"Night of the Living Dead","year":"1990","licenseurl":"http://creativecommons.org/publicdomain/mark/1.0/"},
          {"identifier":"notld_ipod","title":"Night of the Living Dead iPod and Flash video versions","year":"1968","licenseurl":"http://creativecommons.org/licenses/publicdomain/"},
          {"identifier":"notld_cc","title":["The Night Of The Living Dead (1968)"],"year":1969,"licenseurl":"https://creativecommons.org/licenses/by/4.0/"}
        ]}}
    """.trimIndent()

    private val metadata = """
        {"files":[
          {"name":"Night.mp4","format":"h.264","size":"596399542","height":"480","length":"5731.83"},
          {"name":"Night.ogv","format":"Ogg Video","size":"441276820","height":"300","length":"5731.78"},
          {"name":"Night_512kb.mp4","format":"512Kb MPEG4","size":"300000000","height":"240","length":"01:35:31"},
          {"name":"VTS_01_1.mp4","format":"h.264","size":"262619874","height":"480","length":"2519.89"},
          {"name":"Night_trailer.mp4","format":"h.264","size":"1000","height":"720","length":"5731"},
          {"name":"cover.jpg","format":"JPEG"}
        ]}
    """.trimIndent()

    @Test
    fun searchKeepsOnlyFreeLicensedTitleAndYearMatches() {
        val ids = parseInternetArchiveSearch(search, request).map { it.identifier }
        assertEquals(listOf("notld_pd", "notld_cc"), ids)
    }

    @Test
    fun filesKeepWholeFilmsBestFirstAndSkipPartsTrailersAndOtherFormats() {
        val item = InternetArchiveItem("notld pd", "Night of the Living Dead", 1968, "http://creativecommons.org/licenses/publicdomain/")
        val streams = parseInternetArchiveFiles(item, metadata)
        assertEquals(listOf("Night.mp4", "Night_512kb.mp4"), streams.map { it.filename })
        assertEquals("https://archive.org/download/notld%20pd/Night.mp4", streams.first().url)
        assertTrue(streams.first().description!!.contains("480p"))
        assertTrue(streams.first().description!!.contains("Public domain"))
    }

    @Test
    fun titleNormalizationIgnoresCaseArticlesPunctuationAndYearSuffix() {
        assertEquals(normalizeArchiveTitle("Night of the Living Dead"), normalizeArchiveTitle("The NIGHT of the Living-Dead (1968)"))
    }

    @Test
    fun lengthParsesSecondsAndClockTime() {
        assertEquals(5731.5, parseArchiveLength("5731.5"))
        assertEquals(5731.0, parseArchiveLength("01:35:31"))
        assertEquals(null, parseArchiveLength("abc"))
    }

    @Test
    fun licenseCheckAcceptsPublicDomainAndCreativeCommonsOnly() {
        assertTrue(isFreeArchiveLicense("http://creativecommons.org/publicdomain/mark/1.0/"))
        assertTrue(isFreeArchiveLicense("https://creativecommons.org/licenses/by-nc/3.0/"))
        assertEquals(false, isFreeArchiveLicense("https://example.com/all-rights-reserved"))
    }

    @Test
    fun resolveSkipsSeriesAndRequestsWithoutYearWithoutNetwork() = runTest {
        var calls = 0
        val source = InternetArchiveSource(fetchText = { calls++; "" })
        assertEquals(emptyList(), source.resolve(request.copy(type = "series")))
        assertEquals(emptyList(), source.resolve(request.copy(year = null)))
        assertEquals(0, calls)
    }

    @Test
    fun resolveUsesSearchThenMetadata() = runTest {
        val urls = mutableListOf<String>()
        val source = InternetArchiveSource(fetchText = { url ->
            urls += url
            if ("advancedsearch" in url) search else metadata
        })
        val streams = source.resolve(request)
        assertTrue(urls.first().startsWith("https://archive.org/advancedsearch.php?q="))
        assertTrue(urls.drop(1).all { it.startsWith("https://archive.org/metadata/") })
        assertEquals(4, streams.size)
    }
}
