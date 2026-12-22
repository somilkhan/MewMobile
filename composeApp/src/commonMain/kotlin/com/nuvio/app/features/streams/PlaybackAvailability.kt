package com.nuvio.app.features.streams

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.features.addons.AddonManifest
import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.addons.ManagedAddon
import com.nuvio.app.features.addons.supportsResource
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.cloudstream.isCloudStreamDiscoveryAllowed
import com.nuvio.app.features.cloudstream.parseCloudStreamRouteId
import com.nuvio.app.features.details.MetaDetailsRepository
import com.nuvio.app.features.downloads.DownloadsRepository
import com.nuvio.app.features.plugins.PluginRepository
import com.nuvio.app.features.plugins.PluginsUiState
import com.nuvio.app.features.servers.ServerRepository
import com.nuvio.app.features.servers.ServerStreams
import com.nuvio.app.features.tmdb.TmdbSettingsRepository
import com.nuvio.app.features.usenet.UsenetRepository
import com.nuvio.app.features.usenet.UsenetStreamSource

internal fun AddonManifest.supportsStream(type: String, videoId: String): Boolean =
    supportsResource("stream", type, videoId)

internal fun runnableCloudStreamProviderCount(plugins: List<CloudStreamPluginItem>): Int =
    plugins.count(CloudStreamPluginItem::isRunnable)

/**
 * Mirrors the CloudStream fetch gate in cloudStreamProviderGroupsForRequest
 * (MewCloudStreamFetchSupport.kt:96-101): discovery must be allowed, at least one
 * installed provider must be runnable, and that provider must support the requested
 * type/request. CloudStream extensions are independent of Nuvio's pluginsEnabled switch.
 */
internal fun hasCloudStreamPlaybackSource(
    discoveryAllowed: Boolean,
    providers: List<CloudStreamPluginItem>,
    type: String,
    request: CloudStreamSearchRequest? = null,
    directRouteProviderId: String? = null,
): Boolean {
    if (!discoveryAllowed || runnableCloudStreamProviderCount(providers) == 0) return false
    return providers.any { provider ->
        provider.isRunnable && (
            provider.metadata.id.value == directRouteProviderId ||
                provider.supportsCloudStreamRequest(type, request)
            )
    }
}

internal fun hasCompatiblePlaybackSource(
    addons: List<ManagedAddon>,
    plugins: PluginsUiState,
    type: String,
    videoId: String,
    cloudStreamPlayable: Boolean = false,
): Boolean = addons.any { it.enabled && it.manifest?.supportsStream(type, videoId) == true } ||
    (plugins.pluginsEnabled && plugins.scrapers.any { it.enabled && it.supportsType(type) }) ||
    cloudStreamPlayable

internal class PlaybackAvailability(
    private val addons: List<ManagedAddon>,
    private val plugins: PluginsUiState,
    private val cloudStreamProviders: List<CloudStreamPluginItem> = emptyList(),
    private val cloudStreamDiscoveryAllowed: Boolean = false,
) {
    fun canStream(type: String, videoId: String): Boolean = canStreamWithContext(
        type = type,
        videoId = videoId,
        parentMetaId = null,
        parentMetaType = null,
        seasonNumber = null,
        episodeNumber = null,
    )

    fun canPlay(
        type: String,
        videoId: String,
        parentMetaId: String,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null,
    ): Boolean = canStreamWithContext(
        type = type,
        videoId = videoId,
        parentMetaId = parentMetaId,
        parentMetaType = null,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
    ) || DownloadsRepository.findPlayableDownload(
        parentMetaId = parentMetaId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        videoId = videoId,
    ) != null

    private fun canStreamWithContext(
        type: String,
        videoId: String,
        parentMetaId: String?,
        parentMetaType: String?,
        seasonNumber: Int?,
        episodeNumber: Int?,
    ): Boolean =
        hasCompatiblePlaybackSource(
            addons = addons,
            plugins = plugins,
            type = type,
            videoId = videoId,
            cloudStreamPlayable = cloudStreamPlayable(
                type = type,
                videoId = videoId,
                parentMetaId = parentMetaId,
                parentMetaType = parentMetaType,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
            ),
        ) ||
            MetaDetailsRepository.findEmbeddedStreams(videoId).isNotEmpty() ||
            ServerStreams.canServe(type, videoId) ||
            // Built-in sources are searched on play, so a title can play even with no addon installed.
            UsenetStreamSource.create(type, videoId, season = null, episode = null) != null

    /**
     * Same type/request predicate as the fetch gate: a runnable provider that does not
     * support the requested type must not enable the Play button.
     */
    private fun cloudStreamPlayable(
        type: String,
        videoId: String,
        parentMetaId: String?,
        parentMetaType: String?,
        seasonNumber: Int?,
        episodeNumber: Int?,
    ): Boolean {
        if (!cloudStreamDiscoveryAllowed) return false
        val request = runCatching {
            buildCloudStreamSearchRequest(
                type = type,
                videoId = videoId,
                parentMetaId = parentMetaId,
                parentMetaType = parentMetaType,
                season = seasonNumber,
                episode = episodeNumber,
                searchTitle = null,
            )
        }.getOrNull()
        return hasCloudStreamPlaybackSource(
            discoveryAllowed = cloudStreamDiscoveryAllowed,
            providers = cloudStreamProviders,
            type = type,
            request = request,
            // A direct `cloudstream:` route names its provider; the fetch gate
            // accepts it even when the request type does not match a tvType.
            directRouteProviderId = parseCloudStreamRouteId(videoId)?.providerId,
        )
    }

    companion object {
        fun current(): PlaybackAvailability {
            CloudStreamRepository.initialize()
            return PlaybackAvailability(
                addons = AddonRepository.uiState.value.addons,
                plugins = if (AppFeaturePolicy.pluginsEnabled) {
                    PluginRepository.uiState.value
                } else {
                    PluginsUiState(pluginsEnabled = false)
                },
                cloudStreamProviders = CloudStreamRepository.uiState.value.plugins,
                cloudStreamDiscoveryAllowed = isCloudStreamDiscoveryAllowed(
                    TmdbSettingsRepository.snapshot().enabled,
                ),
            )
        }
    }
}

@Composable
internal fun rememberPlaybackAvailability(): PlaybackAvailability {
    val addons by remember {
        AddonRepository.initialize()
        AddonRepository.uiState
    }.collectAsStateWithLifecycle()
    val plugins = if (AppFeaturePolicy.pluginsEnabled) {
        val state by remember {
            PluginRepository.initialize()
            PluginRepository.uiState
        }.collectAsStateWithLifecycle()
        state
    } else {
        PluginsUiState(pluginsEnabled = false)
    }
    val downloads by remember {
        DownloadsRepository.ensureLoaded()
        DownloadsRepository.uiState
    }.collectAsStateWithLifecycle()
    val servers by remember {
        ServerRepository.ensureLoaded()
        ServerRepository.uiState
    }.collectAsStateWithLifecycle()
    val usenet by remember {
        UsenetRepository.ensureLoaded()
        UsenetRepository.uiState
    }.collectAsStateWithLifecycle()
    val cloudStream by remember {
        CloudStreamRepository.initializeInBackground()
        CloudStreamRepository.uiState
    }.collectAsStateWithLifecycle()
    val tmdb by remember {
        TmdbSettingsRepository.ensureLoaded()
        TmdbSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val cloudStreamDiscoveryAllowed = isCloudStreamDiscoveryAllowed(tmdb.enabled)
    return remember(
        addons,
        plugins,
        downloads,
        servers.revision,
        usenet.sources.ready,
        cloudStream.plugins,
        cloudStreamDiscoveryAllowed,
    ) {
        PlaybackAvailability(
            addons = addons.addons,
            plugins = plugins,
            cloudStreamProviders = cloudStream.plugins,
            cloudStreamDiscoveryAllowed = cloudStreamDiscoveryAllowed,
        )
    }
}
