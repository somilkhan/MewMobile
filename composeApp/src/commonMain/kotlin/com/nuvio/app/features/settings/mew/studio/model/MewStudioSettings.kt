package com.nuvio.app.features.settings

import androidx.compose.runtime.Immutable
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/**
 * Root of the Mew Studio blob (`mew_studio_payload`, DECISIONS D1). Separate from the legacy
 * `enhanced_settings_payload`; every section decodes independently so one bad section never resets the rest.
 * `MewStudioSettings()` == today's app (D2).
 */
@Immutable
@Serializable
internal data class MewStudioSettings(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val hero: MewHeroStudio = MewHeroStudio(),
    val cards: MewCardsStudio = MewCardsStudio(),
    val rows: MewRowsStudio = MewRowsStudio(),
    val home: MewHomeExtrasStudio = MewHomeExtrasStudio(),
    val nav: MewNavStudio = MewNavStudio(),
    val details: MewDetailsStudio = MewDetailsStudio(),
    val meta: MewMetaStudio = MewMetaStudio(),
    val sheets: MewSheetsStudio = MewSheetsStudio(),
    val playerLook: MewPlayerLookStudio = MewPlayerLookStudio(),
    val search: MewSearchStudio = MewSearchStudio(),
    val type: MewTypeStudio = MewTypeStudio(),
    val effects: MewEffectsStudio = MewEffectsStudio(),
    val comfort: MewComfortStudio = MewComfortStudio(),
    val motion: MewMotionPrefs = MewMotionPrefs(),
    val ui: MewStudioUiPrefs = MewStudioUiPrefs(),
    val presets: List<MewStudioSavedLook> = emptyList(),
    val snapshots: List<MewStudioSavedLook> = emptyList(),
) {
    /** True when every look section equals its default (ui prefs, presets and snapshots ignored). */
    val isDefaultLook: Boolean
        get() = copy(schemaVersion = CURRENT_SCHEMA_VERSION) == withoutLook()

    /** Same non-look state (ui, presets, snapshots) with every look section reset to default. */
    fun withoutLook(): MewStudioSettings = MewStudioSettings(ui = ui, presets = presets, snapshots = snapshots)

    companion object {
        const val CURRENT_SCHEMA_VERSION: Int = 1
        const val MAX_PRESETS: Int = 12
        const val MAX_SNAPSHOTS: Int = 3

        /** Blob keys that make up a "look" (presets, snapshots, share codes, per-page reset). */
        val LookKeys: List<String> = listOf(
            "hero", "cards", "rows", "home", "nav", "details", "meta", "sheets", "playerLook",
            "search", "type", "effects", "comfort", "motion",
        )
    }
}

/** Encode/decode for the Studio blob. Lenient per section (D1, OPTION_MATRIX G-02). */
internal object MewStudioCodec {
    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = false
    }

    /** Encoder that keeps defaults (used where a full, self-describing object is wanted). */
    private val fullJson: Json = Json(json) { encodeDefaults = true }

    fun encode(settings: MewStudioSettings): String = json.encodeToString(MewStudioSettings.serializer(), settings)

    fun encodeToObject(settings: MewStudioSettings): JsonObject =
        json.encodeToJsonElement(MewStudioSettings.serializer(), settings).jsonObject

    /** Look sections only, defaults omitted; used by presets, snapshots and share codes. */
    fun encodeLook(settings: MewStudioSettings): JsonObject {
        val all = encodeToObject(settings)
        return JsonObject(all.filterKeys { it in MewStudioSettings.LookKeys })
    }

    fun decode(payload: String?): MewStudioSettings {
        if (payload.isNullOrBlank()) return MewStudioSettings()
        val root = runCatching { json.parseToJsonElement(payload) as? JsonObject }.getOrNull()
            ?: return MewStudioSettings()
        return decodeObject(root)
    }

    fun decodeObject(raw: JsonObject): MewStudioSettings {
        val root = migrate(raw)
        val defaults = MewStudioSettings()
        return MewStudioSettings(
            schemaVersion = MewStudioSettings.CURRENT_SCHEMA_VERSION,
            hero = section(root, "hero", MewHeroStudio.serializer(), defaults.hero),
            cards = section(root, "cards", MewCardsStudio.serializer(), defaults.cards),
            rows = section(root, "rows", MewRowsStudio.serializer(), defaults.rows),
            home = section(root, "home", MewHomeExtrasStudio.serializer(), defaults.home),
            nav = section(root, "nav", MewNavStudio.serializer(), defaults.nav),
            details = section(root, "details", MewDetailsStudio.serializer(), defaults.details),
            meta = section(root, "meta", MewMetaStudio.serializer(), defaults.meta),
            sheets = section(root, "sheets", MewSheetsStudio.serializer(), defaults.sheets),
            playerLook = section(root, "playerLook", MewPlayerLookStudio.serializer(), defaults.playerLook),
            search = section(root, "search", MewSearchStudio.serializer(), defaults.search),
            type = section(root, "type", MewTypeStudio.serializer(), defaults.type),
            effects = section(root, "effects", MewEffectsStudio.serializer(), defaults.effects),
            comfort = section(root, "comfort", MewComfortStudio.serializer(), defaults.comfort),
            motion = section(root, "motion", MewMotionPrefs.serializer(), defaults.motion),
            ui = section(root, "ui", MewStudioUiPrefs.serializer(), defaults.ui),
            presets = savedLooks(root["presets"], MewStudioSettings.MAX_PRESETS),
            snapshots = savedLooks(root["snapshots"], MewStudioSettings.MAX_SNAPSHOTS),
        )
    }

    /**
     * Applies the look sections in [look] over [base] (sections absent from [look] reset to default, so a
     * preset is a complete look). ui / presets / snapshots of [base] are kept.
     */
    fun applyLook(base: MewStudioSettings, look: JsonObject): MewStudioSettings {
        val decoded = decodeObject(JsonObject(look.filterKeys { it in MewStudioSettings.LookKeys }))
        return decoded.copy(ui = base.ui, presets = base.presets, snapshots = base.snapshots)
    }

    fun schemaVersionOf(raw: JsonObject): Int =
        (raw["schemaVersion"] as? JsonPrimitive)?.intOrNull ?: MewStudioSettings.CURRENT_SCHEMA_VERSION

    /** Forward migrations (v1 has none). Older payloads with missing sections simply get defaults. */
    private fun migrate(raw: JsonObject): JsonObject = raw

    private fun <T> section(root: JsonObject, key: String, serializer: KSerializer<T>, fallback: T): T {
        val element: JsonElement = root[key] ?: return fallback
        if (element !is JsonObject) return fallback
        return runCatching { json.decodeFromJsonElement(serializer, element) }.getOrDefault(fallback)
    }

    private fun savedLooks(element: JsonElement?, max: Int): List<MewStudioSavedLook> {
        val array = element as? JsonArray ?: return emptyList()
        return array.mapNotNull { item ->
            runCatching { json.decodeFromJsonElement(MewStudioSavedLook.serializer(), item) }.getOrNull()
        }.distinctBy { it.id }.take(max)
    }

    /** Full object with defaults (diagnostics / tests). */
    fun encodeFull(settings: MewStudioSettings): String =
        fullJson.encodeToString(MewStudioSettings.serializer(), settings)
}
