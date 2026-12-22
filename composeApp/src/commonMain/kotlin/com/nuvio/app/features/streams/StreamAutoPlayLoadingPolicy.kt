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
 * No candidate can produce a playable stream any more: every group finished
 * without streams, or the auto-play wait timed out with nothing to play. In that
 * case the overlay must close so the user gets the Streams list instead of a
 * spinner forever.
 */
internal fun shouldAbandonAutoPlay(
    groups: List<AddonStreamGroup>,
    timeoutElapsed: Boolean,
): Boolean = groups.none { group -> group.streams.isNotEmpty() } &&
    (timeoutElapsed || groups.none { group -> group.isLoading })

internal fun List<AddonStreamGroup>.areAutoPlaySourcesLoaded(
    source: StreamAutoPlaySource,
    installedAddonIds: Set<String>,
    cloudStreamSettled: Boolean = false,
): Boolean = none { group ->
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
