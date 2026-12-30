package com.nuvio.app.features.home

// Mew Studio (home): skeleton pulse (Bingr: 1.8s ease-in-out, opacity 1 → 0.42 → 1, 65ms stagger,
// one shared clock, drawn in drawBehind) and the Home quick-action orb (back to top / shuffle).

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioPosterShape
import com.nuvio.app.core.ui.aspectRatio as nuvioAspectRatio
import com.nuvio.app.core.ui.cardWidth
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.rememberPosterCardStyleUiState
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_home_back_to_top
import nuvio.composeapp.generated.resources.mew_home_loading
import nuvio.composeapp.generated.resources.mew_home_shuffle
import org.jetbrains.compose.resources.stringResource

// ---------------------------------------------------------------- Skeleton

/** One frame clock for every skeleton on screen; null when static (reduced motion / Static style). */
@Composable
internal fun rememberMewSkeletonClock(animated: Boolean): State<Long>? {
    if (!animated) return null
    val clock = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (isActive) {
            withFrameMillis { now -> clock.longValue = now - start }
        }
    }
    return clock
}

/** Pulse fill, phase-shifted per card/element; the clock is read only while drawing. */
internal fun Modifier.mewSkeletonPulse(clock: State<Long>?, color: Color, index: Int, element: Int = 0): Modifier =
    drawBehind {
        val alpha = clock?.let { mewSkeletonPulseAlpha(it.value, mewSkeletonPhaseOffsetMs(index, element)) } ?: 1f
        drawRect(color.copy(alpha = color.alpha * alpha))
    }

/** Skeleton row sized like the real shelf so the swap doesn't jump. */
@Composable
internal fun MewHomeStudioSkeletonRow(
    style: MewHomeSkeletonStyle,
    sectionPadding: Dp,
    modifier: Modifier = Modifier,
    count: Int = 6,
) {
    if (style == MewHomeSkeletonStyle.Default) return
    val motion = currentMewHomeMotion()
    val clock = rememberMewSkeletonClock(animated = style == MewHomeSkeletonStyle.Pulse && !motion.reduced)
    val base = MaterialTheme.nuvio.colors.skeleton
    val posterStyle = rememberPosterCardStyleUiState()
    val shape = if (posterStyle.catalogLandscapeModeEnabled) NuvioPosterShape.Landscape else NuvioPosterShape.Poster
    val width = shape.cardWidth(posterStyle.widthDp)
    val label = stringResource(Res.string.mew_home_loading)
    Column(
        modifier.fillMaxWidth().semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.padding(horizontal = sectionPadding).width(140.dp).height(18.dp)
                .clip(RoundedCornerShape(6.dp)).mewSkeletonPulse(clock, base, 0),
        )
        Row(
            Modifier.padding(PaddingValues(horizontal = sectionPadding)),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(count) { index ->
                Column(Modifier.width(width), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(shape.nuvioAspectRatio)
                            .clip(RoundedCornerShape(posterStyle.cornerRadiusDp.dp))
                            .mewSkeletonPulse(clock, base, index, 0),
                    )
                    if (!posterStyle.hideLabelsEnabled) {
                        Box(
                            Modifier.fillMaxWidth(0.8f).height(12.dp).clip(RoundedCornerShape(4.dp))
                                .mewSkeletonPulse(clock, base, index, 1),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Quick-action orb

/**
 * Back-to-top orb (after ~1.5 viewports) or Shuffle (opens a random Home title). Placed by the
 * caller; 56dp, labelled, alpha-only show/hide.
 */
@Composable
internal fun MewHomeStudioFab(
    style: MewHomeFabStyle,
    listState: LazyListState,
    shuffleCandidates: () -> List<MetaPreview>,
    onPosterClick: ((MetaPreview) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (style == MewHomeFabStyle.None) return
    val density = LocalDensity.current
    val approxItemPx = with(density) { 260.dp.roundToPx() }
    val visible by remember(listState) {
        derivedStateOf {
            mewBackToTopVisible(
                firstVisibleIndex = listState.firstVisibleItemIndex,
                firstVisibleOffsetPx = listState.firstVisibleItemScrollOffset,
                viewportPx = listState.layoutInfo.viewportSize.height,
                approxItemPx = approxItemPx,
            )
        }
    }
    val motion = currentMewHomeMotion()
    val shown by animateFloatAsState(
        targetValue = if (visible || style == MewHomeFabStyle.Shuffle) 1f else 0f,
        animationSpec = motion.tween(MewHomeDurations.Standard),
        label = "mewHomeFab",
    )
    if (shown <= 0.01f) return
    val scope = rememberCoroutineScope()
    val tokens = MaterialTheme.nuvio
    val label = stringResource(if (style == MewHomeFabStyle.Shuffle) Res.string.mew_home_shuffle else Res.string.mew_home_back_to_top)
    Box(
        modifier
            .size(56.dp)
            .graphicsLayer {
                alpha = shown
                val s = MewHomeMotionValues.EnterScale + (1f - MewHomeMotionValues.EnterScale) * shown
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(tokens.colors.surfaceElevated.copy(alpha = 0.94f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
            .clickable(role = Role.Button) {
                when (style) {
                    MewHomeFabStyle.BackToTop -> scope.launch {
                        if (listState.firstVisibleItemIndex > 4) listState.scrollToItem(4)
                        if (motion.reduced) listState.scrollToItem(0) else listState.animateScrollToItem(0)
                    }
                    MewHomeFabStyle.Shuffle -> shuffleCandidates().randomOrNull()?.let { onPosterClick?.invoke(it) }
                    MewHomeFabStyle.None -> Unit
                }
            }
            .semantics { contentDescription = label },
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Icon(
            imageVector = if (style == MewHomeFabStyle.Shuffle) Icons.Rounded.Shuffle else Icons.Rounded.KeyboardArrowUp,
            contentDescription = null,
            tint = tokens.colors.textPrimary,
        )
    }
}
