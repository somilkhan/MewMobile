package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model. Owner after the initial API write: foundation (DECISIONS D7).
// Every default must route to today's code path (D2); add entries with a stable id, never reuse one.

/** TY-02 — spacing of Mew rows/sections only. */
@Serializable(with = MewDensitySerializer::class)
internal enum class MewDensity(override val id: String) : MewStableEnum {
    Comfortable("comfortable"),
    Compact("compact"),
    Spacious("spacious"),
    ;
}

internal object MewDensitySerializer : MewLenientEnumSerializer<MewDensity>(
    "MewDensity", { MewDensity.entries }, { MewDensity.Comfortable },
)

/** TY-03 — display face for Mew heroes, eyebrows and numerals (never body text). */
@Serializable(with = MewDisplayFaceSerializer::class)
internal enum class MewDisplayFace(override val id: String) : MewStableEnum {
    Classic("classic"),
    CondensedCaps("condensed_caps"),
    LightLarge("light_large"),
    SerifDisplay("serif_display"),
    ;
}

internal object MewDisplayFaceSerializer : MewLenientEnumSerializer<MewDisplayFace>(
    "MewDisplayFace", { MewDisplayFace.entries }, { MewDisplayFace.Classic },
)

/** TY-04 */
@Serializable(with = MewHeaderCaseSerializer::class)
internal enum class MewHeaderCase(override val id: String) : MewStableEnum {
    AsIs("as_is"),
    SmallCaps("small_caps"),
    ;
}

internal object MewHeaderCaseSerializer : MewLenientEnumSerializer<MewHeaderCase>(
    "MewHeaderCase", { MewHeaderCase.entries }, { MewHeaderCase.AsIs },
)

/** TY-06 */
@Serializable(with = MewOverviewLinesSerializer::class)
internal enum class MewOverviewLines(override val id: String) : MewStableEnum {
    Three("3"),
    Four("4"),
    Five("5"),
    ;
}

internal object MewOverviewLinesSerializer : MewLenientEnumSerializer<MewOverviewLines>(
    "MewOverviewLines", { MewOverviewLines.entries }, { MewOverviewLines.Three },
)

/** `studio.type` — Typography & density (OPTION_MATRIX §12, TY-01…06). */
@Immutable
@Serializable
internal data class MewTypeStudio(
    /** TY-01: off = today's forced fontScale 1; on = honour the system size, capped at 1.3×. */
    val respectSystemTextSize: Boolean = false,
    val density: MewDensity = MewDensity.Comfortable,
    val displayFace: MewDisplayFace = MewDisplayFace.Classic,
    val headerCase: MewHeaderCase = MewHeaderCase.AsIs,
    /** TY-05 */
    val tabularNumerals: Boolean = false,
    val overviewLines: MewOverviewLines = MewOverviewLines.Three,
)

internal val MewOverviewLines.count: Int
    get() = when (this) {
        MewOverviewLines.Three -> 3
        MewOverviewLines.Four -> 4
        MewOverviewLines.Five -> 5
    }
