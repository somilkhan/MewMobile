package com.nuvio.app.features.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.nuvio.app.features.settings.NuvioAudioSelectorStyle
import com.nuvio.app.features.settings.NuvioEnhancedSettingsRepository
import com.nuvio.app.features.settings.NuvioSubtitleSelectorStyle

/**
 * Mew: resolves the "Subtitle selector" / "Audio selector" style options (AUDIT §2.10 P5/P6).
 *
 * `Enhanced` (the default, labelled "Mew") keeps upstream's language-grouped [SubtitleModal] /
 * [AudioTrackModal]. `Nuvio` (labelled "Standard") opts into the compact rail modals
 * [NuvioSubtitleModal] / [NuvioAudioTrackModal], which previously had no call sites.
 */
internal data class MewPlayerSelectorStyles(
    val standardSubtitleRail: Boolean,
    val standardAudioRail: Boolean,
)

internal fun mewPlayerSelectorStyles(
    subtitleStyle: NuvioSubtitleSelectorStyle,
    audioStyle: NuvioAudioSelectorStyle,
): MewPlayerSelectorStyles = MewPlayerSelectorStyles(
    standardSubtitleRail = subtitleStyle == NuvioSubtitleSelectorStyle.Nuvio,
    standardAudioRail = audioStyle == NuvioAudioSelectorStyle.Nuvio,
)

@Composable
internal fun rememberMewPlayerSelectorStyles(): MewPlayerSelectorStyles {
    LaunchedEffect(Unit) { NuvioEnhancedSettingsRepository.ensureLoaded() }
    val settings by NuvioEnhancedSettingsRepository.uiState.collectAsState()
    return mewPlayerSelectorStyles(settings.subtitleSelectorStyle, settings.audioSelectorStyle)
}

/** Hook at the top of [AudioTrackModal]: renders the Standard rail and returns true when picked. */
@Composable
internal fun mewStandardAudioModal(
    visible: Boolean,
    audioTracks: List<AudioTrack>,
    selectedIndex: Int,
    onTrackSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
): Boolean {
    if (!rememberMewPlayerSelectorStyles().standardAudioRail) return false
    NuvioAudioTrackModal(
        visible = visible,
        audioTracks = audioTracks,
        selectedIndex = selectedIndex,
        onTrackSelected = onTrackSelected,
        onDismiss = onDismiss,
    )
    return true
}

/** Hook at the top of [SubtitleModal]: renders the Standard rail and returns true when picked. */
@Composable
internal fun mewStandardSubtitleModal(
    visible: Boolean,
    subtitleTracks: List<SubtitleTrack>,
    selectedSubtitleIndex: Int,
    addonSubtitles: List<AddonSubtitle>,
    selectedAddonSubtitleId: String?,
    isLoadingAddonSubtitles: Boolean,
    subtitleStyle: SubtitleStyleState,
    supportsAssStyleCustomization: Boolean,
    subtitleDelayMs: Int,
    selectedAddonSubtitle: AddonSubtitle?,
    subtitleAutoSyncState: SubtitleAutoSyncUiState,
    onBuiltInTrackSelected: (Int) -> Unit,
    onAddonSubtitleSelected: (AddonSubtitle) -> Unit,
    onStyleChanged: (SubtitleStyleState) -> Unit,
    onSubtitleDelayChanged: (Int) -> Unit,
    onSubtitleDelayReset: () -> Unit,
    onSyncByEarClick: () -> Unit,
    onAutoSyncCapture: () -> Unit,
    onAutoSyncCueSelected: (SubtitleSyncCue) -> Unit,
    onAutoSyncReload: () -> Unit,
    onDismiss: () -> Unit,
): Boolean {
    if (!rememberMewPlayerSelectorStyles().standardSubtitleRail) return false
    NuvioSubtitleModal(
        visible = visible,
        subtitleTracks = subtitleTracks,
        selectedSubtitleIndex = selectedSubtitleIndex,
        addonSubtitles = addonSubtitles,
        selectedAddonSubtitleId = selectedAddonSubtitleId,
        isLoadingAddonSubtitles = isLoadingAddonSubtitles,
        subtitleStyle = subtitleStyle,
        supportsAssStyleCustomization = supportsAssStyleCustomization,
        subtitleDelayMs = subtitleDelayMs,
        selectedAddonSubtitle = selectedAddonSubtitle,
        subtitleAutoSyncState = subtitleAutoSyncState,
        onBuiltInTrackSelected = onBuiltInTrackSelected,
        onAddonSubtitleSelected = onAddonSubtitleSelected,
        onStyleChanged = onStyleChanged,
        onSubtitleDelayChanged = onSubtitleDelayChanged,
        onSubtitleDelayReset = onSubtitleDelayReset,
        onSyncByEarClick = onSyncByEarClick,
        onAutoSyncCapture = onAutoSyncCapture,
        onAutoSyncCueSelected = onAutoSyncCueSelected,
        onAutoSyncReload = onAutoSyncReload,
        onDismiss = onDismiss,
    )
    return true
}
