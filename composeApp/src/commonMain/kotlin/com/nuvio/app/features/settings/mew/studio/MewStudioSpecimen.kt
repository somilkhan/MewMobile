package com.nuvio.app.features.settings

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.MewSkeletonStyle
import com.nuvio.app.core.ui.applyTo
import com.nuvio.app.core.ui.heroScrimBrush
import com.nuvio.app.core.ui.mewFilmGrain
import com.nuvio.app.core.ui.mewVignette
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.scale
import com.nuvio.app.core.ui.transformText
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_studio_page_typography_desc
import nuvio.composeapp.generated.resources.mew_studio_title
import org.jetbrains.compose.resources.stringResource

/**
 * Preview for the global categories (Typography, Effects, Comfort, Motion): a hero silhouette with the
 * Studio title and a row of card silhouettes, styled by the resolved knobs. Only real UI strings and skeleton
 * shapes, no invented titles (brief: no mock data).
 */
@Composable
internal fun MewStudioSpecimen(resolved: MewStudioResolved, headerText: String, modifier: Modifier = Modifier) {
    val tokens = MaterialTheme.nuvio
    val type = resolved.type
    val effects = resolved.effects
    val autoScrim = Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f))
    val scrim = resolved.heroScrimBrush(auto = autoScrim)
    val spacing = type.density.scale(12.dp)
    val pulse = skeletonAlpha(resolved)
    Column(
        modifier = modifier.background(tokens.colors.background).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(tokens.colors.accent.copy(alpha = 0.55f), tokens.colors.surfaceElevated),
                    ),
                )
                .mewFilmGrain(effects.filmGrain)
                .mewVignette(effects.vignette),
        ) {
            if (scrim != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            if (resolved.comfort.reduceTransparency) {
                                Brush.verticalGradient(0.6f to Color.Transparent, 0.6f to tokens.colors.surface)
                            } else {
                                scrim
                            },
                        ),
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text(
                    text = type.displayFace.transformText(stringResource(Res.string.mew_studio_title)),
                    style = type.displayFace.applyTo(MaterialTheme.typography.headlineSmall),
                    color = Color.White,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(Res.string.mew_studio_page_typography_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = type.overviewLines.count,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = type.headerCase.transformText(headerText),
            style = type.headerCase.applyTo(MaterialTheme.typography.titleSmall),
            color = tokens.colors.textPrimary,
            maxLines = 1,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(type.density.scale(8.dp))) {
            repeat(4) { index ->
                val edge = effects.rowEdgeFade && (index == 0 || index == 3)
                Box(
                    Modifier
                        .weight(1f)
                        .height(64.dp)
                        .graphicsLayer { alpha = (if (edge) 0.45f else 1f) * pulse() }
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.colors.surface),
                )
            }
        }
    }
}

/** Skeleton alpha following M10 (Classic = static in the preview), driven in the draw phase. */
@Composable
private fun skeletonAlpha(resolved: MewStudioResolved): () -> Float {
    val style = resolved.motion.variants.skeleton
    if (style == MewSkeletonStyle.Classic || style == MewSkeletonStyle.Static || resolved.motion.isReduced) {
        return { 1f }
    }
    val transition = rememberInfiniteTransition(label = "mewSpecimenSkeleton")
    val value by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "mewSpecimenSkeletonAlpha",
    )
    return { value }
}
