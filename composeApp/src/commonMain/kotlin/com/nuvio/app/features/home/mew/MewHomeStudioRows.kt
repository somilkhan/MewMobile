package com.nuvio.app.features.home

// Mew Studio (home): opt-in row/carousel treatments for Home catalog rows (OPTION_MATRIX §7).
// The upstream HomeCatalogRowSectionContent early-returns into [MewHomeStudioCatalogRow] only when the
// user picked something other than Classic for rows, cards, row chrome, or card-press / carousel motion;
// everyone else keeps the upstream NuvioShelfSection untouched. Watched / library state stays upstream.

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.MewCardPress
import com.nuvio.app.core.ui.MewCarouselSnap
import com.nuvio.app.core.ui.NuvioPosterShape
import com.nuvio.app.core.ui.PosterRowImagePrefetchEffect
import com.nuvio.app.core.ui.aspectRatio as nuvioAspectRatio
import com.nuvio.app.core.ui.cardWidth
import com.nuvio.app.core.ui.mewCardPress
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.rememberMewCarouselFling
import com.nuvio.app.core.ui.rememberPosterCardStyleUiState
import com.nuvio.app.features.home.components.HomePosterCard
import com.nuvio.app.features.home.components.homePosterImages
import com.nuvio.app.features.home.components.toPrefetchTarget
import com.nuvio.app.features.library.LocalLibraryMembershipLookup
import com.nuvio.app.features.settings.MewCardStyle
import com.nuvio.app.features.settings.canonical
import com.nuvio.app.features.settings.MewCardTitleLines
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.settings.MewRowHeaderStyle
import com.nuvio.app.features.settings.MewRowItemCap
import com.nuvio.app.features.settings.MewRowSpacing
import com.nuvio.app.features.settings.MewRowStyle
import com.nuvio.app.features.settings.MewRowsStudio
import com.nuvio.app.features.settings.MewTitleDisplay
import com.nuvio.app.features.watching.application.WatchingState
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_home_details_title
import nuvio.composeapp.generated.resources.mew_home_rank
import nuvio.composeapp.generated.resources.mew_home_row_count
import nuvio.composeapp.generated.resources.mew_home_see_all
import nuvio.composeapp.generated.resources.mew_home_see_all_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** Key of the first rendered catalog row on Home (RK-01 "first row"); set by a one-line HomeScreen hook. */
internal object MewHomeRowOrder {
    var firstCatalogKey by mutableStateOf<String?>(null)
}

/**
 * The first catalog row Home renders: settings-backed rows come first, then CloudStream shelves that
 * have no settings item (HomeScreen renders those orphans after the settings loop). On a CloudStream-only
 * Home every shelf is an orphan, so "Top 10 on the first row" never matched any row before this fallback.
 */
internal fun mewFirstRenderedCatalogKey(settingsKeysWithItems: List<String>, orphanKeys: List<String>): String? =
    settingsKeysWithItems.firstOrNull() ?: orphanKeys.firstOrNull()

/** True when nothing on the rows/cards pages (or card/carousel motion) differs from Classic. */
internal fun MewRowsStudio.isClassicChrome(): Boolean =
    titleLines == MewCardTitleLines.One && showYear == null && !seeAllEndCard &&
        headerStyle == MewRowHeaderStyle.Classic && itemCap == MewRowItemCap.All && spacing == MewRowSpacing.Classic

internal val MewRowSpacing.cardGap: Dp
    get() = when (this) {
        MewRowSpacing.Classic -> 10.dp
        MewRowSpacing.Tight -> 6.dp
        MewRowSpacing.Airy -> 16.dp
    }

/** One card in a Studio row; [onClick] overrides the row's default poster click (Expand on tap). */
private typealias MewRowCard = @Composable (item: MetaPreview, modifier: Modifier, onClick: (() -> Unit)?) -> Unit

/**
 * Hook target for HomeCatalogRowSectionContent. Returns false (render upstream) when Classic.
 */
@Composable
internal fun MewHomeStudioCatalogRow(
    section: HomeCatalogSection,
    entries: List<MetaPreview>,
    watchedKeys: Set<String>,
    fullyWatchedSeriesKeys: Set<String>,
    modifier: Modifier,
    sectionPadding: Dp,
    onViewAllClick: (() -> Unit)?,
    onPosterClick: ((MetaPreview) -> Unit)?,
    onPosterLongClick: ((MetaPreview) -> Unit)?,
): Boolean {
    val studio = LocalMewStudio.current
    val rows = studio.rows
    val cardStyle = studio.cards.style
    val variants = studio.motion.variants
    val style = rows.styleFor(section.key)
    val topTen = rows.topTenFor(section.key, isFirstRow = MewHomeRowOrder.firstCatalogKey == section.key)
    val classic = style == MewRowStyle.Classic && !topTen && cardStyle == MewCardStyle.Classic &&
        rows.isClassicChrome() && variants.cardPress == MewCardPress.Classic && variants.carousel == MewCarouselSnap.Classic
    if (classic || entries.isEmpty()) return false

    val posterStyle = rememberPosterCardStyleUiState()
    val capped = remember(entries, rows.itemCap) { rows.itemCap.limit?.let(entries::take) ?: entries }
    val rowState = rememberLazyListState()
    val prefetch = remember(capped, posterStyle) {
        capped.map { it.homePosterImages(posterStyle, posterStyle.catalogLandscapeModeEnabled).toPrefetchTarget() }
    }
    PosterRowImagePrefetchEffect(state = rowState, targets = prefetch)
    val knobs = rows.cardKnobs()
    val library = LocalLibraryMembershipLookup.current
    // v2: merged styles render as their canonical sibling; Lite drops the Glass glow inside the card.
    val effectiveCardStyle = cardStyle.canonical()
    val card: MewRowCard = { item, cardModifier, onClick ->
        val watched = WatchingState.isPosterWatched(watchedKeys = watchedKeys, item = item, fullyWatchedSeriesKeys = fullyWatchedSeriesKeys)
        val click = onClick ?: onPosterClick?.let { { it(item) } }
        val longClick = onPosterLongClick?.let { { it(item) } }
        if (effectiveCardStyle == MewCardStyle.Classic) {
            HomePosterCard(
                item = item,
                modifier = cardModifier.mewCardPress(posterStyle.cornerRadiusDp.dp),
                useLandscapeBackdropMode = posterStyle.catalogLandscapeModeEnabled,
                isWatched = watched,
                onClick = click,
                onLongClick = longClick,
            )
        } else {
            val images = item.homePosterImages(posterStyle, posterStyle.catalogLandscapeModeEnabled)
            MewHomeStudioPosterCard(
                style = effectiveCardStyle,
                item = item,
                imageUrl = images.imageUrl,
                fallbackImageUrl = images.fallbackImageUrl,
                shape = images.shape,
                modifier = cardModifier,
                knobs = knobs,
                isWatched = watched,
                isInLibrary = library.contains(item.id, item.type),
                onClick = click,
                onLongClick = longClick,
            )
        }
    }
    val gap = rows.spacing.cardGap
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (rows.spacing == MewRowSpacing.Airy) 14.dp else 10.dp)) {
        MewRowHeader(section.title, section.availableItemCount, rows.headerStyle, onViewAllClick, sectionPadding)
        val endCard = if (rows.seeAllEndCard) onViewAllClick else null
        when {
            topTen -> RankedRow(capped, rowState, sectionPadding, gap, card)
            style == MewRowStyle.SpotlightFirst -> MewLazyRow(rowState, sectionPadding, gap, endCard) {
                itemsIndexed(capped, key = { _, item -> item.stableKey() }) { index, item ->
                    if (index == 0) {
                        val h = NuvioPosterShape.Poster.cardWidth(posterStyle.widthDp) / NuvioPosterShape.Poster.nuvioAspectRatio
                        SpotlightTile(item, onPosterClick, Modifier.height(h).aspectRatio(16f / 10f))
                    } else {
                        card(item, Modifier, null)
                    }
                }
            }
            style == MewRowStyle.CentrePeek -> CentrePeekRow(capped, rowState, sectionPadding, card)
            style == MewRowStyle.TwoRowGrid -> TwoRowGrid(capped, sectionPadding, gap, card)
            style == MewRowStyle.Wall -> WallRow(capped, sectionPadding, gap, card)
            style == MewRowStyle.ExpandOnTap -> ExpandOnTapRow(capped, rowState, sectionPadding, gap, endCard, onPosterClick, card)
            else -> {
                // Peek rule: cards are sized so the last visible one shows ~15% (reviewer brief 12–20%).
                val density = androidx.compose.ui.platform.LocalDensity.current
                val viewport = with(density) { androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.width.toDp() }
                val fit = remember(viewport, sectionPadding, gap) { { base: Dp -> mewPeekFit(base, viewport, sectionPadding, gap) } }
                androidx.compose.runtime.CompositionLocalProvider(LocalMewRowPeekFit provides fit) {
                    MewLazyRow(rowState, sectionPadding, gap, endCard) {
                        itemsIndexed(capped, key = { _, item -> item.stableKey() }) { _, item -> card(item, Modifier, null) }
                    }
                }
            }
        }
    }
    return true
}

@Composable
private fun MewLazyRow(
    rowState: LazyListState,
    sectionPadding: Dp,
    gap: Dp,
    endCard: (() -> Unit)?,
    content: LazyListScope.() -> Unit,
) {
    val fling = rememberMewCarouselFling(rowState)
    if (fling != null) {
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = sectionPadding),
            horizontalArrangement = Arrangement.spacedBy(gap),
            flingBehavior = fling,
        ) {
            content()
            seeAllEndCard(endCard)
        }
    } else {
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = sectionPadding),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            content()
            seeAllEndCard(endCard)
        }
    }
}

/** RK-06: a trailing "See all" tile at the end of the row. */
private fun LazyListScope.seeAllEndCard(onViewAllClick: (() -> Unit)?) {
    if (onViewAllClick == null) return
    item(key = "mew_see_all_end") {
        val tokens = MaterialTheme.nuvio
        val posterStyle = rememberPosterCardStyleUiState()
        val width = NuvioPosterShape.Poster.cardWidth(posterStyle.widthDp)
        Box(
            Modifier
                .width(width)
                .aspectRatio(NuvioPosterShape.Poster.nuvioAspectRatio)
                .clip(RoundedCornerShape(posterStyle.cornerRadiusDp.dp))
                .background(tokens.colors.surfaceCard)
                .clickable(role = Role.Button, onClick = onViewAllClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(Res.string.mew_home_see_all), style = MaterialTheme.typography.titleSmall, color = tokens.colors.accent)
        }
    }
}

@Composable
private fun MewRowHeader(
    title: String,
    count: Int,
    style: MewRowHeaderStyle,
    onViewAllClick: (() -> Unit)?,
    sectionPadding: Dp,
) {
    if (title.isBlank()) return
    val tokens = MaterialTheme.nuvio
    val textStyle = when (style) {
        MewRowHeaderStyle.Classic -> MaterialTheme.typography.titleLarge
        MewRowHeaderStyle.Large -> MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black)
        MewRowHeaderStyle.CompactWithCount -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = sectionPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = textStyle,
            color = tokens.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).semantics { heading() },
        )
        if (style == MewRowHeaderStyle.CompactWithCount && count > 0) {
            Text(
                text = pluralStringResource(Res.plurals.mew_home_row_count, count, count),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.colors.textMuted,
                maxLines = 1,
            )
        }
        Box(Modifier.weight(1f))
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

// ---------------------------------------------------------------- Top 10 ranked (RK-01)

@Composable
private fun RankedRow(
    entries: List<MetaPreview>,
    rowState: LazyListState,
    sectionPadding: Dp,
    gap: Dp,
    card: MewRowCard,
) {
    val ranked = remember(entries) { entries.take(MEW_HOME_TOP10_COUNT) }
    val tokens = MaterialTheme.nuvio
    val numeralStyle = MaterialTheme.typography.displayLarge.copy(
        fontWeight = FontWeight.Black,
        fontSize = 108.sp,
        letterSpacing = (-6).sp,
        drawStyle = Stroke(width = 5f),
    )
    MewLazyRow(rowState, sectionPadding, (gap - 4.dp).coerceAtLeast(2.dp), endCard = null) {
        itemsIndexed(ranked, key = { _, item -> item.stableKey() }) { index, item ->
            val rankLabel = stringResource(Res.string.mew_home_rank, index + 1)
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.semantics(mergeDescendants = false) { contentDescription = rankLabel },
            ) {
                RankNumeral(index + 1, numeralStyle.copy(color = tokens.colors.textMuted))
                card(item, Modifier.graphicsLayer { translationX = -18.dp.toPx() }, null)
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

// ---------------------------------------------------------------- Spotlight tile

@Composable
private fun SpotlightTile(item: MetaPreview, onPosterClick: ((MetaPreview) -> Unit)?, modifier: Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .mewCardPress(16.dp)
            .clickable(role = Role.Button, enabled = onPosterClick != null) { onPosterClick?.invoke(item) }
            .semantics(mergeDescendants = true) { contentDescription = item.name },
    ) {
        MewHeroArtwork(item.mewLandscapeUrl(), Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))))
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MewHeroTitle(item, MewTitleDisplay.LogoWhenAvailable, maxLogoHeight = 40.dp, maxLogoWidth = 180.dp, textStyle = MaterialTheme.typography.titleMedium)
            MewHeroMetadata(item, MewMetaLayout.Minimal)
        }
    }
}

// ---------------------------------------------------------------- Centre peek

@Composable
private fun CentrePeekRow(
    entries: List<MetaPreview>,
    rowState: LazyListState,
    sectionPadding: Dp,
    card: MewRowCard,
) {
    val motion = currentMewHomeMotion()
    LazyRow(
        state = rowState,
        contentPadding = PaddingValues(horizontal = sectionPadding * 2),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        flingBehavior = rememberMewCarouselFling(rowState)
            ?: androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(rowState),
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
                null,
            )
        }
    }
}

// ---------------------------------------------------------------- Two-row grid

@Composable
private fun TwoRowGrid(
    entries: List<MetaPreview>,
    sectionPadding: Dp,
    gap: Dp,
    card: MewRowCard,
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
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalArrangement = Arrangement.spacedBy(gap),
        modifier = Modifier.fillMaxWidth().height(rowHeight * 2 + gap),
    ) {
        gridItemsIndexed(entries, key = { _, item -> item.stableKey() }) { _, item ->
            card(item, Modifier.width(width), null)
        }
    }
}

// ---------------------------------------------------------------- Wall

@Composable
private fun WallRow(
    entries: List<MetaPreview>,
    sectionPadding: Dp,
    gap: Dp,
    card: MewRowCard,
) {
    val wall = entries.take(MEW_HOME_WALL_ITEMS)
    Column(Modifier.fillMaxWidth().padding(horizontal = sectionPadding), verticalArrangement = Arrangement.spacedBy(gap)) {
        wall.chunked(3).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                rowItems.forEach { item -> card(item, Modifier.weight(1f), null) }
                repeat(3 - rowItems.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

// ---------------------------------------------------------------- Expand on tap (HR-05)

/** First tap widens the card into a landscape preview with metadata; tapping the preview opens details. */
@Composable
private fun ExpandOnTapRow(
    entries: List<MetaPreview>,
    rowState: LazyListState,
    sectionPadding: Dp,
    gap: Dp,
    endCard: (() -> Unit)?,
    onPosterClick: ((MetaPreview) -> Unit)?,
    card: MewRowCard,
) {
    val posterStyle = rememberPosterCardStyleUiState()
    val motion = currentMewHomeMotion()
    var expandedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val cardHeight = NuvioPosterShape.Poster.cardWidth(posterStyle.widthDp) / NuvioPosterShape.Poster.nuvioAspectRatio
    MewLazyRow(rowState, sectionPadding, gap, endCard) {
        itemsIndexed(entries, key = { _, item -> item.stableKey() }) { _, item ->
            val key = item.stableKey()
            val sizeModifier = if (motion.isOff) Modifier else Modifier.animateContentSize(motion.spring(com.nuvio.app.core.ui.MewSpringToken.Smooth))
            Box(sizeModifier) {
                if (expandedKey == key) {
                    val label = stringResource(Res.string.mew_home_details_title, item.name)
                    SpotlightTile(
                        item,
                        onPosterClick,
                        Modifier.height(cardHeight).aspectRatio(16f / 10f).semantics { contentDescription = label },
                    )
                } else {
                    card(item, Modifier, { expandedKey = key })
                }
            }
        }
    }
}


/** Width adjustment supplied by a standard row so its cards land on an N + 0.15 peek; null = no adjustment. */
internal val LocalMewRowPeekFit = androidx.compose.runtime.staticCompositionLocalOf<((Dp) -> Dp)?> { null }

/**
 * Nearest card width to [base] for which `n` whole cards plus a 15% slice of the next one fill the
 * viewport (start padding only; the trailing padding scrolls). Never shrinks or grows by more than one card.
 */
internal fun mewPeekFit(base: Dp, viewport: Dp, sectionPadding: Dp, gap: Dp): Dp {
    if (viewport <= 0.dp || base <= 0.dp) return base
    val avail = viewport - sectionPadding
    val n = kotlin.math.round((avail + gap) / (base + gap) - 0.15f).coerceAtLeast(1f)
    val fitted = (avail - gap * n) / (n + 0.15f)
    return if (fitted > 0.dp) fitted else base
}
