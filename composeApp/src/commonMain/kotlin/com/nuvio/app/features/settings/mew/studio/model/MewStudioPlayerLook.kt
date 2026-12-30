package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model. Owner after the initial API write: details (impl_details) (DECISIONS D7).
// Every default must route to today's code path (D2); add entries with a stable id, never reuse one.

/** `studio.playerLook` — player overlays (OPTION_MATRIX §10). Placeholder. */
@Immutable
@Serializable
internal data class MewPlayerLookStudio(
    val placeholder: Boolean = false,
)
