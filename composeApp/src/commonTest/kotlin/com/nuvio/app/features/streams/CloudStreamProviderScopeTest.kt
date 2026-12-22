package com.nuvio.app.features.streams

import com.nuvio.app.features.cloudstream.CloudStreamCompatibility
import com.nuvio.app.features.cloudstream.CloudStreamPlatformSupport
import com.nuvio.app.features.cloudstream.CloudStreamPluginId
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginMetadata
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import com.nuvio.app.features.cloudstream.CloudStreamRouteData
import com.nuvio.app.features.cloudstream.CloudStreamRuntimeKind
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamProviderScopeTest {
    @Test
    fun `a direct route keeps its provider first but keeps compatible providers too`() {
        val movie = plugin("MovieProvider", CloudStreamTvType.Movie)
        val series = plugin("SeriesProvider", CloudStreamTvType.TvSeries)
        val route = CloudStreamRouteData(providerId = series.metadata.id.value, data = "episode")

        val ordered = orderCloudStreamProviders(
            plugins = listOf(movie, series),
            type = "movie",
            request = null,
            directRoute = route,
        )

        // The route provider is first (auto-play start), the movie provider is
        // still listed so the Streams screen is complete.
        assertEquals(listOf("SeriesProvider", "MovieProvider"), ordered.map { it.metadata.name })
    }

    @Test
    fun `without a route the declared type still filters`() {
        val movie = plugin("MovieProvider", CloudStreamTvType.Movie)
        val live = plugin("LiveProvider", CloudStreamTvType.Live)

        val ordered = orderCloudStreamProviders(
            plugins = listOf(live, movie),
            type = "movie",
            request = null,
            directRoute = null,
        )

        assertEquals(listOf("MovieProvider"), ordered.map { it.metadata.name })
    }

    @Test
    fun `the route provider is eligible even when its declared type differs`() {
        val series = plugin("SeriesProvider", CloudStreamTvType.TvSeries)
        val route = CloudStreamRouteData(providerId = series.metadata.id.value, data = "episode")

        assertTrue(
            series.matchesCloudStreamProviderScope(
                type = "movie",
                request = null,
                directRoute = route,
            ),
        )
        assertFalse(
            plugin("LiveProvider", CloudStreamTvType.Live).matchesCloudStreamProviderScope(
                type = "movie",
                request = null,
                directRoute = route,
            ),
        )
    }

    private fun plugin(name: String, vararg types: CloudStreamTvType): CloudStreamPluginItem {
        val repositoryUrl = "https://example.com/repo.json"
        return CloudStreamPluginItem(
            metadata = CloudStreamPluginMetadata(
                id = CloudStreamPluginId(repositoryUrl, internalName = name),
                repositoryManifestUrl = repositoryUrl,
                packageUrl = "$repositoryUrl/$name.cs3",
                status = CloudStreamPluginStatus.Ok,
                version = 1,
                name = name,
                internalName = name,
                authors = emptyList(),
                description = null,
                fileSize = null,
                projectUrl = null,
                language = null,
                tvTypes = types.toList(),
                rawTvTypes = types.map { it.name },
                iconUrl = null,
                apiVersion = 1,
                fileHash = null,
            ),
            compatibility = CloudStreamCompatibility(
                runtimeKind = CloudStreamRuntimeKind.PrecompiledCrossPlatformAdapter,
                platformSupport = CloudStreamPlatformSupport.AndroidAndIos,
                reason = "",
            ),
            installedVersion = 1,
            enabled = true,
            verified = true,
        )
    }
}
