package com.nuvio.app.features.details.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.heroStretchHeight
import com.nuvio.app.features.details.factor

/**
 * DH-04 Compact banner: a short 16:9 strip under the status bar and the text title on the page colour
 * below it, so the actions are reachable without scrolling. Metadata stays in the overview section.
 */
@Composable
internal fun MewDetailHeroCompact(args: MewDetailHeroArgs) {
    val background = args.backgroundColor
    val chromeTop = mewHeroChromeTop()
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .mewReportHeight(args.onHeightChanged),
    ) {
        val bandHeight = ((maxWidth * 0.5f).coerceIn(180.dp, 320.dp) + chromeTop * 0.5f) * args.look.heroHeight.factor
        Column(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heroStretchHeight(bandHeight, args.stretchPx)
                    .graphicsLayer { clip = true },
            ) {
                MewHeroBackdrop(args = args, parallax = 0.3f)
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.35f),
                                0.4f to Color.Transparent,
                                1f to background.copy(alpha = 0.92f),
                            ),
                        ),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = args.horizontalPadding)
                    .padding(top = 12.dp, bottom = 14.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = args.contentMaxWidth),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MewHeroTitle(
                        meta = args.meta,
                        preferLogo = args.look.heroPreferLogo,
                        color = MaterialTheme.colorScheme.onBackground,
                        textStyle = MaterialTheme.typography.headlineSmall,
                        maxLogoHeight = 52.dp,
                        logoWidthFraction = 0.6f,
                    )
                    if (args.look.heroShowGenres) {
                        MewGenreLine(rememberMewHeroFacts(args).genres, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
