package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model (OPTION_MATRIX names win). Owner after the initial API write: home (impl_home) (DECISIONS D7).
// Persisted ids are stable: never persist `.name`, never reuse or reorder an id; add new entries at the end.
// Every default routes to today's code path (D2).

/** Home hero picker (HH-00..12). HH-01..04 are legacy-mapped tiles: selecting them writes the legacy field and keeps the stored value in sync. */
@Serializable(with = MewHeroStyleSerializer::class)
internal enum class MewHeroStyle(override val id: String) : MewStableEnum {
    /** HH-00 Classic: whatever the legacy fields say */
    Classic("classic"),
    /** HH-01 Original banner (legacy originalNuvioHeroBannerEnabled) */
    OriginalBanner("original_banner"),
    /** HH-02 Mew banner + Content knob (legacy heroDisplayMode) */
    MewBanner("mew_banner"),
    /** HH-03 Poster art (legacy posterArtHeroEnabled) */
    PosterArt("poster_art"),
    /** HH-04 Showcase (legacy streamingShowcaseHeroEnabled) */
    Showcase("showcase"),
    /** HH-05 */
    PeekCarousel("peek_carousel"),
    /** HH-06 Feature card, removed in review cycle 1: [canonical] maps it to [PeekCarousel]. Id kept for old blobs. */
    SplitSpotlight("split_spotlight"),
    /** HH-07 Logo stage */
    LogoStage("logo_stage"),
    /** HH-08 */
    Filmstrip("filmstrip"),
    /** HH-09 */
    Mosaic("mosaic"),
    /** HH-10 */
    Marquee("marquee"),
    /** HH-11 (needs Smart features) */
    Editorial("editorial"),
    /** HH-12 — merged into Marquee (Cinematic) in Studio v2; [canonical] maps it. Id kept for old blobs. */
    LogoCollapse("logo_collapse"),
    /** HH-13 Compact banner strip (Studio v2). */
    BannerStrip("banner_strip"),
    ;
}

/**
 * Studio v2 merges near-duplicate looks. Old stored ids keep decoding and render as their successor,
 * so no blob rewrite is needed (persisted ids stay stable).
 */
internal fun MewHeroStyle.canonical(): MewHeroStyle = when (this) {
    // Premium pass: retired compositions render their nearest kept style (ids stay decodable).
    MewHeroStyle.LogoCollapse, // merged into Cinematic in v2
    MewHeroStyle.Editorial,    // Spotlight: text-forward colour wash → Cinematic
    MewHeroStyle.LogoStage,    // Billboard: duplicated Cinematic, hid the CTA behind a tap → Cinematic
    MewHeroStyle.BannerStrip,  // Banner strip: cramped boxed card → Cinematic
    -> MewHeroStyle.Marquee
    MewHeroStyle.Mosaic -> MewHeroStyle.Filmstrip // static collage → the other multi-item look
    // Design review cycle 1 (REMOVE): Feature card was the 3D carousel with the controls drawn over the
    // poster's own title. Stored `split_spotlight` renders as `peek_carousel` and is written back as that on the next save.
    MewHeroStyle.SplitSpotlight -> MewHeroStyle.PeekCarousel
    else -> this
}

/** One Home-hero selector (owner feedback): Off / Default (today's hero, unchanged) / a Mew style. */
@Immutable
internal sealed interface MewHeroSelection {
    data object Off : MewHeroSelection
    /** Today's hero path (upstream / legacy Mew banner switches), unchanged. */
    data object Default : MewHeroSelection
    data class Mew(val style: MewHeroStyle) : MewHeroSelection
}

/** Styles the Studio hero renders itself (HH-05+). Legacy tiles and Classic are part of Default. */
internal val MewHeroStyle.isMewStudioStyle: Boolean
    get() = when (this) {
        MewHeroStyle.Classic, MewHeroStyle.OriginalBanner, MewHeroStyle.MewBanner,
        MewHeroStyle.PosterArt, MewHeroStyle.Showcase -> false
        else -> true
    }

/**
 * Effective selection. A Mew style wins over the upstream `heroEnabled` flag, Card style and hero
 * trailers, so switching the upstream hero off never makes Mew styles unusable. Otherwise the
 * upstream flag decides between Default and Off (existing users keep exactly what they had).
 */
internal fun resolveMewHeroSelection(style: MewHeroStyle, upstreamHeroEnabled: Boolean): MewHeroSelection = when {
    style.isMewStudioStyle -> MewHeroSelection.Mew(style.canonical())
    upstreamHeroEnabled -> MewHeroSelection.Default
    else -> MewHeroSelection.Off
}

/** True when Home must load hero items: upstream hero on, or a Mew style picked. */
internal fun mewHeroItemsNeeded(style: MewHeroStyle, upstreamHeroEnabled: Boolean): Boolean =
    resolveMewHeroSelection(style, upstreamHeroEnabled) != MewHeroSelection.Off

/** Stored writes for a pick: the studio style plus, for Off/Default, the upstream flag. Pure (testable). */
internal data class MewHeroSelectionWrite(val style: MewHeroStyle, val upstreamHeroEnabled: Boolean?)

internal fun MewHeroSelection.toWrite(): MewHeroSelectionWrite = when (this) {
    MewHeroSelection.Off -> MewHeroSelectionWrite(MewHeroStyle.Classic, upstreamHeroEnabled = false)
    MewHeroSelection.Default -> MewHeroSelectionWrite(MewHeroStyle.Classic, upstreamHeroEnabled = true)
    is MewHeroSelection.Mew -> MewHeroSelectionWrite(style.canonical(), upstreamHeroEnabled = null)
}

internal object MewHeroStyleSerializer : MewLenientEnumSerializer<MewHeroStyle>(
    "MewHeroStyle", { MewHeroStyle.entries }, { MewHeroStyle.Classic },
)

/** HH-02 Content knob; maps to legacy heroDisplayMode (Cinematic / Balanced / InfoRich). Not stored in the blob. */
@Serializable(with = MewHeroContentSerializer::class)
internal enum class MewHeroContent(override val id: String) : MewStableEnum {
    /** Balanced (default) */
    Balanced("balanced"),
    /** Artwork-led = legacy Cinematic */
    ArtworkLed("artwork_led"),
    /** Info rich */
    InfoRich("info_rich"),
    ;
}

internal object MewHeroContentSerializer : MewLenientEnumSerializer<MewHeroContent>(
    "MewHeroContent", { MewHeroContent.entries }, { MewHeroContent.Balanced },
)

/** HK-05 */
@Serializable(with = MewHeroHeightSerializer::class)
internal enum class MewHeroHeight(override val id: String) : MewStableEnum {
    /** Variant default */
    VariantDefault("variant_default"),
    Short("short"),
    Tall("tall"),
    ;
}

internal object MewHeroHeightSerializer : MewLenientEnumSerializer<MewHeroHeight>(
    "MewHeroHeight", { MewHeroHeight.entries }, { MewHeroHeight.VariantDefault },
)

/** HK-06 */
@Serializable(with = MewHeroPageIndicatorSerializer::class)
internal enum class MewHeroPageIndicator(override val id: String) : MewStableEnum {
    /** Variant default */
    VariantDefault("variant_default"),
    Dots("dots"),
    /** Bars with progress */
    Bars("bars"),
    /** "2 of 8" */
    Counter("counter"),
    None("none"),
    ;
}

internal object MewHeroPageIndicatorSerializer : MewLenientEnumSerializer<MewHeroPageIndicator>(
    "MewHeroPageIndicator", { MewHeroPageIndicator.entries }, { MewHeroPageIndicator.VariantDefault },
)

/** HK-07 */
@Serializable(with = MewHeroCtaSerializer::class)
internal enum class MewHeroCta(override val id: String) : MewStableEnum {
    /** Variant default */
    VariantDefault("variant_default"),
    /** Play + Info */
    PlayAndInfo("play_and_info"),
    PlayOnly("play_only"),
    IconButtons("icon_buttons"),
    ;
}

internal object MewHeroCtaSerializer : MewLenientEnumSerializer<MewHeroCta>(
    "MewHeroCta", { MewHeroCta.entries }, { MewHeroCta.VariantDefault },
)

/** HK-08 / DK-05 title display (shared by Home hero and Details hero). */
@Serializable(with = MewTitleDisplaySerializer::class)
internal enum class MewTitleDisplay(override val id: String) : MewStableEnum {
    /** Logo when available */
    LogoWhenAvailable("logo_when_available"),
    /** Always text */
    Text("text"),
    ;
}

internal object MewTitleDisplaySerializer : MewLenientEnumSerializer<MewTitleDisplay>(
    "MewTitleDisplay", { MewTitleDisplay.entries }, { MewTitleDisplay.LogoWhenAvailable },
)

/** HK-09 interval; on/off stays upstream heroAutoScrollEnabled. */
@Serializable(with = MewHeroAutoAdvanceSerializer::class)
internal enum class MewHeroAutoAdvance(override val id: String) : MewStableEnum {
    /** 5.5 s (today) */
    Classic("classic"),
    /** 8 s */
    Seconds8("8s"),
    /** 12 s */
    Seconds12("12s"),
    ;
}

internal object MewHeroAutoAdvanceSerializer : MewLenientEnumSerializer<MewHeroAutoAdvance>(
    "MewHeroAutoAdvance", { MewHeroAutoAdvance.entries }, { MewHeroAutoAdvance.Classic },
)

/** HK-11 */
@Serializable(with = MewHeroItemsCountSerializer::class)
internal enum class MewHeroItemsCount(override val id: String) : MewStableEnum {
    All("all"),
    /** 5 */
    Five("5"),
    /** 3 */
    Three("3"),
    ;
}

internal object MewHeroItemsCountSerializer : MewLenientEnumSerializer<MewHeroItemsCount>(
    "MewHeroItemsCount", { MewHeroItemsCount.entries }, { MewHeroItemsCount.All },
)

/** `studio.hero` — Home hero (OPTION_MATRIX §2). HK-01..04 and HK-10 stay legacy fields. */
@Immutable
@Serializable
internal data class MewHeroStudio(
    val style: MewHeroStyle = MewHeroStyle.Classic,
    /** HK-05 */
    val height: MewHeroHeight = MewHeroHeight.VariantDefault,
    /** HK-06 */
    val pageIndicator: MewHeroPageIndicator = MewHeroPageIndicator.VariantDefault,
    /** HK-07 */
    val cta: MewHeroCta = MewHeroCta.VariantDefault,
    /** HK-08 */
    val titleDisplay: MewTitleDisplay = MewTitleDisplay.LogoWhenAvailable,
    /** HK-09 */
    val autoAdvance: MewHeroAutoAdvance = MewHeroAutoAdvance.Classic,
    /** HK-11 */
    val itemsCount: MewHeroItemsCount = MewHeroItemsCount.All,
)
