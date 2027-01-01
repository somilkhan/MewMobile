package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model (OPTION_MATRIX names win). Owner after the initial API write: details (impl_details) (DECISIONS D7).
// Persisted ids are stable: never persist `.name`, never reuse or reorder an id; add new entries at the end.
// Every default routes to today's code path (D2).

/** Details hero picker (DH-00..08). DH-01 is legacy-mapped (cinematicDetailHeaderEnabled). */
@Serializable(with = MewDetailsHeroStyleSerializer::class)
internal enum class MewDetailsHeroStyle(override val id: String) : MewStableEnum {
    /** DH-00 */
    Classic("classic"),
    /** DH-01 Cinematic header (+ §3) */
    Cinematic("cinematic"),
    /** DH-02 */
    PosterSplit("poster_split"),
    /** DH-03 */
    ImmersiveSheet("immersive_sheet"),
    /** DH-04 */
    CompactBanner("compact_banner"),
    /** DH-05 */
    CentredLogo("centred_logo"),
    /** DH-06 */
    Gallery("gallery"),
    /** DH-07 */
    FixedBackdrop("fixed_backdrop"),
    /** DH-08 (removed in review cycle 1: renders as [PosterSplit]; kept for stored values) */
    ColorField("color_field"),
    /** DH-09 Magazine: poster as a cover with a serif masthead and cover lines */
    Magazine("magazine"),
    ;
}

/**
 * Premium surfaces (2027-01): heroes that read as copies of another style render as that style.
 * Compact banner ≈ Poster split without the poster; Centred logo ≈ Classic (already centred);
 * Gallery and Fixed backdrop looked like Immersive once static. Stored ids are kept.
 */
internal fun MewDetailsHeroStyle.canonical(): MewDetailsHeroStyle = when (this) {
    MewDetailsHeroStyle.CompactBanner -> MewDetailsHeroStyle.PosterSplit
    MewDetailsHeroStyle.CentredLogo -> MewDetailsHeroStyle.Classic
    MewDetailsHeroStyle.Gallery, MewDetailsHeroStyle.FixedBackdrop -> MewDetailsHeroStyle.ImmersiveSheet
    // Design review cycle 1: Color field was Poster split with a flat tint; it is now Poster split's
    // no-backdrop band. Stored `color_field` keeps decoding and renders as Poster split.
    MewDetailsHeroStyle.ColorField -> MewDetailsHeroStyle.PosterSplit
    else -> this
}

/** Details heroes offered in Studio, in picker order. */
internal val MEW_STUDIO_DETAILS_HEROES: List<MewDetailsHeroStyle> = listOf(
    MewDetailsHeroStyle.Classic,
    MewDetailsHeroStyle.Cinematic,
    MewDetailsHeroStyle.PosterSplit,
    MewDetailsHeroStyle.ImmersiveSheet,
    MewDetailsHeroStyle.Magazine,
)

internal object MewDetailsHeroStyleSerializer : MewLenientEnumSerializer<MewDetailsHeroStyle>(
    "MewDetailsHeroStyle", { MewDetailsHeroStyle.entries }, { MewDetailsHeroStyle.Classic },
)

/** DK-01 */
@Serializable(with = MewDetailsActionsSerializer::class)
internal enum class MewDetailsActions(override val id: String) : MewStableEnum {
    Classic("classic"),
    IconRow("icon_row"),
    /** Stacked full-width */
    Stacked("stacked"),
    FloatingPlay("floating_play"),
    ;
}

internal object MewDetailsActionsSerializer : MewLenientEnumSerializer<MewDetailsActions>(
    "MewDetailsActions", { MewDetailsActions.entries }, { MewDetailsActions.Classic },
)

/** DK-02 */
@Serializable(with = MewDetailsHeroHeightSerializer::class)
internal enum class MewDetailsHeroHeight(override val id: String) : MewStableEnum {
    Default("default"),
    Short("short"),
    Tall("tall"),
    ;
}

internal object MewDetailsHeroHeightSerializer : MewLenientEnumSerializer<MewDetailsHeroHeight>(
    "MewDetailsHeroHeight", { MewDetailsHeroHeight.entries }, { MewDetailsHeroHeight.Default },
)

/** DK-03 */
@Serializable(with = MewOverviewLengthSerializer::class)
internal enum class MewOverviewLength(override val id: String) : MewStableEnum {
    /** 3 lines */
    Three("3"),
    /** 5 lines */
    Five("5"),
    /** Full + More */
    Full("full"),
    ;
}

internal object MewOverviewLengthSerializer : MewLenientEnumSerializer<MewOverviewLength>(
    "MewOverviewLength", { MewOverviewLength.entries }, { MewOverviewLength.Three },
)

/** `studio.details.heroKnobs` (DK-01..05; DK-06 links to §5). */
@Immutable
@Serializable
internal data class MewDetailsHeroKnobs(
    /** DK-01 */
    val actions: MewDetailsActions = MewDetailsActions.Classic,
    /** DK-02 */
    val height: MewDetailsHeroHeight = MewDetailsHeroHeight.Default,
    /** DK-03 */
    val overviewLength: MewOverviewLength = MewOverviewLength.Three,
    /** DK-04 */
    val showGenres: Boolean = true,
    /** DK-05 */
    val titleDisplay: MewTitleDisplay = MewTitleDisplay.LogoWhenAvailable,
)

/** Cinematic header sub-picker (CH-00..05), shown when DH-01. */
@Serializable(with = MewCinematicLayoutSerializer::class)
internal enum class MewCinematicLayout(override val id: String) : MewStableEnum {
    /** CH-00 */
    Classic("classic"),
    /** CH-01 */
    Letterbox("letterbox"),
    /** CH-02 */
    Theatre("theatre"),
    /** CH-03 */
    LogoSpotlight("logo_spotlight"),
    /** CH-04 */
    Credits("credits"),
    /** CH-05 */
    PosterInset("poster_inset"),
    ;
}

internal object MewCinematicLayoutSerializer : MewLenientEnumSerializer<MewCinematicLayout>(
    "MewCinematicLayout", { MewCinematicLayout.entries }, { MewCinematicLayout.Classic },
)

/** CK-02 */
@Serializable(with = MewBandHeightSerializer::class)
internal enum class MewBandHeight(override val id: String) : MewStableEnum {
    Default("default"),
    Short("short"),
    Tall("tall"),
    ;
}

internal object MewBandHeightSerializer : MewLenientEnumSerializer<MewBandHeight>(
    "MewBandHeight", { MewBandHeight.entries }, { MewBandHeight.Default },
)

/** CK-03 */
@Serializable(with = MewBottomFadeSerializer::class)
internal enum class MewBottomFade(override val id: String) : MewStableEnum {
    Default("default"),
    Soft("soft"),
    Hard("hard"),
    ;
}

internal object MewBottomFadeSerializer : MewLenientEnumSerializer<MewBottomFade>(
    "MewBottomFade", { MewBottomFade.entries }, { MewBottomFade.Default },
)

/** CK-04 */
@Serializable(with = MewLogoSizeSerializer::class)
internal enum class MewLogoSize(override val id: String) : MewStableEnum {
    Auto("auto"),
    Large("large"),
    ;
}

internal object MewLogoSizeSerializer : MewLenientEnumSerializer<MewLogoSize>(
    "MewLogoSize", { MewLogoSize.entries }, { MewLogoSize.Auto },
)

/** `studio.details.cinematicKnobs` (CK-02..04; CK-01 stays legacy cinematicHeaderContentMode). */
@Immutable
@Serializable
internal data class MewCinematicKnobs(
    /** CK-02 */
    val bandHeight: MewBandHeight = MewBandHeight.Default,
    /** CK-03 */
    val bottomFade: MewBottomFade = MewBottomFade.Default,
    /** CK-04 */
    val logoSize: MewLogoSize = MewLogoSize.Auto,
)

/** Details body picker (DB-00..05). */
@Serializable(with = MewDetailsBodyStyleSerializer::class)
internal enum class MewDetailsBodyStyle(override val id: String) : MewStableEnum {
    /** DB-00 */
    Classic("classic"),
    /** DB-01 */
    GroupedCards("grouped_cards"),
    /** DB-02 (renamed from Editorial) */
    Magazine("magazine"),
    /** DB-03 */
    Accordion("accordion"),
    /** DB-04 */
    TwoPane("two_pane"),
    /** DB-05 */
    EpisodesFirst("episodes_first"),
    ;
}

internal object MewDetailsBodyStyleSerializer : MewLenientEnumSerializer<MewDetailsBodyStyle>(
    "MewDetailsBodyStyle", { MewDetailsBodyStyle.entries }, { MewDetailsBodyStyle.Classic },
)

/** BK-01 */
@Serializable(with = MewSectionSpacingSerializer::class)
internal enum class MewSectionSpacing(override val id: String) : MewStableEnum {
    Default("default"),
    Tight("tight"),
    Airy("airy"),
    ;
}

internal object MewSectionSpacingSerializer : MewLenientEnumSerializer<MewSectionSpacing>(
    "MewSectionSpacing", { MewSectionSpacing.entries }, { MewSectionSpacing.Default },
)

/** BK-02 */
@Serializable(with = MewSectionHeadersSerializer::class)
internal enum class MewSectionHeaders(override val id: String) : MewStableEnum {
    Default("default"),
    Large("large"),
    SmallCaps("small_caps"),
    ;
}

internal object MewSectionHeadersSerializer : MewLenientEnumSerializer<MewSectionHeaders>(
    "MewSectionHeaders", { MewSectionHeaders.entries }, { MewSectionHeaders.Default },
)

/** `studio.details.bodyKnobs` (BK-01..04; BK-05/06 stay legacy). */
@Immutable
@Serializable
internal data class MewDetailsBodyKnobs(
    /** BK-01 */
    val spacing: MewSectionSpacing = MewSectionSpacing.Default,
    /** BK-02 */
    val headers: MewSectionHeaders = MewSectionHeaders.Default,
    /** BK-03 */
    val dividers: Boolean = false,
    /** BK-04 (DB-03) */
    val rememberExpanded: Boolean = true,
)

/** `studio.details` — Details hero, cinematic layout and body (OPTION_MATRIX §3, §4, §6). */
@Immutable
@Serializable
internal data class MewDetailsStudio(
    val hero: MewDetailsHeroStyle = MewDetailsHeroStyle.Classic,
    val heroKnobs: MewDetailsHeroKnobs = MewDetailsHeroKnobs(),
    val cinematicLayout: MewCinematicLayout = MewCinematicLayout.Classic,
    val cinematicKnobs: MewCinematicKnobs = MewCinematicKnobs(),
    val body: MewDetailsBodyStyle = MewDetailsBodyStyle.Classic,
    val bodyKnobs: MewDetailsBodyKnobs = MewDetailsBodyKnobs(),
)

/** Metadata layout picker (MT-00..06). Formatting lives in core/ui/mew MewMetaFormatter (shared). */
@Serializable(with = MewMetaLayoutSerializer::class)
internal enum class MewMetaLayout(override val id: String) : MewStableEnum {
    /** MT-00 */
    Classic("classic"),
    /** MT-01 */
    DotLine("dot_line"),
    /** MT-02 */
    ChipRow("chip_row"),
    /** MT-03 */
    TwoTier("two_tier"),
    /** MT-04 */
    IconRail("icon_rail"),
    /** MT-05 */
    ScoreFirst("score_first"),
    /** MT-06 year + runtime */
    Minimal("minimal"),
    ;
}

internal object MewMetaLayoutSerializer : MewLenientEnumSerializer<MewMetaLayout>(
    "MewMetaLayout", { MewMetaLayout.entries }, { MewMetaLayout.Classic },
)

/** MK-01 */
@Serializable(with = MewMetaScopeSerializer::class)
internal enum class MewMetaScope(override val id: String) : MewStableEnum {
    Both("both"),
    HomeOnly("home_only"),
    DetailsOnly("details_only"),
    ;
}

internal object MewMetaScopeSerializer : MewLenientEnumSerializer<MewMetaScope>(
    "MewMetaScope", { MewMetaScope.entries }, { MewMetaScope.Both },
)

/** MK-02 fields (order = display order). */
@Serializable(with = MewMetaFieldSerializer::class)
internal enum class MewMetaField(override val id: String) : MewStableEnum {
    Rating("rating"),
    Year("year"),
    Runtime("runtime"),
    Genres("genres"),
    /** age rating */
    Certification("certification"),
    /** Movie / Series */
    MediaType("media_type"),
    Seasons("seasons"),
    ;
}

internal object MewMetaFieldSerializer : MewLenientEnumSerializer<MewMetaField>(
    "MewMetaField", { MewMetaField.entries }, { MewMetaField.Rating },
)

/** MK-03 (MT-01/03) */
@Serializable(with = MewMetaSeparatorSerializer::class)
internal enum class MewMetaSeparator(override val id: String) : MewStableEnum {
    Dot("dot"),
    Slash("slash"),
    Bar("bar"),
    ;
}

internal object MewMetaSeparatorSerializer : MewLenientEnumSerializer<MewMetaSeparator>(
    "MewMetaSeparator", { MewMetaSeparator.entries }, { MewMetaSeparator.Dot },
)

/** MK-04 */
@Serializable(with = MewMaxGenresSerializer::class)
internal enum class MewMaxGenres(override val id: String) : MewStableEnum {
    /** 2 */
    Two("2"),
    /** 1 */
    One("1"),
    /** 3 */
    Three("3"),
    ;
}

internal object MewMaxGenresSerializer : MewLenientEnumSerializer<MewMaxGenres>(
    "MewMaxGenres", { MewMaxGenres.entries }, { MewMaxGenres.Two },
)

/** MK-05 */
@Serializable(with = MewAgeBadgeSerializer::class)
internal enum class MewAgeBadge(override val id: String) : MewStableEnum {
    Text("text"),
    Outlined("outlined"),
    ;
}

internal object MewAgeBadgeSerializer : MewLenientEnumSerializer<MewAgeBadge>(
    "MewAgeBadge", { MewAgeBadge.entries }, { MewAgeBadge.Text },
)

/** `studio.meta` — metadata layout (OPTION_MATRIX §5). Ratings visibility always comes from upstream. */
@Immutable
@Serializable
internal data class MewMetaStudio(
    val layout: MewMetaLayout = MewMetaLayout.Classic,
    /** MK-01 */
    val scope: MewMetaScope = MewMetaScope.Both,
    /** MK-02 null = today's set */
    val fields: List<MewMetaField>? = null,
    /** MK-03 */
    val separator: MewMetaSeparator = MewMetaSeparator.Dot,
    /** MK-04 */
    val maxGenres: MewMaxGenres = MewMaxGenres.Two,
    /** MK-05 */
    val ageBadge: MewAgeBadge = MewAgeBadge.Text,
)
