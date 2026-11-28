package com.nuvio.app.features.plugins

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PluginManifestParserTest {
    @Test
    fun parsesStandardScrapersManifest() {
        val manifest = PluginManifestParser.parse(
            """{"name":"Standard","version":"1.0.0","scrapers":[{"id":"one","name":"One","version":"1.0.0","filename":"one.js","enabled":true}]}""",
        )
        assertEquals("one", manifest.scrapers.single().id)
    }

    @Test
    fun acceptsProvidersAliasAndPreservesDisabledEntries() {
        val manifest = PluginManifestParser.parse(
            """{"name":"CB Provider Repo","version":"2.6.0","providers":[{"id":"moviesdrive","name":"MoviesDrive","version":"1.0.0","filename":"providers/moviesdrive.js","supportedTypes":["movie","tv"],"enabled":false}]}""",
        )
        assertEquals("moviesdrive", manifest.scrapers.single().id)
        assertFalse(manifest.scrapers.single().enabled)
    }
}
