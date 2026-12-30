package com.nuvio.app.features.home

// Mew Studio (home): opt-in poster/landscape card styles for Home rows. The upstream
// HomePosterCard early-returns into [MewHomeStudioPosterCard] only when Home provides a
// non-Default style through [LocalMewHomeCardStyle] (other screens never see it).
// Compat (IA §5.6): upstream landscape mode and "hide labels" are honoured by every style.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import com.nuvio.app.core.format.extractReleaseYearForDisplay
import com.nuvio.app.core.ui.NuvioPosterShape
import com.nuvio.app.core.ui.NuvioPosterWatchedOverlay
import com.nuvio.app.core.ui.aspectRatio as nuvioAspectRatio
import com.nuvio.app.core.ui.cardWidth
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.posterCardClickable
import com.nuvio.app.core.ui.posterImageModel
import com.nuvio.app.core.ui.rememberArtworkDominantColor
import com.nuvio.app.core.ui.rememberPosterCardStyleUiState

/** Home-scoped card style; Default (upstream card) everywhere unless Home provides a Studio style. */
internal val LocalMewHomeCardStyle = compositionLocalOf { MewHomeCardStyle.Default }
internal val LocalMewHomeCardKnobs = compositionLocalOf { MewHomeCardKnobs() }

@Composable
internal fun MewHomeStudioPosterCard(
    style: MewHomeCardStyle,
    item: MetaPreview,
    imageUrl: String?,
    fallbackImageUrl: String?,
    shape: NuvioPosterShape,
    modifier: Modifier = Modifier,
    knobs: MewHomeCardKnobs = LocalMewHomeCardKnobs.current,
    isWatched: Boolean = false,
    isInLibrary: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val upstreamStyle = rememberPosterCardStyleUiState()
    val hideLabels = upstreamStyle.hideLabelsEnabled
    val width = if (style == MewHomeCardStyle.InfoCard) 280.dp else shape.cardWidth(upstreamStyle.widthDp)
    val radius = knobs.cornerRadiusDp.dp
    val cardShape = RoundedCornerShape(radius)
    val tokens = MaterialTheme.nuvio
    val subline = item.mewCardSubline(knobs)

    when (style) {
        MewHomeCardStyle.Default -> Unit
        MewHomeCardStyle.InfoCard -> Row(
            modifier = modifier
                .width(width)
                .height(132.dp)
                .clip(cardShape)
                .background(tokens.colors.surfaceCard)
                .posterCardClickable(onClick, onLongClick, zoomImageUrl = imageUrl, zoomCornerRadius = radius),
        ) {
            Box(Modifier.fillMaxHeight().aspectRatio(NuvioPosterShape.Poster.nuvioAspectRatio)) {
                MewCardImage(item, item.mewPosterUrl() ?: imageUrl, fallbackImageUrl)
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
            }
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subline != null) Text(subline, style = MaterialTheme.typography.labelSmall, color = tokens.colors.textMuted, maxLines = 1)
                item.description?.takeIf(String::isNotBlank)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = tokens.colors.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        MewHomeCardStyle.CaptionStrip -> Column(modifier.width(width).clip(cardShape).background(tokens.colors.surfaceCard)) {
            MewCardArt(item, imageUrl, fallbackImageUrl, shape, RoundedCornerShape(topStart = radius, topEnd = radius), onClick, onLongClick, radius) {
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
            }
            if (!hideLabels) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(item.name, style = MaterialTheme.typography.labelLarge, color = tokens.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subline != null) Text(subline, style = MaterialTheme.typography.labelSmall, color = tokens.colors.textMuted, maxLines = 1)
                }
            }
        }
        MewHomeCardStyle.CaptionOverlay -> Box(modifier.width(width)) {
            MewCardArt(item, imageUrl, fallbackImageUrl, shape, cardShape, onClick, onLongClick, radius) {
                if (!hideLabels) {
                    Box(Modifier.matchParentSize().background(CaptionScrim))
                    Column(Modifier.align(Alignment.BottomStart).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (subline != null) Text(subline, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
                    }
                }
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
            }
        }
        // Art only: no visible labels; the title stays available to TalkBack via the image description.
        MewHomeCardStyle.ArtOnly -> Box(modifier.width(width)) {
            MewCardArt(item, imageUrl, fallbackImageUrl, shape, cardShape, onClick, onLongClick, radius) {
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
            }
        }
        MewHomeCardStyle.Ringed -> Column(modifier.width(width), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MewCardArt(
                item, imageUrl, fallbackImageUrl, shape, cardShape, onClick, onLongClick, radius,
                artModifier = Modifier.mewRing(cardShape),
            ) {
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
            }
            MewCardBelowLabels(item, subline, hideLabels)
        }
        MewHomeCardStyle.AmbientGlow -> Column(modifier.width(width), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val glow = rememberArtworkDominantColor(imageUrl, enabled = true) ?: tokens.colors.accent
            MewCardArt(
                item, imageUrl, fallbackImageUrl, shape, cardShape, onClick, onLongClick, radius,
                artModifier = Modifier.graphicsLayer {
                    shadowElevation = 14.dp.toPx()
                    ambientShadowColor = glow
                    spotShadowColor = glow
                    this.shape = cardShape
                },
            ) {
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
            }
            MewCardBelowLabels(item, subline, hideLabels)
        }
    }
}

private val CaptionScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.5f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.85f),
)

@Composable
private fun MewCardBelowLabels(item: MetaPreview, subline: String?, hideLabels: Boolean) {
    if (hideLabels) return
    val tokens = MaterialTheme.nuvio
    Text(item.name, style = MaterialTheme.typography.bodyMedium, color = tokens.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    if (subline != null) Text(subline, style = MaterialTheme.typography.labelSmall, color = tokens.colors.textMuted, maxLines = 1)
}

@Composable
private fun MewCardArt(
    item: MetaPreview,
    imageUrl: String?,
    fallbackImageUrl: String?,
    shape: NuvioPosterShape,
    clipShape: Shape,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
    radius: Dp,
    artModifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(shape.nuvioAspectRatio)
            .then(artModifier)
            .clip(clipShape)
            .background(MaterialTheme.nuvio.colors.surface)
            .posterCardClickable(onClick, onLongClick, zoomImageUrl = imageUrl, zoomCornerRadius = radius),
        contentAlignment = Alignment.Center,
    ) {
        MewCardImage(item, imageUrl, fallbackImageUrl)
        overlay()
    }
}

@Composable
private fun BoxScope.MewCardImage(item: MetaPreview, imageUrl: String?, fallbackImageUrl: String?) {
    if (imageUrl == null) {
        Text(
            item.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.nuvio.colors.textMuted,
            maxLines = 3,
            modifier = Modifier.padding(10.dp),
        )
        return
    }
    val platformContext = LocalPlatformContext.current
    val model = remember(imageUrl, fallbackImageUrl, platformContext) {
        posterImageModel(
            platformContext = platformContext,
            imageUrl = imageUrl,
            fallbackImageUrl = fallbackImageUrl?.takeIf { it.isNotBlank() && it != imageUrl },
        )
    }
    AsyncImage(model = model, contentDescription = item.name, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
}

/** Bingr ring: 1dp white/5 % hairline drawn over the art (no animation, no extra layer). */
private fun Modifier.mewRing(shape: Shape): Modifier = drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    drawOutline(outline, color = Color.White.copy(alpha = 0.10f), style = Stroke(width = 1.dp.toPx()))
}

internal fun MetaPreview.mewCardSubline(knobs: MewHomeCardKnobs): String? {
    val parts = buildList {
        if (knobs.showYear) (releaseInfo ?: rawReleaseDate)?.let(::extractReleaseYearForDisplay)?.let { add(it.toString()) }
        if (knobs.showRating) mewRatingLabel()?.let { add("★ $it") }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" • ")
}
