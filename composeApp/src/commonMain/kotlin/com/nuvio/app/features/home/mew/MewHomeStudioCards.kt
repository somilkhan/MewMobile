package com.nuvio.app.features.home

// Mew Studio (home): opt-in poster/landscape card styles for Home rows (HC-01..06). Rendered by
// [MewHomeStudioCatalogRow] only when `studio.cards.style` is not Classic (other screens never see it).
// Corner radius is the existing poster card setting (no duplicate Studio knob).
// Compat (IA §5.6): upstream landscape mode and "hide labels" are honoured by every style.

import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import com.nuvio.app.features.settings.canonical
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import com.nuvio.app.core.format.extractReleaseYearForDisplay
import com.nuvio.app.core.ui.MewMetaFormat
import com.nuvio.app.core.ui.MewMetaToken
import com.nuvio.app.core.ui.NuvioPosterShape
import com.nuvio.app.core.ui.displayLabel
import com.nuvio.app.core.ui.mewCardPress
import com.nuvio.app.features.settings.MewCardStyle
import com.nuvio.app.features.settings.MewMetaSeparator
import com.nuvio.app.core.ui.NuvioPosterWatchedOverlay
import com.nuvio.app.core.ui.aspectRatio as nuvioAspectRatio
import com.nuvio.app.core.ui.cardWidth
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.posterCardClickable
import com.nuvio.app.core.ui.posterImageModel
import com.nuvio.app.core.ui.rememberArtworkDominantColor
import com.nuvio.app.core.ui.rememberPosterCardStyleUiState

@Composable
internal fun MewHomeStudioPosterCard(
    style: MewCardStyle,
    item: MetaPreview,
    imageUrl: String?,
    fallbackImageUrl: String?,
    shape: NuvioPosterShape,
    modifier: Modifier = Modifier,
    knobs: MewHomeCardKnobs = MewHomeCardKnobs(),
    isWatched: Boolean = false,
    isInLibrary: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val style = style.canonical()
    val upstreamStyle = rememberPosterCardStyleUiState()
    val hideLabels = upstreamStyle.hideLabelsEnabled
    val width = when (style) {
        MewCardStyle.InfoCard -> 280.dp
        MewCardStyle.BackdropTitle, MewCardStyle.Progress -> NuvioPosterShape.Landscape.cardWidth(upstreamStyle.widthDp).coerceAtLeast(220.dp)
        else -> shape.cardWidth(upstreamStyle.widthDp)
    }
    val radius = upstreamStyle.cornerRadiusDp.dp
    val cardShape = RoundedCornerShape(radius)
    val tokens = MaterialTheme.nuvio
    val subline = item.mewCardSubline(knobs)

    when (style) {
        MewCardStyle.Classic -> Unit
        MewCardStyle.CaptionStrip -> Unit // canonical() maps it to MetaLine
        MewCardStyle.InfoCard -> Row(
            modifier = modifier
                .width(width)
                .height(132.dp)
                .clip(cardShape)
                .background(tokens.colors.surfaceCard)
                .mewCardPress(radius)
                .posterCardClickable(onClick, onLongClick, zoomImageUrl = imageUrl, zoomCornerRadius = radius),
        ) {
            Box(Modifier.fillMaxHeight().aspectRatio(NuvioPosterShape.Poster.nuvioAspectRatio)) {
                MewCardImage(item, item.mewPosterUrl() ?: imageUrl, fallbackImageUrl)
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
                MewCardProgress(item)
            }
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subline != null) Text(subline, style = MaterialTheme.typography.labelSmall, color = tokens.colors.textMuted, maxLines = 1)
                item.description?.takeIf(String::isNotBlank)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = tokens.colors.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        MewCardStyle.CaptionOverlay -> Box(modifier.width(width)) {
            MewCardArt(item, imageUrl, fallbackImageUrl, shape, cardShape, onClick, onLongClick, radius) {
                if (!hideLabels) {
                    Box(Modifier.matchParentSize().background(CaptionScrim))
                    Column(Modifier.align(Alignment.BottomStart).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (subline != null) Text(subline, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
                    }
                }
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
                MewCardProgress(item)
            }
        }
        // Art only: no visible labels; the title stays available to TalkBack via the image description.
        MewCardStyle.ArtOnly -> Box(modifier.width(width)) {
            MewCardArt(item, imageUrl, fallbackImageUrl, shape, cardShape, onClick, onLongClick, radius) {
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
                MewCardProgress(item)
            }
        }
        // HC-05 Glass: generously rounded art, a frosted caption panel inset over the bottom edge, and
        // a soft colour glow taken from the artwork (glow off in Lite).
        MewCardStyle.Ambient -> Box(modifier.width(width)) {
            val lite = com.nuvio.app.core.ui.LocalMewStudio.current.motion.lite
            val glow = rememberArtworkDominantColor(imageUrl, enabled = !lite) ?: tokens.colors.accent
            val glassShape = RoundedCornerShape(maxOf(radius, 18.dp))
            MewCardArt(
                item, imageUrl, fallbackImageUrl, shape, glassShape, onClick, onLongClick, maxOf(radius, 18.dp),
                artModifier = if (lite) Modifier else Modifier.graphicsLayer {
                    shadowElevation = 16.dp.toPx()
                    ambientShadowColor = glow
                    spotShadowColor = glow
                    this.shape = glassShape
                },
            ) {
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
                if (!hideLabels) {
                    Column(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.46f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(item.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (subline != null) Text(subline, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
                    }
                }
                MewCardProgress(item, Alignment.TopCenter)
            }
        }
        // HC-07 Backdrop: wide 16:9 backdrop, logo (or title) on a left scrim; uses the landscape art
        // whatever the poster-shape setting is.
        MewCardStyle.BackdropTitle -> Box(modifier.width(width)) {
            val wide = item.mewLandscapeUrl() ?: imageUrl
            MewCardArt(item, wide, fallbackImageUrl, NuvioPosterShape.Landscape, cardShape, onClick, onLongClick, radius) {
                Box(Modifier.matchParentSize().background(BackdropScrim))
                if (!hideLabels) {
                    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(0.72f).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        MewHeroTitle(
                            item,
                            com.nuvio.app.features.settings.MewTitleDisplay.LogoWhenAvailable,
                            maxLogoHeight = 34.dp,
                            maxLogoWidth = 140.dp,
                            textStyle = MaterialTheme.typography.titleSmall,
                        )
                        if (subline != null) Text(subline, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1)
                    }
                }
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
                MewCardProgress(item)
            }
        }
        // HC-08 Progress: wide art with a play glyph, then a thick progress track and "time left" under it.
        MewCardStyle.Progress -> Column(modifier.width(width), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val wide = item.mewLandscapeUrl() ?: imageUrl
            val progress = rememberMewCardProgress(item.id, force = true)
            MewCardArt(item, wide, fallbackImageUrl, NuvioPosterShape.Landscape, cardShape, onClick, onLongClick, radius) {
                Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.18f)))
                Box(
                    Modifier.align(Alignment.Center).size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
            }
            Box(
                Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(tokens.colors.textPrimary.copy(alpha = 0.14f)),
            ) {
                val f = progress?.fraction ?: if (isWatched) 1f else 0f
                if (f > 0f) Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(tokens.colors.accent))
            }
            if (!hideLabels) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = tokens.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    val right = progress?.leftLabel() ?: subline
                    if (right != null) Text(right, style = MaterialTheme.typography.labelSmall, color = tokens.colors.textMuted, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
        // HC-06 Meta line: title plus a single shared-formatter metadata line under the art.
        MewCardStyle.MetaLine -> Column(modifier.width(width), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MewCardArt(item, imageUrl, fallbackImageUrl, shape, cardShape, onClick, onLongClick, radius) {
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
                MewCardProgress(item)
            }
            if (!hideLabels) {
                Text(item.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.colors.textPrimary, maxLines = knobs.titleLines, overflow = TextOverflow.Ellipsis)
                val tokensLine = item.mewMetaTokens(maxGenres = 1).filter {
                    when (it.kind) {
                        MewMetaToken.Kind.Year -> knobs.showYear
                        MewMetaToken.Kind.Rating -> knobs.showRating
                        MewMetaToken.Kind.Runtime, MewMetaToken.Kind.Seasons -> true
                        else -> false
                    }
                }
                    .map { it.displayLabel() }
                if (tokensLine.isNotEmpty()) {
                    Text(MewMetaFormat.join(tokensLine.take(3), MewMetaSeparator.Dot), style = MaterialTheme.typography.labelSmall, color = tokens.colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private val BackdropScrim = Brush.horizontalGradient(
    0f to Color.Black.copy(alpha = 0.78f),
    0.7f to Color.Transparent,
)

private val CaptionScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.5f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.85f),
)

@Composable
private fun MewCardBelowLabels(item: MetaPreview, subline: String?, hideLabels: Boolean, titleLines: Int = 1) {
    if (hideLabels) return
    val tokens = MaterialTheme.nuvio
    Text(item.name, style = MaterialTheme.typography.bodyMedium, color = tokens.colors.textPrimary, maxLines = titleLines, overflow = TextOverflow.Ellipsis)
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
            .mewCardPress(radius)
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

internal fun MetaPreview.mewCardSubline(knobs: MewHomeCardKnobs): String? {
    val parts = buildList {
        if (knobs.showYear) (releaseInfo ?: rawReleaseDate)?.let(::extractReleaseYearForDisplay)?.let { add(it.toString()) }
        if (knobs.showRating) mewRatingLabel()?.let { add("★ $it") }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" • ")
}

/** Latest unfinished progress for a title. */
internal data class MewCardProgressInfo(val fraction: Float, val remainingMs: Long, val season: Int?, val episode: Int?) {
    fun leftLabel(): String? {
        val mins = (remainingMs / 60_000L).toInt()
        if (mins <= 0) return null
        val time = if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m"
        val ep = if (season != null && episode != null) "S$season·E$episode  " else ""
        return "$ep$time left"
    }
}

/**
 * One index per progress snapshot shared by every card (was: each card filtered the whole entry list,
 * O(cards × entries) per emission). Built lazily on the first card that asks; main-thread only.
 */
internal object MewCardProgressIndex {
    private var source: List<com.nuvio.app.features.watchprogress.WatchProgressEntry>? = null
    private var index: Map<String, MewCardProgressInfo> = emptyMap()

    fun of(entries: List<com.nuvio.app.features.watchprogress.WatchProgressEntry>): Map<String, MewCardProgressInfo> {
        if (source === entries) return index
        index = build(entries)
        source = entries
        return index
    }

    internal fun build(entries: List<com.nuvio.app.features.watchprogress.WatchProgressEntry>): Map<String, MewCardProgressInfo> =
        entries.asSequence()
            .filter { !it.isCompleted && it.durationMs > 0L }
            .groupBy { it.parentMetaId }
            .mapValues { (_, list) ->
                val e = list.maxBy { it.lastUpdatedEpochMs }
                MewCardProgressInfo(
                    fraction = (e.lastPositionMs.toFloat() / e.durationMs.toFloat()).coerceIn(0f, 1f),
                    remainingMs = (e.durationMs - e.lastPositionMs).coerceAtLeast(0L),
                    season = e.seasonNumber,
                    episode = e.episodeNumber,
                )
            }
            .filterValues { it.fraction >= 0.02f }
}

/** Progress for [itemId], or null. [force] ignores the "show progress" switch (Progress card). */
@Composable
private fun rememberMewCardProgress(itemId: String, force: Boolean = false): MewCardProgressInfo? {
    if (!force && !com.nuvio.app.core.ui.LocalMewStudio.current.rows.showProgress) return null
    val state by androidx.compose.runtime.remember {
        com.nuvio.app.features.watchprogress.WatchProgressRepository.uiState
    }.collectAsState()
    return MewCardProgressIndex.of(state.entries)[itemId]
}

/** RK-05: thin watch-progress bar on Mew card art for titles started but not finished (existing watch progress). */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.MewCardProgress(item: MetaPreview, alignment: Alignment = Alignment.BottomStart) {
    val fraction = rememberMewCardProgress(item.id)?.fraction ?: return
    Box(
        Modifier
            .align(alignment)
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color.White.copy(alpha = 0.28f)),
    ) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(MaterialTheme.nuvio.colors.accent))
    }
}
