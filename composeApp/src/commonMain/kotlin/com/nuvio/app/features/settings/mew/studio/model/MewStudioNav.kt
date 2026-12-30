package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model. Owner after the initial API write: home (impl_home) (DECISIONS D7).
// Every default must route to today's code path (D2); add entries with a stable id, never reuse one.

/** Navigation picker value (NV-*). Placeholder. */
@Serializable(with = MewNavStyleSerializer::class)
internal enum class MewNavStyle(override val id: String) : MewStableEnum {
    Classic("classic"),
    ;
}

internal object MewNavStyleSerializer : MewLenientEnumSerializer<MewNavStyle>(
    "MewNavStyle", { MewNavStyle.entries }, { MewNavStyle.Classic },
)

/** `studio.nav` — bottom navigation (OPTION_MATRIX §8). */
@Immutable
@Serializable
internal data class MewNavStudio(
    val style: MewNavStyle = MewNavStyle.Classic,
)
