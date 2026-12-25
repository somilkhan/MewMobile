package com.nuvio.app.features.streams

import com.nuvio.app.features.player.PlayerSettingsUiState

internal fun StreamsUiState.shouldShowAutoPlayLoading(
    expectedRequestToken: String,
    settings: PlayerSettingsUiState,
    manualSelection: Boolean,
): Boolean =
    if (requestToken == expectedRequestToken && autoPlayDecided) {
        showDirectAutoPlayOverlay
    } else {
        !manualSelection && StreamAutoPlayPolicy.isEffectivelyEnabled(settings)
    }

internal fun StreamsUiState.shouldUseLandscapeAutoPlayLoading(
    expectedRequestToken: String,
    settings: PlayerSettingsUiState,
    manualSelection: Boolean,
): Boolean =
    !manualSelection &&
        (settings.streamAutoPlayMode != StreamAutoPlayMode.MANUAL || SmartStreamSettingsRepository.state.value.autoPlay) &&
        requestToken == expectedRequestToken &&
        autoPlayDecided &&
        isDirectAutoPlayFlow &&
        showDirectAutoPlayOverlay

/**
 * At least one CloudStream group has resolved with streams, so auto-play has
 * something to evaluate without waiting for every CS provider to finish.
 */
internal fun List<AddonStreamGroup>.hasSettledCloudStreamGroup(): Boolean =
    any { group -> group.isCloudStreamGroup && !group.isLoading && group.streams.isNotEmpty() }

/**
 * True while the group of the CS provider the user opened is still loading.
 * Auto-play must not settle on another provider's streams in that window:
 * "settled" for a CS route means the preferred group finished (success or
 * failure), which the existing per-provider task cap bounds.
 */
internal fun List<AddonStreamGroup>.isPreferredCloudStreamGroupLoading(
    preferredCloudStreamGroupAddonId: String?,
): Boolean = preferredCloudStreamGroupAddonId != null &&
    any { group -> group.addonId == preferredCloudStreamGroupAddonId && group.isLoading }

internal const val CLOUDSTREAM_AUTO_PLAY_MIN_WAIT_MS = 10_000L

/**
 * Auto-play wait before the timeout fallback. A CloudStream direct flow waits at
 * least 10s because CS providers commonly take 1.5-20s to resolve; a longer
 * configured timeout still wins. A configured 0 keeps its instant behaviour for
 * non-CS flows only.
 */
internal fun autoPlayWaitMs(timeoutSeconds: Int, cloudStreamDirect: Boolean): Long {
    val configured = timeoutSeconds.coerceAtLeast(0) * 1_000L
    return if (cloudStreamDirect) {
        maxOf(configured, CLOUDSTREAM_AUTO_PLAY_MIN_WAIT_MS)
    } else {
        configured
    }
}

/**
 * No candidate can produce a playable stream any more: every group finished
 * without streams, or the auto-play wait timed out with nothing to play. In that
 * case the overlay must close so the user gets the Streams list instead of a
 * spinner forever.
 */
internal fun shouldAbandonAutoPlay(
    groups: List<AddonStreamGroup>,
    timeoutElapsed: Boolean,
    preferredCloudStreamGroupAddonId: String? = null,
): Boolean = !groups.isPreferredCloudStreamGroupLoading(preferredCloudStreamGroupAddonId) &&
    groups.none { group -> group.streams.isNotEmpty() } &&
    (timeoutElapsed || groups.none { group -> group.isLoading })

internal fun List<AddonStreamGroup>.areAutoPlaySourcesLoaded(
    source: StreamAutoPlaySource,
    installedAddonIds: Set<String>,
    cloudStreamSettled: Boolean = false,
    preferredCloudStreamGroupAddonId: String? = null,
): Boolean =
    // A settled CS group releases the other CS groups, but never the opened
    // provider's own group: it must finish (success or failure) first.
    !isPreferredCloudStreamGroupLoading(preferredCloudStreamGroupAddonId) && none { group ->
    group.isLoading &&
        // Once one CloudStream group has streams, remaining CS groups (some keep a
        // WebView tail) must not delay auto-play.
        !(cloudStreamSettled && group.isCloudStreamGroup) &&
        when (source) {
            StreamAutoPlaySource.ALL_SOURCES -> true
            StreamAutoPlaySource.INSTALLED_ADDONS_ONLY -> group.addonId in installedAddonIds
            StreamAutoPlaySource.ENABLED_PLUGINS_ONLY -> group.addonId !in installedAddonIds
        }
}
