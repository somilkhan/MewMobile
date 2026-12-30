package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model. Owner after the initial API write: foundation (DECISIONS D7).
// Every default must route to today's code path (D2); add entries with a stable id, never reuse one.

/** `studio.comfort` — Comfort & accessibility (OPTION_MATRIX §12, CF-01…07). Applied first by the resolver. */
@Immutable
@Serializable
internal data class MewComfortStudio(
    val noAutoplayPreviews: Boolean = false,
    val previewsStartMuted: Boolean = false,
    val reduceTransparency: Boolean = false,
    val biggerTouchTargets: Boolean = false,
    val highContrastText: Boolean = false,
    /** CF-06: off still honours Android "Remove animations" (animator scale 0). */
    val followDeviceMotion: Boolean = true,
    val holdToConfirm: Boolean = false,
)
