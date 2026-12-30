package com.nuvio.app.features.details.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.heroStretchHeight
import com.nuvio.app.features.details.factor

/**
 * DH-03 Immersive: the artwork fills the first screen (minus a peek of the actions), copy sits low on it,
 * and the rest of the page rises over it as you scroll. The copy fades as the page covers it (draw phase).
 * Scope note: the two-detent sheet behaviour of the spec needs a list fling hook in the screen; this
 * variant ships the full-bleed stage with a scroll cue instead (reported to root).
 */
@Composable
internal fun MewDetailHeroImmersive(args: MewDetailHeroArgs) {
    val stageHeight = ((args.viewportHeight - 120.dp) * args.look.heroHeight.factor.coerceAtMost(1f))
        .coerceAtLeast(420.dp)
    val background = args.backgroundColor
    val onBackground = MaterialTheme.colorScheme.onBackground
    val facts = rememberMewHeroFacts(args)
    val fadePx = with(LocalDensity.current) { 240.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heroStretchHeight(stageHeight, args.stretchPx)
            .mewReportHeight(args.onHeightChanged)
            .graphicsLayer { clip = true },
    ) {
        MewHeroBackdrop(args = args, parallax = 0.55f)
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.30f),
                        0.25f to Color.Transparent,
                        0.55f to background.copy(alpha = 0.20f),
                        0.85f to background.copy(alpha = 0.85f),
                        1f to background,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = args.horizontalPadding)
                .padding(bottom = 8.dp)
                .widthIn(max = args.contentMaxWidth)
                .graphicsLayer {
                    alpha = 1f - (args.scrollOffsetPx() / fadePx).coerceIn(0f, 1f)
                },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MewHeroTitle(
                meta = args.meta,
                preferLogo = args.look.heroPreferLogo,
                color = onBackground,
                textStyle = if (args.isTablet) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displaySmall,
                maxLogoHeight = 96.dp,
                logoWidthFraction = 0.75f,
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
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = onBackground.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.CenterHorizontally).size(28.dp),
            )
        }
    }
}
