package com.nuvio.app.features.home

// Mew Studio (home): opt-in poster/landscape card styles for Home rows (HC-01..06). Rendered by
// [MewHomeStudioCatalogRow] only when `studio.cards.style` is not Classic (other screens never see it).
// Corner radius is the existing poster card setting (no duplicate Studio knob).
// Compat (IA §5.6): upstream landscape mode and "hide labels" are honoured by every style.

import com.nuvio.app.core.ui.mewPreviewImageModel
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
        MewCardStyle.BackdropTitle -> NuvioPosterShape.Landscape.cardWidth(upstreamStyle.widthDp).coerceAtLeast(220.dp)
        else -> shape.cardWidth(upstreamStyle.widthDp)
    }.let { base -> LocalMewRowPeekFit.current?.invoke(base) ?: base }
    val radius = upstreamStyle.cornerRadiusDp.dp
    val cardShape = RoundedCornerShape(radius)
    val tokens = MaterialTheme.nuvio
    val subline = item.mewCardSubline(knobs)

    when (style) {
        MewCardStyle.Classic -> Unit
        MewCardStyle.CaptionStrip -> Unit // canonical() maps it to MetaLine
        // Retired in the premium-surfaces audit; canonical() maps stored values to kept styles.
        MewCardStyle.InfoCard, MewCardStyle.Ambient, MewCardStyle.Progress -> Unit
        MewCardStyle.CaptionOverlay -> Box(modifier.width(width)) {
            MewCardArt(item, imageUrl, fallbackImageUrl, shape, cardShape, onClick, onLongClick, radius) {
                if (!hideLabels) {
                    Box(Modifier.matchParentSize().background(CaptionScrim))
                    Column(Modifier.align(Alignment.BottomStart).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.mewDisplayName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (subline != null) Text(subline, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
                    }
                }
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
                MewCardProgress(item)
            }
        }
        // Art only: no visible labels; the card node carries the sanitised title for TalkBack (review R: the
        // uiautomator dump must show it on the card, not only on a nested image).
        MewCardStyle.ArtOnly -> Box(
            modifier.width(width).semantics(mergeDescendants = true) { contentDescription = item.mewDisplayName },
        ) {
            MewCardArt(item, imageUrl, fallbackImageUrl, shape, cardShape, onClick, onLongClick, radius) {
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
                MewCardProgress(item)
            }
        }
        // HC-07 Backdrop: wide 16:9 backdrop, logo (or title) at the bottom-left over a 0→80% black gradient on
        // the lower half (no flat dim); title 14sp SemiBold, 12dp inset, 12dp corners (review cycle 1).
        MewCardStyle.BackdropTitle -> Box(modifier.width(width)) {
            val wide = item.mewLandscapeUrl() ?: imageUrl
            MewCardArt(item, wide, fallbackImageUrl, NuvioPosterShape.Landscape, BackdropCardShape, onClick, onLongClick, MewBackdropCardRadius) {
                Box(Modifier.matchParentSize().background(BackdropScrim))
                if (!hideLabels) {
                    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(0.78f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        MewHeroTitle(
                            item,
                            com.nuvio.app.features.settings.MewTitleDisplay.LogoWhenAvailable,
                            maxLogoHeight = 34.dp,
                            maxLogoWidth = 140.dp,
                            textStyle = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
                        )
                        if (subline != null) Text(subline, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1)
                    }
                }
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
                MewCardProgress(item)
            }
        }
        // HC-06 Meta line: title, then `2026 · IMDb 6.5` 12sp at 60% white, 2dp under the title (review cycle 1).
        MewCardStyle.MetaLine -> Column(modifier.width(width), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MewCardArt(item, imageUrl, fallbackImageUrl, shape, cardShape, onClick, onLongClick, radius) {
                NuvioPosterWatchedOverlay(isWatched = isWatched, isInLibrary = isInLibrary)
                MewCardProgress(item)
            }
            if (!hideLabels) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(item.mewDisplayName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.colors.textPrimary, maxLines = knobs.titleLines, overflow = TextOverflow.Ellipsis)
                    val line = mewMetaLineCardLine(item.mewMetaTokens(maxGenres = 0), knobs.showYear, knobs.showRating)
                    if (line.isNotEmpty()) {
                        Text(line, style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp), color = Color.White.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Meta line card second line: year then IMDb score, "·" separated (`2026 · IMDb 6.5`). */
internal fun mewMetaLineCardLine(tokens: List<MewMetaToken>, showYear: Boolean, showRating: Boolean): String {
    val year = tokens.firstOrNull { it.kind == MewMetaToken.Kind.Year }?.label?.takeIf { showYear }
    val rating = tokens.firstOrNull { it.kind == MewMetaToken.Kind.Rating }?.label?.takeIf { showRating }?.let { "IMDb $it" }
    return MewMetaFormat.join(listOf(year, rating), MewMetaSeparator.Dot)
}

internal val MewBackdropCardRadius = 12.dp
private val BackdropCardShape = RoundedCornerShape(MewBackdropCardRadius)

private val BackdropScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.5f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.8f),
)

// Long soft scrim (starts at 35 %) so the caption reads without a visible band edge.
private val CaptionScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.35f to Color.Transparent,
    0.7f to Color.Black.copy(alpha = 0.45f),
    1f to Color.Black.copy(alpha = 0.88f),
)

@Composable
private fun MewCardBelowLabels(item: MetaPreview, subline: String?, hideLabels: Boolean, titleLines: Int = 1) {
    if (hideLabels) return
    val tokens = MaterialTheme.nuvio
    Text(item.mewDisplayName, style = MaterialTheme.typography.bodyMedium, color = tokens.colors.textPrimary, maxLines = titleLines, overflow = TextOverflow.Ellipsis)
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
            item.mewDisplayName,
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
    AsyncImage(model = mewPreviewImageModel(model), contentDescription = item.mewDisplayName, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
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
