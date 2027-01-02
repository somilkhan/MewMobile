package com.nuvio.app.features.details.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.AppIconResource
import com.nuvio.app.core.ui.MewHapticsLevel
import com.nuvio.app.core.ui.MewSpringToken
import com.nuvio.app.core.ui.appIconPainter
import com.nuvio.app.core.ui.mewMotion
import com.nuvio.app.features.details.LocalMewDetailsRender
import com.nuvio.app.features.settings.MewDetailsHeroStyle
import androidx.compose.ui.unit.Dp
import com.nuvio.app.features.home.MewCardProgressIndex
import com.nuvio.app.features.watchprogress.WatchProgressRepository
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.details_action_start_from_beginning
import nuvio.composeapp.generated.resources.details_download_action
import nuvio.composeapp.generated.resources.details_via_cloudstream_provider
import nuvio.composeapp.generated.resources.hero_add_to_library
import nuvio.composeapp.generated.resources.mew_da_external
import nuvio.composeapp.generated.resources.mew_da_list
import nuvio.composeapp.generated.resources.mew_da_rate
import nuvio.composeapp.generated.resources.mew_da_restart
import nuvio.composeapp.generated.resources.mew_da_watched
import nuvio.composeapp.generated.resources.hero_mark_unwatched
import nuvio.composeapp.generated.resources.hero_mark_watched
import nuvio.composeapp.generated.resources.hero_remove_from_library
import nuvio.composeapp.generated.resources.playback_unavailable
import nuvio.composeapp.generated.resources.random_episode_title
import nuvio.composeapp.generated.resources.streams_open_external_player
import org.jetbrains.compose.resources.stringResource

/**
 * Premium surfaces: the action block used under every Mew details hero (Classic/Cinematic keep
 * upstream `DetailActions`). Hierarchy follows the design review brief:
 *  1. one full-width primary (Play / Resume, with a progress hairline when the title is started),
 *  2. at most four labelled secondary actions of equal weight,
 *  3. provenance ("via X · CloudStream") as a 60 % caption under the actions, never above Play.
 * Press feedback is a 0.97 scale on the press spring; reduced motion drops the scale.
 */

/** CloudStream provider name for the current details page; read only by Mew actions. */
internal val LocalMewDetailsProvenance = staticCompositionLocalOf<String?> { null }

/** Hook for `DetailActions`: renders the Mew block and returns true when a Mew hero is active. */
@Composable
internal fun MewDetailActionsSlot(
    metaId: String,
    playLabel: String,
    playEnabled: Boolean,
    isSaved: Boolean,
    isWatched: Boolean,
    shuffleEnabled: Boolean,
    onPlayClick: () -> Unit,
    onPlayLongClick: (() -> Unit)?,
    onShuffleClick: (() -> Unit)?,
    onWatchedClick: () -> Unit,
    onSaveClick: () -> Unit,
    onSaveLongClick: (() -> Unit)?,
    onDownloadClick: (() -> Unit)?,
    onPlayFromStartClick: (() -> Unit)?,
    onPlayExternallyClick: (() -> Unit)?,
    onRateClick: (() -> Unit)?,
): Boolean {
    if (LocalMewDetailsRender.current.hero == null) return false
    val haptics = LocalHapticFeedback.current
    val hapticsOn = mewMotion.variants.haptics != MewHapticsLevel.Off
    val secondary = buildList {
        add(
            MewAction(
                label = stringResource(Res.string.mew_da_list),
                a11y = stringResource(if (isSaved) Res.string.hero_remove_from_library else Res.string.hero_add_to_library),
                icon = if (isSaved) rememberVectorPainter(Icons.Rounded.Check) else libraryActionPainter(false),
                active = isSaved,
                onClick = {
                    // State change the user can't otherwise feel on a dark page: one light tick.
                    if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSaveClick()
                },
                onLongClick = onSaveLongClick,
            ),
        )
        add(
            MewAction(
                label = stringResource(Res.string.mew_da_watched),
                a11y = stringResource(if (isWatched) Res.string.hero_mark_unwatched else Res.string.hero_mark_watched),
                icon = rememberVectorPainter(if (isWatched) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff),
                active = isWatched,
                onClick = onWatchedClick,
            ),
        )
        onDownloadClick?.let { add(MewAction(stringResource(Res.string.details_download_action), icon = rememberVectorPainter(Icons.Rounded.Download), onClick = it)) }
        onPlayFromStartClick?.let { add(MewAction(stringResource(Res.string.mew_da_restart), a11y = stringResource(Res.string.details_action_start_from_beginning), icon = rememberVectorPainter(Icons.Rounded.Replay), onClick = it)) }
        onShuffleClick?.let { add(MewAction(stringResource(Res.string.random_episode_title), icon = rememberVectorPainter(Icons.Rounded.Shuffle), active = shuffleEnabled, onClick = it)) }
        onRateClick?.let { add(MewAction(stringResource(Res.string.mew_da_rate), icon = rememberVectorPainter(Icons.Rounded.StarOutline), onClick = it)) }
        onPlayExternallyClick?.let { add(MewAction(stringResource(Res.string.mew_da_external), a11y = stringResource(Res.string.streams_open_external_player), icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.OpenInNew), onClick = it)) }
    }.take(4)

    val progressState by remember { WatchProgressRepository.uiState }.collectAsState()
    val progress = MewCardProgressIndex.of(progressState.entries)[metaId]?.fraction

    val startAligned = LocalMewDetailsRender.current.hero == MewDetailsHeroStyle.Magazine
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
    val caps = mewDetailActionCaps(maxWidth)
    // widthIn before fillMaxWidth: the old fillMaxWidth().widthIn(max = 560) could not shrink below the
    // parent's min width, so Play ran ~1500px wide on tablet (review cycle 2, tablet/tm_series_magazine).
    Column(
        modifier = Modifier
            .align(if (startAligned) Alignment.TopStart else Alignment.TopCenter)
            .widthIn(max = caps.actions)
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp),
        horizontalAlignment = if (startAligned) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        Box(Modifier.widthIn(max = caps.play).fillMaxWidth()) {
            MewPrimaryPlay(
                label = if (playEnabled) playLabel else stringResource(Res.string.playback_unavailable),
                enabled = playEnabled,
                progress = progress,
                onClick = onPlayClick,
                onLongClick = onPlayLongClick,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            secondary.forEach { action -> MewSecondaryAction(action, Modifier.weight(1f)) }
        }
        LocalMewDetailsProvenance.current?.let { provider ->
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.details_via_cloudstream_provider, provider),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    }
    return true
}

/** Width caps for the Mew actions block: phone 560dp for both; ≥600dp Play 360dp and the actions 480dp. */
internal data class MewDetailActionCaps(val play: Dp, val actions: Dp)

internal fun mewDetailActionCaps(width: Dp): MewDetailActionCaps =
    if (width >= MewDetailsWideBreakpoint) MewDetailActionCaps(play = 360.dp, actions = 480.dp)
    else MewDetailActionCaps(play = 560.dp, actions = 560.dp)

private class MewAction(
    val label: String,
    /** Full TalkBack label (short visible labels keep four actions on one line at 360 dp). */
    val a11y: String = label,
    val icon: Painter,
    val active: Boolean = false,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MewPrimaryPlay(
    label: String,
    enabled: Boolean,
    progress: Float?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val motion = mewMotion
    val scale by animateFloatAsState(
        targetValue = if (pressed && !motion.isReduced) 0.97f else 1f,
        animationSpec = motion.spring(MewSpringToken.Press),
        label = "mew_play_press",
    )
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(if (enabled) Color.White else Color.White.copy(alpha = 0.38f))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(appIconPainter(AppIconResource.PlayerPlay), contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = Color.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (progress != null && progress > 0f) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .padding(bottom = 7.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.Black.copy(alpha = 0.14f)),
            ) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(Color.Black.copy(alpha = 0.72f)))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MewSecondaryAction(action: MewAction, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val motion = mewMotion
    val scale by animateFloatAsState(
        targetValue = if (pressed && !motion.isReduced) 0.94f else 1f,
        animationSpec = motion.spring(MewSpringToken.Press),
        label = "mew_action_press",
    )
    val onBg = MaterialTheme.colorScheme.onBackground
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = action.onClick,
                onLongClick = action.onLongClick,
            )
            .semantics(mergeDescendants = true) { contentDescription = action.a11y }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(action.icon, contentDescription = null, tint = onBg.copy(alpha = if (action.active) 1f else 0.88f), modifier = Modifier.size(22.dp))
        Text(
            action.label,
            style = MaterialTheme.typography.labelSmall,
            color = onBg.copy(alpha = if (action.active) 0.92f else 0.66f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
