package com.nuvio.app.features.builtinsources

import com.nuvio.app.features.addons.httpGetText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/**
 * Public-domain and Creative Commons films from the Internet Archive (archive.org).
 *
 * Only items whose archive.org record carries a public-domain or Creative Commons license
 * are offered, and only whole-film video files (not trailers, samples or split parts).
 */
internal class InternetArchiveSource(
    private val fetchText: suspend (url: String) -> String = { url -> httpGetText(url) },
) : BuiltInSource {
    override val id: String = ID
    override val name: String = "Internet Archive"
    override val description: String =
        "Free public-domain and Creative Commons films from archive.org. Mostly older classics."
    override val mediaTypes: Set<String> = setOf("movie")
    override val timeoutMs: Long = 20_000L
    override val enabledByDefault: Boolean = true
    override val testRequest = BuiltInSourceRequest(title = "Night of the Living Dead", type = "movie", year = 1968)

    override suspend fun resolve(request: BuiltInSourceRequest): List<BuiltInStream> {
        if (!supports(request.type)) return emptyList()
        // Without a year, a title alone matches remakes and unrelated films too often.
        if (request.year == null) return emptyList()
        val title = request.titleCandidates.firstOrNull() ?: return emptyList()
        val items = parseInternetArchiveSearch(fetchText(internetArchiveSearchUrl(title, request.year)), request)
        return items.take(MAX_ITEMS).flatMap { item ->
            // One broken item must not hide the others.
            runCatching { parseInternetArchiveFiles(item, fetchText(internetArchiveMetadataUrl(item.identifier))) }
                .getOrElse { error -> if (error is kotlinx.coroutines.CancellationException) throw error else emptyList() }
                .take(MAX_FILES_PER_ITEM)
        }.take(MAX_STREAMS)
    }

    companion object {
        const val ID = "internet-archive"
        private const val MAX_ITEMS = 3
        private const val MAX_FILES_PER_ITEM = 2
        private const val MAX_STREAMS = 6
    }
}

internal data class InternetArchiveItem(
    val identifier: String,
    val title: String,
    val year: Int?,
    val license: String,
)

private const val ARCHIVE_BASE = "https://archive.org"

internal fun internetArchiveSearchUrl(title: String, year: Int?): String {
    val escaped = title.replace("\\", " ").replace("\"", " ").trim()
    val query = buildString {
        append("title:(\"").append(escaped).append("\")")
        append(" AND mediatype:movies")
        append(" AND collection:(feature_films OR moviesandfilms)")
        if (year != null) append(" AND year:[").append(year - 1).append(" TO ").append(year + 1).append("]")
    }
    return "$ARCHIVE_BASE/advancedsearch.php?q=${archiveEncode(query)}" +
        "&fl[]=identifier&fl[]=title&fl[]=year&fl[]=licenseurl&rows=25&output=json&sort[]=downloads+desc"
}

internal fun internetArchiveMetadataUrl(identifier: String): String =
    "$ARCHIVE_BASE/metadata/${archiveEncode(identifier)}"

/** Items whose title matches the request (and year, when known) and whose license is free. */
internal fun parseInternetArchiveSearch(payload: String, request: BuiltInSourceRequest): List<InternetArchiveItem> {
    val docs = (parseObject(payload)?.get("response") as? JsonObject)?.get("docs") as? JsonArray ?: return emptyList()
    val wanted = request.titleCandidates.map(::normalizeArchiveTitle).filter(String::isNotBlank).toSet()
    if (wanted.isEmpty()) return emptyList()
    return docs.mapNotNull { element ->
        val doc = element as? JsonObject ?: return@mapNotNull null
        val identifier = doc.text("identifier") ?: return@mapNotNull null
        val title = doc.text("title") ?: return@mapNotNull null
        val license = doc.text("licenseurl") ?: return@mapNotNull null
        if (!isFreeArchiveLicense(license)) return@mapNotNull null
        if (normalizeArchiveTitle(title) !in wanted) return@mapNotNull null
        val year = doc.text("year")?.take(4)?.toIntOrNull()
        if (request.year != null && year != null && kotlin.math.abs(year - request.year) > 1) return@mapNotNull null
        InternetArchiveItem(identifier = identifier, title = title.trim(), year = year, license = license)
    }.distinctBy { it.identifier }
}

/** Whole-film video files of one item, best first. */
internal fun parseInternetArchiveFiles(item: InternetArchiveItem, payload: String): List<BuiltInStream> {
    val root = parseObject(payload) ?: return emptyList()
    val files = (root["files"] as? JsonArray)?.mapNotNull { it as? JsonObject } ?: return emptyList()
    val videos = files.mapNotNull { file ->
        val name = file.text("name") ?: return@mapNotNull null
        val lower = name.lowercase()
        if (PLAYABLE_EXTENSIONS.none { lower.endsWith(it) }) return@mapNotNull null
        if (EXCLUDED_NAME_PARTS.any { it in lower }) return@mapNotNull null
        ArchiveVideoFile(
            name = name,
            sizeBytes = file.text("size")?.toLongOrNull(),
            height = file.text("height")?.toIntOrNull()?.takeIf { it > 0 },
            lengthSeconds = parseArchiveLength(file.text("length")),
        )
    }
    if (videos.isEmpty()) return emptyList()
    // Split DVD parts and short clips sit next to the full film; keep files close to the longest one.
    val longest = videos.mapNotNull { it.lengthSeconds }.maxOrNull()
    val wholeFilms = if (longest == null) videos else videos.filter { (it.lengthSeconds ?: 0.0) >= longest * 0.8 }
    val licenseLabel = if ("publicdomain" in item.license.lowercase()) "Public domain" else "Creative Commons"
    return wholeFilms
        .sortedWith(compareByDescending<ArchiveVideoFile> { it.height ?: 0 }.thenByDescending { it.sizeBytes ?: 0L })
        .map { file ->
            val details = listOfNotNull(
                file.height?.let { "${it}p" },
                file.sizeBytes?.let(::formatArchiveSize),
                licenseLabel,
            ).joinToString(" · ")
            BuiltInStream(
                title = item.year?.toString()?.takeIf { it !in item.title }?.let { "${item.title} ($it)" } ?: item.title,
                description = details,
                url = "$ARCHIVE_BASE/download/${archiveEncode(item.identifier)}/${archivePathEncode(file.name)}",
                filename = file.name.substringAfterLast('/'),
                sizeBytes = file.sizeBytes,
                heightPixels = file.height,
            )
        }
}

private data class ArchiveVideoFile(
    val name: String,
    val sizeBytes: Long?,
    val height: Int?,
    val lengthSeconds: Double?,
)

private val PLAYABLE_EXTENSIONS = listOf(".mp4", ".m4v", ".mkv", ".webm")
private val EXCLUDED_NAME_PARTS = listOf("trailer", "sample", "preview", "teaser")

internal fun isFreeArchiveLicense(licenseUrl: String): Boolean {
    val lower = licenseUrl.lowercase()
    return "publicdomain" in lower || "creativecommons.org/licenses/" in lower
}

/** Lowercase letters and digits only, without a leading "the" and any "(1968)" style suffix. */
internal fun normalizeArchiveTitle(value: String): String =
    value.lowercase()
        .replace(Regex("\\([^)]*\\)"), " ")
        .replace('&', ' ').replace(" and ", " ")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
        .removePrefix("the ")
        .replace(" ", "")

/** archive.org lengths are seconds ("5731.83") or clock time ("01:35:31"). */
internal fun parseArchiveLength(value: String?): Double? {
    val text = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
    if (':' !in text) return text.toDoubleOrNull()
    return text.split(':').fold(0.0) { total, part -> total * 60 + (part.toDoubleOrNull() ?: return null) }
}

private fun formatArchiveSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) {
        "${(mb / 1024 * 10).toLong() / 10.0} GB"
    } else {
        "${mb.toLong()} MB"
    }
}

private fun parseObject(payload: String): JsonObject? =
    runCatching { Json.parseToJsonElement(payload).jsonObject }.getOrNull()

/** A field as text; archive.org sometimes returns a single value as a one-item array. */
private fun JsonObject.text(key: String): String? {
    val value: JsonElement = this[key] ?: return null
    val primitive = when (value) {
        is JsonPrimitive -> value
        is JsonArray -> value.firstOrNull() as? JsonPrimitive
        else -> null
    } ?: return null
    return (primitive.contentOrNull ?: primitive.longOrNull?.toString())?.takeIf(String::isNotBlank)
}

private const val UNRESERVED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"

private fun archiveEncode(value: String): String = percentEncode(value, keep = UNRESERVED)

/** Like [archiveEncode] but keeps `/` so files inside sub-folders still resolve. */
private fun archivePathEncode(value: String): String = percentEncode(value, keep = "$UNRESERVED/")

private fun percentEncode(value: String, keep: String): String = buildString {
    value.encodeToByteArray().forEach { byte ->
        val char = (byte.toInt() and 0xFF).toChar()
        if (byte >= 0 && char in keep) {
            append(char)
        } else {
            append('%')
            append(HEX[(byte.toInt() shr 4) and 0xF])
            append(HEX[byte.toInt() and 0xF])
        }
    }
}

private const val HEX = "0123456789ABCDEF"
