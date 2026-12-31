package com.nuvio.app.core.media

import androidx.compose.runtime.mutableStateMapOf
import coil3.compose.AsyncImagePainter

/**
 * Mew: full-screen artwork (the Home hero) must not render catalog thumbnails.
 *
 * Catalog sources hand out grid-sized images: Cinemeta `poster/small` is 300x450, the TMDB
 * enrichment poster is w500, and CloudStream providers commonly return WordPress/Jetpack resized
 * thumbnails ("-200x300.jpg", "?resize=..."). Stretched over a ~1080x2000 hero they look blurry.
 *
 * [forLargeSurface] rewrites URLs of CDNs with a documented size scheme to their largest
 * variant. Grids keep their small URLs (memory/bandwidth). A rewritten URL that fails to load
 * is remembered via [onLoadError] and the original URL is used from then on, so an upgrade can
 * never make artwork disappear.
 */
object HighResArtwork {
    // Snapshot state: composables that resolved an upgraded URL recompose onto the fallback.
    private val failedUpgrades = mutableStateMapOf<String, Boolean>()

    fun forLargeSurface(url: String?): String? {
        if (url.isNullOrBlank()) return url
        val upgraded = upgradeArtworkUrl(url)
        if (upgraded == url) return url
        return if (failedUpgrades[upgraded] == true) url else upgraded
    }

    fun onLoadError(state: AsyncImagePainter.State.Error) {
        val failed = state.result.request.data as? String ?: return
        // Only remember URLs this object produced; the original URL failing is a real error.
        if (failed.isNotBlank()) failedUpgrades[failed] = true
    }
}

private val tmdbSizeRegex = Regex("""^(https?://image\.tmdb\.org/t/p/)(w\d+|h\d+)(/.+)$""", RegexOption.IGNORE_CASE)
private val metahubRegex = Regex("""^(https?://images\.metahub\.space/(?:poster|background|logo)/)(small|medium)(/.+)$""", RegexOption.IGNORE_CASE)
private val amazonImageRegex = Regex("""^(https?://m\.media-amazon\.com/images/M/[^?]+?)\._V1_[^/]*?(\.(?:jpe?g|png|webp))$""", RegexOption.IGNORE_CASE)
private val wordpressSizeRegex = Regex("""^(https?://[^?#]+/wp-content/uploads/[^?#]+?)-\d{2,4}x\d{2,4}(\.(?:jpe?g|png|webp))((?:[?#].*)?)$""", RegexOption.IGNORE_CASE)
private val youtubeThumbRegex = Regex("""^(https?://i\d?\.ytimg\.com/vi(?:_webp)?/[^/]+/)(?:default|mqdefault|hqdefault|sddefault)(\.(?:jpg|webp))$""", RegexOption.IGNORE_CASE)
private val jetpackHostRegex = Regex("""^https?://i[0-3]\.wp\.com/""", RegexOption.IGNORE_CASE)
private val resizeQueryKeys = setOf("resize", "fit", "w", "h", "width", "height", "quality", "strip")

/** Pure URL rewrite to the largest variant of a known CDN size scheme; unknown URLs unchanged. */
internal fun upgradeArtworkUrl(url: String): String {
    val trimmed = url.trim()
    tmdbSizeRegex.matchEntire(trimmed)?.let { m ->
        return m.groupValues[1] + "original" + m.groupValues[3]
    }
    metahubRegex.matchEntire(trimmed)?.let { m ->
        return m.groupValues[1] + "large" + m.groupValues[3]
    }
    amazonImageRegex.matchEntire(trimmed)?.let { m ->
        return m.groupValues[1] + "._V1_" + m.groupValues[2]
    }
    youtubeThumbRegex.matchEntire(trimmed)?.let { m ->
        return m.groupValues[1] + "maxresdefault" + m.groupValues[2]
    }
    var result = trimmed
    wordpressSizeRegex.matchEntire(result)?.let { m ->
        result = m.groupValues[1] + m.groupValues[2] + m.groupValues[3]
    }
    if (jetpackHostRegex.containsMatchIn(result)) {
        result = result.withoutQueryKeys(resizeQueryKeys)
    }
    return result
}

private fun String.withoutQueryKeys(keys: Set<String>): String {
    val queryStart = indexOf('?')
    if (queryStart < 0) return this
    val fragmentStart = indexOf('#', queryStart).takeIf { it >= 0 } ?: length
    val base = substring(0, queryStart)
    val fragment = substring(fragmentStart)
    val kept = substring(queryStart + 1, fragmentStart)
        .split('&')
        .filter { part -> part.isNotEmpty() && part.substringBefore('=').lowercase() !in keys }
    return base + (if (kept.isEmpty()) "" else "?" + kept.joinToString("&")) + fragment
}
