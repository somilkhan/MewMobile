package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model. Owner after the initial API write: home (impl_home) (DECISIONS D7).
// Every default must route to today's code path (D2); add entries with a stable id, never reuse one.

/** Home card picker value (HC-*). Placeholder. */
@Serializable(with = MewCardStyleSerializer::class)
internal enum class MewCardStyle(override val id: String) : MewStableEnum {
    Classic("classic"),
    ;
}

internal object MewCardStyleSerializer : MewLenientEnumSerializer<MewCardStyle>(
    "MewCardStyle", { MewCardStyle.entries }, { MewCardStyle.Classic },
)

/** Home row picker value (HR-*). Placeholder. */
@Serializable(with = MewRowStyleSerializer::class)
internal enum class MewRowStyle(override val id: String) : MewStableEnum {
    Classic("classic"),
    ;
}

internal object MewRowStyleSerializer : MewLenientEnumSerializer<MewRowStyle>(
    "MewRowStyle", { MewRowStyle.entries }, { MewRowStyle.Classic },
)

/** `studio.cards` — Home catalog cards (OPTION_MATRIX §7). */
@Immutable
@Serializable
internal data class MewCardsStudio(
    val style: MewCardStyle = MewCardStyle.Classic,
)

/** `studio.rows` — Home catalog rows (OPTION_MATRIX §7). */
@Immutable
@Serializable
internal data class MewRowsStudio(
    val style: MewRowStyle = MewRowStyle.Classic,
)

/** `studio.home` — Home extras: quick button, loading/empty states (OPTION_MATRIX §11). */
@Immutable
@Serializable
internal data class MewHomeExtrasStudio(
    val placeholder: Boolean = false,
)
