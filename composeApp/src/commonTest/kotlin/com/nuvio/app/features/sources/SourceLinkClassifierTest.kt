package com.nuvio.app.features.sources

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SourceLinkClassifierTest {
    @Test
    fun schemeLinksNeedNoNetwork() {
        assertEquals(SourceLinkKind.Addon, classifySourceLinkByScheme("stremio://example.com/manifest.json"))
        assertEquals(SourceLinkKind.CloudStreamRepository, classifySourceLinkByScheme("cloudstreamrepo://example.com/repo.json"))
        assertEquals(SourceLinkKind.CloudStreamRepository, classifySourceLinkByScheme("https://cs.repo/?https://example.com/repo.json"))
        assertNull(classifySourceLinkByScheme("https://example.com/manifest.json"))
    }

    @Test
    fun candidatesAddHttpsAndManifest() {
        assertEquals(
            listOf("https://example.com/addon", "https://example.com/addon/manifest.json"),
            sourceLinkCandidateUrls("example.com/addon/"),
        )
        assertEquals(listOf("https://example.com/repo.json"), sourceLinkCandidateUrls(" https://example.com/repo.json "))
        assertEquals(
            listOf("https://example.com/a?x=1", "https://example.com/a/manifest.json?x=1"),
            sourceLinkCandidateUrls("https://example.com/a?x=1#frag"),
        )
    }

    @Test
    fun candidatesRejectNonWebLinks() {
        assertEquals(emptyList(), sourceLinkCandidateUrls(""))
        assertEquals(emptyList(), sourceLinkCandidateUrls("ftp://example.com/x"))
        assertEquals(emptyList(), sourceLinkCandidateUrls("javascript://alert(1)"))
        assertEquals(emptyList(), sourceLinkCandidateUrls("two words"))
        assertEquals(emptyList(), sourceLinkCandidateUrls("https://"))
    }

    @Test
    fun payloadKinds() {
        assertEquals(
            SourceLinkKind.CloudStreamRepository,
            classifySourcePayload("""{"name":"Repo","manifestVersion":1,"pluginLists":["https://e.com/plugins.json"]}"""),
        )
        assertEquals(
            SourceLinkKind.PluginRepository,
            classifySourcePayload("""{"name":"Repo","version":"1.0","scrapers":[]}"""),
        )
        assertEquals(
            SourceLinkKind.PluginRepository,
            classifySourcePayload("""{"name":"Repo","version":"1.0","providers":[]}"""),
        )
        assertEquals(
            SourceLinkKind.Addon,
            classifySourcePayload("""{"id":"org.example","name":"Ex","version":"1.0.0","resources":["stream"],"types":["movie"]}"""),
        )
        assertEquals(
            SourceLinkKind.Addon,
            classifySourcePayload("""{"id":"org.example","name":"Ex","version":"1.0.0","types":["movie"],"catalogs":[]}"""),
        )
        assertNull(classifySourcePayload("<html>not json</html>"))
        assertNull(classifySourcePayload("""[1,2,3]"""))
        assertNull(classifySourcePayload("""{"hello":"world"}"""))
    }

    @Test
    fun resolveFallsBackToManifestJson() = runTest {
        val fetched = mutableListOf<String>()
        val result = resolveSourceLink("example.com/addon") { url ->
            fetched += url
            if (url.endsWith("/manifest.json")) {
                """{"id":"x","name":"X","version":"1","resources":["stream"],"types":["movie"]}"""
            } else {
                "<html></html>"
            }
        }
        assertEquals(ResolvedSourceLink(SourceLinkKind.Addon, "https://example.com/addon/manifest.json"), result)
        assertEquals(listOf("https://example.com/addon", "https://example.com/addon/manifest.json"), fetched)
    }

    @Test
    fun resolveSkipsFailedFetches() = runTest {
        val result = resolveSourceLink("https://example.com/repo") { url ->
            if (url.endsWith("/manifest.json")) """{"name":"R","version":"1","scrapers":[]}""" else error("404")
        }
        assertEquals(SourceLinkKind.PluginRepository, result?.kind)
    }

    @Test
    fun resolveReturnsNullWhenUnknown() = runTest {
        assertNull(resolveSourceLink("https://example.com/x") { "{}" })
        assertNull(resolveSourceLink("not a link at all") { error("should not fetch") })
    }

    @Test
    fun resolveSchemeWithoutFetching() = runTest {
        val result = resolveSourceLink("cloudstreamrepo://example.com/repo.json") { error("should not fetch") }
        assertEquals(SourceLinkKind.CloudStreamRepository, result?.kind)
    }
}
