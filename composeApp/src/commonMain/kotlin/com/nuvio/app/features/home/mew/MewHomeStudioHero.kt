package com.nuvio.app.features.home

// Mew Studio (home): opt-in Home hero variants. Each variant takes the real Home hero items
// (`HomeUiState.heroItems`) plus [MewHomeHeroKnobs], so they can be previewed with live data.
// One HorizontalPager per variant, no per-page video, artwork is the only image per page.

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.rememberArtworkDominantColor
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_home_details_title
import nuvio.composeapp.generated.resources.mew_home_featured
import nuvio.composeapp.generated.resources.mew_home_go_to_page
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * Entry point for the Studio hero. Returns without drawing when [variant] is Default — the caller
 * keeps the existing hero in that case (HOOKS.md: default → existing code path untouched).
 */
@Composable
internal fun MewHomeStudioHero(
    variant: MewHomeHeroVariant,
    knobs: MewHomeHeroKnobs,
    items: List<MetaPreview>,
    viewportHeight: Dp,
    actions: MewHomeHeroActions,
    modifier: Modifier = Modifier,
    listState: LazyListState? = null,
    autoScrollEnabled: Boolean = true,
) {
    if (variant == MewHomeHeroVariant.Default) return
    val heroItems = remember(items, knobs.itemCount) { items.mewHeroLimited(knobs.itemCount) }
    if (heroItems.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val heightDp = mewHomeHeroHeightDp(variant, knobs.height, viewportHeight.value, maxWidth.value).dp
        val scrollPx = rememberMewHeroScrollPx(listState)
        val meta = knobs.resolvedMetaStyle(variant)
        val indicator = knobs.resolvedIndicator(variant)
        val autoInterval = if (autoScrollEnabled && variant.pages) knobs.autoAdvance.intervalMs else null
        when (variant) {
            MewHomeHeroVariant.Marquee -> MarqueeHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions, scrollPx, collapseLogo = false)
            MewHomeHeroVariant.LogoCollapse -> MarqueeHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions, scrollPx, collapseLogo = true)
            MewHomeHeroVariant.Editorial -> EditorialHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions)
            MewHomeHeroVariant.PeekCarousel -> PeekCarouselHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions)
            MewHomeHeroVariant.Filmstrip -> FilmstripHero(heroItems, knobs, meta, autoInterval, heightDp, actions)
            MewHomeHeroVariant.Mosaic -> MosaicHero(heroItems, knobs, meta, heightDp, actions)
            MewHomeHeroVariant.SplitSpotlight -> SplitSpotlightHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions)
            MewHomeHeroVariant.PosterStage -> PosterStageHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions)
            MewHomeHeroVariant.AmbientStage -> AmbientStageHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions)
            MewHomeHeroVariant.Default -> Unit
        }
    }
}

/** Scroll distance of the hero (list item 0); lazily read in draw lambdas. */
@Composable
private fun rememberMewHeroScrollPx(listState: LazyListState?): () -> Float {
    if (listState == null) return { 0f }
    val state = remember(listState) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else Float.MAX_VALUE
        }
    }
    return remember(state) { { state.value } }
}

private val HeroScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.45f to Color.Black.copy(alpha = 0.10f),
    0.78f to Color.Black.copy(alpha = 0.62f),
    1f to Color.Black.copy(alpha = 0.92f),
)

private val HeroSideScrim = Brush.horizontalGradient(
    0f to Color.Black.copy(alpha = 0.55f),
    0.6f to Color.Transparent,
)

// ---------------------------------------------------------------- Marquee / Logo collapse

@Composable
private fun MarqueeHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewHomeMetaStyle,
    indicator: MewHomeHeroIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
    scrollPx: () -> Float,
    collapseLogo: Boolean,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val ambient = rememberMewHeroAmbient(active = motion.allowsAmbient && !collapseLogo)
    val density = LocalDensity.current
    val heightPx = with(density) { height.toPx() }
    Box(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            key = { items[it].stableKey() },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items[page]
            Box(Modifier.fillMaxSize().clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }) {
                MewHeroArtwork(
                    url = item.mewBackdropUrl(),
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        val o = pagerState.mewPageOffset(page)
                        // Backdrop moves at ~40 % of page travel (parallax) …
                        if (!motion.reduced) translationX = o * size.width * 0.6f
                        val sy = scrollPx().coerceAtMost(heightPx)
                        var s = 1.04f
                        val a = ambient?.value
                        if (a != null) s *= 1f + (MewHomeMotionValues.KenBurnsMaxScale - 1f) * a
                        scaleX = s; scaleY = s
                        if (!motion.reduced) translationY = sy * 0.3f
                        if (collapseLogo) alpha = 1f - 0.75f * (sy / heightPx).coerceIn(0f, 1f)
                    },
                )
                Box(Modifier.fillMaxSize().background(HeroScrim))
                Box(Modifier.fillMaxSize().background(HeroSideScrim))
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
                        .mewHeroContentLayer(pagerState, page, reduced = motion.reduced),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MewHeroTitle(
                        item = item,
                        title = knobs.title,
                        maxLogoHeight = 64.dp,
                        textStyle = MaterialTheme.typography.headlineMedium,
                        modifier = if (collapseLogo) {
                            Modifier.mewCollapsingLogo(scrollPx, heightPx)
                        } else {
                            Modifier
                        },
                    )
                    MewHeroMetadata(item, meta)
                    MewHeroOverview(item, knobs.showOverview, maxLines = 3, modifier = Modifier.fillMaxWidth(0.92f))
                    Spacer(Modifier.height(2.dp))
                    MewHeroCtaRow(item, knobs.cta, actions)
                }
            }
        }
        MewHeroPageIndicator(
            style = indicator,
            pagerState = pagerState,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 22.dp),
        )
    }
}

/**
 * Logo collapse (CONCEPTS C4): as the hero scrolls away the logo shrinks towards a ≤56dp mark
 * and drifts with the scroll so it lingers at the top — graphicsLayer only.
 */
private fun Modifier.mewCollapsingLogo(scrollPx: () -> Float, heroHeightPx: Float): Modifier = graphicsLayer {
    val p = (scrollPx() / (heroHeightPx * 0.6f)).coerceIn(0f, 1f)
    val s = lerp(1f, 0.56f, p)
    scaleX = s; scaleY = s
    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 1f)
    alpha = 1f - (p - 0.85f).coerceAtLeast(0f) / 0.15f
}

// ---------------------------------------------------------------- Editorial

@Composable
private fun EditorialHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewHomeMetaStyle,
    indicator: MewHomeHeroIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val tokens = MaterialTheme.nuvio
    Column(Modifier.fillMaxWidth().height(height)) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            key = { items[it].stableKey() },
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { page ->
            val item = items[page]
            Column(Modifier.fillMaxSize().clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(0.58f)
                        .padding(horizontal = 16.dp)
                        .statusBarsPadding()
                        .clip(RoundedCornerShape(20.dp)),
                ) {
                    MewHeroArtwork(url = item.mewBackdropUrl(), modifier = Modifier.fillMaxSize())
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.42f)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .mewHeroContentLayer(pagerState, page, factor = 0.1f, reduced = motion.reduced),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.mew_home_featured).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp, fontWeight = FontWeight.Bold),
                        color = tokens.colors.accent,
                    )
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
                        color = tokens.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    MewHeroMetadata(item, meta, color = tokens.colors.textSecondary)
                    item.description?.takeIf { knobs.showOverview && it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val current = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
            MewHeroCtaRow(current, knobs.cta, actions, modifier = Modifier.weight(1f))
            MewHeroPageIndicator(indicator, pagerState, color = tokens.colors.textPrimary)
        }
    }
}

// ---------------------------------------------------------------- Peek carousel

@Composable
private fun PeekCarouselHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewHomeMetaStyle,
    indicator: MewHomeHeroIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val tokens = MaterialTheme.nuvio
    BoxWithConstraints(Modifier.fillMaxWidth().height(height).statusBarsPadding()) {
        val sidePad = maxWidth * 0.08f
        Column(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = sidePad),
                pageSpacing = 12.dp,
                beyondViewportPageCount = 1,
                key = { items[it].stableKey() },
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
            ) { page ->
                val item = items[page]
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val d = abs(pagerState.mewPageOffset(page)).coerceIn(0f, 1f)
                            val s = if (motion.reduced) 1f else lerp(1f, 0.9f, d)
                            scaleX = s; scaleY = s
                            alpha = lerp(1f, 0.55f, d)
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) },
                ) {
                    MewHeroArtwork(item.mewBackdropUrl(), Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(HeroScrim))
                    Column(
                        Modifier.align(Alignment.BottomStart).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MewHeroTitle(item, knobs.title, maxLogoHeight = 48.dp, maxLogoWidth = 200.dp, textStyle = MaterialTheme.typography.titleLarge)
                        MewHeroMetadata(item, meta)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = sidePad, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val current = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
                MewHeroCtaRow(current, knobs.cta, actions, modifier = Modifier.weight(1f))
                MewHeroPageIndicator(indicator, pagerState, color = tokens.colors.textPrimary)
            }
        }
    }
}

// ---------------------------------------------------------------- Filmstrip

@Composable
private fun FilmstripHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewHomeMetaStyle,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val scope = rememberCoroutineScope()
    val stripState = rememberLazyListState()
    val tokens = MaterialTheme.nuvio
    LaunchedEffect(pagerState.currentPage) {
        val target = (pagerState.currentPage - 1).coerceAtLeast(0)
        if (motion.reduced) stripState.scrollToItem(target) else stripState.animateScrollToItem(target)
    }
    Column(Modifier.fillMaxWidth().height(height)) {
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { items[it].stableKey() },
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val item = items[page]
                Box(Modifier.fillMaxSize().clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }) {
                    MewHeroArtwork(item.mewBackdropUrl(), Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(HeroScrim))
                    Column(
                        Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 20.dp, bottom = 18.dp)
                            .mewHeroContentLayer(pagerState, page, reduced = motion.reduced),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MewHeroTitle(item, knobs.title, maxLogoHeight = 56.dp)
                        MewHeroMetadata(item, meta)
                        MewHeroCtaRow(item, knobs.cta, actions)
                    }
                }
            }
        }
        LazyRow(
            state = stripState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(items, key = { _, it -> it.stableKey() }) { index, item ->
                val label = stringResource(Res.string.mew_home_go_to_page, index + 1)
                val accent = tokens.colors.accent
                Box(
                    Modifier
                        .width(104.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .graphicsLayer {
                            val active = (1f - abs(pagerState.mewPageOffset(index))).coerceIn(0f, 1f)
                            alpha = 0.5f + 0.5f * active
                        }
                        .clickable(role = Role.Tab) {
                            scope.launch { if (motion.reduced) pagerState.scrollToPage(index) else pagerState.animateScrollToPage(index) }
                        }
                        .semantics { contentDescription = "$label, ${item.name}" },
                ) {
                    MewHeroArtwork(item.mewLandscapeUrl(), Modifier.fillMaxSize())
                    // Active-thumb progress line, drawn (not laid out) from the pager position.
                    Box(
                        Modifier.fillMaxSize().drawWithContent {
                            drawContent()
                            val active = (1f - abs(pagerState.mewPageOffset(index))).coerceIn(0f, 1f)
                            if (active > 0.01f) {
                                val h = 3.dp.toPx()
                                drawRect(accent.copy(alpha = active), topLeft = Offset(0f, size.height - h), size = Size(size.width * active, h))
                            }
                        },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Mosaic (static)

@Composable
private fun MosaicHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewHomeMetaStyle,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    val tiles = items.take(MEW_HOME_MOSAIC_TILES)
    val lead = tiles.first()
    val rest = tiles.drop(1)
    Column(
        Modifier.fillMaxWidth().height(height).statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MosaicTile(lead, knobs, meta, actions, Modifier.fillMaxWidth().weight(0.62f), showMeta = true, showCta = true)
        if (rest.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().weight(0.38f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rest.forEach { item ->
                    MosaicTile(item, knobs, meta, actions, Modifier.weight(1f).fillMaxHeight(), showMeta = false, showCta = false)
                }
            }
        }
    }
}

@Composable
private fun MosaicTile(
    item: MetaPreview,
    knobs: MewHomeHeroKnobs,
    meta: MewHomeMetaStyle,
    actions: MewHomeHeroActions,
    modifier: Modifier,
    showMeta: Boolean,
    showCta: Boolean,
) {
    val label = stringResource(Res.string.mew_home_details_title, item.name)
    Box(
        modifier
            .clip(RoundedCornerShape(if (showMeta) 22.dp else 14.dp))
            .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
            .semantics(mergeDescendants = !showCta) { if (!showCta) contentDescription = label },
    ) {
        MewHeroArtwork(if (showMeta) item.mewBackdropUrl() else item.mewPosterUrl(), Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(HeroScrim))
        Column(Modifier.align(Alignment.BottomStart).padding(if (showMeta) 16.dp else 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showMeta) {
                MewHeroTitle(item, knobs.title, maxLogoHeight = 52.dp, textStyle = MaterialTheme.typography.titleLarge)
                MewHeroMetadata(item, meta)
            }
            if (showCta) MewHeroCtaRow(item, knobs.cta, actions)
        }
    }
}

// ---------------------------------------------------------------- Split spotlight

@Composable
private fun SplitSpotlightHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewHomeMetaStyle,
    indicator: MewHomeHeroIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val current = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    val tokens = MaterialTheme.nuvio
    Box(Modifier.fillMaxWidth().height(height)) {
        // Soft background: the current poster, dimmed (no blur).
        MewHeroArtwork(current.mewBackdropUrl(), Modifier.fillMaxSize().graphicsLayer { alpha = 0.28f })
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, tokens.colors.background))))
        Row(
            Modifier.fillMaxSize().statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(0.56f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MewHeroTitle(current, knobs.title, maxLogoHeight = 56.dp, maxLogoWidth = 200.dp, textStyle = MaterialTheme.typography.titleLarge, color = tokens.colors.textPrimary)
                MewHeroMetadata(current, meta, color = tokens.colors.textSecondary)
                current.description?.takeIf { knobs.showOverview && it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = tokens.colors.textSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
                MewHeroCtaRow(current, knobs.cta, actions)
                MewHeroPageIndicator(indicator, pagerState, color = tokens.colors.textPrimary)
            }
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                pageSpacing = 12.dp,
                key = { items[it].stableKey() },
                modifier = Modifier.weight(0.44f),
            ) { page ->
                val item = items[page]
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f)
                        .graphicsLayer {
                            val d = abs(pagerState.mewPageOffset(page)).coerceIn(0f, 1f)
                            if (!motion.reduced) rotationY = pagerState.mewPageOffset(page).coerceIn(-1f, 1f) * 12f
                            alpha = 1f - 0.5f * d
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
                        .semantics { contentDescription = item.name },
                ) {
                    MewHeroArtwork(item.mewPosterUrl(), Modifier.fillMaxSize())
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Poster stage

@Composable
private fun PosterStageHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewHomeMetaStyle,
    indicator: MewHomeHeroIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val tokens = MaterialTheme.nuvio
    Box(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            key = { items[it].stableKey() },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items[page]
            Box(Modifier.fillMaxSize()) {
                // Stage backdrop: the poster upscaled + dimmed (B4: no live full-screen blur).
                MewHeroArtwork(
                    item.mewPosterUrl(),
                    Modifier.fillMaxSize().graphicsLayer {
                        scaleX = 1.3f; scaleY = 1.3f
                        alpha = 0.45f
                        if (!motion.reduced) translationX = pagerState.mewPageOffset(page) * size.width * 0.7f
                    },
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.9f)))))
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    Box(
                        Modifier
                            .weight(1f, fill = false)
                            .fillMaxHeight(0.6f)
                            .aspectRatio(2f / 3f)
                            .graphicsLayer {
                                val d = abs(pagerState.mewPageOffset(page)).coerceIn(0f, 1f)
                                val s = if (motion.reduced) 1f else lerp(1f, 0.92f, d)
                                scaleX = s; scaleY = s
                                shadowElevation = 24.dp.toPx()
                                shape = RoundedCornerShape(18.dp)
                                clip = true
                            }
                            .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
                            .semantics { contentDescription = item.name },
                    ) {
                        MewHeroArtwork(item.mewPosterUrl(), Modifier.fillMaxSize())
                    }
                    Column(
                        Modifier.mewHeroContentLayer(pagerState, page, factor = 0.1f, reduced = motion.reduced),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MewHeroTitle(item, knobs.title, maxLogoHeight = 52.dp, textStyle = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, logoAlignment = Alignment.Center)
                        MewHeroMetadata(item, meta, centered = true)
                        MewHeroCtaRow(item, knobs.cta, actions, centered = true)
                    }
                }
            }
        }
        MewHeroPageIndicator(indicator, pagerState, Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp), color = tokens.colors.textPrimary)
    }
}

// ---------------------------------------------------------------- Ambient stage

@Composable
private fun AmbientStageHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewHomeMetaStyle,
    indicator: MewHomeHeroIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val tokens = MaterialTheme.nuvio
    val current = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    val dominant = rememberArtworkDominantColor(current.mewLandscapeUrl(), enabled = true) ?: tokens.colors.accent
    val ambient = rememberMewHeroAmbient(active = motion.allowsAmbient)
    val background = tokens.colors.background
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(dominant.copy(alpha = 0.55f), background),
                        center = Offset(size.width / 2f, size.height * 0.38f),
                        radius = size.maxDimension * 0.75f,
                    ),
                )
            },
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                pageSpacing = 16.dp,
                beyondViewportPageCount = 1,
                key = { items[it].stableKey() },
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp),
            ) { page ->
                val item = items[page]
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .graphicsLayer {
                                shadowElevation = 28.dp.toPx()
                                ambientShadowColor = dominant
                                spotShadowColor = dominant
                                shape = RoundedCornerShape(22.dp)
                                clip = true
                            }
                            .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
                            .semantics { contentDescription = item.name },
                    ) {
                        MewHeroArtwork(
                            item.mewLandscapeUrl(),
                            Modifier.fillMaxSize().graphicsLayer {
                                val a = ambient?.value ?: 0f
                                val s = 1f + (MewHomeMotionValues.KenBurnsMaxScale - 1f) * a
                                scaleX = s; scaleY = s
                            },
                        )
                    }
                    Column(
                        Modifier.mewHeroContentLayer(pagerState, page, factor = 0.12f, reduced = motion.reduced),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MewHeroTitle(item, knobs.title, maxLogoHeight = 56.dp, textStyle = MaterialTheme.typography.titleLarge, color = tokens.colors.textPrimary)
                        MewHeroMetadata(item, meta, color = tokens.colors.textSecondary)
                        item.description?.takeIf { knobs.showOverview && it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = tokens.colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                MewHeroCtaRow(current, knobs.cta, actions, modifier = Modifier.weight(1f))
                MewHeroPageIndicator(indicator, pagerState, color = tokens.colors.textPrimary)
            }
        }
    }
}

// ---------------------------------------------------------------- Ken Burns clock

/** Returns a State read only in graphicsLayer; null when ambient motion is off. */
@Composable
private fun rememberMewHeroAmbient(active: Boolean): State<Float>? {
    if (!active) return null
    return rememberInfiniteTransition(label = "mewStudioHeroAmbient").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(MewHomeDurations.AmbientHalfCycle, easing = MewHomeEasing.InOutSine),
            RepeatMode.Reverse,
        ),
        label = "mewStudioHeroAmbientT",
    )
}

/** Reserved-height placeholder while hero items load, matching the variant height (no jump). */
@Composable
internal fun MewHomeStudioHeroReservedSpace(
    variant: MewHomeHeroVariant,
    knobs: MewHomeHeroKnobs,
    viewportHeight: Dp,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        Spacer(Modifier.fillMaxWidth().height(mewHomeHeroHeightDp(variant, knobs.height, viewportHeight.value, maxWidth.value).dp))
    }
}
