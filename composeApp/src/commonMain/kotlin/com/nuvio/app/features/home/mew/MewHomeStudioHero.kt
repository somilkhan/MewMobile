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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import com.nuvio.app.core.ui.MewEasing
import com.nuvio.app.core.ui.MewHeroTransition
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.settings.MewHeroPageIndicator
import com.nuvio.app.features.settings.MewHeroStyle
import com.nuvio.app.features.settings.canonical
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.settings.MewTitleDisplay
import com.nuvio.app.core.ui.rememberArtworkDominantColor
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_home_details_title
import nuvio.composeapp.generated.resources.mew_home_featured
import nuvio.composeapp.generated.resources.mew_home_go_to_page
import nuvio.composeapp.generated.resources.mew_home_reveal_details
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import nuvio.composeapp.generated.resources.mew_home_play_title
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.Icons

/**
 * Entry point for the Studio hero. Returns without drawing when [variant] is Default — the caller
 * keeps the existing hero in that case (HOOKS.md: default → existing code path untouched).
 */
@Composable
internal fun MewHomeStudioHero(
    variant: MewHeroStyle,
    knobs: MewHomeHeroKnobs,
    items: List<MetaPreview>,
    viewportHeight: Dp,
    actions: MewHomeHeroActions,
    modifier: Modifier = Modifier,
    listState: LazyListState? = null,
    autoScrollEnabled: Boolean = true,
) {
    if (!variant.isStudioHero) return
    val heroItems = remember(items, knobs.itemCount) { items.mewHeroLimited(knobs.itemCount) }
    if (heroItems.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val heightDp = mewHomeHeroHeightDp(variant, knobs.height, viewportHeight.value, maxWidth.value).dp
        val scrollPx = rememberMewHeroScrollPx(listState)
        val motion = currentMewHomeMotion()
        val meta = knobs.resolvedMetaLayout(variant)
        val indicator = knobs.resolvedIndicator(variant)
        val autoInterval = if (autoScrollEnabled && variant.pages && !motion.screenReader) knobs.autoAdvance.intervalMs else null
        val knobs = knobs.copy(cta = knobs.resolvedCta(variant))
        when (variant.canonical()) {
            // Cinematic: full-bleed backdrop; the logo shrinks/fades as the list scrolls (merged LogoCollapse).
            MewHeroStyle.Marquee, MewHeroStyle.LogoCollapse -> MarqueeHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions, scrollPx, collapseLogo = listState != null)
            MewHeroStyle.Editorial -> SpotlightHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions, maxWidth.value)
            MewHeroStyle.PeekCarousel -> CarouselHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions)
            MewHeroStyle.BannerStrip -> BannerStripHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions)
            MewHeroStyle.Filmstrip -> FilmstripHero(heroItems, knobs, meta, autoInterval, heightDp, actions)
            MewHeroStyle.Mosaic -> MosaicHero(heroItems, knobs, meta, heightDp, actions)
            MewHeroStyle.SplitSpotlight -> PosterCardHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions)
            MewHeroStyle.LogoStage -> LogoStageHero(heroItems, knobs, meta, indicator, autoInterval, heightDp, actions)
            else -> Unit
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
    meta: MewMetaLayout,
    indicator: MewHeroPageIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
    scrollPx: () -> Float,
    collapseLogo: Boolean,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val ambient = rememberMewHeroAmbient(
        active = motion.allowsAmbient && (!collapseLogo || motion.variants.hero == MewHeroTransition.KenBurns),
    )
    val density = LocalDensity.current
    val heightPx = with(density) { height.toPx() }
    // The indicator gets its own band under the CTA row (its 48dp touch targets used to run under the
    // CTA buttons on 360dp phones); without an indicator the copy keeps its original 28dp inset.
    val showIndicator = items.size > 1 && indicator != MewHeroPageIndicator.None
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
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val sy = scrollPx().coerceAtMost(heightPx)
                            if (!motion.reduced) translationY = sy * 0.3f
                            if (collapseLogo) alpha = 1f - 0.75f * (sy / heightPx).coerceIn(0f, 1f)
                        }
                        .mewHeroBackdropLayer(pagerState, page, motion, ambient),
                )
                Box(Modifier.fillMaxSize().background(HeroScrim))
                Box(Modifier.fillMaxSize().background(HeroSideScrim))
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = if (showIndicator) MarqueeBottomWithIndicator else 28.dp)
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
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = MarqueeIndicatorBottom),
        )
    }
}

/** Indicator band under the Cinematic CTA row: 6dp corner inset + the indicator's 48dp touch row. */
private val MarqueeIndicatorBottom = 6.dp
private val MarqueeBottomWithIndicator = MarqueeIndicatorBottom + 48.dp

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

// ---------------------------------------------------------------- Spotlight (text-forward, was Editorial)

/**
 * HH-11 Spotlight: type is the hero. No full-bleed art: the page colour is washed with the current
 * title's dominant colour, the name is set huge, and the artwork shrinks to a slim ribbon below the
 * copy. Logos are ignored on purpose (this look is about the words).
 */
@Composable
private fun SpotlightHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewMetaLayout,
    indicator: MewHeroPageIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
    widthDp: Float,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val tokens = MaterialTheme.nuvio
    // Ribbon grows with the width (tablets) so the art keeps its slim-banner proportion; the hero
    // height itself is capped in mewHomeHeroHeightDp, so wide screens don't get an empty band.
    val ribbonHeight = mewSpotlightRibbonHeightDp(widthDp).dp
    // Narrow phones: two title lines leave the overview room for at least a line.
    val titleLines = if (widthDp < MEW_SPOTLIGHT_NARROW_DP) 2 else 3
    val current = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    val tint = rememberArtworkDominantColor(current.mewBackdropUrl(), enabled = !motion.lite) ?: tokens.colors.accent
    val wash by androidx.compose.animation.animateColorAsState(tint, motion.tweenMs(420), label = "mewSpotlightWash")
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                drawRect(tokens.colors.background)
                drawRect(Brush.verticalGradient(listOf(wash.copy(alpha = 0.55f), wash.copy(alpha = 0.18f), Color.Transparent)))
            },
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            key = { items[it].stableKey() },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items[page]
            Column(
                Modifier
                    .fillMaxSize()
                    .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
                    .statusBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = SpotlightBottomPadding)
                    .mewHeroContentLayer(pagerState, page, factor = 0.28f, reduced = motion.reduced),
                verticalArrangement = Arrangement.spacedBy(SpotlightGap),
            ) {
                // Copy block takes the free height and gives way first (overview shrinks/ellipsizes), so on
                // short heroes or 360dp widths it can never run under the CTA slot or the art ribbon.
                Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(SpotlightGap)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp,
                        lineHeight = 40.sp,
                    ),
                    color = tokens.colors.textPrimary,
                    maxLines = titleLines,
                    overflow = TextOverflow.Ellipsis,
                )
                MewHeroMetadata(item, meta, color = tokens.colors.textSecondary)
                MewHeroOverview(item, knobs.showOverview, maxLines = 3, modifier = Modifier.fillMaxWidth(0.94f).weight(1f, fill = false), color = tokens.colors.textSecondary)
                }
                // Reserved slot for the shared CTA row drawn above the pager (kept out of the swipe).
                Spacer(Modifier.height(SpotlightCtaSlot))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(ribbonHeight)
                        .clip(RoundedCornerShape(14.dp)),
                ) {
                    MewHeroArtwork(item.mewLandscapeUrl(), Modifier.fillMaxSize())
                }
            }
        }
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = SpotlightBottomPadding + ribbonHeight + SpotlightGap)
                .height(SpotlightCtaSlot),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.runtime.CompositionLocalProvider(LocalMewHeroInk provides tokens.colors.textPrimary) {
                MewHeroCtaRow(current, knobs.cta, actions, modifier = Modifier.weight(1f))
                MewHeroPageIndicator(indicator, pagerState, color = tokens.colors.textPrimary)
            }
        }
    }
}

private val SpotlightGap = 12.dp
private val SpotlightCtaSlot = 56.dp
private val SpotlightBottomPadding = 16.dp

// ---------------------------------------------------------------- 3D carousel (was Peek carousel)

/**
 * HH-05 3D carousel: portrait posters on a cover-flow ring. Neighbours tilt away (rotationY) and
 * recede; the centred poster's title, metadata and actions sit centred beneath. All transforms are
 * read from the pager in graphicsLayer, so swiping never recomposes the pages.
 */
@Composable
private fun CarouselHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewMetaLayout,
    indicator: MewHeroPageIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val tokens = MaterialTheme.nuvio
    val current = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)) {
        // Stage: current backdrop, heavily dimmed, fading into the page colour.
        MewHeroArtwork(current.mewBackdropUrl(), Modifier.fillMaxSize().graphicsLayer { alpha = 0.38f })
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, 0.55f to tokens.colors.background.copy(alpha = 0.6f), 1f to tokens.colors.background)))
        val posterWidth = (maxWidth * 0.50f).coerceAtMost(240.dp)
        val sidePad = (maxWidth - posterWidth) / 2
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = sidePad),
                beyondViewportPageCount = 2,
                key = { items[it].stableKey() },
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) { page ->
                val item = items[page]
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(2f / 3f, matchHeightConstraintsFirst = true)
                            .graphicsLayer {
                                val o = pagerState.mewPageOffset(page).coerceIn(-2f, 2f)
                                val d = abs(o).coerceAtMost(1f)
                                cameraDistance = 14f * density
                                if (!motion.reduced) rotationY = o * 38f
                                val s = lerp(1f, 0.8f, d)
                                scaleX = s; scaleY = s
                                alpha = lerp(1f, 0.6f, d)
                                translationX = o * size.width * 0.10f
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                            .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
                            .semantics { contentDescription = item.name },
                    ) {
                        MewHeroArtwork(item.mewPosterUrl(), Modifier.fillMaxSize())
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    current.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                MewHeroMetadata(current, meta, color = tokens.colors.textSecondary, centered = true)
                androidx.compose.runtime.CompositionLocalProvider(LocalMewHeroInk provides tokens.colors.textPrimary) {
                    MewHeroCtaRow(current, knobs.cta, actions, centered = true)
                }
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
    meta: MewMetaLayout,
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
    meta: MewMetaLayout,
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
    meta: MewMetaLayout,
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

// ---------------------------------------------------------------- Poster + info card (was Split spotlight)

/**
 * HH-06 Poster card: the backdrop fills the top of the stage; a solid elevated card rises from the
 * bottom with the poster overlapping its top edge and the title, metadata, overview and actions inside.
 * The card content pages; the backdrop cross-fades behind it.
 */
@Composable
private fun PosterCardHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewMetaLayout,
    indicator: MewHeroPageIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val tokens = MaterialTheme.nuvio
    Box(Modifier.fillMaxWidth().height(height)) {
        // Backdrop band: one image per page, cross-faded from the pager (no recomposition while swiping).
        Box(Modifier.fillMaxWidth().fillMaxHeight(0.62f)) {
            val settled = pagerState.currentPage.coerceIn(0, items.lastIndex)
            listOf(settled - 1, settled, settled + 1).filter { it in items.indices }.forEach { page ->
                androidx.compose.runtime.key(items[page].stableKey()) {
                MewHeroArtwork(
                    items[page].mewBackdropUrl(),
                    Modifier.fillMaxSize().graphicsLayer {
                        alpha = (1f - abs(pagerState.mewPageOffset(page))).coerceIn(0f, 1f)
                    },
                )
                }
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.35f), 0.4f to Color.Transparent, 1f to tokens.colors.background)))
        }
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            pageSpacing = 16.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            key = { items[it].stableKey() },
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.62f),
        ) { page ->
            val item = items[page]
            Box(Modifier.fillMaxSize().padding(bottom = 12.dp)) {
                // The card.
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.80f)
                        .graphicsLayer {
                            shadowElevation = 18.dp.toPx()
                            shape = RoundedCornerShape(28.dp)
                            clip = true
                        }
                        .background(tokens.colors.surfaceElevated)
                        .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
                        .padding(start = 148.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        item.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    MewHeroMetadata(item, meta, color = tokens.colors.textSecondary)
                    Spacer(Modifier.weight(1f))
                    androidx.compose.runtime.CompositionLocalProvider(LocalMewHeroInk provides tokens.colors.textPrimary) {
                        MewHeroCtaRow(item, knobs.cta, actions)
                    }
                }
                // Poster overlapping the card's top edge.
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 16.dp)
                        .width(118.dp)
                        .aspectRatio(2f / 3f)
                        .graphicsLayer {
                            shadowElevation = 22.dp.toPx()
                            shape = RoundedCornerShape(16.dp)
                            clip = true
                            if (!motion.reduced) rotationZ = pagerState.mewPageOffset(page).coerceIn(-1f, 1f) * -6f
                        }
                        .semantics { contentDescription = item.name },
                ) {
                    MewHeroArtwork(item.mewPosterUrl(), Modifier.fillMaxSize())
                }
            }
        }
        MewHeroPageIndicator(indicator, pagerState, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 16.dp, top = 4.dp))
    }
}

// ---------------------------------------------------------------- Banner strip (compact)

/**
 * HH-13 Banner strip: a short row of wide banners (≈2.2:1) with the next one peeking, title and a
 * Play button on a left scrim. Gets the rows on screen immediately; ideal for small phones.
 */
@Composable
private fun BannerStripHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewMetaLayout,
    indicator: MewHeroPageIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    val tokens = MaterialTheme.nuvio
    Column(Modifier.fillMaxWidth().height(height).statusBarsPadding().padding(top = 8.dp)) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(start = 16.dp, end = 40.dp),
            pageSpacing = 10.dp,
            beyondViewportPageCount = 1,
            key = { items[it].stableKey() },
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { page ->
            val item = items[page]
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val d = abs(pagerState.mewPageOffset(page)).coerceIn(0f, 1f)
                        alpha = lerp(1f, 0.7f, d)
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) },
            ) {
                MewHeroArtwork(item.mewLandscapeUrl(), Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.78f), 0.62f to Color.Transparent)))
                Row(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MewHeroTitle(item, knobs.title, maxLogoHeight = 40.dp, maxLogoWidth = 170.dp, textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        MewHeroMetadata(item, meta)
                    }
                    val playLabel = stringResource(Res.string.mew_home_play_title, item.name)
                    MewHeroRoundButton(Icons.Rounded.PlayArrow, playLabel, filled = true) { actions.onPlayClick?.invoke(item) }
                }
            }
        }
        MewHeroPageIndicator(
            indicator,
            pagerState,
            Modifier.align(Alignment.CenterHorizontally).padding(top = 2.dp),
            color = tokens.colors.textPrimary,
        )
    }
}

// ---------------------------------------------------------------- Logo stage

/**
 * HH-07 Logo stage: a dimmed full-bleed backdrop with the title logo centre stage. Tapping the logo
 * reveals metadata, overview and actions (tap again to hide); TalkBack users get the reveal as a button.
 */
@Composable
private fun LogoStageHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    meta: MewMetaLayout,
    indicator: MewHeroPageIndicator,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    var revealed by remember { mutableStateOf(false) }
    // Auto-advance pauses while the details are revealed so they don't vanish under the reader.
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = !revealed)
    // Billboard: the slow Ken Burns drift is this variant's identity, so it runs whenever ambient motion is allowed.
    val ambient = rememberMewHeroAmbient(active = motion.allowsAmbient)
    val revealLabel = stringResource(Res.string.mew_home_reveal_details)
    Box(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            key = { items[it].stableKey() },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items[page]
            Box(Modifier.fillMaxSize()) {
                MewHeroArtwork(
                    item.mewBackdropUrl(),
                    Modifier.fillMaxSize().mewHeroBackdropLayer(pagerState, page, motion, ambient),
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.88f)))))
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                        .mewHeroContentLayer(pagerState, page, factor = 0.1f, reduced = motion.reduced),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button, onClickLabel = revealLabel) { revealed = !revealed }
                            .padding(8.dp),
                    ) {
                        MewHeroTitle(
                            item,
                            knobs.title,
                            maxLogoHeight = 120.dp,
                            maxLogoWidth = 320.dp,
                            textStyle = MaterialTheme.typography.displaySmall,
                            textAlign = TextAlign.Center,
                            logoAlignment = Alignment.Center,
                        )
                    }
                    AnimatedVisibility(
                        visible = revealed,
                        enter = fadeIn(motion.tweenMs(220)) + expandVertically(motion.tweenMs(220)),
                        exit = fadeOut(motion.tweenMs(160)) + shrinkVertically(motion.tweenMs(160)),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MewHeroMetadata(item, meta, centered = true)
                            MewHeroOverview(item, knobs.showOverview, maxLines = 3, centered = true)
                            MewHeroCtaRow(item, knobs.cta, actions, centered = true)
                        }
                    }
                }
            }
        }
        // Letterbox bars sell the "billboard / trailer" framing.
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().height(2.dp).background(Color.White.copy(alpha = 0.10f)))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(26.dp).background(Color.Black))
        MewHeroPageIndicator(indicator, pagerState, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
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
            tween(MewHomeMotionValues.AmbientHalfCycleMs, easing = MewEasing.InOutSine),
            RepeatMode.Reverse,
        ),
        label = "mewStudioHeroAmbientT",
    )
}

/** Reserved-height placeholder while hero items load, matching the variant height (no jump). */
@Composable
internal fun MewHomeStudioHeroReservedSpace(
    variant: MewHeroStyle,
    knobs: MewHomeHeroKnobs,
    viewportHeight: Dp,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        Spacer(Modifier.fillMaxWidth().height(mewHomeHeroHeightDp(variant, knobs.height, viewportHeight.value, maxWidth.value).dp))
    }
}
