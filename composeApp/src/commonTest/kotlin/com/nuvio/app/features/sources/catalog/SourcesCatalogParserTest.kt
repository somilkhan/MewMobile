package com.nuvio.app.features.sources.catalog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourcesCatalogParserTest {

    private val repository = SourcesCatalogRepository(
        bundledLoader = { error("bundled loader not used in parser tests") },
    )

    @Test
    fun `valid catalog parses and keeps vetted entries`() {
        val result = repository.parseAndValidate(VALID_CATALOG)

        val catalog = assertNotNull(result.catalog)
        assertEquals(1, catalog.schemaVersion)
        assertEquals("mew-curated", catalog.catalogId)
        assertEquals(2, result.acceptedEntries.size)
        assertTrue(result.droppedEntries.isEmpty())
        assertTrue(result.errors.isEmpty())
        assertEquals("addon-1", result.acceptedEntries[0].id)
        assertEquals(SourceCatalogKinds.NUVIO_PLUGIN_REPO, result.acceptedEntries[1].kind)
        assertTrue(result.acceptedEntries[0].defaultSeed)
        assertEquals("Mew maintainers", result.acceptedEntries[0].provenance.maintainer)
    }

    @Test
    fun `invalid entries unknown kinds and duplicate ids are dropped safely`() {
        val result = repository.parseAndValidate(CATALOG_WITH_BAD_ENTRIES)

        val catalog = assertNotNull(result.catalog)
        assertEquals(1, result.acceptedEntries.size)
        assertEquals("good-addon", result.acceptedEntries[0].id)

        val reasons = result.droppedEntries.map { it.reason }
        assertTrue("unknown_kind" in reasons)
        assertTrue("duplicate_id" in reasons)
        assertTrue("missing_manifest_url" in reasons)
        assertTrue("invalid_manifest_url" in reasons)
        assertTrue("missing_provenance_maintainer" in reasons)
        assertFalse(result.errors.any())
        assertNull(result.droppedEntries.firstOrNull { it.reason == "missing_id" }?.id)
    }

    @Test
    fun `unsupported schema version is rejected`() {
        val result = repository.parseAndValidate(
            """
            {
              "schemaVersion": 99,
              "catalogId": "future",
              "entries": []
            }
            """.trimIndent(),
        )

        assertNull(result.catalog)
        assertTrue(result.acceptedEntries.isEmpty())
        assertTrue(result.errors.any { it.contains("Unsupported catalog schemaVersion") })
    }

    @Test
    fun `malformed json is rejected safely`() {
        val result = repository.parseAndValidate("{ not-json")

        assertNull(result.catalog)
        assertTrue(result.acceptedEntries.isEmpty())
        assertTrue(result.errors.any { it.startsWith("Invalid catalog JSON:") })
    }

    @Test
    fun `unknown top level fields do not break parsing`() {
        val result = repository.parseAndValidate(
            """
            {
              "schemaVersion": 1,
              "catalogId": "mew-curated",
              "generatedAt": "2026-12-26T00:00:00Z",
              "unexpected": "value",
              "entries": [
                {
                  "id": "addon-1",
                  "kind": "stremio_addon",
                  "name": "Example",
                  "manifestUrl": "https://example.com/manifest.json",
                  "provenance": {
                    "source": "mew-curated",
                    "maintainer": "Mew maintainers",
                    "unknownProvenanceField": true
                  },
                  "unknownEntryField": "ignored"
                }
              ]
            }
            """.trimIndent(),
        )

        assertNotNull(result.catalog)
        assertEquals(1, result.acceptedEntries.size)
        assertTrue(result.errors.isEmpty())
    }

    private companion object {
        const val VALID_CATALOG = """
            {
              "schemaVersion": 1,
              "catalogId": "mew-curated",
              "generatedAt": "2026-12-26T00:00:00Z",
              "entries": [
                {
                  "id": "addon-1",
                  "kind": "stremio_addon",
                  "name": "Addon One",
                  "description": "TODO placeholder",
                  "manifestUrl": "https://example.com/addon/manifest.json",
                  "homepageUrl": "https://example.com/addon",
                  "provenance": {
                    "source": "mew-curated",
                    "maintainer": "Mew maintainers",
                    "note": "TODO",
                    "credit": "TODO"
                  },
                  "targets": ["android", "ios"],
                  "badges": ["default", "todo"],
                  "defaultSeed": true,
                  "minAppVersion": null
                },
                {
                  "id": "repo-1",
                  "kind": "nuvio_plugin_repo",
                  "name": "Repo One",
                  "manifestUrl": "https://example.com/repo/manifest.json",
                  "provenance": {
                    "source": "mew-curated",
                    "maintainer": "Mew maintainers"
                  },
                  "defaultSeed": false
                }
              ]
            }
        """

        const val CATALOG_WITH_BAD_ENTRIES = """
            {
              "schemaVersion": 1,
              "catalogId": "mew-curated",
              "entries": [
                {
                  "id": "good-addon",
                  "kind": "stremio_addon",
                  "name": "Good",
                  "manifestUrl": "https://example.com/good/manifest.json",
                  "provenance": {"source": "mew-curated", "maintainer": "Mew maintainers"}
                },
                {
                  "id": "bad-kind",
                  "kind": "unknown_kind",
                  "name": "Bad Kind",
                  "manifestUrl": "https://example.com/bad/manifest.json",
                  "provenance": {"source": "mew-curated", "maintainer": "Mew maintainers"}
                },
                {
                  "id": "good-addon",
                  "kind": "stremio_addon",
                  "name": "Duplicate",
                  "manifestUrl": "https://example.com/dup/manifest.json",
                  "provenance": {"source": "mew-curated", "maintainer": "Mew maintainers"}
                },
                {
                  "id": "missing-url",
                  "kind": "nuvio_plugin_repo",
                  "name": "Missing URL",
                  "provenance": {"source": "mew-curated", "maintainer": "Mew maintainers"}
                },
                {
                  "id": "bad-url",
                  "kind": "cloudstream_repo",
                  "name": "Bad URL",
                  "manifestUrl": "http://example.com/insecure.json",
                  "provenance": {"source": "mew-curated", "maintainer": "Mew maintainers"}
                },
                {
                  "id": "missing-maintainer",
                  "kind": "stremio_addon",
                  "name": "Missing maintainer",
                  "manifestUrl": "https://example.com/missing/manifest.json",
                  "provenance": {"source": "mew-curated", "maintainer": ""}
                }
              ]
            }
        """
    }
}
