package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model. Owner after the initial API write: foundation (DECISIONS D7).
// Every default must route to today's code path (D2); add entries with a stable id, never reuse one.

/** EF-01 */
@Serializable(with = MewVignetteSerializer::class)
internal enum class MewVignette(override val id: String) : MewStableEnum {
    Off("off"),
    Soft("soft"),
    Strong("strong"),
    ;
}

internal object MewVignetteSerializer : MewLenientEnumSerializer<MewVignette>(
    "MewVignette", { MewVignette.entries }, { MewVignette.Off },
)

/** EF-04 — Progressive blur needs API 31+, not Lite, intensity ≥ Standard; else Auto. */
@Serializable(with = MewTextScrimSerializer::class)
internal enum class MewTextScrim(override val id: String) : MewStableEnum {
    Auto("auto"),
    Always("always"),
    Off("off"),
    ProgressiveBlur("progressive_blur"),
    ;
}

internal object MewTextScrimSerializer : MewLenientEnumSerializer<MewTextScrim>(
    "MewTextScrim", { MewTextScrim.entries }, { MewTextScrim.Auto },
)

/** EF-06 */
@Serializable(with = MewAccentSourceSerializer::class)
internal enum class MewAccentSource(override val id: String) : MewStableEnum {
    Theme("theme"),
    Artwork("artwork"),
    ;
}

internal object MewAccentSourceSerializer : MewLenientEnumSerializer<MewAccentSource>(
    "MewAccentSource", { MewAccentSource.entries }, { MewAccentSource.Theme },
)

/** `studio.effects` — Effects (OPTION_MATRIX §12, EF-01…06; EF-07 = `motion.performance`). */
@Immutable
@Serializable
internal data class MewEffectsStudio(
    val vignette: MewVignette = MewVignette.Off,
    val filmGrain: Boolean = false,
    val ambientGlow: Boolean = false,
    val textScrim: MewTextScrim = MewTextScrim.Auto,
    val rowEdgeFade: Boolean = false,
    val accentSource: MewAccentSource = MewAccentSource.Theme,
)
