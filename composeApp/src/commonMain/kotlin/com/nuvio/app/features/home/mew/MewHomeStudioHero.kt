package com.nuvio.app.features.home

// Mew Studio (home): opt-in Home hero variants. Each variant takes the real Home hero items
// (`HomeUiState.heroItems`) plus [MewHomeHeroKnobs], so they can be previewed with live data.
//
// Premium pass (design/premium-heroes): the lineup is curated to three distinct compositions that share
// the Default hero's content foundation (MewDisplayContent.kt): logo art first, the cleaned display
// title, Default's metadata rows, one CTA cluster and Default's stretching dots. Art fades into the theme
// background exactly like Default (no hard bands, no boxed borders, no flat colour fills).
//
//  - Cinematic (Marquee): full-bleed key art, parallax + crossfade, staged copy, scroll-linked scrim.
//  - 3D carousel (PeekCarousel): cover-flow posters over a dimmed, crossfading backdrop stage.
//  - Filmstrip: full-bleed art with a thumbnail strip selector.
//
// Review cycle 1 removed Feature card (SplitSpotlight → 3D carousel) and redesigned the rest: one fact row
// (X1/X2), logo-or-textless-title rule (X5), size-class type, baseline-anchored copy, centred carousel.
// Retired styles (Editorial, LogoStage, BannerStrip, Mosaic, LogoCollapse, SplitSpotlight) still decode and render the
// nearest kept style through MewHeroStyle.canonical(), so no stored setting is lost.
//
// Skill rules applied: apple-design §2 (gestures track 1:1), §3 (interruptible; all motion is derived
// from the pager/scroll position, nothing to cancel), §14 (reduced motion keeps only crossfades);
// emil-design-eng "animate transform + opacity only", "no blur for 60fps"; no-ai-slop (no gradient
// borders, no glow rings, one accent, no decorative chrome); mobile-android-design (48dp targets,
// content descriptions, Role.Tab for page selectors).

import androidx.compose.animation.core.spring
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.zIndex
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
    val kinds = rememberMewHeroKinds(heroItems)
    val style = variant.canonical()
    CompositionLocalProvider(
        LocalMewHeroDisplayFlags provides flags,
        LocalMewHeroKinds provides kinds,
        LocalMewHeroInk provides MaterialTheme.colorScheme.onBackground,
    ) {
        BoxWithConstraints(modifier.fillMaxWidth()) {
            val heightDp = mewHomeHeroHeightDp(style, knobs.height, viewportHeight.value, maxWidth.value).dp
            val scrollPx = rememberMewHeroScrollPx(listState)
            val motion = currentMewHomeMotion()
            val autoInterval = if (autoScrollEnabled && style.pages && !motion.screenReader) knobs.autoAdvance.intervalMs else null
            when (style) {
                MewHeroStyle.Marquee -> CinematicHero(heroItems, knobs, autoInterval, heightDp, actions, scrollPx, maxWidth)
                MewHeroStyle.PeekCarousel -> CarouselHero(heroItems, knobs, autoInterval, heightDp, actions)
                MewHeroStyle.Filmstrip -> FilmstripHero(heroItems, knobs, autoInterval, heightDp, actions, scrollPx, maxWidth)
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
    maxLogoWidth: Dp = 320.dp,
    maxLogoHeight: Dp = 124.dp,
    textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.displaySmall,
    color: Color = MaterialTheme.colorScheme.onBackground,
    maxLines: Int = 2,
    textWeight: FontWeight = FontWeight.Black,
    letterSpacing: TextUnit = (-0.5).sp,
) {
    MewDisplayTitleArt(
        item = item,
        modifier = modifier,
        align = align,
        preferLogo = knobs.title == MewTitleDisplay.LogoWhenAvailable,
        logoWidthFraction = logoWidthFraction,
        maxLogoWidth = maxLogoWidth,
        maxLogoHeight = maxLogoHeight,
        // Light ink over art gets a soft shadow so it holds on busy or bright artwork (brief R7).
        textStyle = if (color.luminance() > 0.5f) {
            textStyle.copy(shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 2f), 14f))
        } else {
            textStyle
        },
        color = color,
        maxLines = maxLines,
        textWeight = textWeight,
        letterSpacing = letterSpacing,
    )
}

/** The one Mew fact row (review X2) unless the user picked an explicit Studio metadata layout. */
@Composable
private fun HeroMeta(item: MetaPreview, knobs: MewHomeHeroKnobs, align: MewDisplayAlign) {
    if (knobs.meta == MewMetaLayout.Classic) {
        MewHeroFactRow(item, centered = align == MewDisplayAlign.Center)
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
            // Legibility from a scrim, not boxes: ~0 → 85 % over the bottom ~45 % (brief §4).
            0f to background.copy(alpha = 0.02f),
            0.40f to background.copy(alpha = 0.10f),
            0.58f to background.copy(alpha = 0.42f),
            0.78f to background.copy(alpha = 0.85f),
            1f to background,
        ),
    )
    if (startWash) {
        drawRect(
            Brush.horizontalGradient(
                0f to background.copy(alpha = 0.60f),
                0.55f to background.copy(alpha = 0.14f),
                0.85f to Color.Transparent,
            ),
        )
    }
}

// ---------------------------------------------------------------- Review cycle 1: shared type + title rules

/** Display title size per size class (design review: 24sp under 400dp, 28sp at ~411dp, 34sp from 600dp). */
internal fun mewHeroTitleSp(widthDp: Float): Float = when {
    widthDp >= 600f -> 34f
    widthDp < 400f -> 24f
    else -> 28f
}

/** What the hero draws as its title (X5: never repeat a title the artwork already carries). */
internal enum class MewHeroTitleMode { Logo, Text, None }

/**
 * Title resolution (design review cycle 2, X7), in order:
 * 1. Clearlogo (fitted to 70% of the width × 22% of the hero height) when the Studio title knob allows it.
 * 2. Textless backdrop (a real banner / landscape art): the art has no painted title, so draw the text title.
 * 3. Poster used as the backdrop (it prints its own title): suppress the text title ONLY when that painted
 *    title is clear, i.e. above the scrim and above the fact row / CTA block ([paintedTitleClear]).
 * 4. Otherwise always draw the text title. 75e79eaa4 phone hero_marquee / facts_marquee_6s / a0_filmstrip_0s
 *    showed the old rule (suppress whenever the poster crop kept its title) leaving no readable title,
 *    because the scrim, facts and CTA sat on the painted one.
 */
internal fun mewHeroTitleMode(
    hasLogo: Boolean,
    preferLogo: Boolean,
    artCarriesTitle: Boolean,
    paintedTitleClear: Boolean = false,
): MewHeroTitleMode = when {
    hasLogo && preferLogo -> MewHeroTitleMode.Logo
    artCarriesTitle && paintedTitleClear -> MewHeroTitleMode.None
    else -> MewHeroTitleMode.Text
}

/** True when the full-bleed art is the poster (no banner / landscape art), so it carries the title. */
internal fun MetaPreview.mewBackdropCarriesTitle(): Boolean =
    banner.isNullOrBlank() && landscapePoster.isNullOrBlank() && !poster.isNullOrBlank()

/**
 * Where a poster prints its title: the bottom band of the 2:3 art (most key art), as fractions of the poster
 * height. An assumption, not a measurement, so it errs towards drawing the text title.
 */
internal const val MewPosterTitleBandTop = 0.70f
internal const val MewPosterTitleBandBottom = 0.95f

/** Scrim start: [heroFade] reaches 10% at 40% of the height and 42% at 58%. */
internal const val MewHeroScrimStartFraction = 0.40f

/**
 * Vertical band (fractions of the hero height) that a Crop-scaled 2:3 poster's painted title occupies in a
 * [widthDp] × [heightDp] hero. Null when the band is cropped away.
 */
internal fun mewPaintedTitleBand(widthDp: Float, heightDp: Float): ClosedFloatingPointRange<Float>? {
    if (widthDp <= 0f || heightDp <= 0f) return null
    val posterHeight = maxOf(heightDp, widthDp * 1.5f) // ContentScale.Crop fills both axes
    val posterTop = (heightDp - posterHeight) / 2f
    val top = (posterTop + posterHeight * MewPosterTitleBandTop) / heightDp
    val bottom = (posterTop + posterHeight * MewPosterTitleBandBottom) / heightDp
    if (bottom <= 0f || top >= 1f) return null
    return top.coerceAtLeast(0f)..bottom.coerceAtMost(1f)
}

/**
 * The painted title is clear only when its whole band ends above the scrim start and above the top of the
 * copy block (fact row + CTA), so nothing covers it.
 */
internal fun mewPaintedTitleClear(widthDp: Float, heightDp: Float, copyTopFraction: Float): Boolean {
    val band = mewPaintedTitleBand(widthDp, heightDp) ?: return false
    return mewPaintedTitleClearForBand(band, copyTopFraction)
}

internal fun mewPaintedTitleClearForBand(band: ClosedFloatingPointRange<Float>, copyTopFraction: Float): Boolean =
    band.endInclusive <= minOf(MewHeroScrimStartFraction, copyTopFraction)

/** Facts + CTA block estimate for the full-bleed heroes (12 + 18 + 16 + 48dp + indicator lane). */
private val MewHeroCopyBlockEstimate = 150.dp

/**
 * Title for the full-bleed heroes: logo fitted to 70% of the width × 22% of the hero height, or SemiBold
 * display text (size class, max 2 lines, −0.5% tracking), or nothing when the art's own title is clear.
 */
@Composable
private fun FullBleedTitle(
    item: MetaPreview,
    knobs: MewHomeHeroKnobs,
    heroHeight: Dp,
    widthDp: Float,
    modifier: Modifier = Modifier,
) {
    val copyTop = ((heroHeight - MewHeroCopyBlockEstimate) / heroHeight).coerceIn(0f, 1f)
    val mode = mewHeroTitleMode(
        hasLogo = !item.logo.isNullOrBlank(),
        preferLogo = knobs.title == MewTitleDisplay.LogoWhenAvailable,
        artCarriesTitle = item.mewBackdropCarriesTitle(),
        paintedTitleClear = mewPaintedTitleClear(widthDp, heroHeight.value, copyTop),
    )
    if (mode == MewHeroTitleMode.None) return
    val size = mewHeroTitleSp(widthDp).sp
    HeroTitle(
        item = item,
        knobs = knobs,
        align = MewDisplayAlign.Start,
        logoWidthFraction = 0.70f,
        maxLogoWidth = 2000.dp,
        maxLogoHeight = heroHeight * 0.22f,
        textStyle = MaterialTheme.typography.displaySmall.copy(fontSize = size),
        textWeight = FontWeight.SemiBold,
        letterSpacing = (-0.005f).em,
        modifier = modifier,
    )
}

/**
 * Places [title] so its last baseline (or bottom, for logo art) sits at [baselineFraction] of the height,
 * with [rest] directly under it. If the block would run into [bottomReserve] it moves up instead.
 */
@Composable
private fun HeroCopyAtBaseline(
    baselineFraction: Float,
    bottomReserve: Dp,
    title: @Composable () -> Unit,
    rest: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    anchorBottom: Boolean = false,
) {
    Layout(contents = listOf(title, rest), modifier = modifier) { (titleMeasurables, restMeasurables), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val titles = titleMeasurables.map { it.measure(loose) }
        val restPlaceables = restMeasurables.map { it.measure(loose) }
        val titleHeight = titles.sumOf { it.height }
        val restHeight = restPlaceables.sumOf { it.height }
        val baseline = titles.lastOrNull()?.get(LastBaseline)?.takeIf { it != AlignmentLine.Unspecified }
            ?.let { titleHeight - titles.last().height + it } ?: titleHeight
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else titleHeight + restHeight
        val maxTop = height - bottomReserve.roundToPx() - titleHeight - restHeight
        // anchorBottom: the block's bottom sits exactly [bottomReserve] above the hero bottom (Cinematic: dots
        // 16dp under the CTA, review cycle 2), otherwise the title baseline sits at [baselineFraction].
        val top = (if (anchorBottom) maxTop else (height * baselineFraction).roundToInt() - baseline)
            .coerceAtMost(maxTop).coerceAtLeast(0)
        layout(constraints.maxWidth, height) {
            var y = top
            titles.forEach { it.place(0, y); y += it.height }
            restPlaceables.forEach { it.place(0, y); y += it.height }
        }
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
    maxWidth: Dp,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    MewHeroSnapHaptic(pagerState)
    val background = MaterialTheme.colorScheme.background
    val heightPx = with(LocalDensity.current) { height.toPx() }
    val showDots = items.size > 1 && knobs.indicator != MewHeroPageIndicator.None
    val wide = maxWidth >= 600.dp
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
                    .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
                    .semantics { contentDescription = item.mewDisplayName },
            ) {
                HeroCopyAtBaseline(
                    // Title baseline at 68% of the hero height (design review), copy block ≤ 480dp on tablets.
                    baselineFraction = 0.68f,
                    // Dots lane: 8dp bottom + 24dp dots row + 16dp gap = CTA bottom 48dp above the hero bottom.
                    bottomReserve = if (showDots) MewCinematicDotsBottom + MewCinematicDotsLane + 16.dp else 24.dp,
                    anchorBottom = showDots,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                        .widthIn(max = if (wide) 480.dp else 560.dp)
                        .graphicsLayer {
                            // Copy lifts slightly as the hero scrolls away (no recomposition).
                            if (!motion.reduced) translationY = -scrollPx().coerceIn(0f, heightPx) * 0.12f
                        },
                    title = {
                        FullBleedTitle(
                            item = item,
                            knobs = knobs,
                            heroHeight = height,
                            widthDp = maxWidth.value,
                            modifier = Modifier.mewStagedContent(pagerState, page, stage = 0, reduced = motion.reduced),
                        )
                    },
                    rest = {
                        Column(Modifier.widthIn(max = if (wide) 480.dp else 560.dp)) {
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
                    },
                )
            }
        }
        if (showDots) {
            HeroIndicator(
                pagerState,
                knobs,
                Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = MewCinematicDotsBottom)
                    .heightIn(min = MewCinematicDotsLane),
            )
        }
    }
}

/** Cinematic indicator lane (review cycle 2: dots 16dp under the CTA, no dead band). */
internal val MewCinematicDotsBottom = 8.dp
internal val MewCinematicDotsLane = 24.dp

// ---------------------------------------------------------------- 3D carousel

@Composable
private fun CarouselHero(
    items: List<MetaPreview>,
    knobs: MewHomeHeroKnobs,
    autoInterval: Long?,
    height: Dp,
    actions: MewHomeHeroActions,
) {
    // Start on the second item so the active card has a leading neighbour from the first frame.
    val pagerState = rememberPagerState(initialPage = if (items.size > 2) 1 else 0, pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    MewHeroSnapHaptic(pagerState)
    val background = MaterialTheme.colorScheme.background
    val current = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    val showDots = items.size > 1 && knobs.indicator != MewHeroPageIndicator.None
    Box(Modifier.fillMaxWidth().height(height).clipToBounds()) {
        // Stage: the backdrop blurred (≥ 40dp) under 60% black, fading into the page. No ghost logo reads through.
        Box(Modifier.matchParentSize()) {
            HeroArtStack(items, pagerState, { it.mewBackdropUrl() }, modifier = Modifier.blur(48.dp), drift = 0.06f)
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.60f),
                    0.62f to Color.Black.copy(alpha = 0.60f),
                    1f to background,
                ),
            ),
        )
        // Card top ≥ status inset + 56dp: the header lane keeps the Home-source chip off the card.
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(top = MewHeroHeaderLane),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val cardWidth = minOf(maxWidth * 0.52f, 260.dp, maxHeight * (2f / 3f))
                val sidePad = ((maxWidth - cardWidth) / 2).coerceAtLeast(0.dp)
                HorizontalPager(
                    state = pagerState,
                    pageSize = PageSize.Fixed(cardWidth),
                    // Centred active card: horizontal padding = (width − cardWidth) / 2.
                    contentPadding = PaddingValues(horizontal = sidePad),
                    pageSpacing = 12.dp,
                    beyondViewportPageCount = mewPagerBeyondCount(2),
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        // Spatial-default spring (0.9 / 700).
                        snapAnimationSpec = spring(dampingRatio = 0.9f, stiffness = 700f),
                    ),
                    key = { items[it].stableKey() },
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val item = items[page]
                    Box(Modifier.fillMaxSize().zIndex(if (page == pagerState.currentPage) 1f else 0f), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .width(cardWidth)
                                .aspectRatio(2f / 3f)
                                .graphicsLayer {
                                    val o = pagerState.mewPageOffset(page).coerceIn(-2f, 2f)
                                    val d = abs(o).coerceAtMost(1f)
                                    cameraDistance = 16f * density
                                    if (!motion.reduced) rotationY = o * 24f
                                    val s = lerp(1f, 0.84f, d)
                                    scaleX = s; scaleY = s
                                    alpha = lerp(1f, 0.6f, d)
                                    shadowElevation = 14.dp.toPx() * (1f - d)
                                    shape = RoundedCornerShape(16.dp)
                                    clip = true
                                }
                                .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
                                .semantics { contentDescription = item.mewDisplayName },
                        ) {
                            // Non-blocking review note (phone/mig_home): titled placeholder while the poster loads.
                            MewTitledThumbnail(item.mewPosterUrl(), item.mewDisplayName, Modifier.fillMaxSize(), titleSp = 16f)
                        }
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
                // Title SemiBold 22sp, max 2 lines.
                Text(
                    text = current.mewDisplayName,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.005f).em),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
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
    maxWidth: Dp,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val motion = currentMewHomeMotion()
    MewHeroAutoAdvance(pagerState, autoInterval, enabled = true)
    MewHeroSnapHaptic(pagerState)
    val scope = rememberCoroutineScope()
    val stripState = rememberLazyListState()
    val background = MaterialTheme.colorScheme.background
    val heightPx = with(LocalDensity.current) { height.toPx() }
    val wide = maxWidth >= 600.dp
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
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable(role = Role.Button) { actions.onItemClick?.invoke(item) }
                        .semantics { contentDescription = item.mewDisplayName },
                ) {
                    // No horizontal parallax on the copy (it clipped at 360dp): it only fades with the page.
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .widthIn(max = if (wide) 480.dp else 560.dp)
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                    ) {
                        FullBleedTitle(
                            item = item,
                            knobs = knobs,
                            heroHeight = height,
                            widthDp = maxWidth.value,
                            modifier = Modifier.mewStagedContent(pagerState, page, 0, reduced = true),
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.mewStagedContent(pagerState, page, 1, reduced = true)) {
                            HeroMeta(item, knobs, MewDisplayAlign.Start)
                        }
                        Spacer(Modifier.height(14.dp))
                        HeroCta(item, knobs, actions, MewDisplayAlign.Start, Modifier.mewStagedContent(pagerState, page, 2, reduced = true))
                    }
                }
            }
        }
        // The strip is the page selector, so there is no extra indicator (one indicator per hero). It sits
        // 16dp under the CTA; thumbnails 96×54dp, 8dp gap, 12dp radius; active 100% + 2dp white outline.
        val thumbShape = RoundedCornerShape(12.dp)
        LazyRow(
            state = stripState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(items, key = { _, it -> it.stableKey() }) { index, item ->
                val label = stringResource(Res.string.mew_home_go_to_page, index + 1)
                Box(
                    Modifier
                        .size(width = 96.dp, height = 54.dp)
                        .graphicsLayer {
                            val active = (1f - abs(pagerState.mewPageOffset(index))).coerceIn(0f, 1f)
                            alpha = 0.60f + 0.40f * active
                            shape = thumbShape
                            clip = true
                        }
                        .clickable(role = Role.Tab) {
                            scope.launch { if (motion.reduced) pagerState.scrollToPage(index) else pagerState.animateScrollToPage(index) }
                        }
                        .semantics { contentDescription = "$label, ${item.mewDisplayName}" },
                ) {
                    // Review cycle 2 (small/a0_filmstrip_0s slot 2): a thumbnail whose image is missing, loading or
                    // failed shows a tinted placeholder with its 12sp title instead of an empty dark box.
                    MewTitledThumbnail(item.mewLandscapeUrl(), item.mewDisplayName, Modifier.fillMaxSize())
                    Box(
                        Modifier.fillMaxSize().drawWithContent {
                            drawContent()
                            val active = (1f - abs(pagerState.mewPageOffset(index))).coerceIn(0f, 1f)
                            if (active > 0.01f) {
                                val stroke = 2.dp.toPx()
                                drawRoundRect(
                                    color = Color.White.copy(alpha = active),
                                    topLeft = Offset(stroke / 2, stroke / 2),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    cornerRadius = CornerRadius(12.dp.toPx() - stroke / 2),
                                    style = Stroke(width = stroke),
                                )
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

/** Header lane above card heroes (status inset + 56dp): the 32dp Home-source chip never touches a card. */
private val MewHeroHeaderLane = 56.dp
