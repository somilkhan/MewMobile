package com.nuvio.app.features.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.background.appGlassBackdrop
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.nuvioTypeScale
import com.nuvio.app.features.details.MetaScreenSettingsRepository
import com.nuvio.app.features.details.MetaScreenSettingsUiState
import com.nuvio.app.features.home.HomeCatalogSettingsRepository
import com.nuvio.app.features.home.HomeCatalogSettingsUiState
import com.nuvio.app.features.home.HomeHeroStyle
import com.nuvio.app.features.livetv.LiveTvRepository
import com.nuvio.app.features.player.PlayerSettingsRepository
import com.nuvio.app.features.player.PlayerSettingsUiState
import kotlinx.coroutines.delay
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_live_preview_badge
import nuvio.composeapp.generated.resources.mew_live_preview_collapse
import nuvio.composeapp.generated.resources.mew_live_preview_expand
import nuvio.composeapp.generated.resources.mew_live_preview_pin
import nuvio.composeapp.generated.resources.mew_live_preview_unpin
import org.jetbrains.compose.resources.stringResource

@Immutable
internal data class MewLivePreviewState(
    val enhanced: NuvioEnhancedSettingsUiState,
    val home: HomeCatalogSettingsUiState,
    val details: MetaScreenSettingsUiState,
    val player: PlayerSettingsUiState,
    // Live TV tab visibility lives in LiveTvRepository (Integrations page);
    // the legacy Mew liveTvEnabled field no longer drives it.
    val liveTvNavigationEnabled: Boolean = true,
) {
    val upstreamHeroActive: Boolean
        get() = home.heroStyle == HomeHeroStyle.CARD || home.heroTrailerPlaybackEnabled
}

@Composable
internal fun rememberMewLivePreviewState(): MewLivePreviewState {
    val enhanced by remember {
        NuvioEnhancedSettingsRepository.ensureLoaded()
        NuvioEnhancedSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val home by remember {
        HomeCatalogSettingsRepository.snapshot()
        HomeCatalogSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val details by remember {
        MetaScreenSettingsRepository.ensureLoaded()
        MetaScreenSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val player by remember {
        PlayerSettingsRepository.ensureLoaded()
        PlayerSettingsRepository.uiState
    }.collectAsStateWithLifecycle()
    val liveTv by remember {
        LiveTvRepository.ensureLoaded()
        LiveTvRepository.uiState
    }.collectAsStateWithLifecycle()

    return remember(enhanced, home, details, player, liveTv.isNavigationEnabled) {
        MewLivePreviewState(
            enhanced = enhanced,
            home = home,
            details = details,
            player = player,
            liveTvNavigationEnabled = liveTv.isNavigationEnabled,
        )
    }
}

@Composable
internal fun MewLivePreviewStage(
    section: MewSettingsSection,
    state: MewLivePreviewState,
    isTablet: Boolean,
    showPinControl: Boolean,
    pinned: Boolean,
    onTogglePinned: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!section.supportsLivePreview || !state.enhanced.livePreviewEnabled) return

    val tokens = MaterialTheme.nuvio
    val typeScale = MaterialTheme.nuvioTypeScale
    var collapsed by remember(section) { mutableStateOf(false) }

    // Subtle hairline pulse when a setting mutates (skips initial composition)
    var initialized by remember(section) { mutableStateOf(false) }
    var pulseActive by remember(section) { mutableStateOf(false) }
    val stateKey = remember(section, state) { sectionPreviewKey(section, state) }
    LaunchedEffect(stateKey) {
        if (!initialized) {
            initialized = true
        } else {
            pulseActive = true
            delay(480L)
            pulseActive = false
        }
    }

    val wellBorderColor by animateColorAsState(
        targetValue = if (pulseActive) tokens.colors.borderSelected else tokens.colors.borderSubtle,
        animationSpec = tween(
            durationMillis = if (pulseActive) tokens.motion.fastMillis else tokens.motion.normalMillis,
            easing = tokens.motion.standard,
        ),
        label = "mew_preview_well_border",
    )

    val cardModifier = if (isTablet) {
        modifier.fillMaxWidth().widthIn(max = 560.dp)
    } else {
        modifier.fillMaxWidth()
    }

    Surface(
        modifier = cardModifier.appGlassBackdrop(tokens.shapes.card),
        shape = tokens.shapes.card,
        color = tokens.colors.surface,
        border = BorderStroke(tokens.borders.hairline, tokens.colors.borderSubtle),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact stage header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { collapsed = !collapsed }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.mew_live_preview_badge),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.colors.textMuted,
                    )
                    Text(
                        text = "\u00B7",
                        style = typeScale.labelXs,
                        color = tokens.colors.textMuted,
                    )
                    Text(
                        text = sectionPreviewSummary(section, state),
                        style = typeScale.labelXs,
                        color = tokens.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (showPinControl) {
                        IconButton(
                            onClick = onTogglePinned,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = stringResource(
                                    if (pinned) Res.string.mew_live_preview_unpin else Res.string.mew_live_preview_pin,
                                ),
                                tint = if (pinned) MaterialTheme.colorScheme.primary else tokens.colors.textMuted,
                                modifier = Modifier
                                    .size(16.dp)
                                    .alpha(if (pinned) 1f else 0.65f),
                            )
                        }
                    }
                    IconButton(
                        onClick = { collapsed = !collapsed },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = if (collapsed) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                            contentDescription = stringResource(
                                if (collapsed) Res.string.mew_live_preview_expand else Res.string.mew_live_preview_collapse,
                            ),
                            tint = tokens.colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !collapsed,
                enter = expandVertically(tween(tokens.motion.normalMillis)) + fadeIn(tween(tokens.motion.fastMillis)),
                exit = shrinkVertically(tween(tokens.motion.normalMillis)) + fadeOut(tween(tokens.motion.fastMillis)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = tokens.borders.hairline,
                        color = tokens.colors.borderSubtle,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .clip(tokens.shapes.compactCard)
                            .background(tokens.colors.background)
                            .border(tokens.borders.hairline, wellBorderColor, tokens.shapes.compactCard),
                    ) {
                        AnimatedContent(
                            targetState = section,
                            label = "mew_preview_section_canvas",
                        ) { targetSection ->
                            when (targetSection) {
                                MewSettingsSection.Hero -> MewHeroLivePreview(state = state)
                                MewSettingsSection.Home -> MewHomeLivePreview(state = state)
                                MewSettingsSection.Details -> MewDetailsLivePreview(state = state)
                                MewSettingsSection.Player -> MewPlayerLivePreview(state = state)
                                MewSettingsSection.App -> MewAppLivePreview(state = state)
                                else -> Spacer(Modifier.height(0.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun sectionPreviewKey(section: MewSettingsSection, state: MewLivePreviewState): Any =
    when (section) {
        MewSettingsSection.Hero -> listOf(
            state.upstreamHeroActive,
            state.enhanced.originalNuvioHeroBannerEnabled,
            state.enhanced.streamingShowcaseHeroEnabled,
            state.enhanced.streamingShowcaseVideoPreviewEnabled,
            state.enhanced.streamingShowcaseVideoPreviewSoundEnabled,
            state.enhanced.posterArtHeroEnabled,
            state.enhanced.heroDisplayMode,
            state.enhanced.heroArtworkSource,
            state.enhanced.compactHeroMetadata,
            state.enhanced.showHeroRatings,
            state.enhanced.ratingsAboveMetadata,
            state.enhanced.showHeroOverview,
            state.enhanced.showHeroDetailsButton,
            state.enhanced.quietHomeModeEnabled,
        )
        MewSettingsSection.Home -> listOf(
            state.enhanced.enhancedHomeFeaturesEnabled,
            state.enhanced.nuvioConciergeEnabled,
            state.enhanced.smartResumeEnabled,
            state.enhanced.quietHomeModeEnabled,
            state.enhanced.smartShelvesEnabled,
            state.enhanced.releaseRadarHomeSignalsEnabled,
            state.enhanced.releaseRadarDigestEnabled,
            state.enhanced.profileStatsEnabled,
            state.enhanced.showContinueWatchingReadyBadge,
            state.enhanced.libraryHealthEnabled,
        )
        MewSettingsSection.Details -> listOf(
            state.enhanced.cinematicDetailHeaderEnabled,
            state.enhanced.cinematicHeaderContentMode,
            state.enhanced.nuvioReadEnabled,
            state.details.episodeCardStyle,
                        state.details.episodeRatingsVisibility,
        )
        MewSettingsSection.Player -> listOf(
            state.enhanced.playerStatusOverlayEnabled,
            state.player.showEndTime,
            state.enhanced.nextEpisodeButtonEnabled,
            state.enhanced.subtitleSelectorStyle,
            state.enhanced.audioSelectorStyle,
                    )
        MewSettingsSection.App -> listOf(
            state.enhanced.statusBarVisible,
            state.liveTvNavigationEnabled,
            state.enhanced.featureHighlightsEnabled,
        )
        else -> section
    }

private fun sectionPreviewSummary(section: MewSettingsSection, state: MewLivePreviewState): String =
    when (section) {
        MewSettingsSection.Hero -> when {
            state.upstreamHeroActive -> "Upstream Card Hero"
            state.enhanced.originalNuvioHeroBannerEnabled -> "Original Banner"
            state.enhanced.streamingShowcaseHeroEnabled -> "Streaming Showcase"
            state.enhanced.posterArtHeroEnabled -> "Poster Art"
            else -> "${state.enhanced.heroDisplayMode.name} \u00B7 ${state.enhanced.heroArtworkSource.name}"
        }
        MewSettingsSection.Home -> when {
            !state.enhanced.enhancedHomeFeaturesEnabled -> "Standard Feed"
            state.enhanced.quietHomeModeEnabled -> "Quiet Mode"
            else -> buildList {
                if (state.enhanced.nuvioConciergeEnabled) add("Concierge")
                if (state.enhanced.releaseRadarHomeSignalsEnabled) add("Radar")
                if (state.enhanced.smartShelvesEnabled) add("Shelves")
            }.ifEmpty { listOf("Enhanced") }.joinToString(" \u00B7 ")
        }
        MewSettingsSection.Details -> {
            val header = if (state.enhanced.cinematicDetailHeaderEnabled) {
                "Cinematic (${state.enhanced.cinematicHeaderContentMode.name})"
            } else {
                "Classic Hero"
            }
            "$header \u00B7 ${state.details.episodeCardStyle.name} Episodes"
        }
        MewSettingsSection.Player ->
            "Subs: ${state.enhanced.subtitleSelectorStyle.name} \u00B7 Audio: ${state.enhanced.audioSelectorStyle.name}"
        MewSettingsSection.App -> buildList {
            add(if (state.enhanced.statusBarVisible) "Status Bar On" else "Immersive")
            if (state.liveTvNavigationEnabled) add("Live TV")
        }.joinToString(" \u00B7 ")
        else -> ""
    }
