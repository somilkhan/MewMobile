package com.nuvio.app.features.sources.catalog

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourcesCatalogRepositoryTest {

    private val testJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    @Test
    fun `loadBundledCatalog returns validated entries from bundled loader`() = runTest {
        val repository = SourcesCatalogRepository(
            bundledLoader = { VALID_BUNDLED_JSON },
        )

        val snapshot = repository.loadBundledCatalog().getOrThrow()

        assertEquals(SourcesCatalogSource.BUNDLED, snapshot.source)
        assertEquals(3, snapshot.catalog.entries.size)
        assertTrue(snapshot.catalog.entries.all { it.defaultSeed })
        assertTrue(snapshot.catalog.entries.any { it.kind == SourceCatalogKinds.CLOUDSTREAM_REPO })
        assertTrue(snapshot.catalog.entries.all { it.provenance.maintainer == "Mew maintainers" })
        assertTrue(snapshot.catalog.entries.all { it.provenance.note?.contains("TODO") == true })
    }

    @Test
    fun `refreshRemoteCatalog is disabled by default and makes no fetch`() = runTest {
        var fetchCalls = 0
        val repository = SourcesCatalogRepository(
            bundledLoader = { VALID_BUNDLED_JSON },
            remoteFetcher = object : SourcesCatalogRemoteFetcher {
                override suspend fun fetch(url: String, ifNoneMatch: String?): Result<SourcesCatalogRemotePayload?> {
                    fetchCalls += 1
                    return Result.success(null)
                }
            },
        )

        val result = repository.refreshRemoteCatalog(force = true).getOrThrow()

        assertNull(result)
        assertEquals(0, fetchCalls)
        assertFalse(SourcesCatalogConfig.REMOTE_CATALOG_ENABLED)
        assertEquals("", SourcesCatalogConfig.REMOTE_CATALOG_URL)
    }

    @Test
    fun `loadCatalogForDisplay falls back to bundled when no cache`() = runTest {
        var fetchCalls = 0
        val repository = SourcesCatalogRepository(
            bundledLoader = { VALID_BUNDLED_JSON },
            remoteFetcher = object : SourcesCatalogRemoteFetcher {
                override suspend fun fetch(url: String, ifNoneMatch: String?): Result<SourcesCatalogRemotePayload?> {
                    fetchCalls += 1
                    return Result.success(
                        SourcesCatalogRemotePayload(body = VALID_BUNDLED_JSON, fetchedAtMillis = 1L),
                    )
                }
            },
            cache = InMemorySourcesCatalogCache(),
        )

        val snapshot = repository.loadCatalogForDisplay().getOrThrow()

        assertEquals(SourcesCatalogSource.BUNDLED, snapshot.source)
        assertEquals(0, fetchCalls)
        assertEquals(3, snapshot.catalog.entries.size)
    }

    @Test
    fun `loadCatalogForDisplay uses cached catalog without network`() = runTest {
        var fetchCalls = 0
        val cache = InMemorySourcesCatalogCache()
        val envelope = SourcesCatalogCacheEnvelope(
            url = SourcesCatalogConfig.REMOTE_CATALOG_URL,
            fetchedAtMillis = 123L,
            etag = "etag-1",
            body = VALID_BUNDLED_JSON,
        )
        cache.save(testJson.encodeToString(SourcesCatalogCacheEnvelope.serializer(), envelope))

        val repository = SourcesCatalogRepository(
            bundledLoader = { """{"schemaVersion":1,"catalogId":"bundled","entries":[]}""" },
            remoteFetcher = object : SourcesCatalogRemoteFetcher {
                override suspend fun fetch(url: String, ifNoneMatch: String?): Result<SourcesCatalogRemotePayload?> {
                    fetchCalls += 1
                    return Result.success(null)
                }
            },
            cache = cache,
        )

        val snapshot = repository.loadCatalogForDisplay().getOrThrow()

        assertEquals(SourcesCatalogSource.CACHE, snapshot.source)
        assertEquals(0, fetchCalls)
        assertEquals(123L, snapshot.fetchedAtMillis)
        assertEquals("etag-1", snapshot.etag)
        assertEquals("mew-curated", snapshot.catalog.catalogId)
    }

    @Test
    fun `invalid bundled catalog fails with parse error`() = runTest {
        val repository = SourcesCatalogRepository(
            bundledLoader = { "{not-json" },
        )

        val result = repository.loadBundledCatalog()

        assertTrue(result.isFailure)
        assertNotNull(result.exceptionOrNull())
    }

    @Test
    fun `unknown kinds are ignored but valid entries remain`() = runTest {
        val repository = SourcesCatalogRepository(
            bundledLoader = {
                """
                {
                  "schemaVersion": 1,
                  "catalogId": "mew-curated",
                  "entries": [
                    {
                      "id": "unknown-1",
                      "kind": "future_kind",
                      "name": "Future",
                      "manifestUrl": "https://example.com/future.json",
                      "provenance": {"source":"mew-curated","maintainer":"Mew maintainers"}
                    },
                    {
                      "id": "good-1",
                      "kind": "stremio_addon",
                      "name": "Good",
                      "manifestUrl": "https://example.com/good.json",
                      "provenance": {"source":"mew-curated","maintainer":"Mew maintainers"}
                    }
                  ]
                }
                """.trimIndent()
            },
        )

        val snapshot = repository.loadBundledCatalog().getOrThrow()

        assertEquals(1, snapshot.catalog.entries.size)
        assertEquals("good-1", snapshot.catalog.entries.single().id)
        assertTrue(snapshot.warnings.any { it.contains("unknown_kind") })
    }

    private companion object {
        val VALID_BUNDLED_JSON = """
            {
              "schemaVersion": 1,
              "catalogId": "mew-curated",
              "generatedAt": "2026-12-26T00:00:00Z",
              "entries": [
                {
                  "id": "mew-default-stremio-addon-placeholder",
                  "kind": "stremio_addon",
                  "name": "TODO: Vetted Stremio addon (Mew-maintained)",
                  "description": "Placeholder catalog entry.",
                  "manifestUrl": "https://example.invalid/mew/todo-stremio-addon/manifest.json",
                  "homepageUrl": "https://example.invalid/mew/todo-stremio-addon",
                  "provenance": {"source":"mew-curated","maintainer":"Mew maintainers","note":"TODO: replace with vetted default. Metadata only; no code bundled.","credit":"TODO"},
                  "targets": ["android","ios","desktop"],
                  "badges": ["default","todo","addon"],
                  "defaultSeed": true,
                  "minAppVersion": null
                },
                {
                  "id": "mew-default-nuvio-plugin-repo-placeholder",
                  "kind": "nuvio_plugin_repo",
                  "name": "TODO: Vetted Nuvio plugin repo (Mew-maintained)",
                  "description": "Placeholder catalog entry.",
                  "manifestUrl": "https://example.invalid/mew/todo-nuvio-plugin-repo/manifest.json",
                  "homepageUrl": "https://example.invalid/mew/todo-nuvio-plugin-repo",
                  "provenance": {"source":"mew-curated","maintainer":"Mew maintainers","note":"TODO: replace with vetted default. Metadata only; no plugin code downloaded until explicit install.","credit":"TODO"},
                  "targets": ["android","ios","desktop"],
                  "badges": ["default","todo","plugin_repo"],
                  "defaultSeed": true,
                  "minAppVersion": null
                },
                {
                  "id": "mew-default-cloudstream-repo-placeholder",
                  "kind": "cloudstream_repo",
                  "name": "TODO: Vetted CloudStream repo (Mew-maintained)",
                  "description": "Placeholder catalog entry.",
                  "manifestUrl": "https://example.invalid/mew/todo-cloudstream-repo/repo.json",
                  "homepageUrl": "https://example.invalid/mew/todo-cloudstream-repo",
                  "provenance": {"source":"mew-curated","maintainer":"Mew maintainers","note":"TODO: replace with vetted default. Metadata only; CloudStream repo registration/install happens only via explicit user action.","credit":"TODO"},
                  "targets": ["android"],
                  "badges": ["default","todo","cloudstream_repo","android_full"],
                  "defaultSeed": true,
                  "minAppVersion": null
                }
              ]
            }
        """.trimIndent()
    }
}
