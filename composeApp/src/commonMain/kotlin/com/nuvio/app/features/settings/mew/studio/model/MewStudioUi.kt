package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import com.nuvio.app.core.ui.MewLenientEnumSerializer
import com.nuvio.app.core.ui.MewStableEnum
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

// Mew Studio section model. Owner: foundation (DECISIONS D7).

/** Pinned live preview size on Studio pages (IA §4.2). */
@Serializable(with = MewPreviewSizeSerializer::class)
internal enum class MewPreviewSize(override val id: String) : MewStableEnum {
    Compact("compact"),
    Large("large"),
    Collapsed("collapsed"),
    ;
}

internal object MewPreviewSizeSerializer : MewLenientEnumSerializer<MewPreviewSize>(
    "MewPreviewSize", { MewPreviewSize.entries }, { MewPreviewSize.Compact },
)

/** `studio.ui` — Studio page preferences; not part of a look (presets / share codes never carry it). */
@Immutable
@Serializable
internal data class MewStudioUiPrefs(
    val previewSize: MewPreviewSize = MewPreviewSize.Compact,
    /** Beginner/Advanced: show knobs marked advanced on every page. */
    val showAdvanced: Boolean = false,
    /** Picker shown as a radio list instead of the carousel (also auto when TalkBack is on). */
    val pickerAsList: Boolean = false,
    /** Hub "Your look" card dismissed the first-run hint. */
    val hubHintSeen: Boolean = false,
    /** One-shot settings migrations already applied (see MewStudioMigrations). 0 = none. */
    val migrationLevel: Int = 0,
)

/**
 * A saved look (user preset or snapshot). [look] holds the encoded look sections exactly as they appear in
 * the Studio blob (keys from [MewStudioSettings.LookKeys]) so it decodes with the same lenient rules and keeps
 * fields a newer app version added. [legacy] holds look-related legacy fields (IA §7.3) when captured.
 */
@Immutable
@Serializable
internal data class MewStudioSavedLook(
    val id: String,
    val name: String,
    val createdAtMillis: Long = 0L,
    val look: JsonObject = JsonObject(emptyMap()),
    val legacy: MewLegacyLook? = null,
)

/** Legacy (StoredNuvioEnhancedSettings) fields that are part of a look; null = leave untouched. */
@Immutable
@Serializable
internal data class MewLegacyLook(
    val originalBanner: Boolean? = null,
    val posterArtHero: Boolean? = null,
    val showcaseHero: Boolean? = null,
    val heroDisplayMode: String? = null,
    val cinematicDetailHeader: Boolean? = null,
)
