package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model (OPTION_MATRIX names win). Owner after the initial API write: details (impl_details) (DECISIONS D7).
// Persisted ids are stable: never persist `.name`, never reuse or reorder an id; add new entries at the end.
// Every default routes to today's code path (D2).

/** SR-01 */
@Serializable(with = MewSearchBarPlacementSerializer::class)
internal enum class MewSearchBarPlacement(override val id: String) : MewStableEnum {
    Top("top"),
    /** Bottom reachable (imePadding) */
    Bottom("bottom"),
    FloatingPill("floating_pill"),
    ;
}

internal object MewSearchBarPlacementSerializer : MewLenientEnumSerializer<MewSearchBarPlacement>(
    "MewSearchBarPlacement", { MewSearchBarPlacement.entries }, { MewSearchBarPlacement.Top },
)

/** SR-02 */
@Serializable(with = MewSearchResultsLayoutSerializer::class)
internal enum class MewSearchResultsLayout(override val id: String) : MewStableEnum {
    Grid("grid"),
    ListWithMeta("list_with_meta"),
    Mixed("mixed"),
    ;
}

internal object MewSearchResultsLayoutSerializer : MewLenientEnumSerializer<MewSearchResultsLayout>(
    "MewSearchResultsLayout", { MewSearchResultsLayout.entries }, { MewSearchResultsLayout.Grid },
)

/** SR-03 */
@Serializable(with = MewRecentSearchesStyleSerializer::class)
internal enum class MewRecentSearchesStyle(override val id: String) : MewStableEnum {
    List("list"),
    Chips("chips"),
    ;
}

internal object MewRecentSearchesStyleSerializer : MewLenientEnumSerializer<MewRecentSearchesStyle>(
    "MewRecentSearchesStyle", { MewRecentSearchesStyle.entries }, { MewRecentSearchesStyle.List },
)

/** SR-04 */
@Serializable(with = MewSearchEmptyStateSerializer::class)
internal enum class MewSearchEmptyState(override val id: String) : MewStableEnum {
    Discover("discover"),
    RecentsOnly("recents_only"),
    ;
}

internal object MewSearchEmptyStateSerializer : MewLenientEnumSerializer<MewSearchEmptyState>(
    "MewSearchEmptyState", { MewSearchEmptyState.entries }, { MewSearchEmptyState.Discover },
)

/** `studio.search` — Search (OPTION_MATRIX §13). */
@Immutable
@Serializable
internal data class MewSearchStudio(
    /** SR-00 bug fix, on by default (root ruling 3:18 exception to D2); off = today's ordering */
    val stableOrder: Boolean = true,
    /** SR-01 */
    val barPlacement: MewSearchBarPlacement = MewSearchBarPlacement.Top,
    /** SR-02 */
    val resultsLayout: MewSearchResultsLayout = MewSearchResultsLayout.Grid,
    /** SR-03 */
    val recents: MewRecentSearchesStyle = MewRecentSearchesStyle.List,
    /** SR-04 */
    val emptyState: MewSearchEmptyState = MewSearchEmptyState.Discover,
)
