package com.nuvio.app.features.sources

import com.nuvio.app.features.addons.AddonsUiState
import com.nuvio.app.features.addons.ManagedAddon
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryItem
import com.nuvio.app.features.cloudstream.CloudStreamUiState
import com.nuvio.app.features.plugins.PluginRepositoryItem
import com.nuvio.app.features.plugins.PluginScraper
import com.nuvio.app.features.plugins.PluginsUiState
import com.nuvio.app.features.sources.adapters.CloudStreamSourceAdapterContract
import com.nuvio.app.features.sources.adapters.NuvioPluginSourceAdapterContract
import com.nuvio.app.features.sources.adapters.StremioAddonSourceAdapterContract
import com.nuvio.app.features.sources.catalog.InMemoryRecommendedSourceStateStorage
import com.nuvio.app.features.sources.catalog.RecommendedSourceStateStore
import com.nuvio.app.features.sources.catalog.SourceCatalogEntry
import com.nuvio.app.features.sources.catalog.SourceCatalogKinds
import com.nuvio.app.features.sources.catalog.SourcesCatalogRemoteFetcher
import com.nuvio.app.features.sources.catalog.SourcesCatalogRemotePayload
import com.nuvio.app.features.sources.catalog.SourcesCatalogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourcesHubViewModelTest {

    @Test
    fun `init does not load catalog refresh remote or call adapters`() = runTest {
        val stremio = FakeStremioAdapter()
        val nuvio = FakeNuvioAdapter()
        val cloud = FakeCloudStreamAdapter()
        var bundledLoads = 0
        var remoteFetches = 0
        val catalogRepo = SourcesCatalogRepository(
            bundledLoader = {
                bundledLoads += 1
                VALID_BUNDLED_JSON
            },
            remoteFetcher = object : SourcesCatalogRemoteFetcher {
                override suspend fun fetch(url: String, ifNoneMatch: String?): Result<SourcesCatalogRemotePayload?> {
                    remoteFetches += 1
                    return Result.success(null)
                }
            },
        )

        val vm = SourcesHubViewModel(
            catalogRepository = catalogRepo,
            recommendedStateStore = RecommendedSourceStateStore(InMemoryRecommendedSourceStateStorage()),
            stremioAdapter = stremio,
            nuvioAdapter = nuvio,
            cloudStreamAdapter = cloud,
        )

        assertEquals(0, bundledLoads)
        assertEquals(0, remoteFetches)
        assertEquals(0, stremio.addCalls.size)
        assertEquals(0, nuvio.addCalls.size)
        assertEquals(0, cloud.addCalls.size)
        assertNull(vm.uiState.value.catalog.snapshot)
        assertFalse(vm.uiState.value.catalog.isLoadingBundled)
        assertFalse(vm.uiState.value.catalog.isRefreshingRemote)
    }

    @Test
    fun `loadBundledCatalog aggregates catalog without remote refresh`() = runTest {
        var bundledLoads = 0
        var remoteFetches = 0
        val catalogRepo = SourcesCatalogRepository(
            bundledLoader = {
                bundledLoads += 1
                VALID_BUNDLED_JSON
            },
            remoteFetcher = object : SourcesCatalogRemoteFetcher {
                override suspend fun fetch(url: String, ifNoneMatch: String?): Result<SourcesCatalogRemotePayload?> {
                    remoteFetches += 1
                    return Result.success(SourcesCatalogRemotePayload(body = VALID_BUNDLED_JSON, fetchedAtMillis = 1L))
                }
            },
        )
        val vm = createViewModel(catalogRepo = catalogRepo)

        vm.loadBundledCatalog()

        assertEquals(1, bundledLoads)
        assertEquals(0, remoteFetches)
        assertEquals(3, vm.uiState.value.catalog.entries.size)
        assertEquals("mew-curated", vm.uiState.value.catalog.snapshot?.catalog?.catalogId)
    }

    @Test
    fun `refreshCatalog is explicit and does not install`() = runTest {
        var remoteFetches = 0
        val catalogRepo = SourcesCatalogRepository(
            bundledLoader = { VALID_BUNDLED_JSON },
            remoteFetcher = object : SourcesCatalogRemoteFetcher {
                override suspend fun fetch(url: String, ifNoneMatch: String?): Result<SourcesCatalogRemotePayload?> {
                    remoteFetches += 1
                    return Result.success(SourcesCatalogRemotePayload(body = VALID_BUNDLED_JSON, fetchedAtMillis = 1L))
                }
            },
        )
        val stremio = FakeStremioAdapter()
        val nuvio = FakeNuvioAdapter()
        val cloud = FakeCloudStreamAdapter()
        val vm = createViewModel(
            catalogRepo = catalogRepo,
            stremio = stremio,
            nuvio = nuvio,
            cloud = cloud,
        )

        vm.refreshCatalog()

        // Remote is config-gated off by default; explicit action must still not install anything.
        assertEquals(0, remoteFetches)
        assertFalse(vm.uiState.value.catalog.isRefreshingRemote)
        assertTrue(stremio.addCalls.isEmpty())
        assertTrue(nuvio.addCalls.isEmpty())
        assertTrue(cloud.addCalls.isEmpty())
    }

    @Test
    fun `visible catalog filters dismissed recommendations`() = runTest {
        val store = RecommendedSourceStateStore(InMemoryRecommendedSourceStateStorage())
        store.dismiss("addon-1")
        val vm = createViewModel(
            catalogRepo = SourcesCatalogRepository(bundledLoader = { VALID_BUNDLED_JSON }),
            recommendationStore = store,
        )

        vm.loadBundledCatalog()

        val visibleIds = vm.uiState.value.visibleCatalogEntries.map { it.id }
        assertEquals(listOf("plugin-1", "cloud-1"), visibleIds)
        assertTrue("addon-1" !in visibleIds)
        assertEquals(2, vm.uiState.value.visibleRecommendedEntries.size)
    }

    @Test
    fun `dismissal offers undo and restore clears it and shows entry again`() = runTest {
        val store = RecommendedSourceStateStore(InMemoryRecommendedSourceStateStorage())
        val vm = createViewModel(
            catalogRepo = SourcesCatalogRepository(bundledLoader = { VALID_BUNDLED_JSON }),
            recommendationStore = store,
        )
        vm.loadBundledCatalog()

        vm.dismissRecommendation("addon-1")
        assertEquals("addon-1", vm.uiState.value.lastDismissedRecommendationId)
        assertTrue("addon-1" !in vm.uiState.value.visibleCatalogEntries.map { it.id })
        // Expiry of the banner only drops the Undo offer, not the dismissal.
        vm.clearDismissUndo()
        assertNull(vm.uiState.value.lastDismissedRecommendationId)
        assertTrue("addon-1" !in vm.uiState.value.visibleCatalogEntries.map { it.id })

        vm.restoreRecommendation("addon-1")
        assertNull(vm.uiState.value.lastDismissedRecommendationId)
        assertTrue("addon-1" in vm.uiState.value.visibleCatalogEntries.map { it.id })
    }

    @Test
    fun `restore of a different recommendation keeps the undo offer`() = runTest {
        val store = RecommendedSourceStateStore(InMemoryRecommendedSourceStateStorage())
        val vm = createViewModel(recommendationStore = store)

        vm.dismissRecommendation("addon-1")
        vm.restoreRecommendation("plugin-1")

        assertEquals("addon-1", vm.uiState.value.lastDismissedRecommendationId)
    }

    @Test
    fun `installCatalogEntry routes by kind to correct adapter`() = runTest {
        val stremio = FakeStremioAdapter()
        val nuvio = FakeNuvioAdapter()
        val cloud = FakeCloudStreamAdapter()
        val vm = createViewModel(stremio = stremio, nuvio = nuvio, cloud = cloud)

        val addonResult = vm.installCatalogEntry(catalogEntry(id = "addon-1", kind = SourceCatalogKinds.STREMIO_ADDON, url = "https://addon.example/manifest.json"))
        val pluginResult = vm.installCatalogEntry(catalogEntry(id = "plugin-1", kind = SourceCatalogKinds.NUVIO_PLUGIN_REPO, url = "https://plugin.example/manifest.json"))
        val cloudResult = vm.installCatalogEntry(catalogEntry(id = "cloud-1", kind = SourceCatalogKinds.CLOUDSTREAM_REPO, url = "https://cloud.example/repo.json"))

        assertIs<SourceActionResult.Success>(addonResult)
        assertIs<SourceActionResult.Success>(pluginResult)
        assertIs<SourceActionResult.Success>(cloudResult)
        assertEquals(listOf("https://addon.example/manifest.json"), stremio.addCalls)
        assertEquals(listOf("https://plugin.example/manifest.json"), nuvio.addCalls)
        assertEquals(listOf("https://cloud.example/repo.json"), cloud.addCalls)
    }

    @Test
    fun `installCatalogEntry rejects unknown kind without calling adapters`() = runTest {
        val stremio = FakeStremioAdapter()
        val nuvio = FakeNuvioAdapter()
        val cloud = FakeCloudStreamAdapter()
        val vm = createViewModel(stremio = stremio, nuvio = nuvio, cloud = cloud)

        val result = vm.installCatalogEntry(catalogEntry(id = "x", kind = "unknown_kind", url = "https://example.com/x"))

        val failure = assertIs<SourceActionResult.Failure>(result)
        assertEquals("unsupported_kind", failure.error.code)
        assertTrue(stremio.addCalls.isEmpty())
        assertTrue(nuvio.addCalls.isEmpty())
        assertTrue(cloud.addCalls.isEmpty())
    }

    @Test
    fun `unsupported adapter actions are capability gated`() = runTest {
        val cloud = FakeCloudStreamAdapter(isSupported = false)
        val vm = createViewModel(cloud = cloud)

        val result = vm.addUrl("https://cloud.example/repo.json", SourceEcosystem.CLOUDSTREAM)

        val failure = assertIs<SourceActionResult.Failure>(result)
        assertEquals("unsupported", failure.error.code)
        assertEquals(SourceEcosystem.CLOUDSTREAM, failure.error.ecosystem)
        assertTrue(cloud.addCalls.isEmpty())
    }

    @Test
    fun `syncInstalledStates aggregates current addon plugin and cloudstream state`() = runTest {
        val stremio = FakeStremioAdapter()
        stremio.stateFlow.value = AddonsUiState(
            addons = listOf(ManagedAddon(manifestUrl = "https://addon.example/manifest.json")),
        )
        val nuvio = FakeNuvioAdapter()
        nuvio.stateFlow.value = PluginsUiState(
            repositories = listOf(PluginRepositoryItem(manifestUrl = "https://plugin.example/manifest.json", name = "Repo")),
            scrapers = listOf(testScraper(id = "s1")),
        )
        val cloud = FakeCloudStreamAdapter()
        cloud.stateFlow.value = CloudStreamUiState(
            repositories = listOf(
                CloudStreamRepositoryItem(
                    manifest = com.nuvio.app.features.cloudstream.CloudStreamRepositoryManifest(
                        sourceUrl = "https://cloud.example/repo.json",
                        name = "CloudRepo",
                        description = null,
                        iconUrl = null,
                        manifestVersion = 1,
                        pluginListUrls = emptyList(),
                    ),
                ),
            ),
        )
        val vm = createViewModel(stremio = stremio, nuvio = nuvio, cloud = cloud)

        vm.syncInstalledStates()

        assertEquals(1, vm.uiState.value.installed.addons.size)
        assertEquals(1, vm.uiState.value.installed.pluginRepositories.size)
        assertEquals(1, vm.uiState.value.installed.pluginScrapers.size)
        assertEquals(1, vm.uiState.value.installed.cloudStreamRepositories.size)
    }

    @Test
    fun `enable and reorder actions delegate to selected ecosystem`() = runTest {
        val stremio = FakeStremioAdapter()
        val nuvio = FakeNuvioAdapter()
        val cloud = FakeCloudStreamAdapter()
        val vm = createViewModel(stremio = stremio, nuvio = nuvio, cloud = cloud)

        vm.setSourceEnabled(SourceEcosystem.STREMIO_ADDON, "https://addon", false)
        vm.reorderSource(SourceEcosystem.STREMIO_ADDON, 1, 0)
        vm.setSourceEnabled(SourceEcosystem.NUVIO_PLUGIN, "scraper-1", true)
        vm.setSourceEnabled(SourceEcosystem.CLOUDSTREAM, "plugin-1", true)

        assertEquals(listOf("https://addon" to false), stremio.enabledCalls)
        assertEquals(listOf(1 to 0), stremio.reorderCalls)
        assertEquals(listOf("scraper-1" to true), nuvio.toggleCalls)
        assertEquals(listOf("plugin-1" to true), cloud.pluginEnabledCalls)
    }

    private fun createViewModel(
        catalogRepo: SourcesCatalogRepository = SourcesCatalogRepository(bundledLoader = { VALID_BUNDLED_JSON }),
        recommendationStore: RecommendedSourceStateStore = RecommendedSourceStateStore(InMemoryRecommendedSourceStateStorage()),
        stremio: FakeStremioAdapter = FakeStremioAdapter(),
        nuvio: FakeNuvioAdapter = FakeNuvioAdapter(),
        cloud: FakeCloudStreamAdapter = FakeCloudStreamAdapter(),
    ): SourcesHubViewModel {
        return SourcesHubViewModel(
            catalogRepository = catalogRepo,
            recommendedStateStore = recommendationStore,
            stremioAdapter = stremio,
            nuvioAdapter = nuvio,
            cloudStreamAdapter = cloud,
        )
    }

    private fun catalogEntry(id: String, kind: String, url: String): SourceCatalogEntry = SourceCatalogEntry(
        id = id,
        kind = kind,
        name = id,
        description = "",
        manifestUrl = url,
        provenance = com.nuvio.app.features.sources.catalog.SourceCatalogProvenance(
            source = "mew-curated",
            maintainer = "Mew maintainers",
        ),
        defaultSeed = true,
    )

    private fun testScraper(id: String): PluginScraper = PluginScraper(
        id = id,
        repositoryUrl = "https://plugin.example/manifest.json",
        name = id,
        description = "",
        version = "1.0.0",
        filename = "a.js",
        supportedTypes = listOf("movie"),
        enabled = true,
        manifestEnabled = true,
        code = "module.exports = {}",
    )
}

private class FakeStremioAdapter(
    override val isSupported: Boolean = true,
) : StremioAddonSourceAdapterContract {
    val stateFlow = MutableStateFlow(AddonsUiState())
    val addCalls = mutableListOf<String>()
    val removeCalls = mutableListOf<String>()
    val enabledCalls = mutableListOf<Pair<String, Boolean>>()
    val reorderCalls = mutableListOf<Pair<Int, Int>>()
    val refreshCalls = mutableListOf<String>()

    override fun observeUiState(): StateFlow<AddonsUiState> = stateFlow
    override suspend fun addByUrl(url: String): SourceActionResult {
        if (!isSupported) return unsupported()
        addCalls += url
        return SourceActionResult.Success("ok", SourceEcosystem.STREMIO_ADDON)
    }
    override fun remove(manifestUrl: String): SourceActionResult {
        if (!isSupported) return unsupported()
        removeCalls += manifestUrl
        return SourceActionResult.Success("ok", SourceEcosystem.STREMIO_ADDON)
    }
    override fun setEnabled(manifestUrl: String, enabled: Boolean): SourceActionResult {
        if (!isSupported) return unsupported()
        enabledCalls += manifestUrl to enabled
        return SourceActionResult.Success("ok", SourceEcosystem.STREMIO_ADDON)
    }
    override fun reorder(fromIndex: Int, toIndex: Int): SourceActionResult {
        if (!isSupported) return unsupported()
        reorderCalls += fromIndex to toIndex
        return SourceActionResult.Success("ok", SourceEcosystem.STREMIO_ADDON)
    }
    override fun refresh(manifestUrl: String): SourceActionResult {
        if (!isSupported) return unsupported()
        refreshCalls += manifestUrl
        return SourceActionResult.Success("ok", SourceEcosystem.STREMIO_ADDON)
    }
    private fun unsupported() = SourceActionResult.Failure(
        NormalizedSourceError("unsupported", "unsupported", SourceEcosystem.STREMIO_ADDON),
    )
}

private class FakeNuvioAdapter(
    override val isSupported: Boolean = true,
) : NuvioPluginSourceAdapterContract {
    val stateFlow = MutableStateFlow(PluginsUiState())
    val addCalls = mutableListOf<String>()
    val removeCalls = mutableListOf<String>()
    val refreshCalls = mutableListOf<String>()
    val toggleCalls = mutableListOf<Pair<String, Boolean>>()

    override fun observeUiState(): StateFlow<PluginsUiState> = stateFlow
    override suspend fun addRepositoryByUrl(url: String): SourceActionResult {
        if (!isSupported) return unsupported()
        addCalls += url
        return SourceActionResult.Success("ok", SourceEcosystem.NUVIO_PLUGIN)
    }
    override fun removeRepository(manifestUrl: String): SourceActionResult {
        if (!isSupported) return unsupported()
        removeCalls += manifestUrl
        return SourceActionResult.Success("ok", SourceEcosystem.NUVIO_PLUGIN)
    }
    override fun refreshRepository(manifestUrl: String): SourceActionResult {
        if (!isSupported) return unsupported()
        refreshCalls += manifestUrl
        return SourceActionResult.Success("ok", SourceEcosystem.NUVIO_PLUGIN)
    }
    override fun setScraperEnabled(scraperId: String, enabled: Boolean): SourceActionResult {
        if (!isSupported) return unsupported()
        toggleCalls += scraperId to enabled
        return SourceActionResult.Success("ok", SourceEcosystem.NUVIO_PLUGIN)
    }
    override fun reorder(fromIndex: Int, toIndex: Int): SourceActionResult = SourceActionResult.Failure(
        NormalizedSourceError("unsupported_action", "not supported", SourceEcosystem.NUVIO_PLUGIN),
    )
    private fun unsupported() = SourceActionResult.Failure(
        NormalizedSourceError("unsupported", "unsupported", SourceEcosystem.NUVIO_PLUGIN),
    )
}

private class FakeCloudStreamAdapter(
    override val isSupported: Boolean = true,
) : CloudStreamSourceAdapterContract {
    val stateFlow = MutableStateFlow(CloudStreamUiState())
    val addCalls = mutableListOf<String>()
    val removeRepoCalls = mutableListOf<String>()
    val refreshCalls = mutableListOf<String>()
    val pluginEnabledCalls = mutableListOf<Pair<String, Boolean>>()
    val removePluginCalls = mutableListOf<String>()

    override fun observeUiState(): StateFlow<CloudStreamUiState> = stateFlow
    override suspend fun addRepositoryByUrl(url: String): SourceActionResult {
        if (!isSupported) return unsupported()
        addCalls += url
        return SourceActionResult.Success("ok", SourceEcosystem.CLOUDSTREAM)
    }
    override fun removeRepository(manifestUrl: String): SourceActionResult {
        if (!isSupported) return unsupported()
        removeRepoCalls += manifestUrl
        return SourceActionResult.Success("ok", SourceEcosystem.CLOUDSTREAM)
    }
    override fun refreshRepository(manifestUrl: String): SourceActionResult {
        if (!isSupported) return unsupported()
        refreshCalls += manifestUrl
        return SourceActionResult.Success("ok", SourceEcosystem.CLOUDSTREAM)
    }
    override fun setPluginEnabled(pluginId: String, enabled: Boolean): SourceActionResult {
        if (!isSupported) return unsupported()
        pluginEnabledCalls += pluginId to enabled
        return SourceActionResult.Success("ok", SourceEcosystem.CLOUDSTREAM)
    }
    override fun removePlugin(pluginId: String): SourceActionResult {
        if (!isSupported) return unsupported()
        removePluginCalls += pluginId
        return SourceActionResult.Success("ok", SourceEcosystem.CLOUDSTREAM)
    }
    override fun reorder(fromIndex: Int, toIndex: Int): SourceActionResult = SourceActionResult.Failure(
        NormalizedSourceError("unsupported_action", "not supported", SourceEcosystem.CLOUDSTREAM),
    )
    private fun unsupported() = SourceActionResult.Failure(
        NormalizedSourceError("unsupported", "unsupported", SourceEcosystem.CLOUDSTREAM),
    )
}

private const val VALID_BUNDLED_JSON = """
{
  "schemaVersion": 1,
  "catalogId": "mew-curated",
  "generatedAt": "2026-12-26T00:00:00Z",
  "entries": [
    {
      "id": "addon-1",
      "kind": "stremio_addon",
      "name": "Addon 1",
      "manifestUrl": "https://addon.example/manifest.json",
      "provenance": { "source": "mew-curated", "maintainer": "Mew maintainers" },
      "defaultSeed": true
    },
    {
      "id": "plugin-1",
      "kind": "nuvio_plugin_repo",
      "name": "Plugin 1",
      "manifestUrl": "https://plugin.example/manifest.json",
      "provenance": { "source": "mew-curated", "maintainer": "Mew maintainers" },
      "defaultSeed": true
    },
    {
      "id": "cloud-1",
      "kind": "cloudstream_repo",
      "name": "Cloud 1",
      "manifestUrl": "https://cloud.example/repo.json",
      "provenance": { "source": "mew-curated", "maintainer": "Mew maintainers" },
      "defaultSeed": true
    }
  ]
}
"""
