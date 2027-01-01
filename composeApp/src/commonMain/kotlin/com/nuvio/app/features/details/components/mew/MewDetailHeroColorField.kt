package com.nuvio.app.features.details.components

import com.nuvio.app.core.ui.mewPreviewImageModel
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.rememberArtworkDominantColor
import com.nuvio.app.features.details.factor

/**
 * DH-08 Color field: no backdrop image. The page top is a gradient of the artwork's dominant colour
 * (`rememberArtworkDominantColor`) fading into the page background, with a small poster, the title and
 * metadata on it. Copy colour is picked for ≥4.5:1 against the field (light or dark text).
 */
@Composable
internal fun MewDetailHeroColorField(args: MewDetailHeroArgs) {
    val background = args.backgroundColor
    val source = args.meta.poster ?: args.meta.background
    val dominant = rememberArtworkDominantColor(source, enabled = true)
    val fieldTarget = dominant?.let { mewColorFieldTone(it, background) } ?: MaterialTheme.colorScheme.surfaceVariant
    val field by animateColorAsState(
        targetValue = fieldTarget,
        animationSpec = tween(if (args.look.reducedMotion) 0 else 320),
        label = "mew_color_field",
    )
    val content = mewReadableOn(field)
    val facts = rememberMewHeroFacts(args)

    Column(Modifier.fillMaxWidth().mewReportHeight(args.onHeightChanged)) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(field, lerp(field, background, 0.18f))))
            .padding(top = mewHeroChromeTop() + 8.dp)
            .padding(horizontal = args.horizontalPadding)
            .padding(bottom = 20.dp * args.look.heroHeight.factor),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = args.contentMaxWidth),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            val poster = args.meta.poster
            if (!poster.isNullOrBlank()) {
                AsyncImage(
                    model = mewPreviewImageModel(poster),
                    contentDescription = null,
                    modifier = Modifier
                        .width(if (args.isTablet) 132.dp else 104.dp)
                        .aspectRatio(2f / 3f)
                        .then(args.posterModifier)
                        .clip(RoundedCornerShape(12.dp))
                        .background(content.copy(alpha = 0.12f)),
                    contentScale = ContentScale.Crop,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MewHeroTitle(
                    meta = args.meta,
                    // A logo's own colours aren't guaranteed to read on the field; text keeps contrast.
                    preferLogo = false,
                    color = content,
                    textStyle = if (args.isTablet) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineSmall,
                )
                MewMetaLine(
                    style = args.look.heroMetaStyle(),
                    facts = facts.copy(genres = emptyList()),
                    look = args.look,
                    contentColor = content,
                )
                if (args.look.heroShowGenres) {
                    MewGenreLine(facts.genres, content.copy(alpha = 0.8f))
                }
            }
        }
    }
    // Soft hand-off from the field to the page; no copy sits on this band.
    Box(
        Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(Brush.verticalGradient(listOf(lerp(field, background, 0.18f), background))),
    )
    }
}

/** Dominant colour toned toward the page background so the field is rich but never neon. */
internal fun mewColorFieldTone(dominant: Color, background: Color): Color =
    lerp(dominant, background, 0.35f).copy(alpha = 1f)
