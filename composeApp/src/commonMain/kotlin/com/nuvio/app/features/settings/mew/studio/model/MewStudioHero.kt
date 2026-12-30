package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model. Owner after the initial API write: home (impl_home) (DECISIONS D7).
// Every default must route to today's code path (D2); add entries with a stable id, never reuse one.

/** Home hero picker value (HH-*). Placeholder: impl_home owns the full enum. */
@Serializable(with = MewHeroStyleSerializer::class)
internal enum class MewHeroStyle(override val id: String) : MewStableEnum {
    Classic("classic"),
    ;
}

internal object MewHeroStyleSerializer : MewLenientEnumSerializer<MewHeroStyle>(
    "MewHeroStyle", { MewHeroStyle.entries }, { MewHeroStyle.Classic },
)

/** `studio.hero` — Home hero (OPTION_MATRIX §2). Placeholder until impl_home fills knobs. */
@Immutable
@Serializable
internal data class MewHeroStudio(
    val style: MewHeroStyle = MewHeroStyle.Classic,
)
