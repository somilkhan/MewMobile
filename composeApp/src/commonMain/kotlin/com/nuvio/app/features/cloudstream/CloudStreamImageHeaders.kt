package com.nuvio.app.features.cloudstream

import coil3.intercept.Interceptor
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageResult
import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.encodeURLParameter

/**
 * UPSTREAM: CloudStream providers set `posterHeaders` (usually Referer / User-Agent) for
 * referer-protected posters and backdrops, and the upstream app sends them with every image
 * request. The app keeps CloudStream image links as plain strings (rows, hero, details,
 * Continue watching), so the headers travel in a fragment mark on the link — never sent to the
 * server — and [CloudStreamImageHeadersInterceptor] turns them back into request headers when
 * Coil downloads the picture. Same approach as the Plex artwork mark.
 */
object CloudStreamImageLink {
    internal const val MARK = "nuvio-cs-h="

    /** [url] marked with [headers]; unchanged when there is nothing to send. */
    fun withHeaders(url: String?, headers: Map<String, String>?): String? {
        if (url.isNullOrBlank()) return url
        val clean = headers.orEmpty()
            .mapKeys { it.key.trim() }
            .filter { (name, value) -> name.isNotEmpty() && value.isNotBlank() && '\n' !in name && '\n' !in value }
        if (clean.isEmpty() || headers(url) != null) return url
        val encoded = clean.entries.joinToString("\n") { (name, value) -> "$name:$value" }.encodeURLParameter()
        val separator = if ('#' in url) "&" else "#"
        return "$url$separator$MARK$encoded"
    }

    /** Headers carried by a marked link, or null. */
    fun headers(url: String): Map<String, String>? {
        val value = markSegment(url)?.removePrefix(MARK) ?: return null
        val decoded = runCatching { value.decodeURLQueryComponent() }.getOrNull() ?: return null
        return decoded.split('\n')
            .mapNotNull { line ->
                val name = line.substringBefore(':', "").trim()
                val headerValue = line.substringAfter(':', "")
                if (name.isEmpty()) null else name to headerValue
            }
            .toMap()
            .takeIf { it.isNotEmpty() }
    }

    /** The link to download, with the mark removed. */
    fun stripped(url: String): String {
        val hashIndex = url.indexOf('#')
        if (hashIndex < 0) return url
        val remaining = url.substring(hashIndex + 1).split('&').filterNot { it.startsWith(MARK) }
        val base = url.substring(0, hashIndex)
        return if (remaining.isEmpty() || remaining.all(String::isEmpty)) base else "$base#${remaining.joinToString("&")}"
    }

    private fun markSegment(url: String): String? =
        url.substringAfter('#', "").split('&').firstOrNull { it.startsWith(MARK) }
}

/** Sends CloudStream `posterHeaders` with marked image links. The disk cache keeps the marked link as its key. */
class CloudStreamImageHeadersInterceptor : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val url = request.data as? String ?: return chain.proceed()
        val headers = CloudStreamImageLink.headers(url) ?: return chain.proceed()
        val networkHeaders = NetworkHeaders.Builder().apply {
            headers.forEach { (name, value) -> set(name, value) }
        }.build()
        val headedRequest = request.newBuilder()
            .data(CloudStreamImageLink.stripped(url))
            .httpHeaders(networkHeaders)
            .diskCacheKey(request.diskCacheKey ?: url)
            .build()
        return chain.withRequest(headedRequest).proceed()
    }
}
