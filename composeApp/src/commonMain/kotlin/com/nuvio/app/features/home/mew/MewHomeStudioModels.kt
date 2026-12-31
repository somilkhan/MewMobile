package com.nuvio.app.features.home

// Mew Studio (home): render models for the Home hero, metadata, cards, rows, nav, skeleton and quick
// button. Every stored value comes from the foundation models (`studio.hero/cards/rows/home/nav/meta`
// and `motion`); nothing here is persisted. Pure Kotlin (no Compose) so it stays host-testable.
// `Classic` always means "existing code path, untouched": the Studio hooks early-return on it.

import com.nuvio.app.core.ui.MewMetaFacts
import com.nuvio.app.core.ui.MewMetaFormat
import com.nuvio.app.core.ui.MewMetaToken
import com.nuvio.app.core.ui.MewNavPillBehavior
import com.nuvio.app.core.ui.MewRuntime
import com.nuvio.app.features.settings.MewCardStyle
import com.nuvio.app.features.settings.MewHeroAutoAdvance
import com.nuvio.app.features.settings.MewHeroCta
import com.nuvio.app.features.settings.MewHeroHeight
import com.nuvio.app.features.settings.MewHeroItemsCount
import com.nuvio.app.features.settings.MewHeroPageIndicator
import com.nuvio.app.features.settings.MewHeroStyle
import com.nuvio.app.features.settings.canonical
import com.nuvio.app.features.settings.isMewStudioStyle
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.settings.MewNavStyle
import com.nuvio.app.features.settings.MewRowItemCap
import com.nuvio.app.features.settings.MewRowStyle
import com.nuvio.app.features.settings.MewRowsStudio
import com.nuvio.app.features.settings.MewTitleDisplay
import com.nuvio.app.features.settings.MewTopTen

// ---------------------------------------------------------------- Hero

/**
 * Hero styles rendered by the Studio hero. Classic and the legacy tiles stay upstream. Independent of
 * the upstream "Show hero" switch: a Mew style renders even when that switch is off (v2 selector).
 */
internal val MewHeroStyle.isStudioHero: Boolean
    get() = isMewStudioStyle

/** Canonical, picker-visible Mew hero styles; each is a different composition (v2). */
internal val MEW_STUDIO_HERO_STYLES: List<MewHeroStyle> = listOf(
    MewHeroStyle.Marquee,        // Cinematic: full-bleed backdrop + logo that collapses on scroll
    MewHeroStyle.SplitSpotlight, // Poster card: backdrop band + elevated info card with overlapping poster
    MewHeroStyle.PeekCarousel,   // 3D carousel: cover-flow portrait posters, centred caption
    MewHeroStyle.Editorial,      // Spotlight: text-forward, giant type on a colour wash, art ribbon
    MewHeroStyle.LogoStage,      // Billboard: Ken Burns backdrop, centred logo, letterbox, tap to reveal
    MewHeroStyle.BannerStrip,    // Banner strip: short row of wide banners, rows visible immediately
    MewHeroStyle.Filmstrip,      // Filmstrip: backdrop with a thumbnail strip selector
    MewHeroStyle.Mosaic,         // Mosaic: static collage grid
)

/** Legacy-mapped tiles (HH-01..04): selecting one writes the legacy switch. */
internal val MewHeroStyle.isLegacyHero: Boolean
    get() = this == MewHeroStyle.OriginalBanner || this == MewHeroStyle.MewBanner ||
        this == MewHeroStyle.PosterArt || this == MewHeroStyle.Showcase

/** Variants that page through items (and therefore use auto-advance + an indicator). */
internal val MewHeroStyle.pages: Boolean get() = isStudioHero && canonical() != MewHeroStyle.Mosaic

internal const val MEW_HOME_HERO_DEFAULT_INTERVAL_MS = 5_500L

internal val MewHeroAutoAdvance.intervalMs: Long
    get() = when (this) {
        MewHeroAutoAdvance.Classic -> MEW_HOME_HERO_DEFAULT_INTERVAL_MS
        MewHeroAutoAdvance.Seconds8 -> 8_000L
        MewHeroAutoAdvance.Seconds12 -> 12_000L
    }

internal val MewHeroItemsCount.limit: Int?
    get() = when (this) {
        MewHeroItemsCount.All -> null
        MewHeroItemsCount.Five -> 5
        MewHeroItemsCount.Three -> 3
    }

/** Render knobs for the Studio hero, derived from `studio.hero` + `studio.meta` + legacy overview switch. */
internal data class MewHomeHeroKnobs(
    val height: MewHeroHeight = MewHeroHeight.VariantDefault,
    val indicator: MewHeroPageIndicator = MewHeroPageIndicator.VariantDefault,
    val cta: MewHeroCta = MewHeroCta.VariantDefault,
    val title: MewTitleDisplay = MewTitleDisplay.LogoWhenAvailable,
    val autoAdvance: MewHeroAutoAdvance = MewHeroAutoAdvance.Classic,
    val itemCount: MewHeroItemsCount = MewHeroItemsCount.All,
    val meta: MewMetaLayout = MewMetaLayout.Classic,
    val showOverview: Boolean = true,
)

/**
 * Single mapping from the stored Studio sections to the hero knobs. Home and every Studio preview use it,
 * so a preview can never drift from the real screen. MK-01 scope: a details-only metadata layout leaves
 * the home hero on its variant default.
 */
internal fun mewHomeHeroKnobsOf(
    hero: com.nuvio.app.features.settings.MewHeroStudio,
    meta: com.nuvio.app.features.settings.MewMetaStudio,
): MewHomeHeroKnobs = MewHomeHeroKnobs(
    height = hero.height,
    indicator = hero.pageIndicator,
    cta = hero.cta,
    title = hero.titleDisplay,
    autoAdvance = hero.autoAdvance,
    itemCount = hero.itemsCount,
    meta = if (meta.scope == com.nuvio.app.features.settings.MewMetaScope.DetailsOnly) MewMetaLayout.Classic else meta.layout,
)

/** Indicator each variant uses when the knob is left on "Variant default". */
internal fun MewHeroStyle.defaultIndicator(): MewHeroPageIndicator = when (canonical()) {
    MewHeroStyle.Marquee, MewHeroStyle.BannerStrip -> MewHeroPageIndicator.Bars
    MewHeroStyle.Editorial, MewHeroStyle.SplitSpotlight -> MewHeroPageIndicator.Counter
    MewHeroStyle.Filmstrip, MewHeroStyle.Mosaic -> MewHeroPageIndicator.None
    else -> MewHeroPageIndicator.Dots
}

/** Metadata layout each variant uses when the meta layout is Classic (IA §5.4 compat). */
internal fun MewHeroStyle.defaultMetaLayout(): MewMetaLayout = when (canonical()) {
    MewHeroStyle.Marquee -> MewMetaLayout.DotLine
    MewHeroStyle.Editorial -> MewMetaLayout.TwoTier
    MewHeroStyle.PeekCarousel, MewHeroStyle.Mosaic, MewHeroStyle.Filmstrip, MewHeroStyle.BannerStrip -> MewMetaLayout.Minimal
    MewHeroStyle.SplitSpotlight -> MewMetaLayout.IconRail
    MewHeroStyle.LogoStage -> MewMetaLayout.ChipRow
    else -> MewMetaLayout.DotLine
}

/** CTA each variant uses when the CTA knob is on "Variant default". */
internal fun MewHeroStyle.defaultCta(): MewHeroCta = when (canonical()) {
    MewHeroStyle.Mosaic, MewHeroStyle.Filmstrip -> MewHeroCta.PlayOnly
    else -> MewHeroCta.PlayAndInfo
}

internal fun MewHomeHeroKnobs.resolvedIndicator(variant: MewHeroStyle): MewHeroPageIndicator =
    if (indicator == MewHeroPageIndicator.VariantDefault) variant.defaultIndicator() else indicator

internal fun MewHomeHeroKnobs.resolvedCta(variant: MewHeroStyle): MewHeroCta =
    if (cta == MewHeroCta.VariantDefault) variant.defaultCta() else cta

/** Space-constrained variants cap the meta layout to one line (Peek/Mosaic → Minimal). */
internal fun MewHomeHeroKnobs.resolvedMetaLayout(variant: MewHeroStyle): MewMetaLayout {
    val requested = if (meta == MewMetaLayout.Classic) variant.defaultMetaLayout() else meta
    val compact = variant == MewHeroStyle.PeekCarousel || variant == MewHeroStyle.Mosaic || variant == MewHeroStyle.BannerStrip
    return if (compact && requested != MewMetaLayout.Minimal && requested != MewMetaLayout.DotLine) {
        MewMetaLayout.Minimal
    } else {
        requested
    }
}

/** Fraction of the viewport the hero takes, before min/max clamps. */
internal fun MewHeroStyle.viewportFraction(height: MewHeroHeight): Float {
    val base = when (canonical()) {
        MewHeroStyle.Marquee, MewHeroStyle.LogoCollapse -> 0.74f
        MewHeroStyle.LogoStage -> 0.70f
        MewHeroStyle.Editorial -> 0.64f
        MewHeroStyle.PeekCarousel -> 0.74f
        MewHeroStyle.Filmstrip -> 0.66f
        MewHeroStyle.Mosaic -> 0.52f
        MewHeroStyle.SplitSpotlight -> 0.62f
        MewHeroStyle.BannerStrip -> 0.32f
        else -> 0.82f
    }
    return when (height) {
        MewHeroHeight.VariantDefault -> base
        MewHeroHeight.Short -> base - 0.14f
        MewHeroHeight.Tall -> (base + 0.10f).coerceAtMost(0.88f)
    }
}

internal fun mewHomeHeroHeightDp(
    variant: MewHeroStyle,
    height: MewHeroHeight,
    viewportHeightDp: Float,
    maxWidthDp: Float,
): Float {
    val raw = viewportHeightDp * variant.viewportFraction(height)
    val min = when (variant.canonical()) {
        MewHeroStyle.BannerStrip -> 210f
        MewHeroStyle.Mosaic -> 300f
        MewHeroStyle.PeekCarousel, MewHeroStyle.SplitSpotlight -> 420f
        else -> 340f
    }
    val cap = if (variant.canonical() == MewHeroStyle.Editorial) MEW_SPOTLIGHT_MAX_HEIGHT_DP else 820f
    val max = (maxWidthDp * 1.9f).coerceAtLeast(min + 1f).coerceAtMost(cap)
    return raw.coerceIn(min, max)
}

/**
 * Spotlight is text-forward: past ~600dp the copy block can't use the height and it turned into an
 * empty gradient band on tablets (QA tab_02), so its height is capped lower than the art-led heroes.
 */
internal const val MEW_SPOTLIGHT_MAX_HEIGHT_DP = 600f

/** Below this width Spotlight caps the title at two lines so the overview keeps room. */
internal const val MEW_SPOTLIGHT_NARROW_DP = 400f

/** Spotlight art ribbon: 88dp on phones, growing with the width up to 176dp on tablets. */
internal fun mewSpotlightRibbonHeightDp(maxWidthDp: Float): Float = (maxWidthDp * 0.22f).coerceIn(88f, 176f)

internal fun <T> List<T>.mewHeroLimited(count: MewHeroItemsCount): List<T> =
    count.limit?.let { take(it) } ?: this

/** Mosaic shows a static grid; 1 + 4 tiles. */
internal const val MEW_HOME_MOSAIC_TILES = 5

// ---------------------------------------------------------------- Metadata (shared formatter)

/** Facts for a Home preview, through the shared foundation formatter. */
internal fun MetaPreview.mewMetaFacts(maxGenres: Int = 2): MewMetaFacts = MewMetaFacts(
    release = (releaseInfo ?: rawReleaseDate)?.trim()?.takeIf(String::isNotEmpty),
    runtime = MewRuntime.of(runtime),
    seasons = null,
    episodes = null,
    age = ageRating?.trim()?.takeIf(String::isNotEmpty),
    imdb = mewRatingLabel(),
    genres = MewMetaFormat.genres(genres, maxGenres),
    ratings = externalRatings.filter { it.value > 0.0 },
)

internal fun MetaPreview.mewMetaTokens(maxGenres: Int = 2): List<MewMetaToken> =
    MewMetaFormat.tokens(mewMetaFacts(maxGenres))

/** IMDb-style score "7.8" from the preview, falling back to the first external rating out of 10. */
internal fun MetaPreview.mewRatingLabel(): String? =
    MewMetaFormat.score(imdbRating)
        ?: externalRatings.firstOrNull { it.value > 0.0 && it.value <= 10.0 }?.value?.let(MewMetaFormat::oneDecimal)

/** Score-first needs at least two distinct scores; otherwise it falls back to Two-tier. */
internal fun MetaPreview.mewScoreCount(): Int {
    val sources = mutableSetOf<String>()
    if (MewMetaFormat.score(imdbRating) != null) sources += "imdb"
    externalRatings.filter { it.value > 0.0 }.forEach { sources += it.source.lowercase() }
    return sources.size
}

internal fun MewMetaLayout.effectiveFor(item: MetaPreview): MewMetaLayout =
    if (this == MewMetaLayout.ScoreFirst && item.mewScoreCount() < 2) MewMetaLayout.TwoTier else this

// ---------------------------------------------------------------- Cards

/** Canonical card styles the Studio card renders (v2: each a different composition). */
internal val MEW_STUDIO_CARD_STYLES: List<MewCardStyle> = listOf(
    MewCardStyle.MetaLine,       // Title under: poster with title + one meta line beneath
    MewCardStyle.CaptionOverlay, // Overlay: title on a scrim inside the poster
    MewCardStyle.Ambient,        // Glass: rounded art, frosted inset caption, colour glow
    MewCardStyle.BackdropTitle,  // Backdrop: wide 16:9 art with logo/title
    MewCardStyle.Progress,       // Progress: wide art led by a thick progress bar + time left
    MewCardStyle.InfoCard,       // Info card: poster + synopsis side by side
    MewCardStyle.ArtOnly,        // Art only: clean poster, no labels
)

/** Styles that render a wide (landscape) card regardless of the poster shape setting. */
internal val MewCardStyle.isWideCard: Boolean
    get() = this == MewCardStyle.BackdropTitle || this == MewCardStyle.Progress || this == MewCardStyle.InfoCard

/** Card subline knobs (RK-04 year + rating on the caption styles). */
internal data class MewHomeCardKnobs(
    val showRating: Boolean = true,
    val showYear: Boolean = true,
    val titleLines: Int = 1,
)

internal fun MewRowsStudio.cardKnobs(): MewHomeCardKnobs = MewHomeCardKnobs(
    showRating = true,
    showYear = showYear ?: true,
    titleLines = if (titleLines == com.nuvio.app.features.settings.MewCardTitleLines.Two) 2 else 1,
)

// ---------------------------------------------------------------- Rows

/** Section keys/titles that look like a chart → suggested for the Top-10 treatment. */
internal fun HomeCatalogSection.mewLooksRanked(): Boolean {
    val haystack = "$key $title".lowercase()
    return RANKED_HINTS.any { it in haystack }
}

private val RANKED_HINTS = listOf("top", "trending", "popular", "chart", "most watched", "hot")

/** Per-row overrides live in `studio.rows.perRow` keyed by [HomeCatalogSection.key]. */
internal fun MewRowsStudio.styleFor(sectionKey: String): MewRowStyle = perRow[sectionKey]?.style ?: style

/** RK-01: numerals on the first catalog row, or on rows chosen in the per-row map. */
internal fun MewRowsStudio.topTenFor(sectionKey: String, isFirstRow: Boolean): Boolean = when (topTen) {
    MewTopTen.Off -> false
    MewTopTen.FirstRow -> perRow[sectionKey]?.topTen ?: isFirstRow
    MewTopTen.ChosenRows -> perRow[sectionKey]?.topTen == true
}

internal val MewRowItemCap.limit: Int?
    get() = when (this) {
        MewRowItemCap.All -> null
        MewRowItemCap.Ten -> 10
        MewRowItemCap.Twenty -> 20
    }

internal const val MEW_HOME_TOP10_COUNT = 10
internal const val MEW_HOME_WALL_ITEMS = 6

// ---------------------------------------------------------------- Navigation

/** Canonical nav styles (v2: each a different composition). */
internal val MEW_STUDIO_NAV_STYLES: List<MewNavStyle> = listOf(
    MewNavStyle.SplitSearch,      // Split: tab pill + detached search orb
    MewNavStyle.ExpandingLabel,   // Expanding: icons, selected grows into icon + label
    MewNavStyle.IconDock,         // Icon dock: compact centred icon-only dock
    MewNavStyle.MinimalUnderline, // Docked bar: full-width bar on the bottom edge
    MewNavStyle.SideRail,         // Side rail: vertical floating rail in the corner
    MewNavStyle.Orb,              // Orb: one button that opens a list menu
)

/** Nav styles rendered by the Studio nav (canonical or merged). */
internal val MewNavStyle.isStudioNav: Boolean get() = this != MewNavStyle.Classic

/** Scroll behaviour of a Studio nav variant (MO-02); Classic keeps the pill where it is. */
internal fun resolveMewNavScroll(style: MewNavStyle, behavior: MewNavPillBehavior): MewNavPillBehavior = when {
    behavior == MewNavPillBehavior.Classic -> MewNavPillBehavior.Pinned
    // The orb is already an orb; minimize-to-orb on it is meaningless (IA §5.7 compat).
    (style == MewNavStyle.Orb || style == MewNavStyle.SideRail) && behavior == MewNavPillBehavior.MinimizeToOrb -> MewNavPillBehavior.Pinned
    else -> behavior
}

// ---------------------------------------------------------------- Skeleton / quick button

internal const val MEW_SKELETON_PULSE_CYCLE_MS = 1_800
internal const val MEW_SKELETON_STAGGER_MS = 65
internal const val MEW_SKELETON_ELEMENT_STAGGER_MS = 40

/** Phase offset in ms for the skeleton pulse of card [index], element [element] (65 ms stagger). */
internal fun mewSkeletonPhaseOffsetMs(index: Int, element: Int = 0): Int =
    index.coerceAtLeast(0) * MEW_SKELETON_STAGGER_MS + element.coerceAtLeast(0) * MEW_SKELETON_ELEMENT_STAGGER_MS

/** Pulse opacity 1 → 0.42 → 1 over one cycle (ease-in-out via cosine). */
internal fun mewSkeletonPulseAlpha(timeMs: Long, phaseOffsetMs: Int, cycleMs: Int = MEW_SKELETON_PULSE_CYCLE_MS): Float {
    val t = (((timeMs - phaseOffsetMs) % cycleMs + cycleMs) % cycleMs).toFloat() / cycleMs
    val k = 0.5f - 0.5f * kotlin.math.cos(2f * kotlin.math.PI.toFloat() * t)
    return 1f - 0.58f * k
}

/** Wave / glint sweep position in 0..1 (−1 = not visible this cycle) for [timeMs]. */
internal fun mewSkeletonSweep(timeMs: Long, cycleMs: Int, activeFraction: Float = 1f): Float {
    val t = ((timeMs % cycleMs + cycleMs) % cycleMs).toFloat() / cycleMs
    return if (t > activeFraction) -1f else t / activeFraction
}

/** Back-to-top button shows after the list moved ~1.5 viewports. */
internal fun mewBackToTopVisible(firstVisibleIndex: Int, firstVisibleOffsetPx: Int, viewportPx: Int, approxItemPx: Int): Boolean {
    if (viewportPx <= 0) return false
    val travelled = firstVisibleIndex.toLong() * approxItemPx.coerceAtLeast(1) + firstVisibleOffsetPx
    return travelled >= viewportPx * 3L / 2L
}
