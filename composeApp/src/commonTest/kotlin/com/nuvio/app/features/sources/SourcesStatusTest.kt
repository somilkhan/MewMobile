package com.nuvio.app.features.sources

import com.nuvio.app.features.addons.AddonManifest
import com.nuvio.app.features.addons.ManagedAddon
import com.nuvio.app.features.cloudstream.CloudStreamCompatibility
import com.nuvio.app.features.cloudstream.CloudStreamPlatformSupport
import com.nuvio.app.features.cloudstream.CloudStreamPluginId
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginMetadata
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryItem
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryManifest
import com.nuvio.app.features.cloudstream.CloudStreamRuntimeKind
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import com.nuvio.app.features.plugins.PluginRepositoryItem
import com.nuvio.app.features.plugins.PluginScraper
import com.nuvio.app.features.sources.catalog.SourceCatalogEntry
import com.nuvio.app.features.sources.catalog.SourceCatalogProvenance
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourcesStatusTest {

    // ---- Addons (signals: enabled, isRefreshing, errorMessage, manifest) ----

    @Test
    fun `addon with manifest enabled and no error is enabled`() {
        val info = addonStatusInfo(addon(manifest = testManifest()))
        assertEquals(SourceStatus.ENABLED, info.status)
        assertNull(info.reason)
        assertNull(info.lastCheckedEpochMs) // ManagedAddon has no timestamp: never invented.
    }

    @Test
    fun `disabled addon stays disabled and surfaces known error as reason`() {
        val info = addonStatusInfo(addon(enabled = false, manifest = testManifest(), error = "offline"))
        assertEquals(SourceStatus.DISABLED, info.status)
        assertEquals("offline", info.reason)
    }

    @Test
    fun `refreshing addon is checking even with an error`() {
        val info = addonStatusInfo(addon(manifest = testManifest(), refreshing = true, error = "old"))
        assertEquals(SourceStatus.CHECKING, info.status)
    }

    @Test
    fun `enabled addon with known error is error with reason`() {
        val info = addonStatusInfo(addon(manifest = testManifest(), error = "Could not reach server"))
        assertEquals(SourceStatus.ERROR, info.status)
        assertEquals("Could not reach server", info.reason)
        assertTrue(info.status.needsAttention)
    }

    @Test
    fun `enabled addon without manifest and without error could not be checked`() {
        val info = addonStatusInfo(addon())
        assertEquals(SourceStatus.COULDNT_CHECK, info.status)
        assertTrue(info.status.needsAttention)
    }

    // ---- Plugin repos / scrapers (signals: lastUpdated, isRefreshing, errorMessage) ----

    @Test
    fun `plugin repo never refreshed could not be checked`() {
        val info = pluginRepoStatusInfo(repo(lastUpdated = 0L), scrapers = listOf(scraper()), nowEpochMs = NOW)
        assertEquals(SourceStatus.COULDNT_CHECK, info.status)
        assertNull(info.lastCheckedEpochMs)
    }

    @Test
    fun `plugin repo past refresh interval needs refresh and keeps last checked`() {
        val last = NOW - 7 * 3_600_000L
        val info = pluginRepoStatusInfo(repo(lastUpdated = last), scrapers = listOf(scraper()), nowEpochMs = NOW)
        assertEquals(SourceStatus.NEEDS_REFRESH, info.status)
        assertEquals(last, info.lastCheckedEpochMs)
    }

    @Test
    fun `fresh plugin repo with an enabled scraper is enabled`() {
        val info = pluginRepoStatusInfo(repo(lastUpdated = NOW - 1_000L), scrapers = listOf(scraper()), nowEpochMs = NOW)
        assertEquals(SourceStatus.ENABLED, info.status)
    }

    @Test
    fun `no clock reading skips the refresh-due check`() {
        val info = pluginRepoStatusInfo(repo(lastUpdated = 1L), scrapers = listOf(scraper()), nowEpochMs = 0L)
        assertEquals(SourceStatus.ENABLED, info.status)
    }

    @Test
    fun `plugin repo with all scrapers disabled is disabled`() {
        val info = pluginRepoStatusInfo(
            repo(lastUpdated = NOW - 1_000L),
            scrapers = listOf(scraper(enabled = false)),
            nowEpochMs = NOW,
        )
        assertEquals(SourceStatus.DISABLED, info.status)
    }

    @Test
    fun `plugin repo error and refreshing win over disabled scrapers`() {
        val errorInfo = pluginRepoStatusInfo(
            repo(lastUpdated = NOW - 1_000L, error = "bad manifest"),
            scrapers = listOf(scraper(enabled = false)),
            nowEpochMs = NOW,
        )
        assertEquals(SourceStatus.ERROR, errorInfo.status)
        assertEquals("bad manifest", errorInfo.reason)

        val checkingInfo = pluginRepoStatusInfo(
            repo(lastUpdated = NOW - 1_000L, refreshing = true),
            scrapers = listOf(scraper(enabled = false)),
            nowEpochMs = NOW,
        )
        assertEquals(SourceStatus.CHECKING, checkingInfo.status)
    }

    @Test
    fun `scraper turned off by repo manifest needs refresh`() {
        val info = scraperStatusInfo(scraper(manifestEnabled = false))
        assertEquals(SourceStatus.NEEDS_REFRESH, info.status)
        assertTrue(info.reason!!.contains("Refresh the repo"))
    }

    @Test
    fun `user-disabled scraper is disabled regardless of manifest flag`() {
        assertEquals(SourceStatus.DISABLED, scraperStatusInfo(scraper(enabled = false, manifestEnabled = false)).status)
        assertEquals(SourceStatus.ENABLED, scraperStatusInfo(scraper()).status)
    }

    // ---- CloudStream (signals: errorMessage, isInstalled, enabled, compatibility, verified) ----

    @Test
    fun `cloud repo without error is installed, with error is error`() {
        assertEquals(SourceStatus.INSTALLED, cloudRepoStatusInfo(cloudRepo()).status)
        val errorInfo = cloudRepoStatusInfo(cloudRepo(error = "unreachable"))
        assertEquals(SourceStatus.ERROR, errorInfo.status)
        assertEquals("unreachable", errorInfo.reason)
        assertEquals(SourceStatus.CHECKING, cloudRepoStatusInfo(cloudRepo(refreshing = true)).status)
    }

    @Test
    fun `cloud plugin mapping follows installed enabled runnable verified signals`() {
        assertEquals(SourceStatus.AVAILABLE, cloudPluginStatusInfo(cloudPlugin(installed = false)).status)
        assertEquals(SourceStatus.DISABLED, cloudPluginStatusInfo(cloudPlugin(enabled = false)).status)

        val incompatible = cloudPluginStatusInfo(cloudPlugin(runnable = false))
        assertEquals(SourceStatus.ERROR, incompatible.status)
        assertEquals("unsupported dex", incompatible.reason)

        assertEquals(SourceStatus.COULDNT_CHECK, cloudPluginStatusInfo(cloudPlugin(verified = false)).status)

        val enabledInfo = cloudPluginStatusInfo(cloudPlugin())
        assertEquals(SourceStatus.ENABLED, enabledInfo.status)
        assertEquals(42L, enabledInfo.lastCheckedEpochMs)
    }

    // ---- Catalog (signals: manifestUrl presence, installed match) ----

    @Test
    fun `catalog entry is available installed or error when link missing`() {
        assertEquals(SourceStatus.AVAILABLE, catalogStatusInfo(entry(url = "https://a.example/m.json"), installed = false).status)
        assertEquals(SourceStatus.INSTALLED, catalogStatusInfo(entry(url = "https://a.example/m.json"), installed = true).status)
        val missing = catalogStatusInfo(entry(url = null), installed = false)
        assertEquals(SourceStatus.ERROR, missing.status)
        assertTrue(missing.status.needsAttention)
    }

    @Test
    fun `provenance prefers maintainer then source then link host`() {
        assertEquals(
            "Mew maintainers",
            catalogProvenanceLabel(entry(url = "https://a.example/m.json", maintainer = "Mew maintainers", source = "mew-curated")),
        )
        assertEquals(
            "mew-curated",
            catalogProvenanceLabel(entry(url = "https://a.example/m.json", maintainer = "", source = "mew-curated")),
        )
        assertEquals(
            "a.example",
            catalogProvenanceLabel(entry(url = "https://a.example:8443/m.json?x=1", maintainer = "", source = "")),
        )
        assertEquals("", catalogProvenanceLabel(entry(url = null, maintainer = "", source = "")))
    }

    @Test
    fun `url host strips scheme path query and port`() {
        assertEquals("example.com", sourceUrlHost("https://example.com:8080/path?q=1"))
        assertEquals("example.com", sourceUrlHost("https://example.com"))
        assertEquals("", sourceUrlHost(null))
        assertEquals("", sourceUrlHost("  "))
    }

    // ---- Filters ----

    @Test
    fun `installed filter mapping`() {
        assertTrue(matchesInstalledFilter(SourceStatus.ENABLED, SourceListFilter.ALL))
        assertTrue(matchesInstalledFilter(SourceStatus.DISABLED, SourceListFilter.INSTALLED))
        assertFalse(matchesInstalledFilter(SourceStatus.ENABLED, SourceListFilter.AVAILABLE))
        assertTrue(matchesInstalledFilter(SourceStatus.ERROR, SourceListFilter.NEEDS_ATTENTION))
        assertTrue(matchesInstalledFilter(SourceStatus.NEEDS_REFRESH, SourceListFilter.NEEDS_ATTENTION))
        assertTrue(matchesInstalledFilter(SourceStatus.COULDNT_CHECK, SourceListFilter.NEEDS_ATTENTION))
        assertFalse(matchesInstalledFilter(SourceStatus.ENABLED, SourceListFilter.NEEDS_ATTENTION))
        assertFalse(matchesInstalledFilter(SourceStatus.CHECKING, SourceListFilter.NEEDS_ATTENTION))
        assertFalse(matchesInstalledFilter(SourceStatus.DISABLED, SourceListFilter.NEEDS_ATTENTION))
    }

    @Test
    fun `catalog filter mapping`() {
        assertTrue(matchesCatalogFilter(SourceStatus.AVAILABLE, SourceListFilter.ALL))
        assertTrue(matchesCatalogFilter(SourceStatus.AVAILABLE, SourceListFilter.AVAILABLE))
        assertFalse(matchesCatalogFilter(SourceStatus.AVAILABLE, SourceListFilter.INSTALLED))
        assertTrue(matchesCatalogFilter(SourceStatus.INSTALLED, SourceListFilter.INSTALLED))
        assertFalse(matchesCatalogFilter(SourceStatus.INSTALLED, SourceListFilter.AVAILABLE))
        assertTrue(matchesCatalogFilter(SourceStatus.ERROR, SourceListFilter.NEEDS_ATTENTION))
        assertFalse(matchesCatalogFilter(SourceStatus.AVAILABLE, SourceListFilter.NEEDS_ATTENTION))
    }

    @Test
    fun `only error needs-refresh and couldnt-check need attention`() {
        assertTrue(SourceStatus.ERROR.needsAttention)
        assertTrue(SourceStatus.NEEDS_REFRESH.needsAttention)
        assertTrue(SourceStatus.COULDNT_CHECK.needsAttention)
        assertFalse(SourceStatus.ENABLED.needsAttention)
        assertFalse(SourceStatus.DISABLED.needsAttention)
        assertFalse(SourceStatus.CHECKING.needsAttention)
        assertFalse(SourceStatus.INSTALLED.needsAttention)
        assertFalse(SourceStatus.AVAILABLE.needsAttention)
    }

    // ---- Date formatting (injected zone keeps this deterministic) ----

    @Test
    fun `checked-at formats epoch millis in the given zone`() {
        // 2026-12-26T12:34:00Z
        assertEquals("2026-12-26 12:34", formatSourceCheckedAt(1_798_288_440_000L, TimeZone.UTC))
    }

    // ---- Fixtures ----

    private fun addon(
        enabled: Boolean = true,
        refreshing: Boolean = false,
        manifest: AddonManifest? = null,
        error: String? = null,
    ): ManagedAddon = ManagedAddon(
        manifestUrl = "https://addon.example/manifest.json",
        manifest = manifest,
        enabled = enabled,
        isRefreshing = refreshing,
        errorMessage = error,
    )

    private fun testManifest(): AddonManifest = AddonManifest(
        id = "addon.example",
        name = "Addon",
        description = "",
        version = "1.0.0",
        resources = emptyList(),
        types = listOf("movie"),
        transportUrl = "https://addon.example/manifest.json",
    )

    private fun repo(
        lastUpdated: Long,
        refreshing: Boolean = false,
        error: String? = null,
    ): PluginRepositoryItem = PluginRepositoryItem(
        manifestUrl = "https://plugin.example/manifest.json",
        name = "Repo",
        lastUpdated = lastUpdated,
        isRefreshing = refreshing,
        errorMessage = error,
    )

    private fun scraper(enabled: Boolean = true, manifestEnabled: Boolean = true): PluginScraper = PluginScraper(
        id = "s1",
        repositoryUrl = "https://plugin.example/manifest.json",
        name = "Scraper 1",
        description = "",
        version = "1.0.0",
        filename = "a.js",
        supportedTypes = listOf("movie"),
        enabled = enabled,
        manifestEnabled = manifestEnabled,
        code = "module.exports = {}",
    )

    private fun cloudRepo(error: String? = null, refreshing: Boolean = false): CloudStreamRepositoryItem =
        CloudStreamRepositoryItem(
            manifest = CloudStreamRepositoryManifest(
                sourceUrl = "https://cloud.example/repo.json",
                name = "CloudRepo",
                description = null,
                iconUrl = null,
                manifestVersion = 1,
                pluginListUrls = emptyList(),
            ),
            isRefreshing = refreshing,
            errorMessage = error,
        )

    private fun cloudPlugin(
        installed: Boolean = true,
        enabled: Boolean = true,
        verified: Boolean = true,
        runnable: Boolean = true,
    ): CloudStreamPluginItem = CloudStreamPluginItem(
        metadata = CloudStreamPluginMetadata(
            id = CloudStreamPluginId("https://cloud.example/repo.json", "p1"),
            repositoryManifestUrl = "https://cloud.example/repo.json",
            packageUrl = "https://example.com/p1.cs3",
            status = CloudStreamPluginStatus.Ok,
            version = 1,
            name = "Plugin 1",
            internalName = "p1",
            authors = emptyList(),
            description = null,
            fileSize = null,
            projectUrl = null,
            language = "en",
            tvTypes = emptyList<CloudStreamTvType>(),
            rawTvTypes = emptyList(),
            iconUrl = null,
            apiVersion = 1,
            fileHash = null,
            fileHashUnparseable = false,
        ),
        compatibility = if (runnable) {
            CloudStreamCompatibility(
                runtimeKind = CloudStreamRuntimeKind.PrecompiledCrossPlatformAdapter,
                platformSupport = CloudStreamPlatformSupport.AndroidAndIos,
                reason = "ok",
            )
        } else {
            CloudStreamCompatibility(
                runtimeKind = CloudStreamRuntimeKind.UnsupportedAndroidDex,
                platformSupport = CloudStreamPlatformSupport.Unsupported,
                reason = "unsupported dex",
            )
        },
        installedVersion = if (installed) 1 else null,
        installedAtEpochMs = if (installed) 42L else 0L,
        enabled = enabled,
        verified = verified,
    )

    private fun entry(url: String?, maintainer: String = "", source: String = ""): SourceCatalogEntry =
        SourceCatalogEntry(
            id = "e1",
            kind = "stremio_addon",
            name = "Entry 1",
            manifestUrl = url,
            provenance = SourceCatalogProvenance(source = source, maintainer = maintainer),
        )

    private companion object {
        const val NOW = 1_767_400_000_000L
    }
}
