package com.nuvio.app.features.home

// Mew Studio (home): opt-in Home hero variants. Each variant takes the real Home hero items
// (`HomeUiState.heroItems`) plus [MewHomeHeroKnobs], so they can be previewed with live data.
//
// Premium pass (design/premium-heroes): the lineup is curated to four distinct compositions that share
// the Default hero's content foundation (MewDisplayContent.kt): logo art first, the cleaned display
// title, Default's metadata rows, one CTA cluster and Default's stretching dots. Art fades into the theme
// background exactly like Default (no hard bands, no boxed borders, no flat colour fills).
//
//  - Cinematic (Marquee): full-bleed key art, parallax + crossfade, staged copy, scroll-linked scrim.
//  - Feature card (SplitSpotlight): a floating rounded tile whose dominant colour glows into the page.
//  - 3D carousel (PeekCarousel): cover-flow posters over a dimmed, crossfading backdrop stage.
//  - Filmstrip: full-bleed art with a thumbnail strip selector.
//
// Retired styles (Editorial, LogoStage, BannerStrip, Mosaic, LogoCollapse) still decode and render the
// nearest kept style through MewHeroStyle.canonical(), so no stored setting is lost.
//
// Skill rules applied: apple-design §2 (gestures track 1:1), §3 (interruptible; all motion is derived
// from the pager/scroll position, nothing to cancel), §14 (reduced motion keeps only crossfades);
// emil-design-eng "animate transform + opacity only", "no blur for 60fps"; no-ai-slop (no gradient
// borders, no glow rings, one accent, no decorative chrome); mobile-android-design (48dp targets,
// content descriptions, Role.Tab for page selectors).

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.nuvio.app.core.ui.LocalMewStudioPreview
import com.nuvio.app.core.ui.mewPagerBeyondCount
import com.nuvio.app.core.ui.rememberArtworkDominantColor
import com.nuvio.app.features.settings.MewHeroCta
import com.nuvio.app.features.settings.MewHeroPageIndicator
import com.nuvio.app.features.settings.MewHeroStyle
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.settings.MewTitleDisplay
import com.nuvio.app.features.settings.canonical
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_home_go_to_page
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * Entry point for the Studio hero. Returns without drawing when [variant] is Default — the caller
 * keeps the existing hero in that case (HOOKS.md: default → existing code path untouched).
 * Home and every Studio preview call this same composable, so previews never drift from Home.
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
    val limited = remember(items, knobs.itemCount) { items.mewHeroLimited(knobs.itemCount) }
    if (limited.isEmpty()) return
    // Same enrichment as Default (details logo, genres, rating) from the shared hero-meta cache.
    val (heroItems, flags) = rememberMewHeroDisplay(limited)
    val style = variant.canonical()
    CompositionLocalProvider(
        LocalMewHeroDisplayFlags provides flags,
        LocalMewHeroInk provides MaterialTheme.colorScheme.onBackground,
    ) {
        BoxWithConstraints(modifier.fillMaxWidth()) {
            val heightDp = mewHomeHeroHeightDp(style, knobs.height, viewportHeight.value, maxWidth.value).dp
            val scrollPx = rememberMewHeroScrollPx(listState)
            val motion = currentMewHomeMotion()
            val autoInterval = if (autoScrollEnabled && style.pages && !motion.screenReader) knobs.autoAdvance.intervalMs else null
            val wide = maxWidth >= 600.dp
            when (style) {
                MewHeroStyle.Marquee -> CinematicHero(heroItems, knobs, autoInterval, heightDp, actions, scrollPx, wide)
                MewHeroStyle.SplitSpotlight -> FeatureCardHero(heroItems, knobs, autoInterval, heightDp, actions, maxWidth)
                MewHeroStyle.PeekCarousel -> CarouselHero(heroItems, knobs, autoInterval, heightDp, actions, maxWidth)
                MewHeroStyle.Filmstrip -> FilmstripHero(heroItems, knobs, autoInterval, heightDp, actions, scrollPx, wide)
                else -> Unit
            }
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

// ---------------------------------------------------------------- Shared content (knob-aware)

/** Title art: logo first (like Default) unless the Studio title knob asks for text. */
@Composable
private fun HeroTitle(
    item: MetaPreview,
    knobs: MewHomeHeroKnobs,
    align: MewDisplayAlign,
    modifier: Modifier = Modifier,
    logoWidthFraction: Float = 0.62f,
    maxLogoHeight: Dp = 124.dp,
    textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.displaySmall,
    color: Color = MaterialTheme.colorScheme.onBackground,
    maxLines: Int = 2,
) {
    MewDisplayTitleArt(
        item = item,
        modifier = modifier,
        align = align,
        preferLogo = knobs.title == MewTitleDisplay.LogoWhenAvailable,
        logoWidthFraction = logoWidthFraction,
        maxLogoHeight = maxLogoHeight,
        textStyle = textStyle,
        color = color,
        maxLines = maxLines,
    )
}

/** Default's metadata rows unless the user picked an explicit Studio metadata layout. */
@Composable
private fun HeroMeta(item: MetaPreview, knobs: MewHomeHeroKnobs, align: MewDisplayAlign) {
    if (knobs.meta == MewMetaLayout.Classic) {
        MewDisplayMeta(item, align)
    } else {
        MewHeroMetadata(
            item = item,
            style = knobs.meta,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f),
            centered = align == MewDisplayAlign.Center,
        )
    }
}

/** One CTA cluster (Default action) unless the user picked an explicit Studio CTA set. */
@Composable
private fun HeroCta(
    item: MetaPreview,
    knobs: MewHomeHeroKnobs,
    actions: MewHomeHeroActions,
    align: MewDisplayAlign,
    modifier: Modifier = Modifier,
) {
    if (knobs.cta == MewHeroCta.VariantDefault) {
        MewDisplayCtaCluster(item, actions, modifier, align)
    } else {
        MewHeroCtaRow(item, knobs.cta, actions, modifier, centered = align == MewDisplayAlign.Center)
    }
}

/** Default's stretching dots unless the user picked an explicit indicator. */
@Composable
private fun HeroIndicator(pagerState: PagerState, knobs: MewHomeHeroKnobs, modifier: Modifier = Modifier) {
    when (knobs.indicator) {
        MewHeroPageIndicator.VariantDefault, MewHeroPageIndicator.Dots -> MewDisplayPageDots(pagerState, modifier)
        else -> MewHeroPageIndicator(knobs.indicator, pagerState, modifier, color = MaterialTheme.colorScheme.onBackground)
    }
}

/**
 * Pinned art stack: the settled page is drawn opaque underneath and its neighbours on top with an
 * opacity that follows the pager, so swiping reads as a true crossfade (never a dark dip) with a small
 * parallax drift. Only the current page ±1 are composed (the current page only in a Studio preview);
 * each image keeps its key (no reloads).
 */
@Composable
private fun BoxScope.HeroArtStack(
    items: List<MetaPreview>,
    pagerState: PagerState,
    url: (MetaPreview) -> String?,
    modifier: Modifier = Modifier,
    drift: Float = 0.12f,
    scrollPx: () -> Float = { 0f },
    heightPx: Float = 0f,
) {
    val motion = currentMewHomeMotion()
    val base = pagerState.currentPage.coerceIn(0, items.lastIndex)
    // Studio previews never swipe, so the neighbour layers would stay at alpha 0: don't compose them.
    val preview = LocalMewStudioPreview.current
    val order = remember(base, items.size, preview) { mewHeroArtLayers(base, items.lastIndex, preview) }
    order.forEach { page ->
        key(items[page].stableKey()) {
            MewHeroArtwork(
                url = url(items[page]),
                modifier = modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val o = pagerState.mewPageOffset(page)
                        val visible = (1f - abs(o)).coerceIn(0f, 1f)
                        alpha = if (page == base) 1f else visible
                        if (!motion.reduced) {
                            translationX = o * size.width * drift
                            if (heightPx > 0f) translationY = scrollPx().coerceIn(0f, heightPx) * 0.3f
                            val s = 1.04f
                            scaleX = s; scaleY = s
                        }
                    },
            )
        }
    }
}

/**
 * Default's fade: art dissolves into the theme background (the same stops as HomeHeroSection), plus a
 * soft start-side wash for start-aligned copy. Gradients only, no bands.
 */
private fun Modifier.heroFade(background: Color, startWash: Boolean): Modifier = drawWithContent {
    drawContent()
    drawRect(
        Brush.verticalGradient(
            0f to background.copy(alpha = 0.02f),
            0.35f to background.copy(alpha = 0.12f),
            0.62f to background.copy(alpha = 0.34f),
            0.84f to background.copy(alpha = 0.78f),
            1f to background,
        ),
    )
    if (startWash) {
        drawRect(
            Brush.horizontalGradient(
                0f to background.copy(alpha = 0.50f),
                0.55f to background.copy(alpha = 0.10f),
                0.85f to Color.Transparent,
            ),
        )
    }
}

// ---------------------------------------------------------------- Cinematic

@Composable
private fun CinematicHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
    scrollPx: () -> Float,
    wide: Boolean,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    MewHeroSnapHaptic(pagerState)
    val background = MaterialTheme.colorScheme.background
    val heightPx = with(LocalDensity.current) { height.toPx() }
    val showDots = items.size > 1 && knobs.indicator != MewHeroPageIndicator.None
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
            .mewScrollScrim(scrollPx, heightPx, background),
    ) {
        Box(Modifier.matchParentSize().heroFade(background, startWash = true)) {
            HeroArtStack(items, pagerState, { it.mewBackdropUrl() }, scrollPx = scrollPx, heightPx = heightPx)
        }
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = mewPagerBeyondCount(1),
            key = { items[it].stableKey() },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items[page]
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) },
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, bottom = if (showDots) 52.dp else 28.dp)
                        .graphicsLayer {
                            // Copy lifts slightly as the hero scrolls away (no recomposition).
                            if (!motion.reduced) translationY = -scrollPx().coerceIn(0f, heightPx) * 0.12f
                        },
                ) {
                    HeroTitle(
                        item = item,
                        knobs = knobs,
                        align = MewDisplayAlign.Start,
                        logoWidthFraction = if (wide) 0.56f else 0.62f,
                        maxLogoHeight = if (wide) 120.dp else 96.dp,
                        modifier = Modifier.mewStagedContent(pagerState, page, stage = 0, reduced = motion.reduced),
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.mewStagedContent(pagerState, page, stage = 1, reduced = motion.reduced)) {
                        HeroMeta(item, knobs, MewDisplayAlign.Start)
                    }
                    if (knobs.showOverview) {
                        MewHeroOverview(
                            item = item,
                            show = true,
                            maxLines = 2,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .fillMaxWidth(0.94f)
                                .mewStagedContent(pagerState, page, stage = 1, reduced = motion.reduced),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    HeroCta(
                        item = item,
                        knobs = knobs,
                        actions = actions,
                        align = MewDisplayAlign.Start,
                        modifier = Modifier.mewStagedContent(pagerState, page, stage = 2, reduced = motion.reduced),
                    )
                }
            }
        }
        if (showDots) {
            HeroIndicator(pagerState, knobs, Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 16.dp))
        }
    }
}

// ---------------------------------------------------------------- Feature card

@Composable
private fun FeatureCardHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
    maxWidth: Dp,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    MewHeroSnapHaptic(pagerState)
    val background = MaterialTheme.colorScheme.background
    val current = items[pagerState.settledPage.coerceIn(0, items.lastIndex)]
    // The title's own colour reflects into the page (Netflix-style), animated over ~480ms.
    val tint = rememberArtworkDominantColor(current.mewBackdropUrl(), enabled = !motion.lite)
        ?: MaterialTheme.colorScheme.primary
    val glow by animateColorAsState(tint, motion.tweenMs(480), label = "mewFeatureGlow")
    val tileWidth = (maxWidth - 48.dp).coerceAtMost(420.dp)
    val sidePad = ((maxWidth - tileWidth) / 2).coerceAtLeast(24.dp)
    val shape = RoundedCornerShape(20.dp)
    val showDots = items.size > 1 && knobs.indicator != MewHeroPageIndicator.None
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                drawRect(background)
                drawRect(
                    Brush.verticalGradient(
                        0f to glow.copy(alpha = 0.50f),
                        0.55f to glow.copy(alpha = 0.18f),
                        1f to Color.Transparent,
                    ),
                )
            },
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(top = MewHeroHeaderLane)) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = sidePad),
                pageSpacing = 12.dp,
                beyondViewportPageCount = mewPagerBeyondCount(1),
                key = { items[it].stableKey() },
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) { page ->
                val item = items[page]
                val backdrop = item.banner?.takeIf(String::isNotBlank) ?: item.landscapePoster?.takeIf(String::isNotBlank)
                val hasLogo = !item.logo.isNullOrBlank() && knobs.title == MewTitleDisplay.LogoWhenAvailable
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .aspectRatio(0.8f)
                            .graphicsLayer {
                                val d = abs(pagerState.mewPageOffset(page)).coerceIn(0f, 1f)
                                val s = if (motion.reduced) 1f else lerp(1f, 0.92f, d)
                                scaleX = s; scaleY = s
                                alpha = lerp(1f, 0.55f, d)
                                shadowElevation = 18.dp.toPx() * (1f - d)
                                this.shape = shape
                                clip = true
                            }
                            .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
                            .semantics { contentDescription = item.mewDisplayName },
                    ) {
                        MewHeroArtwork(
                            url = backdrop ?: item.mewPosterUrl(),
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                if (!motion.reduced) {
                                    // Art slides inside the tile a little slower than the tile: depth.
                                    translationX = pagerState.mewPageOffset(page) * size.width * 0.14f
                                    scaleX = 1.12f; scaleY = 1.12f
                                }
                            },
                        )
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    0.42f to Color.Transparent,
                                    0.78f to Color.Black.copy(alpha = 0.55f),
                                    1f to Color.Black.copy(alpha = 0.86f),
                                ),
                            ),
                        )
                        // Content over art is always light, whatever the app theme.
                        MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(onBackground = Color.White)) {
                            CompositionLocalProvider(LocalMewHeroInk provides Color.White) {
                                Column(
                                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    // A poster-only item already carries its title in the art: don't repeat it.
                                    if (backdrop != null || hasLogo) {
                                        HeroTitle(
                                            item = item,
                                            knobs = knobs,
                                            align = MewDisplayAlign.Center,
                                            logoWidthFraction = 0.72f,
                                            maxLogoHeight = 84.dp,
                                            textStyle = MaterialTheme.typography.headlineMedium,
                                            color = Color.White,
                                            modifier = Modifier.mewStagedContent(pagerState, page, 0, motion.reduced),
                                        )
                                        Spacer(Modifier.height(10.dp))
                                    }
                                    Box(Modifier.mewStagedContent(pagerState, page, 1, motion.reduced)) {
                                        HeroMeta(item, knobs, MewDisplayAlign.Center)
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    HeroCta(
                                        item, knobs, actions, MewDisplayAlign.Center,
                                        Modifier.mewStagedContent(pagerState, page, 2, motion.reduced),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (showDots) {
                HeroIndicator(pagerState, knobs, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp))
            } else {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- 3D carousel

@Composable
private fun CarouselHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
    maxWidth: Dp,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    MewHeroSnapHaptic(pagerState)
    val background = MaterialTheme.colorScheme.background
    val current = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    val showDots = items.size > 1 && knobs.indicator != MewHeroPageIndicator.None
    Box(Modifier.fillMaxWidth().height(height).clipToBounds()) {
        // Stage: the backdrop crossfades behind the posters, dimmed and fading into the page.
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = 0.42f }
                .heroFade(background, startWash = false),
        ) {
            HeroArtStack(items, pagerState, { it.mewBackdropUrl() }, drift = 0.06f)
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(0.5f to Color.Transparent, 1f to background),
            ),
        )
        val posterWidth = (maxWidth * 0.52f).coerceAtMost(260.dp)
        val sidePad = (maxWidth - posterWidth) / 2
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(top = MewHeroHeaderLane), horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = sidePad),
                beyondViewportPageCount = mewPagerBeyondCount(2),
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
                                cameraDistance = 16f * density
                                if (!motion.reduced) rotationY = o * 28f
                                val s = lerp(1f, 0.82f, d)
                                scaleX = s; scaleY = s
                                alpha = lerp(1f, 0.55f, d)
                                translationX = o * size.width * 0.08f
                                shadowElevation = 14.dp.toPx() * (1f - d)
                                shape = RoundedCornerShape(16.dp)
                                clip = true
                            }
                            .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
                            .semantics { contentDescription = item.mewDisplayName },
                    ) {
                        MewHeroArtwork(item.mewPosterUrl(), Modifier.fillMaxSize())
                    }
                }
            }
            // Caption dips out at the page hand-off and back in with the new title (pager-driven).
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = if (showDots) 4.dp else 16.dp)
                    .graphicsLayer { alpha = (1f - 2.2f * abs(pagerState.currentPageOffsetFraction)).coerceIn(0f, 1f) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HeroTitle(
                    item = current,
                    knobs = knobs,
                    align = MewDisplayAlign.Center,
                    logoWidthFraction = 0.5f,
                    maxLogoHeight = 56.dp,
                    textStyle = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                )
                Spacer(Modifier.height(8.dp))
                HeroMeta(current, knobs, MewDisplayAlign.Center)
                Spacer(Modifier.height(14.dp))
                HeroCta(current, knobs, actions, MewDisplayAlign.Center)
            }
            if (showDots) {
                HeroIndicator(pagerState, knobs, Modifier.padding(top = 4.dp, bottom = 12.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- Filmstrip

@Composable
private fun FilmstripHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
    scrollPx: () -> Float,
    wide: Boolean,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    MewHeroSnapHaptic(pagerState)
    val scope = rememberCoroutineScope()
    val stripState = rememberLazyListState()
    val background = MaterialTheme.colorScheme.background
    val ink = MaterialTheme.colorScheme.onBackground
    val heightPx = with(LocalDensity.current) { height.toPx() }
    LaunchedEffect(pagerState.currentPage) {
        val target = (pagerState.currentPage - 1).coerceAtLeast(0)
        if (motion.reduced) stripState.scrollToItem(target) else stripState.animateScrollToItem(target)
    }
    Column(Modifier.fillMaxWidth().height(height).mewScrollScrim(scrollPx, heightPx, background)) {
        Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
            Box(Modifier.matchParentSize().heroFade(background, startWash = true)) {
                HeroArtStack(items, pagerState, { it.mewBackdropUrl() }, scrollPx = scrollPx, heightPx = heightPx)
            }
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = mewPagerBeyondCount(1),
                key = { items[it].stableKey() },
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val item = items[page]
                Box(Modifier.fillMaxSize().clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }) {
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                    ) {
                        HeroTitle(
                            item = item,
                            knobs = knobs,
                            align = MewDisplayAlign.Start,
                            logoWidthFraction = if (wide) 0.5f else 0.58f,
                            maxLogoHeight = 88.dp,
                            textStyle = MaterialTheme.typography.headlineLarge,
                            modifier = Modifier.mewStagedContent(pagerState, page, 0, motion.reduced),
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.mewStagedContent(pagerState, page, 1, motion.reduced)) {
                            HeroMeta(item, knobs, MewDisplayAlign.Start)
                        }
                        Spacer(Modifier.height(14.dp))
                        HeroCta(item, knobs, actions, MewDisplayAlign.Start, Modifier.mewStagedContent(pagerState, page, 2, motion.reduced))
                    }
                }
            }
        }
        // The strip is the page selector, so there is no extra indicator (one indicator per hero).
        LazyRow(
            state = stripState,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(items, key = { _, it -> it.stableKey() }) { index, item ->
                val label = stringResource(Res.string.mew_home_go_to_page, index + 1)
                Box(
                    Modifier
                        .width(if (wide) 144.dp else 112.dp)
                        .aspectRatio(16f / 9f)
                        .graphicsLayer {
                            val active = (1f - abs(pagerState.mewPageOffset(index))).coerceIn(0f, 1f)
                            alpha = 0.45f + 0.55f * active
                            shape = RoundedCornerShape(10.dp)
                            clip = true
                        }
                        .clickable(role = Role.Tab) {
                            scope.launch { if (motion.reduced) pagerState.scrollToPage(index) else pagerState.animateScrollToPage(index) }
                        }
                        .semantics { contentDescription = "$label, ${item.mewDisplayName}" },
                ) {
                    MewHeroArtwork(item.mewLandscapeUrl(), Modifier.fillMaxSize())
                    // Active-thumb underline, drawn (not laid out) from the pager position.
                    Box(
                        Modifier.fillMaxSize().drawWithContent {
                            drawContent()
                            val active = (1f - abs(pagerState.mewPageOffset(index))).coerceIn(0f, 1f)
                            if (active > 0.01f) {
                                val h = 3.dp.toPx()
                                drawRect(ink.copy(alpha = 0.9f * active), topLeft = Offset(0f, size.height - h), size = Size(size.width * active, h))
                            }
                        },
                    )
                }
            }
        }
    }
}

/**
 * Art layers of a cross-fading hero stack, settled page first (drawn opaque underneath). Real screens
 * keep both neighbours composed so a swipe never reloads; a Studio preview composes the settled page only.
 */
internal fun mewHeroArtLayers(base: Int, lastIndex: Int, preview: Boolean): List<Int> {
    if (lastIndex < 0) return emptyList()
    val settled = base.coerceIn(0, lastIndex)
    if (preview) return listOf(settled)
    return buildList {
        add(settled)
        if (settled - 1 >= 0) add(settled - 1)
        if (settled + 1 <= lastIndex) add(settled + 1)
    }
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

/** Header lane above floating-tile heroes: keeps the Home-source button clear of the artwork. */
private val MewHeroHeaderLane = 52.dp
