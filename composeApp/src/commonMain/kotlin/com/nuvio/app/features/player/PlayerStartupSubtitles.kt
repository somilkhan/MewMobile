package com.nuvio.app.features.player

import com.nuvio.app.features.streams.StreamSubtitle

internal fun String.isLocalSubtitleUri(): Boolean {
    val trimmed = trim()
    val scheme = trimmed.substringBefore(':', missingDelimiterValue = "")
        .lowercase()
    return when {
        scheme == "file" || scheme == "content" || scheme == "android.resource" -> true
        ':' !in trimmed && trimmed.startsWith("/") -> true
        else -> false
    }
}

internal fun StreamSubtitle.toAddonSubtitle(label: String? = null): AddonSubtitle = AddonSubtitle(
    id = url,
    url = url,
    language = language,
    display = name?.takeIf { it.isNotBlank() } ?: language,
    // The source chip names the provider; the extension's display name (often just
    // "English") is the language, not a source.
    addonName = sourceName?.takeIf { it.isNotBlank() } ?: name,
    label = label,
    headers = headers.orEmpty(),
)

internal fun mergeStreamAndAddonSubtitles(
    addonSubtitles: List<AddonSubtitle>,
    streamSubtitles: List<StreamSubtitle>,
): List<AddonSubtitle> {
    val remoteStreamSubtitles = streamSubtitles.filterNot { it.url.isLocalSubtitleUri() }
    if (remoteStreamSubtitles.isEmpty()) return addonSubtitles
    return (remoteStreamSubtitles.toLabelledAddonSubtitles() + addonSubtitles)
        .distinctBy { "${it.id}|${it.url}" }
}

private val SUBTITLE_FORMATS = setOf("srt", "vtt", "webvtt", "ass", "ssa", "ttml", "dfxp", "sub", "smi", "sbv")

/**
 * Stream-provided subtitles (CloudStream providers commonly emit dozens with the same
 * language name) de-duplicated by URL and labelled so the picker rows can be told apart:
 * informative extension name, release/file name, format, otherwise host, and an index
 * when entries are still identical.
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
        val labelParts = if ((groupSizes[key] ?: 0) > 1) parts + "#$ordinal" else parts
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
    val extension = lastSegment.substringAfterLast('.', missingDelimiterValue = "").lowercase()
    val hasFileName = lastSegment.contains('.') && lastSegment.substringBeforeLast('.').isNotBlank() &&
        (extension in SUBTITLE_FORMATS || extension.length in 1..4)
    if (hasFileName) {
        parts += lastSegment.take(SUBTITLE_LABEL_MAX_LENGTH)
    } else {
        subtitleFormatFromQuery(withoutFragment)?.let { parts += it.uppercase() }
        val host = path.substringAfter("://", missingDelimiterValue = "")
            .substringBefore('/')
            .substringAfterLast('@')
            .substringBefore(':')
            .removePrefix("www.")
        if (host.isNotBlank()) parts += host
    }
    return parts.distinct()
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
