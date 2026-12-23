package com.nuvio.app.features.plugins

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PluginNetworkPolicyTest {

    @Test
    fun blocksLoopbackPrivateAndLinkLocalDestinations() {
        listOf(
            "http://localhost/",
            "http://LOCALHOST.:8080/x",
            "http://127.0.0.1/",
            "http://10.0.0.5/",
            "http://172.16.0.1/",
            "http://172.31.255.255/",
            "http://192.168.1.1/admin",
            "http://100.64.0.1/",
            "http://169.254.169.254/latest/meta-data",
            "http://0.0.0.0/",
            "http://224.0.0.1/",
            "http://255.255.255.255/",
            "http://router.local/",
            "http://nas.home.arpa/",
            "http://metadata.google.internal/",
        ).forEach { url -> assertNotNull(PluginNetworkPolicy.blockReason(url), url) }
    }

    @Test
    fun blocksAlternateIpv4Encodings() {
        listOf(
            "http://127.1/",
            "http://2130706433/",
            "http://0x7f.1/",
            "http://0177.0.0.1/",
            "http://%31%32%37.0.0.1/",
        ).forEach { url -> assertNotNull(PluginNetworkPolicy.blockReason(url), url) }
    }

    @Test
    fun blocksLocalIpv6IncludingEmbeddedIpv4() {
        listOf(
            "http://[::1]/",
            "http://[::]/",
            "http://[fe80::1%25eth0]/",
            "http://[fc00::1]/",
            "http://[fd12:3456::1]/",
            "http://[::ffff:127.0.0.1]/",
            "http://[::ffff:7f00:1]/",
            "http://[::ffff:192.168.0.1]/",
            "http://[64:ff9b::a00:1]/",
            "http://[zz::1]/",
        ).forEach { url -> assertNotNull(PluginNetworkPolicy.blockReason(url), url) }
    }

    @Test
    fun blocksUserinfoAndBackslashTricksAndOtherSchemes() {
        listOf(
            "http://user:pw@127.0.0.1/",
            "http://evil.example@127.0.0.1/",
            "http://127.0.0.1\\@example.com/",
            "file:///etc/passwd",
            "ftp://example.com/",
            "javascript:alert(1)",
            "http:///path",
        ).forEach { url -> assertNotNull(PluginNetworkPolicy.blockReason(url), url) }
    }

    @Test
    fun allowsPublicDestinations() {
        listOf(
            "https://example.com/",
            "https://api.themoviedb.org/3/movie/1",
            "http://8.8.8.8/",
            "https://1.1.1.1/dns",
            "http://[2606:4700:4700::1111]/",
            "http://[::ffff:8.8.8.8]/",
            "http://172.15.1.1/",
            "http://172.32.0.1/",
            "http://192.169.0.1/",
            "https://cdn.example.com:8443/a?b=c",
            "https://localhost.example.com/",
            "http://127.0.0.1@example.com/",
        ).forEach { url -> assertNull(PluginNetworkPolicy.blockReason(url), url) }
    }

    @Test
    fun resolvesRedirectLocationsAgainstTheCurrentUrl() {
        assertEquals("https://a.com/z", PluginNetworkPolicy.resolveRedirect("https://a.com/x/y?q", "/z"))
        assertEquals("https://a.com/x/z", PluginNetworkPolicy.resolveRedirect("https://a.com/x/y", "z"))
        assertEquals("https://a.com/z", PluginNetworkPolicy.resolveRedirect("https://a.com", "z"))
        assertEquals("https://b.com/p", PluginNetworkPolicy.resolveRedirect("https://a.com/x", "//b.com/p"))
        assertEquals("http://c.com/", PluginNetworkPolicy.resolveRedirect("https://a.com/x", "http://c.com/"))
        assertEquals("https://a.com/x/y?k=1", PluginNetworkPolicy.resolveRedirect("https://a.com/x/y", "?k=1"))
        assertNull(PluginNetworkPolicy.resolveRedirect("https://a.com/x", " "))
    }

    @Test
    fun redirectToLoopbackIsBlockedAfterResolution() {
        val next = PluginNetworkPolicy.resolveRedirect("https://public.example/start", "http://127.0.0.1:8080/admin")
        assertNotNull(next)
        assertNotNull(PluginNetworkPolicy.blockReason(next))
    }
}
