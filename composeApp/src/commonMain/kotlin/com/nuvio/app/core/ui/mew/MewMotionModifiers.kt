package com.nuvio.app.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider

// Shared consumers of the MO-04 card press and MO-05 carousel snap motion variants. Classic returns the
// receiver / null so default users keep today's exact code path.

/** Press feedback for poster cards (MO-04). Observes presses on the Initial pass; never consumes them. */
internal fun Modifier.mewCardPress(cornerRadius: Dp = 12.dp): Modifier = composed {
    val motion = mewMotion
    val style = motion.variants.cardPress
    if (style == MewCardPress.Classic || motion.isOff) return@composed this
    var pressed by remember { mutableStateOf(false) }
    val t by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = motion.spring(MewSpringToken.Press),
        label = "mewCardPress",
    )
    // Reduced motion keeps the non-spatial cues (dim / ring) and drops scale and tilt.
    val spatial = !motion.isReduced
    val accent = androidx.compose.material3.MaterialTheme.nuvio.colors.accent
    this
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                waitForUpOrCancellation(PointerEventPass.Initial)
                pressed = false
            }
        }
        .graphicsLayer {
            when (style) {
                MewCardPress.Sink -> if (spatial) {
                    scaleX = 1f - 0.05f * t; scaleY = scaleX
                }
                MewCardPress.Lift -> if (spatial) {
                    scaleX = 1f + 0.04f * t; scaleY = scaleX
                    translationY = -4.dp.toPx() * t
                    shadowElevation = 10.dp.toPx() * t
                }
                MewCardPress.Tilt -> if (spatial) {
                    rotationX = 6f * t
                    scaleX = 1f - 0.02f * t; scaleY = scaleX
                    cameraDistance = 12f * density
                }
                else -> Unit
            }
        }
        .drawWithContent {
            drawContent()
            when (style) {
                MewCardPress.Dim -> drawRect(Color.Black.copy(alpha = 0.28f * t))
                MewCardPress.GlowRing -> if (t > 0f) {
                    val w = 2.dp.toPx()
                    drawRoundRect(
                        color = accent.copy(alpha = t),
                        topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                        cornerRadius = CornerRadius(cornerRadius.toPx()),
                        style = Stroke(w),
                    )
                }
                else -> Unit
            }
        }
}

/**
 * Fling behaviour for horizontal Home rows (MO-05). Null = Classic (the LazyRow default fling).
 * Reduced motion keeps the snap target but the snap animation is the scheme's damped spring.
 */
@Composable
internal fun rememberMewCarouselFling(state: LazyListState): FlingBehavior? {
    val snap = mewMotion.variants.carousel
    if (snap == MewCarouselSnap.Classic) return null
    val position = when (snap) {
        MewCarouselSnap.CenterPeek -> SnapPosition.Center
        else -> SnapPosition.Start
    }
    val provider = remember(state, snap) { SnapLayoutInfoProvider(state, position) }
    return when (snap) {
        MewCarouselSnap.MomentumProjected -> rememberSnapFlingBehavior(remember(provider) { MewMomentumSnapProvider(provider) })
        MewCarouselSnap.Paged -> rememberSnapFlingBehavior(remember(provider) { MewPagedSnapProvider(provider) })
        else -> rememberSnapFlingBehavior(provider)
    }
}

/** Paged: at most one card per fling, like flicking a page. */
private class MewPagedSnapProvider(private val base: SnapLayoutInfoProvider) : SnapLayoutInfoProvider by base {
    override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float = 0f
}

/** Momentum: travel the full projected decay distance, then settle on the nearest card. */
private class MewMomentumSnapProvider(private val base: SnapLayoutInfoProvider) : SnapLayoutInfoProvider by base {
    override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float = decayOffset
}
