package com.nuvio.app.features.builtinsources

import com.nuvio.app.features.addons.httpGetTextWithHeaders
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/**
 * Full-length public-domain and freely licensed films hosted on Wikimedia Commons.
 *
 * Commons only accepts free licenses, and each result's license is shown on the stream
 * row. Trailers, clips, credits and anything shorter than [MIN_FILM_SECONDS] are skipped.
 */
internal class WikimediaCommonsSource(
    private val fetchText: suspend (url: String) -> String = { url ->
        httpGetTextWithHeaders(url, mapOf("User-Agent" to COMMONS_USER_AGENT, "Api-User-Agent" to COMMONS_USER_AGENT))
    },
) : BuiltInSource {
    override val id: String = ID
    override val name: String = "Wikimedia Commons"
    override val description: String =
        "Free public-domain films from Wikimedia Commons, often restored in high quality."
    override val mediaTypes: Set<String> = setOf("movie")
    override val timeoutMs: Long = 15_000L
    override val enabledByDefault: Boolean = true
    override val testRequest = BuiltInSourceRequest(title = "Night of the Living Dead", type = "movie", year = 1968)

    override suspend fun resolve(request: BuiltInSourceRequest): List<BuiltInStream> {
        if (!supports(request.type)) return emptyList()
        if (request.year == null) return emptyList()
        val title = request.titleCandidates.firstOrNull() ?: return emptyList()
        return parseCommonsSearch(fetchText(commonsSearchUrl(title)), request).take(MAX_STREAMS)
    }

    companion object {
        const val ID = "wikimedia-commons"
        private const val MAX_STREAMS = 4
    }
}

private const val COMMONS_API = "https://commons.wikimedia.org/w/api.php"
private const val COMMONS_USER_AGENT = "MewMobile/1.2 (https://github.com/somilkhan/MewMobile)"
internal const val MIN_FILM_SECONDS = 40 * 60

internal fun commonsSearchUrl(title: String): String {
    val escaped = title.replace("\"", " ").trim()
    val search = "filetype:video intitle:\"$escaped\""
    return "$COMMONS_API?action=query&format=json&generator=search&gsrnamespace=6&gsrlimit=20" +
        "&gsrsearch=${commonsEncode(search)}" +
        "&prop=imageinfo&iiprop=url%7Csize%7Cmime%7Cextmetadata%7Cmetadata" +
        "&iiextmetadatafilter=LicenseShortName"
}

/** Whole films whose file name matches the request title and year, best first. */
internal fun parseCommonsSearch(payload: String, request: BuiltInSourceRequest): List<BuiltInStream> {
    val root = runCatching { Json.parseToJsonElement(payload).jsonObject }.getOrNull() ?: return emptyList()
    val pages = ((root["query"] as? JsonObject)?.get("pages") as? JsonObject)?.values ?: return emptyList()
    val wanted = request.titleCandidates.map(::normalizeArchiveTitle).filter(String::isNotBlank).toSet()
    if (wanted.isEmpty()) return emptyList()

    val films = pages.mapNotNull { element ->
        val page = element as? JsonObject ?: return@mapNotNull null
        val fileTitle = page.str("title")?.removePrefix("File:") ?: return@mapNotNull null
        val info = (page["imageinfo"] as? JsonArray)?.firstOrNull() as? JsonObject ?: return@mapNotNull null
        val mime = info.str("mime")?.lowercase() ?: return@mapNotNull null
        if (mime !in PLAYABLE_MIMES) return@mapNotNull null
        val url = info.str("url")?.takeIf { it.startsWith("https://upload.wikimedia.org/") } ?: return@mapNotNull null

        val baseName = fileTitle.substringBeforeLast('.')
        val lower = baseName.lowercase()
        if (COMMONS_EXCLUDED_PARTS.any { it in lower }) return@mapNotNull null
        if (normalizeArchiveTitle(baseName) !in wanted) return@mapNotNull null
        val year = Regex("""\b(18|19|20)\d{2}\b""").find(baseName)?.value?.toIntOrNull()
        if (request.year != null && year != null && kotlin.math.abs(year - request.year) > 1) return@mapNotNull null

        val seconds = commonsPlaytimeSeconds(info) ?: return@mapNotNull null
        if (seconds < MIN_FILM_SECONDS) return@mapNotNull null

        val license = ((info["extmetadata"] as? JsonObject)?.get("LicenseShortName") as? JsonObject)
            ?.str("value")?.trim()?.takeIf(String::isNotBlank) ?: "Free license"
        CommonsFilm(
            name = fileTitle,
            displayTitle = baseName,
            url = url,
            sizeBytes = info.num("size")?.toLong(),
            height = info.num("height")?.toInt()?.takeIf { it > 0 },
            license = license,
        )
    }
    return films
        .sortedWith(compareByDescending<CommonsFilm> { it.height ?: 0 }.thenByDescending { it.sizeBytes ?: 0L })
        .map { film ->
            BuiltInStream(
                title = film.displayTitle,
                description = listOfNotNull(
                    film.height?.let { "${it}p" },
                    film.sizeBytes?.let(::formatCommonsSize),
                    film.license,
                ).joinToString(" · "),
                url = film.url,
                filename = film.name,
                sizeBytes = film.sizeBytes,
                heightPixels = film.height,
            )
        }
}

private data class CommonsFilm(
    val name: String,
    val displayTitle: String,
    val url: String,
    val sizeBytes: Long?,
    val height: Int?,
    val license: String,
)

private val PLAYABLE_MIMES = setOf("video/webm")
private val COMMONS_EXCLUDED_PARTS = listOf("trailer", "clip", "credits", "teaser", "sample", "preview", "excerpt", "scene")

private fun commonsPlaytimeSeconds(info: JsonObject): Double? {
    val metadata = info["metadata"] as? JsonArray ?: return null
    return metadata.firstNotNullOfOrNull { entry ->
        val obj = entry as? JsonObject ?: return@firstNotNullOfOrNull null
        if (obj.str("name") != "playtime_seconds" && obj.str("name") != "length") return@firstNotNullOfOrNull null
        (obj["value"] as? JsonPrimitive)?.let { it.doubleOrNull ?: it.contentOrNull?.toDoubleOrNull() }
    }
}

private fun formatCommonsSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) "${(mb / 1024 * 10).toLong() / 10.0} GB" else "${mb.toLong()} MB"
}

private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonObject.num(key: String): Double? =
    (this[key] as? JsonPrimitive)?.let { it.doubleOrNull ?: it.longOrNull?.toDouble() }

private const val COMMONS_UNRESERVED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"

private fun commonsEncode(value: String): String = buildString {
    value.encodeToByteArray().forEach { byte ->
        val char = (byte.toInt() and 0xFF).toChar()
        if (byte >= 0 && char in COMMONS_UNRESERVED) {
            append(char)
        } else {
            append('%')
            append("0123456789ABCDEF"[(byte.toInt() shr 4) and 0xF])
            append("0123456789ABCDEF"[byte.toInt() and 0xF])
        }
    }
}
