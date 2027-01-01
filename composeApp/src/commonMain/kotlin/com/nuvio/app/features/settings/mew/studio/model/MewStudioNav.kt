package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model (OPTION_MATRIX names win). Owner after the initial API write: home (impl_home) (DECISIONS D7).
// Persisted ids are stable: never persist `.name`, never reuse or reorder an id; add new entries at the end.
// Every default routes to today's code path (D2).

/** Navigation picker (NV-00..05). NV-06 Context stack is a spike: no id until it ships. */
@Serializable(with = MewNavStyleSerializer::class)
internal enum class MewNavStyle(override val id: String) : MewStableEnum {
    /** NV-00 follow Navigation Bar settings */
    Classic("classic"),
    /** NV-01 */
    SplitSearch("split_search"),
    /** NV-02 v2: compact icon-only dock that hugs its icons */
    IconDock("icon_dock"),
    /** NV-03 v2 "Docked bar" (removed in review cycle 1: renders as [ExpandingLabel]; kept for stored values) */
    MinimalUnderline("minimal_underline"),
    /** NV-04 */
    Orb("orb"),
    /** NV-05 (v2: merged into [SplitSearch]; kept for stored values) */
    ProfileEnd("profile_end"),
    /** NV-06 Expanding label: icon-only pill whose selected tab grows into an icon + label capsule */
    ExpandingLabel("expanding_label"),
    /** NV-07 Side rail: vertical floating rail at the bottom corner */
    SideRail("side_rail"),
    ;
}

/** v2: trivially-different nav styles render as their canonical sibling. */
internal fun MewNavStyle.canonical(): MewNavStyle = when (this) {
    MewNavStyle.ProfileEnd -> MewNavStyle.SplitSearch
    // Premium surfaces (2027-01): Icon dock was Expanding label without the label; Side rail and Orb
    // hid the tabs behind extra taps on phones. Their stored ids render as the closest kept style.
    MewNavStyle.IconDock -> MewNavStyle.ExpandingLabel
    MewNavStyle.SideRail, MewNavStyle.Orb -> MewNavStyle.SplitSearch
    // Design review cycle 1: the Docked bar / Minimal underline is removed; it renders as Expanding label.
    MewNavStyle.MinimalUnderline -> MewNavStyle.ExpandingLabel
    else -> this
}

internal object MewNavStyleSerializer : MewLenientEnumSerializer<MewNavStyle>(
    "MewNavStyle", { MewNavStyle.entries }, { MewNavStyle.Classic },
)

/** NK-01 (NV-01) */
@Serializable(with = MewNavSearchSideSerializer::class)
internal enum class MewNavSearchSide(override val id: String) : MewStableEnum {
    End("end"),
    Start("start"),
    ;
}

internal object MewNavSearchSideSerializer : MewLenientEnumSerializer<MewNavSearchSide>(
    "MewNavSearchSide", { MewNavSearchSide.entries }, { MewNavSearchSide.End },
)

/** NK-02 */
@Serializable(with = MewNavBadgeSerializer::class)
internal enum class MewNavBadge(override val id: String) : MewStableEnum {
    Dot("dot"),
    Count("count"),
    ;
}

internal object MewNavBadgeSerializer : MewLenientEnumSerializer<MewNavBadge>(
    "MewNavBadge", { MewNavBadge.entries }, { MewNavBadge.Dot },
)

/** `studio.nav` — Navigation (OPTION_MATRIX §8). */
@Immutable
@Serializable
internal data class MewNavStudio(
    val style: MewNavStyle = MewNavStyle.Classic,
    /** NK-01 */
    val searchSide: MewNavSearchSide = MewNavSearchSide.End,
    /** NK-02 */
    val badge: MewNavBadge = MewNavBadge.Dot,
    /** NK-03 (M11 Off silences) */
    val tabHaptics: Boolean = true,
)
