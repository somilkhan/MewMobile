package com.nuvio.app.features.home

// Mew Studio (home): skeleton motion (MO-10 Pulse / Wave / Glint / Static, one shared clock, drawn in
// drawBehind) with the HX-02 tint, and the Home quick button (FB-01 back to top / FB-02 shuffle pick).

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.MewSkeletonStyle
import com.nuvio.app.core.ui.NuvioPosterShape
import com.nuvio.app.features.settings.MewQuickButtonStyle
import com.nuvio.app.features.settings.MewSkeletonTint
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

/**
 * Skeleton fill for MO-10: Pulse (phase-shifted alpha), Wave (soft band sweeping left to right),
 * Glint (short bright streak, then rest), Static/Reduced (flat). The clock is read only while drawing.
 */
internal fun Modifier.mewSkeletonFill(
    clock: State<Long>?,
    style: MewSkeletonStyle,
    color: Color,
    highlight: Color,
    index: Int,
    element: Int = 0,
): Modifier = drawBehind {
    val t = clock?.value
    if (t == null) {
        drawRect(color)
        return@drawBehind
    }
    val phase = mewSkeletonPhaseOffsetMs(index, element)
    when (style) {
        MewSkeletonStyle.Pulse -> drawRect(color.copy(alpha = color.alpha * mewSkeletonPulseAlpha(t, phase)))
        MewSkeletonStyle.Wave, MewSkeletonStyle.Glint -> {
            drawRect(color)
            val glint = style == MewSkeletonStyle.Glint
            val sweep = mewSkeletonSweep(t + phase, if (glint) 2400 else MEW_SKELETON_PULSE_CYCLE_MS, if (glint) 0.35f else 1f)
            if (sweep >= 0f) {
                val band = size.width * if (glint) 0.25f else 0.6f
                val x = -band + (size.width + band * 2) * sweep
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, highlight.copy(alpha = if (glint) 0.55f else 0.28f), Color.Transparent),
                        startX = x - band,
                        endX = x + band,
                    ),
                )
            }
        }
        else -> drawRect(color)
    }
}

/**
 * Hook target for upstream HomeSkeletonRow. Returns false (render upstream) when the skeleton motion
 * (MO-10) and the skeleton tint (HX-02) are both Classic.
 */
@Composable
internal fun MewHomeStudioSkeletonRow(modifier: Modifier = Modifier, horizontalPadding: Dp = 0.dp, count: Int = 4): Boolean {
    val studio = LocalMewStudio.current
    val motion = studio.motion
    val style = motion.variants.skeleton
    val tinted = studio.home.skeletonTint == MewSkeletonTint.Tinted
    if (style == MewSkeletonStyle.Classic && !tinted) return false
    val animated = style != MewSkeletonStyle.Static && style != MewSkeletonStyle.Classic && !motion.reduced
    val clock = rememberMewSkeletonClock(animated = animated)
    val tokens = MaterialTheme.nuvio
    val base = if (tinted) lerp(tokens.colors.skeleton, tokens.colors.accent, 0.18f) else tokens.colors.skeleton
    val highlight = Color.White
    val drawStyle = if (style == MewSkeletonStyle.Classic) MewSkeletonStyle.Static else style
    val posterStyle = rememberPosterCardStyleUiState()
    val shape = if (posterStyle.catalogLandscapeModeEnabled) NuvioPosterShape.Landscape else NuvioPosterShape.Poster
    val width = shape.cardWidth(posterStyle.widthDp)
    val label = stringResource(Res.string.mew_home_loading)
    Column(
        modifier.fillMaxWidth().semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.padding(horizontal = horizontalPadding).width(140.dp).height(18.dp)
                .clip(RoundedCornerShape(6.dp)).mewSkeletonFill(clock, drawStyle, base, highlight, 0),
        )
        Row(
            Modifier.padding(PaddingValues(horizontal = horizontalPadding)),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(count) { index ->
                Box(
                    Modifier.width(width).aspectRatio(shape.nuvioAspectRatio)
                        .clip(RoundedCornerShape(posterStyle.cornerRadiusDp.dp))
                        .mewSkeletonFill(clock, drawStyle, base, highlight, index, 1),
                )
            }
        }
    }
    return true
}

// ---------------------------------------------------------------- Quick button

/** Quick-button styles with a real implementation (Search shortcut / Edge tab are not offered). */
internal val MEW_STUDIO_QUICK_BUTTONS = listOf(MewQuickButtonStyle.BackToTop, MewQuickButtonStyle.ShufflePick)

/**
 * Back-to-top orb (after ~1.5 viewports) or Shuffle (opens a random Home title). Placed by the
 * caller; 56dp, labelled, alpha-only show/hide.
 */
@Composable
internal fun MewHomeStudioFab(
    listState: LazyListState,
    shuffleCandidates: () -> List<MetaPreview>,
    onPosterClick: ((MetaPreview) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val style = LocalMewStudio.current.home.quickButton
    if (style !in MEW_STUDIO_QUICK_BUTTONS) return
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
        targetValue = if (visible || style == MewQuickButtonStyle.ShufflePick) 1f else 0f,
        animationSpec = motion.tweenMs(220),
        label = "mewHomeFab",
    )
    if (shown <= 0.01f) return
    val scope = rememberCoroutineScope()
    val tokens = MaterialTheme.nuvio
    val label = stringResource(if (style == MewQuickButtonStyle.ShufflePick) Res.string.mew_home_shuffle else Res.string.mew_home_back_to_top)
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
                    MewQuickButtonStyle.BackToTop -> scope.launch {
                        if (listState.firstVisibleItemIndex > 4) listState.scrollToItem(4)
                        if (motion.reduced) listState.scrollToItem(0) else listState.animateScrollToItem(0)
                    }
                    MewQuickButtonStyle.ShufflePick -> shuffleCandidates().randomOrNull()?.let { onPosterClick?.invoke(it) }
                    else -> Unit
                }
            }
            .semantics { contentDescription = label },
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Icon(
            imageVector = if (style == MewQuickButtonStyle.ShufflePick) Icons.Rounded.Shuffle else Icons.Rounded.KeyboardArrowUp,
            contentDescription = null,
            tint = tokens.colors.textPrimary,
        )
    }
}
