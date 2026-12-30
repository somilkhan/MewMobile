package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model (OPTION_MATRIX names win). Owner after the initial API write: details (impl_details) (DECISIONS D7).
// Persisted ids are stable: never persist `.name`, never reuse or reorder an id; add new entries at the end.
// Every default routes to today's code path (D2).

/** Player status overlay (PL-00..05), shown while controls are hidden. Off = today: the legacy playerStatusOverlayEnabled toggle decides (legacy on -> Corner clock). */
@Serializable(with = MewStatusOverlayStyleSerializer::class)
internal enum class MewStatusOverlayStyle(override val id: String) : MewStableEnum {
    /** PL-00 */
    Off("off"),
    /** PL-01 */
    CornerClock("corner_clock"),
    /** PL-02 */
    InfoPill("info_pill"),
    /** PL-03 */
    TopStrip("top_strip"),
    /** PL-04 */
    MinimalDotClock("minimal_dot_clock"),
    /** PL-05 */
    ProgressHairline("progress_hairline"),
    ;
}

internal object MewStatusOverlayStyleSerializer : MewLenientEnumSerializer<MewStatusOverlayStyle>(
    "MewStatusOverlayStyle", { MewStatusOverlayStyle.entries }, { MewStatusOverlayStyle.Off },
)

/** Seek feedback (SF-00..04). */
@Serializable(with = MewSeekFeedbackStyleSerializer::class)
internal enum class MewSeekFeedbackStyle(override val id: String) : MewStableEnum {
    /** SF-00 */
    Classic("classic"),
    /** SF-01 (+30 s accumulate) */
    SideArcs("side_arcs"),
    /** SF-02 */
    CentrePill("centre_pill"),
    /** SF-03 Ripple from tap */
    Ripple("ripple"),
    /** SF-04 */
    MinimalText("minimal_text"),
    ;
}

internal object MewSeekFeedbackStyleSerializer : MewLenientEnumSerializer<MewSeekFeedbackStyle>(
    "MewSeekFeedbackStyle", { MewSeekFeedbackStyle.entries }, { MewSeekFeedbackStyle.Classic },
)

/** PK-01 */
@Serializable(with = MewOverlayPositionSerializer::class)
internal enum class MewOverlayPosition(override val id: String) : MewStableEnum {
    TopEnd("top_end"),
    TopStart("top_start"),
    BottomEnd("bottom_end"),
    ;
}

internal object MewOverlayPositionSerializer : MewLenientEnumSerializer<MewOverlayPosition>(
    "MewOverlayPosition", { MewOverlayPosition.entries }, { MewOverlayPosition.TopEnd },
)

/** PK-02 */
@Serializable(with = MewOverlayOpacitySerializer::class)
internal enum class MewOverlayOpacity(override val id: String) : MewStableEnum {
    /** 70 % */
    P70("70"),
    /** 50 % */
    P50("50"),
    /** 90 % */
    P90("90"),
    ;
}

internal object MewOverlayOpacitySerializer : MewLenientEnumSerializer<MewOverlayOpacity>(
    "MewOverlayOpacity", { MewOverlayOpacity.entries }, { MewOverlayOpacity.P70 },
)

/** PK-04 24-hour clock */
@Serializable(with = MewClockFormatSerializer::class)
internal enum class MewClockFormat(override val id: String) : MewStableEnum {
    System("system"),
    /** 24-hour */
    On("on"),
    /** 12-hour */
    Off("off"),
    ;
}

internal object MewClockFormatSerializer : MewLenientEnumSerializer<MewClockFormat>(
    "MewClockFormat", { MewClockFormat.entries }, { MewClockFormat.System },
)

/** PK-05 */
@Serializable(with = MewSeekBarThicknessSerializer::class)
internal enum class MewSeekBarThickness(override val id: String) : MewStableEnum {
    Classic("classic"),
    Thin("thin"),
    Thick("thick"),
    ;
}

internal object MewSeekBarThicknessSerializer : MewLenientEnumSerializer<MewSeekBarThickness>(
    "MewSeekBarThickness", { MewSeekBarThickness.entries }, { MewSeekBarThickness.Classic },
)

/** `studio.playerLook` — player overlays (OPTION_MATRIX §10). */
@Immutable
@Serializable
internal data class MewPlayerLookStudio(
    val statusOverlay: MewStatusOverlayStyle = MewStatusOverlayStyle.Off,
    val seekFeedback: MewSeekFeedbackStyle = MewSeekFeedbackStyle.Classic,
    /** PK-01 */
    val overlayPosition: MewOverlayPosition = MewOverlayPosition.TopEnd,
    /** PK-02 */
    val overlayOpacity: MewOverlayOpacity = MewOverlayOpacity.P70,
    /** PK-03 */
    val showBattery: Boolean = true,
    /** PK-04 */
    val clockFormat: MewClockFormat = MewClockFormat.System,
    /** PK-05 */
    val seekBarThickness: MewSeekBarThickness = MewSeekBarThickness.Classic,
)
