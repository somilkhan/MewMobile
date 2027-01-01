package com.nuvio.app.features.details.components

import com.nuvio.app.core.ui.mewPreviewImageModel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.heroStretchHeight
import com.nuvio.app.features.details.factor

/**
 * DH-02 Poster split: a short backdrop band, the 2:3 poster lifted over its lower edge on the start side,
 * and the title + metadata beside it. The poster is the M7 Poster-morph target ([MewDetailHeroArgs.posterModifier]).
 * Without a backdrop the band is the poster's colour field ([MewColorFieldBand]); stored `color_field` lands here.
 */
@Composable
internal fun MewDetailHeroPosterSplit(args: MewDetailHeroArgs) {
    val bandHeight = (if (args.isTablet) 340.dp else 260.dp) * args.look.heroHeight.factor
    val posterWidth = if (args.isTablet) 150.dp else 112.dp
    val overlap = posterWidth * 0.62f
    val background = args.backgroundColor
    val onBackground = MaterialTheme.colorScheme.onBackground
    val facts = rememberMewHeroFacts(args)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .mewReportHeight(args.onHeightChanged),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heroStretchHeight(bandHeight, args.stretchPx)
                .graphicsLayer { clip = true },
        ) {
            val backdrop = args.meta.background?.takeIf(String::isNotBlank)
            if (backdrop != null) {
                MewHeroBackdrop(args = args, parallax = 0.4f, imageUrl = backdrop)
            } else {
                // No backdrop: the poster's colour field (formerly the separate Color field hero).
                MewColorFieldBand(args)
            }
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.34f),
                            0.32f to Color.Transparent,
                            0.55f to background.copy(alpha = 0.25f),
                            0.82f to background.copy(alpha = 0.82f),
                            1f to background,
                        ),
                    ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = args.horizontalPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = args.contentMaxWidth)
                    .layout { measurable, constraints ->
                        // Lift the whole row so the poster overlaps the band without leaving a gap below.
                        val placeable = measurable.measure(constraints)
                        val lift = overlap.roundToPx().coerceAtMost(placeable.height)
                        layout(placeable.width, placeable.height - lift) { placeable.place(0, -lift) }
                    },
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                val poster = args.meta.poster
                if (!poster.isNullOrBlank()) {
                    AsyncImage(
                        model = mewPreviewImageModel(poster),
                        contentDescription = null,
                        modifier = Modifier
                            .width(posterWidth)
                            .aspectRatio(2f / 3f)
                            .then(args.posterModifier)
                            // No shadow on dark: a 1 px 8 % hairline separates poster from band instead.
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentScale = ContentScale.Crop,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Review cycle 1: title 24sp SemiBold beside the poster, facts row 13sp.
                    MewHeroTitle(
                        meta = args.meta,
                        preferLogo = args.look.heroPreferLogo,
                        color = onBackground,
                        textStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
                        fontWeight = FontWeight.SemiBold,
                        maxLogoHeight = 56.dp,
                        logoWidthFraction = 0.9f,
                    )
                    MewMetaLine(
                        style = args.look.heroMetaStyle(),
                        facts = facts.copy(genres = emptyList()),
                        look = args.look,
                        contentColor = onBackground,
                        fontSize = 13.sp,
                    )
                    if (args.look.heroShowGenres) {
                        MewGenreLine(facts.genres, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
