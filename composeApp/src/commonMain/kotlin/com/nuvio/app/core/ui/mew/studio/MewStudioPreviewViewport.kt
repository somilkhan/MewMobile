package com.nuvio.app.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * True while composing inside a Studio preview (pinned page preview, picker tiles, hub thumbnails).
 *
 * Preview renderers read it to stay deterministic: no image crossfade, no entrance animations, no pager
 * auto-advance, no video, no haptics. Real screens never see `true`.
 */
internal val LocalMewStudioPreview = staticCompositionLocalOf { false }

/** How a fixed virtual screen is mapped into the preview box. */
internal enum class MewPreviewFit {
    /** Whole virtual screen visible, true aspect ratio, centred (letterboxed). Default: no cropping, no jumps. */
    Contain,

    /** Fill the width; the height is cropped at the anchor edge. */
    FillWidth,
}

/**
 * Renders real screen composables inside a fixed virtual viewport ([virtualWidth] × [virtualHeight]) and
 * scales it into the available box, so a full-height hero or a nav pill keeps its true proportions.
 *
 * The content is always measured at the virtual size (never at the box size), so resizing the preview,
 * opening compare or rotating the device only changes a draw-time scale: no relayout of the content, no
 * layout jumps, no flicker. Touches and accessibility of the content are disabled; the caller describes it.
 */
@Composable
internal fun MewStudioPreviewViewport(
    modifier: Modifier = Modifier,
    virtualWidth: Dp = 360.dp,
    virtualHeight: Dp = 640.dp,
    anchor: Alignment = Alignment.TopCenter,
    fit: MewPreviewFit = MewPreviewFit.Contain,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val widthScale = if (maxWidth == Dp.Infinity) 1f else maxWidth / virtualWidth
        val heightScale = if (maxHeight == Dp.Infinity) widthScale else maxHeight / virtualHeight
        val scale = when (fit) {
            MewPreviewFit.Contain -> minOf(widthScale, heightScale)
            MewPreviewFit.FillWidth -> widthScale
        }.coerceIn(0.05f, 1f)
        val align = if (fit == MewPreviewFit.Contain) Alignment.Center else anchor
        val originY = when (align) {
            Alignment.BottomCenter, Alignment.BottomStart, Alignment.BottomEnd -> 1f
            Alignment.TopCenter, Alignment.TopStart, Alignment.TopEnd -> 0f
            else -> 0.5f
        }
        // Render budget: children bound their image requests to what this viewport shows on screen.
        val cumulative = LocalMewStudioPreviewScale.current * scale
        val density = LocalDensity.current
        val bound = with(density) { mewPreviewBound(virtualWidth.toPx(), virtualHeight.toPx(), cumulative) }
        CompositionLocalProvider(
            LocalMewStudioPreview provides true,
            LocalMewStudioPreviewScale provides cumulative,
            LocalMewStudioPreviewBound provides bound,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .wrapContentSize(align = align, unbounded = true)
                    .requiredSize(virtualWidth, virtualHeight)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0.5f, originY)
                    }
                    .clearAndSetSemantics { },
                content = content,
            )
        }
        // Swallows touches so preview content never reacts (pagers, buttons, long-press menus).
        Box(Modifier.matchParentSize().mewSwallowTouches())
    }
}

/**
 * Makes this (top-most) box the pointer hit target so the scaled preview content beneath it never receives
 * touches. Events are observed, not consumed, so a surrounding `selectable` / scroll container still works.
 */
internal fun Modifier.mewSwallowTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent()
        }
    }
}
