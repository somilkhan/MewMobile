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
    return (remoteStreamSubtitles.toLabelledAddonSubtitles() + addonSubtitles) // Mew hook
        .distinctBy { "${it.id}|${it.url}" }
}
