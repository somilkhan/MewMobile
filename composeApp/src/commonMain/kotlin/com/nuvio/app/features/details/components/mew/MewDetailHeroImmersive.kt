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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.heroStretchHeight
import com.nuvio.app.features.details.factor

/**
 * DH-03 Immersive: the artwork fills the first screen (minus a peek of the actions), copy sits low on it,
 * and the rest of the page rises over it as you scroll. The copy fades as the page covers it (draw phase).
 * Scope note: the two-detent sheet behaviour of the spec needs a list fling hook in the screen; this
 * variant ships the full-bleed stage with a scroll cue instead (reported to root).
 */
/**
 * Review cycle 1: the stage leaves exactly the Play button (56dp), the action row (64dp) and their 16dp gaps
 * plus the navigation inset visible on first paint: `viewport − (56 + 16 + 64 + 16) − nav inset`, never below
 * 280dp. The Hero height knob can only shrink it (factor capped at 1).
 */
internal fun mewImmersiveStageHeight(viewport: Dp, navInset: Dp, factor: Float): Dp =
    ((viewport - MewImmersiveReserve - navInset) * factor.coerceIn(0f, 1f)).coerceAtLeast(MewImmersiveMinStage)

internal val MewImmersiveReserve: Dp = 56.dp + 16.dp + 64.dp + 16.dp
internal val MewImmersiveMinStage: Dp = 280.dp

@Composable
internal fun MewDetailHeroImmersive(args: MewDetailHeroArgs) {
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val stageHeight = mewImmersiveStageHeight(args.viewportHeight, navInset, args.look.heroHeight.factor)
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
                // Scroll chevron sits 12dp above the Play button that follows the stage.
                .padding(bottom = 12.dp)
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
                modifier = Modifier.align(Alignment.CenterHorizontally).size(24.dp),
            )
        }
    }
}
