package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model. Owner after the initial API write: details (impl_details) (DECISIONS D7).
// Every default must route to today's code path (D2); add entries with a stable id, never reuse one.

/**
 * `studio.details` (hero, cinematic layout, body) and `studio.meta` (OPTION_MATRIX §3–§6).
 * Placeholders: impl_details owns the enums (features/details/mew/MewDetailsLook.kt) and the knobs.
 */
@Immutable
@Serializable
internal data class MewDetailsStudio(
    val placeholder: Boolean = false,
)

@Immutable
@Serializable
internal data class MewMetaStudio(
    val placeholder: Boolean = false,
)
