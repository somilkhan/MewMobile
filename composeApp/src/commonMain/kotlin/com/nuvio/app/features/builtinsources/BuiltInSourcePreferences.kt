package com.nuvio.app.features.builtinsources

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * What the user chose for built-in sources. Only explicit choices are stored, so a source
 * added in a later app version gets its own default and lands at the end of the list
 * instead of reordering what the user already arranged.
 */
internal data class BuiltInSourcePreferences(
    /** Master switch for all built-in sources. */
    val enabled: Boolean = true,
    /** Source ids in the order the user arranged them. May contain ids that no longer exist. */
    val order: List<String> = emptyList(),
    /** Per-source choices the user made; sources missing here use their default. */
    val toggles: Map<String, Boolean> = emptyMap(),
) {
    fun isSourceEnabled(source: BuiltInSource): Boolean = toggles[source.id] ?: source.enabledByDefault

    /** [sources] in the user's order: saved ids first, then new ones in registry order. */
    fun <T : BuiltInSource> ordered(sources: List<T>): List<T> {
        val byId = sources.associateBy { it.id }
        val saved = order.distinct().mapNotNull { byId[it] }
        val savedIds = saved.mapTo(mutableSetOf()) { it.id }
        return saved + sources.filter { it.id !in savedIds }
    }

    fun withSourceEnabled(sourceId: String, enabled: Boolean): BuiltInSourcePreferences =
        copy(toggles = toggles + (sourceId to enabled))

    /** Moves [sourceId] by [delta] places (negative is up). Out-of-range moves do nothing. */
    fun moved(sources: List<BuiltInSource>, sourceId: String, delta: Int): BuiltInSourcePreferences {
        val ids = ordered(sources).map { it.id }.toMutableList()
        val from = ids.indexOf(sourceId)
        if (from < 0) return this
        val to = from + delta
        if (to !in ids.indices) return this
        ids.removeAt(from)
        ids.add(to, sourceId)
        // Ids of sources removed from the app are kept at the end so a downgrade keeps them.
        val removed = order.filter { it !in ids }
        return copy(order = ids + removed)
    }

    fun encode(): String = JsonObject(
        mapOf(
            "version" to JsonPrimitive(1),
            "enabled" to JsonPrimitive(enabled),
            "order" to JsonArray(order.map(::JsonPrimitive)),
            "toggles" to JsonObject(toggles.mapValues { JsonPrimitive(it.value) }),
        ),
    ).toString()

    companion object {
        /** Reads a saved payload; anything unreadable falls back to defaults rather than failing. */
        fun decode(payload: String?): BuiltInSourcePreferences {
            if (payload.isNullOrBlank()) return BuiltInSourcePreferences()
            val root = runCatching { Json.parseToJsonElement(payload).jsonObject }.getOrNull()
                ?: return BuiltInSourcePreferences()
            val enabled = runCatching { root["enabled"]?.jsonPrimitive?.booleanOrNull }.getOrNull() ?: true
            val order = runCatching {
                root["order"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull?.takeIf(String::isNotBlank) }
            }.getOrNull().orEmpty()
            val toggles = runCatching {
                root["toggles"]?.jsonObject?.mapNotNull { (id, value) ->
                    value.jsonPrimitive.booleanOrNull?.let { id to it }
                }?.toMap()
            }.getOrNull().orEmpty()
            return BuiltInSourcePreferences(enabled = enabled, order = order, toggles = toggles)
        }
    }
}
