package com.nuvio.app.features.home

// Mew Studio (home): opt-in row/carousel treatments for Home catalog rows. The upstream row
// keeps its LazyListState (image prefetch keeps working for LazyRow-based treatments); the card
// itself is passed in as [card] so watched/library logic stays upstream.

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.nuvio.app.core.ui.NuvioPosterShape
import com.nuvio.app.core.ui.aspectRatio as nuvioAspectRatio
import com.nuvio.app.core.ui.cardWidth
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.rememberPosterCardStyleUiState
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_home_rank
import nuvio.composeapp.generated.resources.mew_home_see_all
import nuvio.composeapp.generated.resources.mew_home_see_all_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** Returns false when [style] is Default so the caller renders the upstream shelf. */
@Composable
internal fun MewHomeStudioRow(
    style: MewHomeRowStyle,
    title: String,
    entries: List<MetaPreview>,
    rowState: LazyListState,
    sectionPadding: Dp,
    onViewAllClick: (() -> Unit)?,
    onPosterClick: ((MetaPreview) -> Unit)?,
    modifier: Modifier = Modifier,
    card: @Composable (item: MetaPreview, modifier: Modifier) -> Unit,
): Boolean {
    if (style == MewHomeRowStyle.Default || entries.isEmpty()) return false
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MewRowHeader(title, onViewAllClick, sectionPadding)
        when (style) {
            MewHomeRowStyle.RankedTop10 -> RankedRow(entries, rowState, sectionPadding, card)
            MewHomeRowStyle.SpotlightFirst -> SpotlightFirstRow(entries, rowState, sectionPadding, onPosterClick, card)
            MewHomeRowStyle.CentrePeek -> CentrePeekRow(entries, rowState, sectionPadding, card)
            MewHomeRowStyle.TwoRowGrid -> TwoRowGrid(entries, sectionPadding, card)
            MewHomeRowStyle.Wall -> WallRow(entries, sectionPadding, card)
            MewHomeRowStyle.BleedRail -> BleedRail(entries, rowState, sectionPadding, onPosterClick)
            MewHomeRowStyle.Default -> Unit
        }
    }
    return true
}

@Composable
private fun MewRowHeader(title: String, onViewAllClick: (() -> Unit)?, sectionPadding: Dp) {
    if (title.isBlank()) return
    val tokens = MaterialTheme.nuvio
    Row(
        Modifier.fillMaxWidth().padding(horizontal = sectionPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = tokens.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (onViewAllClick != null) {
            val label = stringResource(Res.string.mew_home_see_all_title, title)
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button, onClick = onViewAllClick)
                    .semantics { contentDescription = label }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(Res.string.mew_home_see_all), style = MaterialTheme.typography.labelLarge, color = tokens.colors.accent)
            }
        }
    }
}

// ---------------------------------------------------------------- Top 10 ranked

@Composable
private fun RankedRow(
    entries: List<MetaPreview>,
    rowState: LazyListState,
    sectionPadding: Dp,
    card: @Composable (MetaPreview, Modifier) -> Unit,
) {
    val ranked = remember(entries) { entries.take(MEW_HOME_TOP10_COUNT) }
    val tokens = MaterialTheme.nuvio
    val numeralStyle = MaterialTheme.typography.displayLarge.copy(
        fontWeight = FontWeight.Black,
        fontSize = 108.sp,
        letterSpacing = (-6).sp,
        drawStyle = Stroke(width = 5f),
    )
    LazyRow(
        state = rowState,
        contentPadding = PaddingValues(horizontal = sectionPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(ranked, key = { _, item -> item.stableKey() }) { index, item ->
            val rankLabel = stringResource(Res.string.mew_home_rank, index + 1)
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.semantics(mergeDescendants = false) { contentDescription = rankLabel },
            ) {
                RankNumeral(index + 1, numeralStyle.copy(color = tokens.colors.textMuted))
                card(item, Modifier.graphicsLayer { translationX = -18.dp.toPx() })
            }
        }
    }
}

@Composable
private fun RankNumeral(rank: Int, style: TextStyle) {
    Text(
        text = rank.toString(),
        style = style,
        maxLines = 1,
        modifier = Modifier.padding(bottom = 22.dp),
    )
}

// ---------------------------------------------------------------- Spotlight first

@Composable
private fun SpotlightFirstRow(
    entries: List<MetaPreview>,
    rowState: LazyListState,
    sectionPadding: Dp,
    onPosterClick: ((MetaPreview) -> Unit)?,
    card: @Composable (MetaPreview, Modifier) -> Unit,
) {
    val posterStyle = rememberPosterCardStyleUiState()
    val cardHeight = NuvioPosterShape.Poster.cardWidth(posterStyle.widthDp) / NuvioPosterShape.Poster.nuvioAspectRatio
    LazyRow(
        state = rowState,
        contentPadding = PaddingValues(horizontal = sectionPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        itemsIndexed(entries, key = { _, item -> item.stableKey() }) { index, item ->
            if (index == 0) {
                SpotlightTile(item, onPosterClick, Modifier.height(cardHeight).aspectRatio(16f / 10f))
            } else {
                card(item, Modifier)
            }
        }
    }
}

@Composable
private fun SpotlightTile(item: MetaPreview, onPosterClick: ((MetaPreview) -> Unit)?, modifier: Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, enabled = onPosterClick != null) { onPosterClick?.invoke(item) }
            .semantics(mergeDescendants = true) { contentDescription = item.name },
    ) {
        MewHeroArtwork(item.mewLandscapeUrl(), Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))))
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MewHeroTitle(item, MewHomeHeroTitle.Logo, maxLogoHeight = 40.dp, maxLogoWidth = 180.dp, textStyle = MaterialTheme.typography.titleMedium)
            MewHeroMetadata(item, MewHomeMetaStyle.Minimal)
        }
    }
}

// ---------------------------------------------------------------- Centre peek

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CentrePeekRow(
    entries: List<MetaPreview>,
    rowState: LazyListState,
    sectionPadding: Dp,
    card: @Composable (MetaPreview, Modifier) -> Unit,
) {
    val motion = currentMewHomeMotion()
    LazyRow(
        state = rowState,
        contentPadding = PaddingValues(horizontal = sectionPadding * 2),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        flingBehavior = rememberSnapFlingBehavior(rowState),
    ) {
        itemsIndexed(entries, key = { _, item -> item.stableKey() }) { index, item ->
            card(
                item,
                Modifier.graphicsLayer {
                    // Scale/dim by distance from the viewport centre; read layoutInfo in the layer only.
                    val info = rowState.layoutInfo
                    val itemInfo = info.visibleItemsInfo.firstOrNull { it.index == index }
                    if (itemInfo != null && !motion.reduced) {
                        val centre = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                        val itemCentre = itemInfo.offset + itemInfo.size / 2f
                        val d = (abs(centre - itemCentre) / (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)).coerceIn(0f, 0.5f) * 2f
                        val s = lerp(1f, 0.86f, d)
                        scaleX = s; scaleY = s
                        alpha = lerp(1f, 0.6f, d)
                    }
                },
            )
        }
    }
}

// ---------------------------------------------------------------- Two-row grid

@Composable
private fun TwoRowGrid(
    entries: List<MetaPreview>,
    sectionPadding: Dp,
    card: @Composable (MetaPreview, Modifier) -> Unit,
) {
    val posterStyle = rememberPosterCardStyleUiState()
    val shape = if (posterStyle.catalogLandscapeModeEnabled) NuvioPosterShape.Landscape else NuvioPosterShape.Poster
    val width = shape.cardWidth(posterStyle.widthDp) * 0.8f
    val artHeight = width / shape.nuvioAspectRatio
    val labelHeight = if (posterStyle.hideLabelsEnabled) 0.dp else 44.dp
    val rowHeight = artHeight + labelHeight
    LazyHorizontalGrid(
        rows = GridCells.Fixed(2),
        contentPadding = PaddingValues(horizontal = sectionPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().height(rowHeight * 2 + 10.dp),
    ) {
        gridItemsIndexed(entries, key = { _, item -> item.stableKey() }) { _, item ->
            card(item, Modifier.width(width))
        }
    }
}

// ---------------------------------------------------------------- Wall

@Composable
private fun WallRow(
    entries: List<MetaPreview>,
    sectionPadding: Dp,
    card: @Composable (MetaPreview, Modifier) -> Unit,
) {
    val wall = entries.take(MEW_HOME_WALL_ITEMS)
    Column(Modifier.fillMaxWidth().padding(horizontal = sectionPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        wall.chunked(3).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { item -> card(item, Modifier.weight(1f)) }
                repeat(3 - rowItems.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

// ---------------------------------------------------------------- Bleed rail

@Composable
private fun BleedRail(
    entries: List<MetaPreview>,
    rowState: LazyListState,
    sectionPadding: Dp,
    onPosterClick: ((MetaPreview) -> Unit)?,
) {
    LazyRow(
        state = rowState,
        contentPadding = PaddingValues(start = sectionPadding, end = sectionPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(entries, key = { _, item -> item.stableKey() }) { _, item ->
            SpotlightTile(item, onPosterClick, Modifier.width(300.dp).aspectRatio(16f / 9f))
        }
    }
}
