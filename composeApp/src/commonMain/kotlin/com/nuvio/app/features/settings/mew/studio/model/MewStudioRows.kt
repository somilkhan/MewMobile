package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model (OPTION_MATRIX names win). Owner after the initial API write: home (impl_home) (DECISIONS D7).
// Persisted ids are stable: never persist `.name`, never reuse or reorder an id; add new entries at the end.
// Every default routes to today's code path (D2).

/** Home card picker (HC-00..06). No press behaviour here (press = M4). */
@Serializable(with = MewCardStyleSerializer::class)
internal enum class MewCardStyle(override val id: String) : MewStableEnum {
    /** HC-00 */
    Classic("classic"),
    /** HC-01 */
    CaptionOverlay("caption_overlay"),
    /** HC-02 (v2: merged into [MetaLine] "Title under"; kept for stored values) */
    CaptionStrip("caption_strip"),
    /** HC-03 Art only + focus label */
    ArtOnly("art_only"),
    /** HC-04 */
    InfoCard("info_card"),
    /** HC-05 v2 "Glass": rounded art, frosted caption panel inset over the bottom, colour glow (glow off in Lite) */
    Ambient("ambient"),
    /** HC-06 Meta line (v2 "Title under") */
    MetaLine("meta_line"),
    /** HC-07 Backdrop: 16:9 landscape backdrop with the logo/title on a side scrim */
    BackdropTitle("backdrop_title"),
    /** HC-08 Progress: landscape card led by a thick progress bar and time left */
    Progress("progress"),
    ;
}

/** v2: trivially-different styles render as their canonical sibling. */
internal fun MewCardStyle.canonical(): MewCardStyle = when (this) {
    MewCardStyle.CaptionStrip -> MewCardStyle.MetaLine
    // Premium surfaces (2027-01): decorative or duplicate styles retired from the picker.
    // Design review cycle 2: Caption overlay repeated the poster's painted title on every card (X5), and
    // Glass (Ambient) mapped to it → Art only, which already carries the title as contentDescription.
    MewCardStyle.CaptionOverlay, MewCardStyle.Ambient -> MewCardStyle.ArtOnly
    // Info card and Progress were landscape variants of Backdrop (synopsis card / play glyph on every card).
    MewCardStyle.InfoCard, MewCardStyle.Progress -> MewCardStyle.BackdropTitle
    else -> this
}

internal object MewCardStyleSerializer : MewLenientEnumSerializer<MewCardStyle>(
    "MewCardStyle", { MewCardStyle.entries }, { MewCardStyle.Classic },
)

/** Home row picker (HR-00..05). HR-06 Chip-filtered is a spike: no id until it ships. */
@Serializable(with = MewRowStyleSerializer::class)
internal enum class MewRowStyle(override val id: String) : MewStableEnum {
    /** HR-00 */
    Classic("classic"),
    /** HR-01 */
    SpotlightFirst("spotlight_first"),
    /** HR-02 */
    CentrePeek("centre_peek"),
    /** HR-03 */
    TwoRowGrid("two_row_grid"),
    /** HR-04 */
    ExpandOnTap("expand_on_tap"),
    /** HR-05 */
    Wall("wall"),
    ;
}

internal object MewRowStyleSerializer : MewLenientEnumSerializer<MewRowStyle>(
    "MewRowStyle", { MewRowStyle.entries }, { MewRowStyle.Classic },
)

/** RK-01 Top 10 numerals, a row treatment (any card except Info card). */
@Serializable(with = MewTopTenSerializer::class)
internal enum class MewTopTen(override val id: String) : MewStableEnum {
    Off("off"),
    FirstRow("first_row"),
    /** per-row map */
    ChosenRows("chosen_rows"),
    ;
}

internal object MewTopTenSerializer : MewLenientEnumSerializer<MewTopTen>(
    "MewTopTen", { MewTopTen.entries }, { MewTopTen.Off },
)

/** RK-03 */
@Serializable(with = MewCardTitleLinesSerializer::class)
internal enum class MewCardTitleLines(override val id: String) : MewStableEnum {
    /** 1 */
    One("1"),
    /** 2 */
    Two("2"),
    ;
}

internal object MewCardTitleLinesSerializer : MewLenientEnumSerializer<MewCardTitleLines>(
    "MewCardTitleLines", { MewCardTitleLines.entries }, { MewCardTitleLines.One },
)

/** RK-07 */
@Serializable(with = MewRowHeaderStyleSerializer::class)
internal enum class MewRowHeaderStyle(override val id: String) : MewStableEnum {
    Classic("classic"),
    Large("large"),
    /** Compact with count */
    CompactWithCount("compact_with_count"),
    ;
}

internal object MewRowHeaderStyleSerializer : MewLenientEnumSerializer<MewRowHeaderStyle>(
    "MewRowHeaderStyle", { MewRowHeaderStyle.entries }, { MewRowHeaderStyle.Classic },
)

/** RK-08 */
@Serializable(with = MewRowItemCapSerializer::class)
internal enum class MewRowItemCap(override val id: String) : MewStableEnum {
    All("all"),
    /** 10 */
    Ten("10"),
    /** 20 */
    Twenty("20"),
    ;
}

internal object MewRowItemCapSerializer : MewLenientEnumSerializer<MewRowItemCap>(
    "MewRowItemCap", { MewRowItemCap.entries }, { MewRowItemCap.All },
)

/** RK-09 */
@Serializable(with = MewRowSpacingSerializer::class)
internal enum class MewRowSpacing(override val id: String) : MewStableEnum {
    Classic("classic"),
    Tight("tight"),
    Airy("airy"),
    ;
}

internal object MewRowSpacingSerializer : MewLenientEnumSerializer<MewRowSpacing>(
    "MewRowSpacing", { MewRowSpacing.entries }, { MewRowSpacing.Classic },
)

/** RK-02 per-row override; null = follow the global value. Entries for removed catalogs are ignored, not deleted. */
@Immutable
@Serializable
internal data class MewRowOverride(
    val style: MewRowStyle? = null,
    /** Numerals on this row (with RK-01 ChosenRows). */
    val topTen: Boolean? = null,
)

/** `studio.cards` — Home catalog cards (OPTION_MATRIX §7). */
@Immutable
@Serializable
internal data class MewCardsStudio(
    val style: MewCardStyle = MewCardStyle.Classic,
)

/** `studio.rows` — Home rows (OPTION_MATRIX §7). */
@Immutable
@Serializable
internal data class MewRowsStudio(
    val style: MewRowStyle = MewRowStyle.Classic,
    /** RK-01 */
    val topTen: MewTopTen = MewTopTen.Off,
    /** RK-02 keyed by HomeCatalogSection.key (never in upstream HomeCatalogRowPlacement) */
    val perRow: Map<String, MewRowOverride> = emptyMap(),
    /** RK-03 */
    val titleLines: MewCardTitleLines = MewCardTitleLines.One,
    /** RK-04 null = today's behaviour */
    val showYear: Boolean? = null,
    /** RK-05 */
    val showProgress: Boolean = false,
    /** RK-06 */
    val seeAllEndCard: Boolean = false,
    /** RK-07 */
    val headerStyle: MewRowHeaderStyle = MewRowHeaderStyle.Classic,
    /** RK-08 */
    val itemCap: MewRowItemCap = MewRowItemCap.All,
    /** RK-09 */
    val spacing: MewRowSpacing = MewRowSpacing.Classic,
    /** RK-10 (P2) */
    val applyToLibraryAndSearch: Boolean = false,
)

/** FB-00..04 Home quick button. */
@Serializable(with = MewQuickButtonStyleSerializer::class)
internal enum class MewQuickButtonStyle(override val id: String) : MewStableEnum {
    /** FB-00 */
    Off("off"),
    /** FB-01 */
    BackToTop("back_to_top"),
    /** FB-02 */
    ShufflePick("shuffle_pick"),
    /** FB-03 */
    SearchShortcut("search_shortcut"),
    /** FB-04 */
    EdgeTab("edge_tab"),
    ;
}

internal object MewQuickButtonStyleSerializer : MewLenientEnumSerializer<MewQuickButtonStyle>(
    "MewQuickButtonStyle", { MewQuickButtonStyle.entries }, { MewQuickButtonStyle.Off },
)

/** SL-01 */
@Serializable(with = MewSkeletonTintSerializer::class)
internal enum class MewSkeletonTint(override val id: String) : MewStableEnum {
    Classic("classic"),
    Tinted("tinted"),
    ;
}

internal object MewSkeletonTintSerializer : MewLenientEnumSerializer<MewSkeletonTint>(
    "MewSkeletonTint", { MewSkeletonTint.entries }, { MewSkeletonTint.Classic },
)

/** SL-03 */
@Serializable(with = MewEmptyHomeStyleSerializer::class)
internal enum class MewEmptyHomeStyle(override val id: String) : MewStableEnum {
    Classic("classic"),
    MewGuide("mew_guide"),
    ;
}

internal object MewEmptyHomeStyleSerializer : MewLenientEnumSerializer<MewEmptyHomeStyle>(
    "MewEmptyHomeStyle", { MewEmptyHomeStyle.entries }, { MewEmptyHomeStyle.Classic },
)

/** SL-04 */
@Serializable(with = MewOfflineStyleSerializer::class)
internal enum class MewOfflineStyle(override val id: String) : MewStableEnum {
    Classic("classic"),
    MewOfflineCard("mew_offline_card"),
    ;
}

internal object MewOfflineStyleSerializer : MewLenientEnumSerializer<MewOfflineStyle>(
    "MewOfflineStyle", { MewOfflineStyle.entries }, { MewOfflineStyle.Classic },
)

/** `studio.home` — FAB, loading & empty (OPTION_MATRIX §11). CW-01 stays the legacy ready-badge field. */
@Immutable
@Serializable
internal data class MewHomeExtrasStudio(
    /** FB */
    val quickButton: MewQuickButtonStyle = MewQuickButtonStyle.Off,
    /** SL-01 */
    val skeletonTint: MewSkeletonTint = MewSkeletonTint.Classic,
    /** SL-02 */
    val progressiveReveal: Boolean = false,
    /** SL-03 */
    val emptyState: MewEmptyHomeStyle = MewEmptyHomeStyle.Classic,
    /** SL-04 */
    val offlineState: MewOfflineStyle = MewOfflineStyle.Classic,
)
