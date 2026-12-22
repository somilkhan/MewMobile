package com.nuvio.app.features.streams

import com.nuvio.app.features.addons.AddonManifest
import com.nuvio.app.features.addons.AddonResource
import com.nuvio.app.features.addons.ManagedAddon
import com.nuvio.app.features.cloudstream.CloudStreamCompatibility
import com.nuvio.app.features.cloudstream.CloudStreamPlatformSupport
import com.nuvio.app.features.cloudstream.CloudStreamPluginId
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginMetadata
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import com.nuvio.app.features.cloudstream.CloudStreamRuntimeKind
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import com.nuvio.app.features.cloudstream.cloudStreamRouteId
import com.nuvio.app.features.plugins.PluginScraper
import com.nuvio.app.features.plugins.PluginsUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaybackAvailabilityTest {
    @Test
    fun `empty setup and catalog only addons do not enable playback`() {
        assertFalse(available())
        assertFalse(available(addons = listOf(addon(resource = "catalog"))))
        assertFalse(available(addons = listOf(addon(resource = "meta"))))
    }

    @Test
    fun `a compatible stream addon enables playback without plugins`() {
        assertTrue(available(addons = listOf(addon())))
        assertFalse(available(addons = listOf(addon().copy(enabled = false))))
        assertFalse(available(addons = listOf(addon().copy(manifest = null))))
    }

    @Test
    fun `stream addons must support the requested type and id`() {
        val addons = listOf(addon())
        assertFalse(available(addons = addons, type = "series"))
        assertFalse(available(addons = addons, videoId = "kitsu:123"))
        assertTrue(available(addons = listOf(addon(prefixes = emptyList())), videoId = "kitsu:123"))
    }

    @Test
    fun `an enabled compatible plugin enables playback without addons`() {
        val plugins = PluginsUiState(scrapers = listOf(scraper()))
        assertTrue(available(plugins = plugins))
        assertTrue(available(plugins = plugins, type = "series"))
        assertFalse(available(plugins = plugins, type = "channel"))
        assertFalse(available(plugins = plugins.copy(pluginsEnabled = false)))
        assertFalse(available(plugins = plugins.copy(scrapers = listOf(scraper().copy(enabled = false)))))
    }

    @Test
    fun `either source can enable playback independently`() {
        assertTrue(available(
            addons = listOf(addon(resource = "catalog")),
            plugins = PluginsUiState(scrapers = listOf(scraper())),
        ))
        assertTrue(available(
            addons = listOf(addon()),
            plugins = PluginsUiState(pluginsEnabled = false, scrapers = listOf(scraper())),
        ))
    }

    @Test
    fun `runnable cloudstream providers enable playback without addons or nuvio plugins`() {
        val nuvioPluginsDisabled = PluginsUiState(pluginsEnabled = false)
        val cloudStreamPlayable = hasCloudStreamPlaybackSource(
            discoveryAllowed = true,
            providers = listOf(cloudStreamPlugin()),
            type = "movie",
        )
        assertTrue(cloudStreamPlayable)
        assertTrue(available(plugins = nuvioPluginsDisabled, cloudStreamPlayable = cloudStreamPlayable))
    }

    @Test
    fun `cloudstream playback requires both discovery and a runnable provider`() {
        assertFalse(hasCloudStreamPlaybackSource(
            discoveryAllowed = true,
            providers = emptyList(),
            type = "movie",
        ))
        assertFalse(hasCloudStreamPlaybackSource(
            discoveryAllowed = false,
            providers = listOf(cloudStreamPlugin()),
            type = "movie",
        ))
    }

    @Test
    fun `cloudstream runnable count ignores disabled unverified and not installed providers`() {
        val runnable = cloudStreamPlugin()
        val disabled = cloudStreamPlugin(enabled = false)
        val unverified = cloudStreamPlugin(verified = false)
        val notInstalled = cloudStreamPlugin(installedVersion = null)

        assertEquals(1, runnableCloudStreamProviderCount(listOf(runnable)))
        assertEquals(0, runnableCloudStreamProviderCount(listOf(disabled, unverified, notInstalled)))
        assertEquals(1, runnableCloudStreamProviderCount(listOf(disabled, runnable, unverified)))
    }

    @Test
    fun `cloudstream provider must support the requested type`() {
        val tvOnly = cloudStreamPlugin(tvTypes = listOf(CloudStreamTvType.TvSeries))
        assertFalse(hasCloudStreamPlaybackSource(
            discoveryAllowed = true,
            providers = listOf(tvOnly),
            type = "movie",
        ))
        assertTrue(hasCloudStreamPlaybackSource(
            discoveryAllowed = true,
            providers = listOf(tvOnly),
            type = "series",
        ))
    }

    @Test
    fun `direct cloudstream route enables playback for its provider`() {
        val tvOnly = cloudStreamPlugin(tvTypes = listOf(CloudStreamTvType.TvSeries))
        val routeId = cloudStreamRouteId(tvOnly.metadata.id.value, "episode-data")

        assertTrue(hasCloudStreamPlaybackSource(
            discoveryAllowed = true,
            providers = listOf(tvOnly),
            type = "movie",
            directRouteProviderId = tvOnly.metadata.id.value,
        ))
        assertFalse(hasCloudStreamPlaybackSource(
            discoveryAllowed = true,
            providers = listOf(tvOnly),
            type = "movie",
            directRouteProviderId = "https://example.com/repo.json#Other",
        ))
        // The same direct route also reaches canStream without a type match.
        assertTrue(
            PlaybackAvailability(
                addons = emptyList(),
                plugins = PluginsUiState(pluginsEnabled = false),
                cloudStreamProviders = listOf(tvOnly),
                cloudStreamDiscoveryAllowed = true,
            ).canStream("movie", routeId),
        )
    }

    @Test
    fun `cloudstream playback source reaches canStream`() {
        assertTrue(
            PlaybackAvailability(
                addons = emptyList(),
                plugins = PluginsUiState(pluginsEnabled = false),
                cloudStreamProviders = listOf(cloudStreamPlugin()),
                cloudStreamDiscoveryAllowed = true,
            ).canStream("movie", "tt123"),
        )
    }

    private fun available(
        addons: List<ManagedAddon> = emptyList(),
        plugins: PluginsUiState = PluginsUiState(),
        type: String = "movie",
        videoId: String = "tt123",
        cloudStreamPlayable: Boolean = false,
    ): Boolean = hasCompatiblePlaybackSource(addons, plugins, type, videoId, cloudStreamPlayable)

    private fun addon(
        resource: String = "stream",
        prefixes: List<String> = listOf("tt"),
    ): ManagedAddon = ManagedAddon(
        manifestUrl = "https://example.com/manifest.json",
        manifest = AddonManifest(
            id = "test",
            name = "Test",
            description = "",
            version = "1.0.0",
            resources = listOf(AddonResource(resource, listOf("movie"), prefixes)),
            types = listOf("movie"),
            transportUrl = "https://example.com",
        ),
    )

    private fun cloudStreamPlugin(
        enabled: Boolean = true,
        verified: Boolean = true,
        installedVersion: Int? = 1,
        tvTypes: List<CloudStreamTvType> = listOf(CloudStreamTvType.Movie),
    ): CloudStreamPluginItem = CloudStreamPluginItem(
        metadata = CloudStreamPluginMetadata(
            id = CloudStreamPluginId("https://example.com/repo.json", "TestProvider"),
            repositoryManifestUrl = "https://example.com/repo.json",
            packageUrl = "https://example.com/TestProvider.cs3",
            status = CloudStreamPluginStatus.Ok,
            version = 1,
            name = "TestProvider",
            internalName = "TestProvider",
            authors = emptyList(),
            description = null,
            fileSize = null,
            projectUrl = null,
            language = null,
            tvTypes = tvTypes,
            rawTvTypes = tvTypes.map { it.name },
            iconUrl = null,
            apiVersion = 1,
            fileHash = null,
        ),
        compatibility = CloudStreamCompatibility(
            runtimeKind = CloudStreamRuntimeKind.PrecompiledCrossPlatformAdapter,
            platformSupport = CloudStreamPlatformSupport.AndroidAndIos,
            reason = "",
        ),
        installedVersion = installedVersion,
        enabled = enabled,
        verified = verified,
    )

    private fun scraper(): PluginScraper = PluginScraper(
        id = "test",
        repositoryUrl = "https://example.com/plugins.json",
        name = "Test",
        description = "",
        version = "1.0.0",
        filename = "test.js",
        supportedTypes = listOf("movie", "tv"),
        enabled = true,
        manifestEnabled = true,
        code = "",
    )
}
