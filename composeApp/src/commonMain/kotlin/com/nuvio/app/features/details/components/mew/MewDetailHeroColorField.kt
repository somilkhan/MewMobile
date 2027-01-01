package com.nuvio.app.features.details.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.nuvio.app.core.ui.rememberArtworkDominantColor

/**
 * Colour field band: the poster's dominant colour, toned toward the page, fading into the background.
 *
 * Design review cycle 1 removed DH-08 "Color field" as a separate hero (it had Poster split's exact layout
 * with a flat tint instead of the backdrop). Stored `color_field` renders as Poster split, and this tint is
 * Poster split's band whenever the title has no backdrop (see [MewDetailHeroPosterSplit]).
 */
@Composable
internal fun BoxScope.MewColorFieldBand(args: MewDetailHeroArgs) {
    val background = args.backgroundColor
    val dominant = rememberArtworkDominantColor(args.meta.poster, enabled = true)
    val fieldTarget = dominant?.let { mewColorFieldTone(it, background) } ?: MaterialTheme.colorScheme.surfaceVariant
    val field by animateColorAsState(
        targetValue = fieldTarget,
        animationSpec = tween(if (args.look.reducedMotion) 0 else 320),
        label = "mew_color_field",
    )
    Box(
        Modifier
            .matchParentSize()
            .background(Brush.verticalGradient(0f to field, 0.6f to lerp(field, background, 0.35f), 1f to background)),
    )
}

/** Dominant colour toned toward the page background so the field is rich but never neon. */
internal fun mewColorFieldTone(dominant: Color, background: Color): Color =
    lerp(dominant, background, 0.35f).copy(alpha = 1f)
