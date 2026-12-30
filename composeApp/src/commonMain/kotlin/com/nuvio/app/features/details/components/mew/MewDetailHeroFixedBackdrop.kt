package com.nuvio.app.features.details.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.rememberArtworkBackdrop
import com.nuvio.app.features.details.MewDetailsLook
import com.nuvio.app.features.details.factor

/*
 * DH-07 Fixed backdrop (Bingr). A Mew LAYOUT, not a background mode: the backdrop is drawn once behind the
 * list and never scrolls; the hero list item is transparent and only carries the copy. While the page
 * scrolls a dim layer fades 0 → 70 % over 400 dp (graphicsLayer alpha, draw phase only).
 *
 * Frosted lower 66 %: uses the app's pre-blurred 320 px artwork bitmap (`rememberArtworkBackdrop`, blurred
 * once on a background thread and cached) masked by a gradient — no live RenderEffect, so it costs nothing
 * per frame and also works below API 31. Lite / Reduce transparency → plain 3-stop gradient instead.
 */

/** How the lower half is rendered (MewBlurPolicyTest). */
internal enum class MewFrostedHalfMode { Frosted, Gradient }

internal fun mewFrostedHalfMode(look: MewDetailsLook): MewFrostedHalfMode =
    if (look.liteEffects || look.reduceTransparency) MewFrostedHalfMode.Gradient else MewFrostedHalfMode.Frosted

/** Dim alpha for a scroll offset; 0 at rest, 0.7 after [rampPx]. */
internal fun mewFixedBackdropDim(scrollPx: Float, rampPx: Float): Float =
    if (rampPx <= 0f) 0.7f else (scrollPx / rampPx).coerceIn(0f, 1f) * 0.7f

/** Backdrop height for the layer and the transparent hero item. */
internal fun mewFixedBackdropHeight(viewportHeight: Dp, factor: Float): Dp =
    (viewportHeight * 0.72f * factor).coerceIn(360.dp, 900.dp)

/** Non-scrolling layer, composed BEHIND the details list by the screen hook. */
@Composable
internal fun MewFixedBackdropLayer(args: MewDetailHeroArgs) {
    val height = mewFixedBackdropHeight(args.viewportHeight, args.look.heroHeight.factor)
    val background = args.backgroundColor
    val imageUrl = args.meta.background ?: args.meta.poster
    val mode = mewFrostedHalfMode(args.look)
    val frosted = rememberArtworkBackdrop(imageUrl, enabled = mode == MewFrostedHalfMode.Frosted)
    val rampPx = with(LocalDensity.current) { 400.dp.toPx() }

    Box(
        Modifier
            .fillMaxSize()
            .background(background),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height),
        ) {
            MewHeroBackdrop(args = args, parallax = 0f)
            if (mode == MewFrostedHalfMode.Frosted && frosted != null) {
                Image(
                    bitmap = frosted,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.30f to Color.Transparent,
                                    0.46f to Color.Black,
                                    1f to Color.Black,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.28f),
                            0.22f to Color.Transparent,
                            0.40f to background.copy(alpha = 0.10f),
                            0.70f to background.copy(alpha = 0.45f),
                            1f to background,
                        ),
                    ),
            )
        }
        // Scroll dim: one full-screen layer whose alpha is read in the draw phase.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = mewFixedBackdropDim(args.scrollOffsetPx(), rampPx) }
                .background(background),
        )
    }
}

/** Transparent hero item: copy pinned bottom-start of the fixed backdrop. */
@Composable
internal fun MewDetailHeroFixedBackdrop(args: MewDetailHeroArgs) {
    val height = mewFixedBackdropHeight(args.viewportHeight, args.look.heroHeight.factor)
    val facts = rememberMewHeroFacts(args)
    val onBackground = MaterialTheme.colorScheme.onBackground
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .mewReportHeight(args.onHeightChanged)
            .then(
                if (args.trailerSourceUrl != null) {
                    Modifier.clickable(
                        enabled = args.trailerReady,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = args.onTrailerMuteToggle,
                    )
                } else {
                    Modifier
                },
            )
            .padding(horizontal = args.horizontalPadding)
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = args.contentMaxWidth),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MewHeroTitle(
                meta = args.meta,
                preferLogo = args.look.heroPreferLogo,
                color = onBackground,
                textStyle = if (args.isTablet) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineLarge,
                maxLogoHeight = 72.dp,
                logoWidthFraction = 0.7f,
            )
            MewMetaLine(
                style = args.look.heroMetaStyle(),
                facts = facts.copy(genres = emptyList()),
                look = args.look,
                contentColor = onBackground,
            )
            if (args.look.heroShowGenres) {
                MewGenreLine(facts.genres, onBackground.copy(alpha = 0.78f))
            }
        }
    }
}
