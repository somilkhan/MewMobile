package com.nuvio.app.features.player

// Mew: distinct labels for stream-provided (CloudStream) subtitles. Kept out of the
// upstream PlayerStartupSubtitles.kt (same package) to keep luq merges conflict-free.

import com.nuvio.app.features.streams.StreamSubtitle

private val SUBTITLE_FORMATS = setOf("srt", "vtt", "webvtt", "ass", "ssa", "ttml", "dfxp", "sub", "smi", "sbv")

/**
 * Stream-provided subtitles (CloudStream providers commonly emit dozens with the same
 * language name) de-duplicated by URL and labelled so the picker rows can be told apart:
 * informative extension name, informative release/file name, otherwise a friendly
 * source (from the host) and format, plus a sequential number when entries are still
 * identical, e.g. "OpenSubtitles · VTT · 1".
 */
internal fun List<StreamSubtitle>.toLabelledAddonSubtitles(): List<AddonSubtitle> {
    val unique = filter { it.url.isNotBlank() }.distinctBy { it.url.trim() }
    val detailed = unique.map { subtitle -> subtitle to subtitle.subtitleDetailParts() }
    fun groupKey(subtitle: StreamSubtitle, parts: List<String>): String =
        listOf(subtitle.sourceName.orEmpty(), subtitle.language.lowercase(), parts.joinToString("\u0000"))
            .joinToString("\u0001")
    val groupSizes = detailed.groupingBy { (subtitle, parts) -> groupKey(subtitle, parts) }.eachCount()
    val seen = mutableMapOf<String, Int>()
    return detailed.map { (subtitle, parts) ->
        val key = groupKey(subtitle, parts)
        val ordinal = (seen[key] ?: 0) + 1
        seen[key] = ordinal
        val labelParts = if ((groupSizes[key] ?: 0) > 1) parts + ordinal.toString() else parts
        subtitle.toAddonSubtitle(label = labelParts.joinToString(" · ").takeIf { it.isNotBlank() })
    }
}

internal fun StreamSubtitle.subtitleDetailParts(): List<String> {
    val parts = mutableListOf<String>()
    val trimmedName = name?.trim().orEmpty()
    // A bare language word ("English") repeats the row title; keep names that carry
    // more ("English 2", "English (SDH)", "Forced", release names).
    if (
        trimmedName.isNotEmpty() &&
        !trimmedName.equals(language.trim(), ignoreCase = true) &&
        trimmedName.any { !it.isLetter() }
    ) {
        parts += trimmedName.take(SUBTITLE_LABEL_MAX_LENGTH)
    }
    val withoutFragment = url.substringBefore('#')
    val path = withoutFragment.substringBefore('?').trimEnd('/')
    val lastSegment = path.substringAfterLast('/').decodeSubtitlePathSegment()
    val baseName = lastSegment.substringBeforeLast('.', missingDelimiterValue = lastSegment)
    val extension = lastSegment.substringAfterLast('.', missingDelimiterValue = "").lowercase()
    val hasFileName = lastSegment.contains('.') && baseName.isNotBlank() &&
        (extension in SUBTITLE_FORMATS || extension.length in 1..4)
    if (hasFileName && !isGenericSubtitleFileName(baseName, language)) {
        parts += lastSegment.take(SUBTITLE_LABEL_MAX_LENGTH)
    } else {
        subtitleSourceFromHost(subtitleHost(path))?.let { parts += it }
        val format = extension.takeIf { it in SUBTITLE_FORMATS } ?: subtitleFormatFromQuery(withoutFragment)
        format?.let { parts += (if (it == "webvtt") "vtt" else it).uppercase() }
    }
    return parts.distinct()
}

private val GENERIC_SUBTITLE_NAMES = setOf(
    "sub", "subs", "subtitle", "subtitles", "index", "download", "file", "caption", "captions",
    "track", "default", "playlist", "master", "stream", "srt", "vtt", "text",
)

/** File names such as sub.vtt, subtitle.srt, index.vtt or en.srt say nothing about the track. */
internal fun isGenericSubtitleFileName(baseName: String, language: String): Boolean {
    val normalized = baseName.trim().lowercase()
    return normalized in GENERIC_SUBTITLE_NAMES ||
        normalized == language.trim().lowercase() ||
        normalized.all { it.isDigit() } ||
        (normalized.length in 2..3 && normalized.all { it.isLetter() })
}

private fun subtitleHost(path: String): String =
    path.substringAfter("://", missingDelimiterValue = "")
        .substringBefore('/')
        .substringAfterLast('@')
        .substringBefore(':')
        .lowercase()
        .removePrefix("www.")

private val KNOWN_SUBTITLE_SOURCES = listOf(
    "opensubtitles" to "OpenSubtitles",
    "subdl" to "SubDL",
    "subsource" to "SubSource",
    "wyzie" to "Wyzie",
    "subscene" to "Subscene",
    "podnapisi" to "Podnapisi",
    "addic7ed" to "Addic7ed",
    "yifysubtitles" to "YIFY Subtitles",
    "yts-subs" to "YIFY Subtitles",
    "subf2m" to "Subf2m",
    "gestdown" to "Gestdown",
)

private val SECOND_LEVEL_LABELS = setOf("co", "com", "org", "net", "ac", "gov", "edu")

/** Friendly subtitle source for a host: known services by name, otherwise the registrable domain. */
internal fun subtitleSourceFromHost(host: String): String? {
    if (host.isBlank()) return null
    val labels = host.split('.').filter { it.isNotBlank() }
    KNOWN_SUBTITLE_SOURCES.firstOrNull { (key, _) -> labels.any { it == key || it.startsWith(key) } }
        ?.let { return it.second }
    if (labels.size <= 2) return labels.joinToString(".")
    val takeThree = labels[labels.size - 2] in SECOND_LEVEL_LABELS && labels.last().length == 2
    return labels.takeLast(if (takeThree) 3 else 2).joinToString(".")
}

private fun subtitleFormatFromQuery(url: String): String? {
    val query = url.substringAfter('?', missingDelimiterValue = "")
    if (query.isEmpty()) return null
    return query.split('&')
        .mapNotNull { pair ->
            val key = pair.substringBefore('=').lowercase()
            val value = pair.substringAfter('=', missingDelimiterValue = "").lowercase()
            value.takeIf { key in setOf("format", "type", "ext") && it in SUBTITLE_FORMATS }
        }
        .firstOrNull()
}

private fun String.decodeSubtitlePathSegment(): String {
    if ('%' !in this) return this
    val bytes = ArrayList<Byte>(length)
    var index = 0
    while (index < length) {
        val char = this[index]
        if (char == '%' && index + 2 <= lastIndex) {
            val hex = substring(index + 1, index + 3).toIntOrNull(16)
            if (hex != null) {
                bytes += hex.toByte()
                index += 3
                continue
            }
        }
        char.toString().encodeToByteArray().forEach { bytes += it }
        index++
    }
    return bytes.toByteArray().decodeToString()
}

private const val SUBTITLE_LABEL_MAX_LENGTH = 60
