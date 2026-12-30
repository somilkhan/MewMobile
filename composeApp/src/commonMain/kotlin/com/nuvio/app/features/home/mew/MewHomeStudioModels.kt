package com.nuvio.app.features.home

// Mew Studio (home): style + knob models for the Home hero, metadata, cards, rows, nav, skeleton
// and FAB variants. Pure Kotlin (no Compose) so resolvers are host-testable. `Default` always
// means "existing code path, untouched" — the Studio hooks early-return when they see it.

import com.nuvio.app.core.format.extractReleaseYearForDisplay
import com.nuvio.app.features.details.formatRuntimeForDisplay

// ---------------------------------------------------------------- Hero

internal enum class MewHomeHeroVariant(val storageKey: String) {
    Default("default"),
    Marquee("marquee"),
    Editorial("editorial"),
    LogoCollapse("logo_collapse"),
    PeekCarousel("peek_carousel"),
    Filmstrip("filmstrip"),
    Mosaic("mosaic"),
    SplitSpotlight("split_spotlight"),
    PosterStage("poster_stage"),
    AmbientStage("ambient_stage"),
    ;

    /** Variants that page through items (and therefore use auto-advance + an indicator). */
    val pages: Boolean get() = this != Mosaic && this != Default

    companion object {
        fun fromStorage(key: String?): MewHomeHeroVariant =
            entries.firstOrNull { it.storageKey == key } ?: Default
    }
}

internal enum class MewHomeHeroHeight(val storageKey: String) { Variant("variant"), Short("short"), Tall("tall") }

internal enum class MewHomeHeroIndicator(val storageKey: String) {
    Variant("variant"), Dots("dots"), Bars("bars"), Counter("counter"), None("none"),
}

internal enum class MewHomeHeroCta(val storageKey: String) {
    /** Play circle + Details pill + watchlist "+" (Bingr row). */
    Full("full"),
    /** Single wide Play pill + watchlist. */
    PlayOnly("play_only"),
    /** No buttons; the whole hero is the tap target (details). */
    None("none"),
}

internal enum class MewHomeHeroTitle(val storageKey: String) { Logo("logo"), Text("text") }

internal enum class MewHomeHeroItemCount(val storageKey: String, val limit: Int?) {
    All("all", null), Five("five", 5), Three("three", 3),
}

internal enum class MewHomeHeroAutoAdvance(val storageKey: String, val intervalMs: Long?) {
    Default("default", MEW_HOME_HERO_DEFAULT_INTERVAL_MS),
    Slow("slow", 8_000L),
    Slower("slower", 12_000L),
    Off("off", null),
}

internal const val MEW_HOME_HERO_DEFAULT_INTERVAL_MS = 5_500L

internal enum class MewHomeMetaStyle(val storageKey: String) {
    Variant("variant"),
    DotLine("dot_line"),
    ChipRow("chip_row"),
    TwoTier("two_tier"),
    IconRail("icon_rail"),
    ScoreFirst("score_first"),
    Minimal("minimal"),
}

internal data class MewHomeHeroKnobs(
    val height: MewHomeHeroHeight = MewHomeHeroHeight.Variant,
    val indicator: MewHomeHeroIndicator = MewHomeHeroIndicator.Variant,
    val cta: MewHomeHeroCta = MewHomeHeroCta.Full,
    val title: MewHomeHeroTitle = MewHomeHeroTitle.Logo,
    val autoAdvance: MewHomeHeroAutoAdvance = MewHomeHeroAutoAdvance.Default,
    val itemCount: MewHomeHeroItemCount = MewHomeHeroItemCount.All,
    val meta: MewHomeMetaStyle = MewHomeMetaStyle.Variant,
    val showOverview: Boolean = true,
)

/** Indicator each variant uses when the knob is left on "Variant". */
internal fun MewHomeHeroVariant.defaultIndicator(): MewHomeHeroIndicator = when (this) {
    MewHomeHeroVariant.Marquee, MewHomeHeroVariant.AmbientStage -> MewHomeHeroIndicator.Bars
    MewHomeHeroVariant.Editorial, MewHomeHeroVariant.SplitSpotlight -> MewHomeHeroIndicator.Counter
    MewHomeHeroVariant.Filmstrip, MewHomeHeroVariant.Mosaic -> MewHomeHeroIndicator.None
    else -> MewHomeHeroIndicator.Dots
}

/** Metadata layout each variant uses when the knob is left on "Variant" (IA §5.4 compat). */
internal fun MewHomeHeroVariant.defaultMetaStyle(): MewHomeMetaStyle = when (this) {
    MewHomeHeroVariant.Marquee -> MewHomeMetaStyle.DotLine
    MewHomeHeroVariant.Editorial -> MewHomeMetaStyle.TwoTier
    MewHomeHeroVariant.PeekCarousel, MewHomeHeroVariant.Mosaic, MewHomeHeroVariant.Filmstrip -> MewHomeMetaStyle.Minimal
    MewHomeHeroVariant.SplitSpotlight -> MewHomeMetaStyle.IconRail
    MewHomeHeroVariant.PosterStage -> MewHomeMetaStyle.ChipRow
    else -> MewHomeMetaStyle.DotLine
}

internal fun MewHomeHeroKnobs.resolvedIndicator(variant: MewHomeHeroVariant): MewHomeHeroIndicator =
    if (indicator == MewHomeHeroIndicator.Variant) variant.defaultIndicator() else indicator

/** Space-constrained variants cap the meta style to keep one line (Peek/Mosaic/Filmstrip → Minimal). */
internal fun MewHomeHeroKnobs.resolvedMetaStyle(variant: MewHomeHeroVariant): MewHomeMetaStyle {
    val requested = if (meta == MewHomeMetaStyle.Variant) variant.defaultMetaStyle() else meta
    val compact = variant == MewHomeHeroVariant.PeekCarousel || variant == MewHomeHeroVariant.Mosaic
    return if (compact && requested != MewHomeMetaStyle.Minimal && requested != MewHomeMetaStyle.DotLine) {
        MewHomeMetaStyle.Minimal
    } else {
        requested
    }
}

/** Fraction of the viewport the hero takes, before min/max clamps. */
internal fun MewHomeHeroVariant.viewportFraction(height: MewHomeHeroHeight): Float {
    val base = when (this) {
        MewHomeHeroVariant.Marquee, MewHomeHeroVariant.AmbientStage, MewHomeHeroVariant.LogoCollapse -> 0.74f
        MewHomeHeroVariant.Editorial, MewHomeHeroVariant.PosterStage -> 0.70f
        MewHomeHeroVariant.PeekCarousel -> 0.58f
        MewHomeHeroVariant.Filmstrip -> 0.66f
        MewHomeHeroVariant.Mosaic -> 0.52f
        MewHomeHeroVariant.SplitSpotlight -> 0.56f
        MewHomeHeroVariant.Default -> 0.82f
    }
    return when (height) {
        MewHomeHeroHeight.Variant -> base
        MewHomeHeroHeight.Short -> base - 0.14f
        MewHomeHeroHeight.Tall -> (base + 0.10f).coerceAtMost(0.88f)
    }
}

internal fun mewHomeHeroHeightDp(
    variant: MewHomeHeroVariant,
    height: MewHomeHeroHeight,
    viewportHeightDp: Float,
    maxWidthDp: Float,
): Float {
    val raw = viewportHeightDp * variant.viewportFraction(height)
    val min = if (variant == MewHomeHeroVariant.Mosaic) 300f else 340f
    val max = (maxWidthDp * 1.9f).coerceAtLeast(min + 1f).coerceAtMost(820f)
    return raw.coerceIn(min, max)
}

internal fun <T> List<T>.mewHeroLimited(count: MewHomeHeroItemCount): List<T> =
    count.limit?.let { take(it) } ?: this

/** Mosaic shows a static grid; 1 + 4 tiles. */
internal const val MEW_HOME_MOSAIC_TILES = 5

// ---------------------------------------------------------------- Metadata

/** One metadata token for a hero line; label is display-ready (already formatted). */
internal data class MewHomeMetaToken(val kind: Kind, val label: String) {
    enum class Kind { Year, Runtime, Age, Genre, Rating, Status, Type }
}

internal fun MetaPreview.mewMetaTokens(maxGenres: Int = 2): List<MewHomeMetaToken> {
    val tokens = mutableListOf<MewHomeMetaToken>()
    mewRatingLabel()?.let { tokens += MewHomeMetaToken(MewHomeMetaToken.Kind.Rating, it) }
    (releaseInfo ?: rawReleaseDate)?.let { raw -> extractReleaseYearForDisplay(raw) }?.let {
        tokens += MewHomeMetaToken(MewHomeMetaToken.Kind.Year, it.toString())
    }
    formatRuntimeForDisplay(runtime)?.let { tokens += MewHomeMetaToken(MewHomeMetaToken.Kind.Runtime, it) }
    ageRating?.trim()?.takeIf(String::isNotEmpty)?.let { tokens += MewHomeMetaToken(MewHomeMetaToken.Kind.Age, it) }
    genres.asSequence().map(String::trim).filter(String::isNotEmpty).distinct().take(maxGenres).forEach {
        tokens += MewHomeMetaToken(MewHomeMetaToken.Kind.Genre, it)
    }
    return tokens
}

/** IMDb-style score "7.8" from the preview, falling back to the first external rating out of 10. */
internal fun MetaPreview.mewRatingLabel(): String? {
    val imdb = imdbRating?.trim()?.toDoubleOrNull()?.takeIf { it > 0.0 }
    val value = imdb ?: externalRatings.firstOrNull { it.value > 0.0 && it.value <= 10.0 }?.value
    return value?.let { formatMewOneDecimal(it) }
}

/** Score-first needs at least two distinct scores; otherwise it falls back to Two-tier. */
internal fun MetaPreview.mewScoreCount(): Int {
    val sources = mutableSetOf<String>()
    if (imdbRating?.trim()?.toDoubleOrNull()?.let { it > 0.0 } == true) sources += "imdb"
    externalRatings.filter { it.value > 0.0 }.forEach { sources += it.source.lowercase() }
    return sources.size
}

internal fun MewHomeMetaStyle.effectiveFor(item: MetaPreview): MewHomeMetaStyle =
    if (this == MewHomeMetaStyle.ScoreFirst && item.mewScoreCount() < 2) MewHomeMetaStyle.TwoTier else this

internal fun formatMewOneDecimal(value: Double): String {
    val tenths = kotlin.math.round(value * 10.0).toLong()
    return "${tenths / 10}.${kotlin.math.abs(tenths % 10)}"
}

// ---------------------------------------------------------------- Cards

internal enum class MewHomeCardStyle(val storageKey: String) {
    Default("default"),
    CaptionOverlay("caption_overlay"),
    CaptionStrip("caption_strip"),
    ArtOnly("art_only"),
    Ringed("ringed"),
    AmbientGlow("ambient_glow"),
    InfoCard("info_card"),
}

internal data class MewHomeCardKnobs(
    val cornerRadiusDp: Int = 14,
    val showRating: Boolean = true,
    val showYear: Boolean = true,
)

// ---------------------------------------------------------------- Rows

internal enum class MewHomeRowStyle(val storageKey: String) {
    Default("default"),
    RankedTop10("ranked_top10"),
    SpotlightFirst("spotlight_first"),
    CentrePeek("centre_peek"),
    TwoRowGrid("two_row_grid"),
    Wall("wall"),
    BleedRail("bleed_rail"),
}

/** Section keys/titles that look like a chart → suggested for the Top-10 treatment. */
internal fun HomeCatalogSection.mewLooksRanked(): Boolean {
    val haystack = "$key $title".lowercase()
    return RANKED_HINTS.any { it in haystack }
}

private val RANKED_HINTS = listOf("top", "trending", "popular", "chart", "most watched", "hot")

/** Per-row overrides live in a Studio map keyed by [HomeCatalogSection.key] (never on upstream placement). */
internal fun resolveMewRowStyle(
    sectionKey: String,
    globalStyle: MewHomeRowStyle,
    perRow: Map<String, MewHomeRowStyle>,
): MewHomeRowStyle = perRow[sectionKey] ?: globalStyle

internal const val MEW_HOME_TOP10_COUNT = 10
internal const val MEW_HOME_WALL_ITEMS = 6

// ---------------------------------------------------------------- Navigation

internal enum class MewHomeNavStyle(val storageKey: String) {
    Default("default"),
    SplitSearch("split_search"),
    ProfileEnd("profile_end"),
    IconDock("icon_dock"),
    MinimalUnderline("minimal_underline"),
    SlidingThumb("sliding_thumb"),
    RadialOrb("radial_orb"),
}

internal enum class MewHomeNavScroll(val storageKey: String) {
    Pinned("pinned"),
    Shrink("shrink"),
    Hide("hide"),
    MinimizeToOrb("minimize_to_orb"),
    Recede("recede"),
}

/** Orb nav is already an orb; minimize-to-orb on it is meaningless → Pinned (IA §5.7 compat). */
internal fun resolveMewNavScroll(style: MewHomeNavStyle, scroll: MewHomeNavScroll): MewHomeNavScroll =
    if (style == MewHomeNavStyle.RadialOrb && scroll == MewHomeNavScroll.MinimizeToOrb) MewHomeNavScroll.Pinned else scroll

// ---------------------------------------------------------------- Skeleton / FAB

internal enum class MewHomeSkeletonStyle(val storageKey: String) { Default("default"), Pulse("pulse"), Static("static") }

internal enum class MewHomeFabStyle(val storageKey: String) { None("none"), BackToTop("back_to_top"), Shuffle("shuffle") }

/** Phase offset in ms for the skeleton pulse of card [index], element [element] (Bingr 65 ms stagger). */
internal fun mewSkeletonPhaseOffsetMs(index: Int, element: Int = 0): Int =
    index.coerceAtLeast(0) * MewHomeDurations.SkeletonStaggerMs +
        element.coerceAtLeast(0) * MewHomeDurations.SkeletonElementStaggerMs

/** Pulse opacity 1 → 0.42 → 1 over one cycle (ease-in-out via cosine). */
internal fun mewSkeletonPulseAlpha(timeMs: Long, phaseOffsetMs: Int, cycleMs: Int = MewHomeDurations.SkeletonPulseCycle): Float {
    val t = (((timeMs - phaseOffsetMs) % cycleMs + cycleMs) % cycleMs).toFloat() / cycleMs
    val k = 0.5f - 0.5f * kotlin.math.cos(2f * kotlin.math.PI.toFloat() * t)
    return 1f - 0.58f * k
}

/** Back-to-top orb shows after the list moved ~1.5 viewports. */
internal fun mewBackToTopVisible(firstVisibleIndex: Int, firstVisibleOffsetPx: Int, viewportPx: Int, approxItemPx: Int): Boolean {
    if (viewportPx <= 0) return false
    val travelled = firstVisibleIndex.toLong() * approxItemPx.coerceAtLeast(1) + firstVisibleOffsetPx
    return travelled >= viewportPx * 3L / 2L
}
