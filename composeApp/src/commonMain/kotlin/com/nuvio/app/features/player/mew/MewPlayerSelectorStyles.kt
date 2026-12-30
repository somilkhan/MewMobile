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
