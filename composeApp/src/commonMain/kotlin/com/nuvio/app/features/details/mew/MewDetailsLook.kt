package com.nuvio.app.features.details

import com.nuvio.app.features.settings.canonical
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.MewDetailsEntrance
import com.nuvio.app.core.ui.MewSkeletonStyle
import com.nuvio.app.features.settings.MewAgeBadge
import com.nuvio.app.features.settings.MewLogoSize
import com.nuvio.app.features.settings.MewMetaScope
import com.nuvio.app.features.settings.MewStudioResolved
import com.nuvio.app.features.settings.MewTitleDisplay
import com.nuvio.app.features.settings.MewBandHeight
import com.nuvio.app.features.settings.MewBottomFade
import com.nuvio.app.features.settings.MewCinematicLayout
import com.nuvio.app.features.settings.MewDetailsActions
import com.nuvio.app.features.settings.MewDetailsBodyStyle
import com.nuvio.app.features.settings.MewDetailsHeroHeight
import com.nuvio.app.features.settings.MewDetailsHeroStyle
import com.nuvio.app.features.settings.MewMaxGenres
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.settings.MewMetaSeparator
import com.nuvio.app.features.settings.MewOverviewLength
import com.nuvio.app.features.settings.MewSectionHeaders
import com.nuvio.app.features.settings.MewSectionSpacing

/*
 * Mew Studio — Details look (OPTION_MATRIX §3–§6, §10 M7/M10 details side).
 *
 * Built from the shared foundation models (`studio.details.*`, `studio.meta.*`, motion, comfort) in
 * [rememberMewDetailsLook]; with [MewDetailsLook.Classic] nothing new is composed (G-T1).
 */

/** DH-02/DK-02 height factor applied to the variant's base height. */
internal val MewDetailsHeroHeight.factor: Float
    get() = when (this) {
        MewDetailsHeroHeight.Default -> 1f
        MewDetailsHeroHeight.Short -> 0.78f
        MewDetailsHeroHeight.Tall -> 1.22f
    }

/** CK-02 band height factor. */
internal val MewBandHeight.factor: Float
    get() = when (this) {
        MewBandHeight.Default -> 1f
        MewBandHeight.Short -> 0.78f
        MewBandHeight.Tall -> 1.22f
    }

/** DK-03 / TY-06. `Full` = no clamp. */
internal val MewOverviewLength.lines: Int
    get() = when (this) {
        MewOverviewLength.Three -> 3
        MewOverviewLength.Five -> 5
        MewOverviewLength.Full -> Int.MAX_VALUE
    }

/** BK-01. */
internal val MewSectionSpacing.bottomDp: Int
    get() = when (this) {
        MewSectionSpacing.Default -> 20
        MewSectionSpacing.Tight -> 12
        MewSectionSpacing.Airy -> 32
    }

internal val MewMaxGenres.count: Int
    get() = when (this) {
        MewMaxGenres.One -> 1
        MewMaxGenres.Two -> 2
        MewMaxGenres.Three -> 3
    }

/** MO-10 details side: what replaces the single loading dot while details load. */
internal enum class MewDetailsSkeleton { Classic, Silhouette }

@Immutable
internal data class MewDetailsLook(
    val hero: MewDetailsHeroStyle = MewDetailsHeroStyle.Classic,
    val cinematicLayout: MewCinematicLayout = MewCinematicLayout.Classic,
    val cinematicHeight: MewBandHeight = MewBandHeight.Default,
    val cinematicFade: MewBottomFade = MewBottomFade.Default,
    val cinematicLargeLogo: Boolean = false,
    val meta: MewMetaLayout = MewMetaLayout.Classic,
    val metaSeparator: MewMetaSeparator = MewMetaSeparator.Dot,
    val metaMaxGenres: Int = 2,
    val metaOutlinedAge: Boolean = false,
    val metaTabularNumbers: Boolean = false,
    val body: MewDetailsBodyStyle = MewDetailsBodyStyle.Classic,
    val heroActions: MewDetailsActions = MewDetailsActions.Classic,
    val heroHeight: MewDetailsHeroHeight = MewDetailsHeroHeight.Default,
    val overviewLength: MewOverviewLength = MewOverviewLength.Three,
    val heroShowGenres: Boolean = true,
    val heroPreferLogo: Boolean = true,
    val sectionSpacing: MewSectionSpacing = MewSectionSpacing.Default,
    val sectionHeaders: MewSectionHeaders = MewSectionHeaders.Default,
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
 * Optional override (previews/tests). When absent the look is built from the shared Studio settings
 * (`LocalMewStudio`), so the details screen follows the saved `studio.details.*` / `studio.meta.*`.
 */
internal val LocalMewDetailsLook = staticCompositionLocalOf<MewDetailsLook?> { null }

/** The look the details screen renders: override, else the saved Studio settings. */
@Composable
internal fun currentMewDetailsLook(): MewDetailsLook =
    LocalMewDetailsLook.current ?: mewDetailsLookFrom(LocalMewStudio.current)

/** Pure mapping from the resolved Studio settings to the details look (unit-testable). */
internal fun mewDetailsLookFrom(studio: MewStudioResolved): MewDetailsLook {
    val details = studio.details
    val meta = studio.meta
    val motion = studio.motion
    // MK-01: a Home-only metadata layout leaves details on today's line.
    val metaApplies = meta.scope != MewMetaScope.HomeOnly
    val look = MewDetailsLook(
        hero = details.hero.canonical(),
        cinematicLayout = details.cinematicLayout,
        cinematicHeight = details.cinematicKnobs.bandHeight,
        cinematicFade = details.cinematicKnobs.bottomFade,
        cinematicLargeLogo = details.cinematicKnobs.logoSize == MewLogoSize.Large,
        meta = if (metaApplies) meta.layout else MewMetaLayout.Classic,
        metaSeparator = if (metaApplies) meta.separator else MewMetaSeparator.Dot,
        metaMaxGenres = if (metaApplies) meta.maxGenres.count else 2,
        metaOutlinedAge = metaApplies && meta.ageBadge == MewAgeBadge.Outlined,
        metaTabularNumbers = studio.type.tabularNumerals,
        body = details.body,
        heroActions = details.heroKnobs.actions,
        heroHeight = details.heroKnobs.height,
        overviewLength = details.heroKnobs.overviewLength,
        heroShowGenres = details.heroKnobs.showGenres,
        heroPreferLogo = details.heroKnobs.titleDisplay == MewTitleDisplay.LogoWhenAvailable,
        sectionSpacing = details.bodyKnobs.spacing,
        sectionHeaders = details.bodyKnobs.headers,
        sectionDividers = details.bodyKnobs.dividers,
        rememberExpanded = details.bodyKnobs.rememberExpanded,
        skeleton = if (motion.isClassic || motion.variants.skeleton == MewSkeletonStyle.Classic) MewDetailsSkeleton.Classic else MewDetailsSkeleton.Silhouette,
        entrance = if (motion.isClassic) MewDetailsEntrance.Classic else motion.variants.details,
        reducedMotion = motion.isReduced || motion.isOff,
        reduceTransparency = studio.comfort.reduceTransparency,
        liteEffects = motion.lite,
    )
    // Motion/comfort flags alone never switch the screen off the upstream path.
    val styleOnly = look.copy(reducedMotion = false, reduceTransparency = false, liteEffects = false, metaTabularNumbers = false)
    return if (styleOnly == MewDetailsLook.Classic) MewDetailsLook.Classic else look
}

/** Why the resolver changed a picked value; the Studio page shows it next to the option (rule 0.1.4). */
internal enum class MewDetailsAdjustment {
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
    FixedBackdropYieldsToBackground,
}

/** Screen facts the resolver needs. Pure data so [resolveMewDetailsRender] is unit-testable. */
internal data class MewDetailsContext(
    val isTabletLayout: Boolean,
    val isLandscape: Boolean,
    val tabLayout: Boolean,
    val cinematicHeaderEnabled: Boolean,
    val isSeries: Boolean,
    val hasBackdrop: Boolean,
    val galleryImageCount: Int,
    val ratingsAvailable: Boolean,
    /** Upstream details background "Cinematic" already draws a fixed artwork backdrop. */
    val cinematicBackground: Boolean = false,
)

/** Resolved look actually rendered by the details screen for one title. */
@Immutable
internal data class MewDetailsRender(
    val look: MewDetailsLook,
    /** null = upstream hero path (Classic / Tablet / Cinematic). */
    val hero: MewDetailsHeroStyle?,
    val cinematicLayout: MewCinematicLayout,
    val meta: MewMetaLayout,
    val body: MewDetailsBodyStyle,
    /** True when the Mew hero already prints the metadata line, so the overview drops its own. */
    val heroOwnsMeta: Boolean,
    val adjustments: Set<MewDetailsAdjustment>,
) {
    val isClassic: Boolean
        get() = hero == null && cinematicLayout == MewCinematicLayout.Classic &&
            meta == MewMetaLayout.Classic && body == MewDetailsBodyStyle.Classic && !heroOwnsMeta

    companion object {
        val Classic = MewDetailsRender(
            look = MewDetailsLook.Classic,
            hero = null,
            cinematicLayout = MewCinematicLayout.Classic,
            meta = MewMetaLayout.Classic,
            body = MewDetailsBodyStyle.Classic,
            heroOwnsMeta = false,
            adjustments = emptySet(),
        )
    }
}

internal val LocalMewDetailsRender = staticCompositionLocalOf { MewDetailsRender.Classic }

private val heroesNeedingBackdrop = setOf(
    MewDetailsHeroStyle.PosterSplit,
    MewDetailsHeroStyle.ImmersiveSheet,
    MewDetailsHeroStyle.CompactBanner,
    MewDetailsHeroStyle.CentredLogo,
    MewDetailsHeroStyle.FixedBackdrop,
)

/** Heroes that render their own metadata line (so `DetailMetaInfo` must not repeat it). */
private val heroesWithMetaLine = setOf(
    MewDetailsHeroStyle.PosterSplit,
    MewDetailsHeroStyle.CentredLogo,
    MewDetailsHeroStyle.FixedBackdrop,
    MewDetailsHeroStyle.ImmersiveSheet,
    MewDetailsHeroStyle.Magazine,
)

internal fun resolveMewDetailsRender(look: MewDetailsLook, context: MewDetailsContext): MewDetailsRender {
    if (look.isClassic) return MewDetailsRender.Classic
    val adjustments = mutableSetOf<MewDetailsAdjustment>()

    // DH-01 Cinematic is the legacy `cinematicDetailHeaderEnabled` switch, rendered by upstream.
    // Retired heroes (premium surfaces audit) resolve to their kept equivalent here too.
    var hero: MewDetailsHeroStyle = look.hero.canonical().takeUnless { it == MewDetailsHeroStyle.Cinematic } ?: MewDetailsHeroStyle.Classic
    if (hero != MewDetailsHeroStyle.Classic && context.cinematicHeaderEnabled) {
        // The Cinematic header stays the legacy switch (source of truth). Picking a Mew hero on the page
        // turns it off; if both are on (e.g. restored backup) Cinematic wins and the page says why.
        hero = MewDetailsHeroStyle.Classic
        adjustments += MewDetailsAdjustment.MewHeroYieldsToCinematic
    }
    if (hero == MewDetailsHeroStyle.ImmersiveSheet && context.tabLayout) {
        hero = MewDetailsHeroStyle.PosterSplit
        adjustments += MewDetailsAdjustment.ImmersiveWithTabs
    }
    if (context.isTabletLayout && context.isLandscape &&
        (hero == MewDetailsHeroStyle.ImmersiveSheet || hero == MewDetailsHeroStyle.CompactBanner || hero == MewDetailsHeroStyle.Magazine)
    ) {
        hero = MewDetailsHeroStyle.PosterSplit
        adjustments += MewDetailsAdjustment.TabletUsesPosterSplit
    }
    if (hero == MewDetailsHeroStyle.Gallery && context.galleryImageCount < 2) {
        hero = MewDetailsHeroStyle.Classic
        adjustments += MewDetailsAdjustment.GalleryNeedsImages
    }
    if (hero == MewDetailsHeroStyle.FixedBackdrop && context.cinematicBackground) {
        // Never two fixed backdrops: the upstream Cinematic background owns it, the hero keeps the centred copy.
        hero = MewDetailsHeroStyle.CentredLogo
        adjustments += MewDetailsAdjustment.FixedBackdropYieldsToBackground
    }
    if (hero in heroesNeedingBackdrop && !context.hasBackdrop) {
        // Poster split draws the poster's colour field when there is no backdrop (review cycle 1).
        hero = MewDetailsHeroStyle.PosterSplit
        adjustments += MewDetailsAdjustment.HeroNeedsBackdrop
    }
    val mewHero = hero.takeUnless { it == MewDetailsHeroStyle.Classic }

    var meta = look.meta
    if (meta == MewMetaLayout.ScoreFirst && !context.ratingsAvailable) {
        meta = MewMetaLayout.TwoTier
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
    if (body == MewDetailsBodyStyle.TwoPane && mewHero == MewDetailsHeroStyle.ImmersiveSheet) {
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

    if (look.entrance == MewDetailsEntrance.PosterMorph && mewHero == MewDetailsHeroStyle.ImmersiveSheet) {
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
internal fun MetaDetails.mewGalleryImages(limit: Int = 8): List<String> = buildList {
    background?.takeIf { it.isNotBlank() }?.let(::add)
    videos.asSequence()
        .mapNotNull { it.thumbnail?.takeIf { url -> url.isNotBlank() } }
        .filter { it !in this }
        .take(limit)
        .forEach(::add)
}.distinct().take(limit)

/** True when the title has any score the Score-first layout can lead with (ratings settings respected). */
internal fun MetaDetails.mewHasScore(showOverallRatings: Boolean, isMdbListActive: Boolean): Boolean =
    if (isMdbListActive) {
        externalRatings.isNotEmpty()
    } else {
        showOverallRatings && (imdbRating?.toDoubleOrNull()?.let { it > 0.0 } == true)
    }

internal fun MetaDetails.mewIsSeriesLike(): Boolean =
    type.lowercase() in setOf("series", "show", "tv", "tvshow") || videos.any { it.season != null || it.episode != null }
