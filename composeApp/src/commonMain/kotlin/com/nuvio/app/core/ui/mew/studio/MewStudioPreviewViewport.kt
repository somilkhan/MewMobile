package com.nuvio.app.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Renders real screen composables inside a fixed virtual viewport ([virtualWidth] × [virtualHeight]) scaled
 * down to fit the pinned Studio preview, so a full-height hero or a nav pill keeps its true proportions.
 * [anchor] picks which edge of the virtual screen stays visible when the aspect ratios differ.
 */
@Composable
internal fun MewStudioPreviewViewport(
    modifier: Modifier = Modifier,
    virtualWidth: Dp = 360.dp,
    virtualHeight: Dp = 640.dp,
    anchor: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        // Fill the width; the height is cropped at the [anchor] edge.
        val scale = (maxWidth / virtualWidth).coerceIn(0.1f, 1f)
        val originY = when (anchor) {
            Alignment.BottomCenter, Alignment.BottomStart, Alignment.BottomEnd -> 1f
            Alignment.Center, Alignment.CenterStart, Alignment.CenterEnd -> 0.5f
            else -> 0f
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .wrapContentSize(align = anchor, unbounded = true)
                .requiredSize(virtualWidth, virtualHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, originY)
                },
            content = content,
        )
    }
}
