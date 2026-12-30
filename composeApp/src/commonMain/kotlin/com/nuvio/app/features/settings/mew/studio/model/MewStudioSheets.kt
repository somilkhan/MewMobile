package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable

// Mew Studio section model (OPTION_MATRIX names win). Owner after the initial API write: details (impl_details) (DECISIONS D7).
// Persisted ids are stable: never persist `.name`, never reuse or reorder an id; add new entries at the end.
// Every default routes to today's code path (D2).

/** Sheet style (SH-00..05). */
@Serializable(with = MewSheetStyleSerializer::class)
internal enum class MewSheetStyle(override val id: String) : MewStableEnum {
    /** SH-00 */
    Classic("classic"),
    /** SH-01 */
    FloatingCard("floating_card"),
    /** SH-02 (<=5 actions, no text fields, lists <=6) */
    CentredDialog("centred_dialog"),
    /** SH-03 tablet; phone -> Classic */
    SidePanel("side_panel"),
    /** SH-04 */
    CompactList("compact_list"),
    /** SH-05 Full-height large title */
    FullHeight("full_height"),
    ;
}

internal object MewSheetStyleSerializer : MewLenientEnumSerializer<MewSheetStyle>(
    "MewSheetStyle", { MewSheetStyle.entries }, { MewSheetStyle.Classic },
)

/** Poster quick menu (QM-00..04). */
@Serializable(with = MewQuickMenuStyleSerializer::class)
internal enum class MewQuickMenuStyle(override val id: String) : MewStableEnum {
    /** QM-00 */
    Classic("classic"),
    /** QM-01 */
    ContextMenu("context_menu"),
    /** QM-02 */
    ActionGrid("action_grid"),
    /** QM-03 */
    InlineBar("inline_bar"),
    /** QM-04 (always with tappable buttons) */
    Radial("radial"),
    ;
}

internal object MewQuickMenuStyleSerializer : MewLenientEnumSerializer<MewQuickMenuStyle>(
    "MewQuickMenuStyle", { MewQuickMenuStyle.entries }, { MewQuickMenuStyle.Classic },
)

/** SK-01 */
@Serializable(with = MewScrimStrengthSerializer::class)
internal enum class MewScrimStrength(override val id: String) : MewStableEnum {
    Classic("classic"),
    Light("light"),
    Strong("strong"),
    ;
}

internal object MewScrimStrengthSerializer : MewLenientEnumSerializer<MewScrimStrength>(
    "MewScrimStrength", { MewScrimStrength.entries }, { MewScrimStrength.Classic },
)

/** SK-04 tablet max width */
@Serializable(with = MewSheetMaxWidthSerializer::class)
internal enum class MewSheetMaxWidth(override val id: String) : MewStableEnum {
    Classic("classic"),
    /** 480 dp */
    Dp480("480"),
    /** 640 dp */
    Dp640("640"),
    ;
}

internal object MewSheetMaxWidthSerializer : MewLenientEnumSerializer<MewSheetMaxWidth>(
    "MewSheetMaxWidth", { MewSheetMaxWidth.entries }, { MewSheetMaxWidth.Classic },
)

/** `studio.sheets` — sheets & menus (OPTION_MATRIX §9). Animation = motion.sheetPresentation (M6). */
@Immutable
@Serializable
internal data class MewSheetsStudio(
    val style: MewSheetStyle = MewSheetStyle.Classic,
    val quickMenu: MewQuickMenuStyle = MewQuickMenuStyle.Classic,
    /** SK-01 */
    val scrim: MewScrimStrength = MewScrimStrength.Classic,
    /** SK-02 */
    val dragHandle: Boolean = true,
    /** SK-03 */
    val dismissOnScrimTap: Boolean = true,
    /** SK-04 */
    val tabletMaxWidth: MewSheetMaxWidth = MewSheetMaxWidth.Classic,
    /** SK-05 */
    val quickMenuPosterHeader: Boolean = true,
)
