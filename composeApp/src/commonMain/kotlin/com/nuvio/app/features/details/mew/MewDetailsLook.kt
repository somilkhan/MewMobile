package com.nuvio.app.features.details

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/*
 * Mew Studio — Details look (OPTION_MATRIX §3–§6, §10 M7/M10 details side).
 *
 * Every enum's first value is "Classic" = today's behaviour; with [MewDetailsLook.Classic] nothing new is
 * composed (G-T1). Values are persisted by name, so never rename an entry; add new ones at the end.
 */

/** DH-00…08. DH-01 Cinematic stays the legacy `cinematicDetailHeaderEnabled` switch (IA §7.3). */
enum class MewDetailsHeroStyle {
    Classic,
    PosterSplit,
    Immersive,
    Compact,
    CentredLogo,
    Gallery,
    FixedBackdrop,
    ColorField,
}

/** CH-00…05, only used while the legacy Cinematic header is on. */
enum class MewCinematicLayout { Classic, Letterbox, Theatre, LogoSpotlight, Credits, PosterInset }

/** MT-00…06. */
enum class MewMetaStyle { Classic, DotLine, Chips, TwoTier, IconRail, ScoreFirst, Minimal }

/** MK-03. */
enum class MewMetaSeparator(val glyph: String) { Dot(" · "), Slash(" / "), Bar(" | ") }

/** DB-00…05. */
enum class MewDetailsBodyStyle { Classic, GroupedCards, Magazine, Accordion, TwoPane, EpisodesFirst }

/** DK-01. */
enum class MewHeroActionsLayout { Classic, IconRow, Stacked, FloatingPlay }

/** DK-02 / CK-02. */
enum class MewHeroHeight(val factor: Float) { Default(1f), Short(0.78f), Tall(1.22f) }

/** DK-03 / TY-06. `Full` = no clamp. */
enum class MewOverviewLength(val lines: Int) { Three(3), Five(5), Full(Int.MAX_VALUE) }

/** BK-01. */
enum class MewSectionSpacing(val bottomDp: Int) { Default(20), Tight(12), Airy(32) }

/** BK-02. */
enum class MewSectionHeaderStyle { Default, Large, SmallCaps }

/** CK-03. */
enum class MewCinematicFade { Default, Soft, Hard }

/** MO-10 details side: what replaces the single loading dot while details load. */
enum class MewDetailsSkeleton { Classic, Silhouette }

/** MO-07 details entrance. Only Classic and Poster morph are implemented details-side. */
enum class MewDetailsEntrance { Classic, PosterMorph, Rise, Fade }

@Immutable
data class MewDetailsLook(
    val hero: MewDetailsHeroStyle = MewDetailsHeroStyle.Classic,
    val cinematicLayout: MewCinematicLayout = MewCinematicLayout.Classic,
    val cinematicHeight: MewHeroHeight = MewHeroHeight.Default,
    val cinematicFade: MewCinematicFade = MewCinematicFade.Default,
    val cinematicLargeLogo: Boolean = false,
    val meta: MewMetaStyle = MewMetaStyle.Classic,
    val metaSeparator: MewMetaSeparator = MewMetaSeparator.Dot,
    val metaMaxGenres: Int = 2,
    val metaOutlinedAge: Boolean = false,
    val metaTabularNumbers: Boolean = false,
    val body: MewDetailsBodyStyle = MewDetailsBodyStyle.Classic,
    val heroActions: MewHeroActionsLayout = MewHeroActionsLayout.Classic,
    val heroHeight: MewHeroHeight = MewHeroHeight.Default,
    val overviewLength: MewOverviewLength = MewOverviewLength.Three,
    val heroShowGenres: Boolean = true,
    val heroPreferLogo: Boolean = true,
    val sectionSpacing: MewSectionSpacing = MewSectionSpacing.Default,
    val sectionHeaders: MewSectionHeaderStyle = MewSectionHeaderStyle.Default,
    val sectionDividers: Boolean = false,
    val rememberExpanded: Boolean = true,
    val skeleton: MewDetailsSkeleton = MewDetailsSkeleton.Classic,
    val entrance: MewDetailsEntrance = MewDetailsEntrance.Classic,
    val reducedMotion: Boolean = false,
    val reduceTransparency: Boolean = false,
    val liteEffects: Boolean = false,
) {
    val isClassic: Boolean get() = this == Classic

    companion object {
        val Classic = MewDetailsLook()
    }
}

/**
 * The raw (unresolved) look. Provided from the resolved Mew Studio settings in `MainAppContent`'s Studio
 * provider; absent provider → Classic, so the details screen behaves exactly like today.
 */
val LocalMewDetailsLook = staticCompositionLocalOf { MewDetailsLook.Classic }

/** Why the resolver changed a picked value; the Studio page shows it next to the option (rule 0.1.4). */
enum class MewDetailsAdjustment {
    HeroNeedsBackdrop,
    GalleryNeedsImages,
    ImmersiveWithTabs,
    TabletUsesPosterSplit,
    BodyYieldsToTabs,
    TwoPaneNeedsWideScreen,
    EpisodesFirstNeedsSeries,
    ScoreFirstNeedsRatings,
    MewHeroYieldsToCinematic,
    MorphNeedsClassicHero,
}

/** Screen facts the resolver needs. Pure data so [resolveMewDetailsRender] is unit-testable. */
data class MewDetailsContext(
    val isTabletLayout: Boolean,
    val isLandscape: Boolean,
    val tabLayout: Boolean,
    val cinematicHeaderEnabled: Boolean,
    val isSeries: Boolean,
    val hasBackdrop: Boolean,
    val galleryImageCount: Int,
    val ratingsAvailable: Boolean,
)

/** Resolved look actually rendered by the details screen for one title. */
@Immutable
data class MewDetailsRender(
    val look: MewDetailsLook,
    /** null = upstream hero path (Classic / Tablet / Cinematic). */
    val hero: MewDetailsHeroStyle?,
    val cinematicLayout: MewCinematicLayout,
    val meta: MewMetaStyle,
    val body: MewDetailsBodyStyle,
    /** True when the Mew hero already prints the metadata line, so the overview drops its own. */
    val heroOwnsMeta: Boolean,
    val adjustments: Set<MewDetailsAdjustment>,
) {
    val isClassic: Boolean
        get() = hero == null && cinematicLayout == MewCinematicLayout.Classic &&
            meta == MewMetaStyle.Classic && body == MewDetailsBodyStyle.Classic && !heroOwnsMeta

    companion object {
        val Classic = MewDetailsRender(
            look = MewDetailsLook.Classic,
            hero = null,
            cinematicLayout = MewCinematicLayout.Classic,
            meta = MewMetaStyle.Classic,
            body = MewDetailsBodyStyle.Classic,
            heroOwnsMeta = false,
            adjustments = emptySet(),
        )
    }
}

val LocalMewDetailsRender = staticCompositionLocalOf { MewDetailsRender.Classic }

private val heroesNeedingBackdrop = setOf(
    MewDetailsHeroStyle.PosterSplit,
    MewDetailsHeroStyle.Immersive,
    MewDetailsHeroStyle.Compact,
    MewDetailsHeroStyle.CentredLogo,
    MewDetailsHeroStyle.FixedBackdrop,
)

/** Heroes that render their own metadata line (so `DetailMetaInfo` must not repeat it). */
private val heroesWithMetaLine = setOf(
    MewDetailsHeroStyle.PosterSplit,
    MewDetailsHeroStyle.CentredLogo,
    MewDetailsHeroStyle.FixedBackdrop,
    MewDetailsHeroStyle.ColorField,
    MewDetailsHeroStyle.Immersive,
)

fun resolveMewDetailsRender(look: MewDetailsLook, context: MewDetailsContext): MewDetailsRender {
    if (look.isClassic) return MewDetailsRender.Classic
    val adjustments = mutableSetOf<MewDetailsAdjustment>()

    var hero: MewDetailsHeroStyle = look.hero
    if (hero != MewDetailsHeroStyle.Classic && context.cinematicHeaderEnabled) {
        // The Cinematic header stays the legacy switch (source of truth). Picking a Mew hero on the page
        // turns it off; if both are on (e.g. restored backup) Cinematic wins and the page says why.
        hero = MewDetailsHeroStyle.Classic
        adjustments += MewDetailsAdjustment.MewHeroYieldsToCinematic
    }
    if (hero == MewDetailsHeroStyle.Immersive && context.tabLayout) {
        hero = MewDetailsHeroStyle.Compact
        adjustments += MewDetailsAdjustment.ImmersiveWithTabs
    }
    if (context.isTabletLayout && context.isLandscape &&
        (hero == MewDetailsHeroStyle.Immersive || hero == MewDetailsHeroStyle.Compact)
    ) {
        hero = MewDetailsHeroStyle.PosterSplit
        adjustments += MewDetailsAdjustment.TabletUsesPosterSplit
    }
    if (hero == MewDetailsHeroStyle.Gallery && context.galleryImageCount < 2) {
        hero = MewDetailsHeroStyle.Classic
        adjustments += MewDetailsAdjustment.GalleryNeedsImages
    }
    if (hero in heroesNeedingBackdrop && !context.hasBackdrop) {
        hero = MewDetailsHeroStyle.ColorField
        adjustments += MewDetailsAdjustment.HeroNeedsBackdrop
    }
    val mewHero = hero.takeUnless { it == MewDetailsHeroStyle.Classic }

    var meta = look.meta
    if (meta == MewMetaStyle.ScoreFirst && !context.ratingsAvailable) {
        meta = MewMetaStyle.TwoTier
        adjustments += MewDetailsAdjustment.ScoreFirstNeedsRatings
    }

    var body = look.body
    if (body != MewDetailsBodyStyle.Classic && context.tabLayout) {
        body = MewDetailsBodyStyle.Classic
        adjustments += MewDetailsAdjustment.BodyYieldsToTabs
    }
    if (body == MewDetailsBodyStyle.TwoPane && !(context.isTabletLayout || context.isLandscape)) {
        body = MewDetailsBodyStyle.GroupedCards
        adjustments += MewDetailsAdjustment.TwoPaneNeedsWideScreen
    }
    if (body == MewDetailsBodyStyle.TwoPane && mewHero == MewDetailsHeroStyle.Immersive) {
        body = MewDetailsBodyStyle.GroupedCards
        adjustments += MewDetailsAdjustment.TwoPaneNeedsWideScreen
    }
    if (body == MewDetailsBodyStyle.EpisodesFirst && !context.isSeries) {
        body = MewDetailsBodyStyle.Classic
        adjustments += MewDetailsAdjustment.EpisodesFirstNeedsSeries
    }

    val cinematicLayout = if (context.cinematicHeaderEnabled && mewHero == null) {
        look.cinematicLayout
    } else {
        MewCinematicLayout.Classic
    }

    if (look.entrance == MewDetailsEntrance.PosterMorph && mewHero == MewDetailsHeroStyle.Immersive) {
        adjustments += MewDetailsAdjustment.MorphNeedsClassicHero
    }

    return MewDetailsRender(
        look = look,
        hero = mewHero,
        cinematicLayout = cinematicLayout,
        meta = meta,
        body = body,
        heroOwnsMeta = mewHero in heroesWithMetaLine,
        adjustments = adjustments,
    )
}

/** Images a Gallery hero can page through: backdrop first, then distinct episode stills. */
fun MetaDetails.mewGalleryImages(limit: Int = 8): List<String> = buildList {
    background?.takeIf { it.isNotBlank() }?.let(::add)
    videos.asSequence()
        .mapNotNull { it.thumbnail?.takeIf { url -> url.isNotBlank() } }
        .filter { it !in this }
        .take(limit)
        .forEach(::add)
}.distinct().take(limit)

/** True when the title has any score the Score-first layout can lead with (ratings settings respected). */
fun MetaDetails.mewHasScore(showOverallRatings: Boolean, isMdbListActive: Boolean): Boolean =
    if (isMdbListActive) {
        externalRatings.isNotEmpty()
    } else {
        showOverallRatings && (imdbRating?.toDoubleOrNull()?.let { it > 0.0 } == true)
    }

fun MetaDetails.mewIsSeriesLike(): Boolean =
    type.lowercase() in setOf("series", "show", "tv", "tvshow") || videos.any { it.season != null || it.episode != null }

/** Screen hook: resolves the look for this title. Classic look → [MewDetailsRender.Classic] without work. */
@androidx.compose.runtime.Composable
internal fun rememberMewDetailsRender(
    meta: MetaDetails,
    isTabletLayout: Boolean,
    isLandscape: Boolean,
    tabLayout: Boolean,
    cinematicHeaderEnabled: Boolean,
    showOverallRatings: Boolean,
    isMdbListActive: Boolean,
): MewDetailsRender {
    val look = LocalMewDetailsLook.current
    if (look.isClassic) return MewDetailsRender.Classic
    return androidx.compose.runtime.remember(
        look, meta, isTabletLayout, isLandscape, tabLayout, cinematicHeaderEnabled, showOverallRatings, isMdbListActive,
    ) {
        resolveMewDetailsRender(
            look,
            MewDetailsContext(
                isTabletLayout = isTabletLayout,
                isLandscape = isLandscape,
                tabLayout = tabLayout,
                cinematicHeaderEnabled = cinematicHeaderEnabled,
                isSeries = meta.mewIsSeriesLike(),
                hasBackdrop = !(meta.background ?: meta.poster).isNullOrBlank(),
                galleryImageCount = meta.mewGalleryImages().size,
                ratingsAvailable = meta.mewHasScore(showOverallRatings, isMdbListActive),
            ),
        )
    }
}
