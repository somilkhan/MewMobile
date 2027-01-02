package com.nuvio.app.features.cloudstream

import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.MetaPerson
import com.nuvio.app.features.details.MetaVideo
import com.nuvio.app.features.details.mew.mewCertificationOrNull
import com.nuvio.app.features.details.mew.mewCleanGenres
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.home.PosterShape
import com.nuvio.app.features.streams.StreamBehaviorHints
import com.nuvio.app.features.streams.StreamItem
import com.nuvio.app.features.streams.StreamProxyHeaders
import com.nuvio.app.features.streams.StreamSubtitle

private const val cloudStreamRoutePrefix = "cloudstream:"

data class CloudStreamRouteData(
    val providerId: String,
    val data: String,
)

fun cloudStreamRouteId(providerId: String, data: String): String =
    "$cloudStreamRoutePrefix${providerId.length}:$providerId$data"

fun parseCloudStreamRouteId(value: String): CloudStreamRouteData? {
    if (!value.startsWith(cloudStreamRoutePrefix)) return null
    val payload = value.removePrefix(cloudStreamRoutePrefix)
    val separator = payload.indexOf(':')
    if (separator <= 0) return null
    val providerLength = payload.substring(0, separator).toIntOrNull() ?: return null
    val content = payload.substring(separator + 1)
    if (providerLength <= 0 || providerLength > content.length) return null
    val providerId = content.substring(0, providerLength)
    val data = content.substring(providerLength)
    if (providerId.isBlank()) return null
    return CloudStreamRouteData(providerId = providerId, data = data)
}

/**
 * Last path segment of a link when it looks like a file name (2-5 alphanumeric
 * extension). Used as the download filename hint so the saved container matches
 * the provider's URL instead of always defaulting to .mp4.
 */
internal fun downloadFileNameHintFromUrl(url: String): String? {
    val path = url.substringBefore('?').substringBefore('#').trimEnd('/')
    val last = path.substringAfterLast('/')
    if (last.isBlank() || last.startsWith(".")) return null
    val extension = last.substringAfterLast('.', missingDelimiterValue = "")
        .lowercase()
        .trim()
    return last.takeIf { extension.length in 2..5 && extension.all(Char::isLetterOrDigit) }
}

fun CloudStreamSearchItem.toMetaPreview(): MetaPreview = MetaPreview(
    id = cloudStreamRouteId(providerId, data),
    type = type.nuvioType,
    name = name,
    poster = posterUrl,
    banner = backgroundUrl,
    posterShape = if (type == CloudStreamTvType.Live) PosterShape.Landscape else PosterShape.Poster,
    description = description,
    releaseInfo = year?.toString(),
)

fun CloudStreamLoadItem.toMetaDetails(requestedRouteId: String? = null): MetaDetails {
    // The single-movie MetaVideo must keep the playback route (item.data: for movies the
    // provider's dataUrl, for Live its dataUrl, for Torrent torrent/magnet), because
    // loadLinks receives it verbatim. MetaDetails.id, however, must be the REQUESTED
    // route id the user tapped (preview.id): MetaDetailsScreen only displays meta whose
    // (type, id) equals the requested route, so using the playback route here made
    // movie details render as a silent black screen.
    val playbackRouteId = cloudStreamRouteId(providerId, data)
    val routeId = requestedRouteId?.takeIf { it.isNotBlank() } ?: playbackRouteId
    val sortedEpisodes = sortCloudStreamEpisodes(episodes)
    val videos = if (sortedEpisodes.isEmpty()) {
        listOf(
            MetaVideo(
                id = playbackRouteId,
                title = name,
                available = true,
                thumbnail = backgroundUrl ?: posterUrl,
            ),
        )
    } else {
        sortedEpisodes.map { episode ->
            MetaVideo(
                id = cloudStreamRouteId(providerId, episode.data),
                title = episode.name,
                available = true,
                thumbnail = episode.posterUrl,
                season = episode.season,
                episode = episode.episode,
                overview = episode.description,
                runtime = episode.runtimeMinutes?.takeIf { it > 0 },
            )
        }
    }
    return MetaDetails(
        id = routeId,
        type = type.nuvioType,
        name = name,
        poster = posterUrl,
        background = backgroundUrl,
        description = description,
        releaseInfo = year?.toString(),
        imdbRating = ratingPercent?.let { rating ->
            val score = rating.coerceIn(0, 100) / 10.0
            if (score % 1.0 == 0.0) score.toInt().toString() else score.toString()
        },
        // Mew hook (X8, X9): CineStream sets contentRating to "IMDB"/"Kitsu" and some providers tag items
        // with their own or a source name; neither is a certification or a genre.
        genres = mewCleanGenres(tags, listOf(providerId.substringAfterLast('#'))),
        videos = videos,
        logo = logoUrl,
        ageRating = mewCertificationOrNull(contentRating),
        // Same shape as Cinemeta's runtime field ("142 min"), which the details UI already formats.
        runtime = durationMinutes?.let { "$it min" },
        cast = cast.map { member ->
            MetaPerson(name = member.name, role = member.character, photo = member.photoUrl)
        },
    )
}

fun CloudStreamPlaybackSource.toStreamItem(
    providerId: String,
    providerName: String,
): StreamItem {
    val parsedUrl = parseCloudStreamPlaybackUrl(url)
    val requestHeaders = mergeCloudStreamRequestHeaders(
        urlHeaders = parsedUrl.headers,
        linkHeaders = headers,
        referer = referer,
    )
    val qualityLabel = quality?.cloudStreamQualityLabel()
    val inferredStreamType = inferCloudStreamType(parsedUrl.url)
    val magnetInfo = parseCloudStreamMagnet(parsedUrl.url)
    return StreamItem(
        name = listOfNotNull(name.takeIf { it.isNotBlank() }, qualityLabel).joinToString(" · "),
        title = name,
        url = parsedUrl.url,
        infoHash = magnetInfo?.infoHash,
        fileIdx = magnetInfo?.fileIdx,
        sourceName = name,
        addonName = providerName,
        addonId = "cloudstream:${sha256Hex(providerId.encodeToByteArray()).take(16)}",
        streamType = when {
            isHls -> "hls"
            isDash -> "dash"
            inferredStreamType != null -> inferredStreamType
            else -> "direct"
        },
        behaviorHints = StreamBehaviorHints(
            notWebReady = requestHeaders.isNotEmpty(),
            proxyHeaders = requestHeaders.takeIf { it.isNotEmpty() }?.let { StreamProxyHeaders(request = it) },
            // Extensionless provider URLs still fall back to the default
            // container, but a named link keeps its real extension (e.g. .mkv)
            // instead of being saved as .mp4.
            filename = downloadFileNameHintFromUrl(parsedUrl.url),
        ),
        externalSubtitles = subtitles.map { subtitle ->
            StreamSubtitle(
                url = subtitle.url,
                language = subtitle.language,
                name = subtitle.name,
                headers = subtitle.headers.takeIf { it.isNotEmpty() },
                sourceName = providerName.takeIf { it.isNotBlank() },
            )
        },
    )
}

/**
 * UPSTREAM: ExtractorLink.getAllHeaders() — the link's own headers win, and `referer` is only
 * added when no header named referer (any casing) is present. HTTP header names are
 * case-insensitive, so later sources replace earlier keys regardless of casing instead of
 * sending both `referer` and `Referer`. Precedence: `url|k=v` pipe headers < link headers.
 */
internal fun mergeCloudStreamRequestHeaders(
    urlHeaders: Map<String, String>,
    linkHeaders: Map<String, String>,
    referer: String?,
): Map<String, String> {
    val merged = linkedMapOf<String, String>()
    fun putHeader(name: String, value: String) {
        merged.keys.firstOrNull { it.equals(name, ignoreCase = true) }?.let(merged::remove)
        merged[name] = value
    }
    urlHeaders.forEach { (name, value) -> putHeader(name, value) }
    linkHeaders.forEach { (name, value) -> putHeader(name, value) }
    val effectiveReferer = referer?.takeIf { it.isNotBlank() }
    if (effectiveReferer != null && linkHeaders.keys.none { it.equals("referer", ignoreCase = true) }) {
        putHeader("Referer", effectiveReferer)
    }
    return merged
}

/** Torrent identity parsed from a magnet link: canonical info hash plus optional file index. */
internal data class CloudStreamMagnetInfo(
    val infoHash: String,
    val fileIdx: Int?,
)

/**
 * Parses `magnet:?xt=urn:btih:<hash>` plus the optional `ix=<fileIdx>` parameter.
 *
 * A 40-hex hash is normalized to lowercase; a 32-char RFC4648 base32 hash is converted to
 * lowercase hex (32 chars * 5 bits = 20 bytes = 40 hex). Addon streams store `infoHash`
 * verbatim (StreamParser), but magnet tokens arrive in either encoding and the debrid
 * cache checks key on the canonical lowercase hex (LocalDebridService), so CS stores the
 * canonical form here. The stream url keeps the original magnet untouched, so torrent
 * creation still receives the provider's exact link (DebridMagnetBuilder passes it through).
 *
 * Returns null for non-magnet urls and for magnets whose btih hash does not parse, which
 * preserves today's behaviour (no infoHash/fileIdx). An invalid `ix` only drops fileIdx.
 */
internal fun parseCloudStreamMagnet(rawUrl: String): CloudStreamMagnetInfo? {
    val trimmed = rawUrl.trim()
    if (!trimmed.startsWith("magnet:", ignoreCase = true)) return null
    val query = trimmed.substringAfter('?', missingDelimiterValue = "")
    if (query.isBlank()) return null

    var hashToken: String? = null
    var fileIdx: Int? = null
    for (param in query.split('&')) {
        val key = param.substringBefore('=', missingDelimiterValue = "").trim()
        val value = param.substringAfter('=', missingDelimiterValue = "").trim()
        when {
            key.equals("xt", ignoreCase = true) &&
                value.startsWith("urn:btih:", ignoreCase = true) &&
                hashToken == null ->
                hashToken = value.substring("urn:btih:".length)
            key.equals("ix", ignoreCase = true) && fileIdx == null ->
                fileIdx = value
                    .takeIf { candidate -> candidate.isNotEmpty() && candidate.all { it in '0'..'9' } }
                    ?.toIntOrNull()
        }
    }

    val infoHash = normalizeCloudStreamMagnetHash(hashToken?.trim().orEmpty()) ?: return null
    return CloudStreamMagnetInfo(infoHash = infoHash, fileIdx = fileIdx)
}

private fun normalizeCloudStreamMagnetHash(token: String): String? = when {
    token.length == 40 && token.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' } ->
        token.lowercase()
    token.length == 32 -> base32CloudStreamHashToHex(token)
    else -> null
}

private fun base32CloudStreamHashToHex(token: String): String? {
    // RFC4648 base32 without padding: 32 chars * 5 bits = 160 bits = 20 bytes exactly.
    val bytes = ByteArray(20)
    var buffer = 0
    var bufferedBits = 0
    var byteIndex = 0
    for (char in token) {
        val value = when (char) {
            in 'A'..'Z' -> char - 'A'
            in 'a'..'z' -> char - 'a'
            in '2'..'7' -> char - '2' + 26
            else -> return null
        }
        buffer = (buffer shl 5) or value
        bufferedBits += 5
        if (bufferedBits >= 8) {
            bufferedBits -= 8
            bytes[byteIndex++] = ((buffer ushr bufferedBits) and 0xFF).toByte()
            buffer = buffer and ((1 shl bufferedBits) - 1)
        }
    }
    if (byteIndex != bytes.size) return null
    return bytes.joinToString(separator = "") { byte ->
        (byte.toInt() and 0xFF).toString(radix = 16).padStart(2, '0')
    }
}

private fun Int.cloudStreamQualityLabel(): String? =
    takeIf { it in knownCloudStreamQualities }?.let { "${it}p" }

private val knownCloudStreamQualities = setOf(144, 240, 360, 480, 720, 1080, 1440, 2160)

private data class ParsedCloudStreamPlaybackUrl(
    val url: String,
    val headers: Map<String, String>,
)

private fun parseCloudStreamPlaybackUrl(rawUrl: String): ParsedCloudStreamPlaybackUrl {
    val trimmed = rawUrl.trim()
    val url = trimmed.substringBefore('|').trim()
    val headerPayload = trimmed.substringAfter('|', missingDelimiterValue = "")
    if (headerPayload.isBlank()) return ParsedCloudStreamPlaybackUrl(url = url, headers = emptyMap())

    val headers = headerPayload
        .split('&')
        .mapNotNull { entry ->
            val key = entry.substringBefore('=', missingDelimiterValue = "").trim()
            val value = entry.substringAfter('=', missingDelimiterValue = "").trim()
            if (key.isBlank() || value.isBlank()) null else key to value
        }
        .toMap()
    return ParsedCloudStreamPlaybackUrl(url = url, headers = headers)
}

private fun inferCloudStreamType(url: String): String? {
    val normalized = url.trim().lowercase()
    if (normalized.isBlank()) return null
    val path = normalized.substringBefore('#').substringBefore('?')
    val query = normalized.substringAfter('?', missingDelimiterValue = "")
    return when {
        path.endsWith(".m3u8") ||
            ".m3u8/" in path ||
            "m3u8" in query ||
            "/hls/" in path ||
            "hls" in query -> "hls"
        path.endsWith(".mpd") ||
            ".mpd/" in path ||
            "mpd" in query ||
            "dash" in query -> "dash"
        else -> null
    }
}
