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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamProviderScopeTest {
    @Test
    fun `a direct route scopes the fan-out to its provider`() {
        val movie = plugin("MovieProvider", CloudStreamTvType.Movie)
        val series = plugin("SeriesProvider", CloudStreamTvType.TvSeries)
        val route = CloudStreamRouteData(providerId = series.metadata.id.value, data = "episode")

        assertFalse(
            movie.matchesCloudStreamProviderScope(
                type = "movie",
                request = null,
                directRoute = route,
            ),
        )
        // The route provider is accepted even though the request type is movie.
        assertTrue(
            series.matchesCloudStreamProviderScope(
                type = "movie",
                request = null,
                directRoute = route,
            ),
        )
    }

    @Test
    fun `without a route the declared type still decides`() {
        val movie = plugin("MovieProvider", CloudStreamTvType.Movie)

        assertTrue(
            movie.matchesCloudStreamProviderScope(type = "movie", request = null, directRoute = null),
        )
        assertFalse(
            movie.matchesCloudStreamProviderScope(type = "series", request = null, directRoute = null),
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
