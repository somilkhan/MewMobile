package com.nuvio.app.features.sources

// Mew: Sources Hub "Add a source link". The user pastes one link and Mew works out
// whether it is a Stremio add-on, a JS plugin repo or a CloudStream repo, then hands it
// to the matching page's own add flow. Each repository keeps its own normalising,
// duplicate checks and auto-update behaviour; this file only decides where a link goes.

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

internal enum class SourceLinkKind {
    Addon,
    PluginRepository,
    CloudStreamRepository,
}

private val cloudStreamLinkPrefix = Regex("""^(?:cloudstreamrepo://|https?://cs\.repo/)""", RegexOption.IGNORE_CASE)

/** A kind that the link's scheme alone proves, or null when the content must be read. */
internal fun classifySourceLinkByScheme(raw: String): SourceLinkKind? {
    val value = raw.trim()
    return when {
        value.startsWith("stremio://", ignoreCase = true) -> SourceLinkKind.Addon
        cloudStreamLinkPrefix.containsMatchIn(value) -> SourceLinkKind.CloudStreamRepository
        else -> null
    }
}

/**
 * HTTPS links worth reading to classify [raw], most likely first. Bare hosts get
 * `https://`; links that do not already name a `.json` file also get a
 * `/manifest.json` candidate, because add-on links are often pasted without it.
 * Returns an empty list for anything that is not a web link.
 */
internal fun sourceLinkCandidateUrls(raw: String): List<String> {
    var value = raw.trim().substringBefore('#')
    if (value.isEmpty() || value.any(Char::isWhitespace)) return emptyList()
    value = when {
        value.startsWith("https://", ignoreCase = true) || value.startsWith("http://", ignoreCase = true) -> value
        "://" in value -> return emptyList()
        else -> "https://$value"
    }
    val host = value.substringAfter("://").substringBefore('/').substringBefore('?')
    if (host.isBlank()) return emptyList()
    val path = value.substringBefore('?').trimEnd('/')
    val query = value.substringAfter('?', "")
    val withQuery: (String) -> String = { if (query.isEmpty()) it else "$it?$query" }
    val direct = withQuery(path)
    if (path.lowercase().endsWith(".json")) return listOf(direct)
    return listOf(direct, withQuery("$path/manifest.json"))
}

/**
 * Classifies a fetched JSON document:
 * - `pluginLists` -> CloudStream repository
 * - `scrapers` / `providers` array -> JS plugin repository
 * - `id` plus `resources` -> Stremio add-on manifest
 */
internal fun classifySourcePayload(payload: String): SourceLinkKind? {
    val root = runCatching { Json.parseToJsonElement(payload.trim()).jsonObject }.getOrNull() ?: return null
    return when {
        root["pluginLists"] is JsonArray -> SourceLinkKind.CloudStreamRepository
        root["scrapers"] is JsonArray || root["providers"] is JsonArray -> SourceLinkKind.PluginRepository
        root.containsKey("id") && (root["resources"] is JsonArray) -> SourceLinkKind.Addon
        root.containsKey("id") && root.containsKey("name") && root.containsKey("version") &&
            (root["catalogs"] is JsonArray || root["types"] is JsonArray) -> SourceLinkKind.Addon
        else -> null
    }
}

internal data class ResolvedSourceLink(val kind: SourceLinkKind, val url: String)

/**
 * Works out where [raw] belongs. Scheme links resolve without any network call;
 * web links are read with [fetchText] (first candidate that classifies wins).
 * Returns null when nothing recognisable was found.
 */
internal suspend fun resolveSourceLink(
    raw: String,
    fetchText: suspend (String) -> String,
): ResolvedSourceLink? {
    classifySourceLinkByScheme(raw)?.let { return ResolvedSourceLink(it, raw.trim()) }
    for (candidate in sourceLinkCandidateUrls(raw)) {
        val payload = try {
            fetchText(candidate)
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Throwable) {
            continue
        }
        classifySourcePayload(payload)?.let { return ResolvedSourceLink(it, candidate) }
    }
    return null
}
