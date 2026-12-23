package com.nuvio.app.features.plugins

/**
 * Destination policy for third-party plugin (scraper) network requests.
 *
 * Plugins are untrusted code. Without this guard a scraper could use the app as a
 * proxy into the user's own network: the router admin page, a NAS, a local media
 * server, cloud metadata endpoints, or services bound to loopback on the phone.
 *
 * The policy is applied to the requested URL and to every redirect target. It works on
 * the URL text only; a public hostname whose DNS answer is private (DNS rebinding) is
 * not caught here and is tracked as a residual risk in docs/RISKS.md.
 */
object PluginNetworkPolicy {
    const val MAX_REDIRECTS = 10

    /** Returns a short, secret-free reason when [url] must not be fetched, or null when allowed. */
    fun blockReason(url: String): String? {
        val trimmed = url.trim()
        val schemeEnd = trimmed.indexOf("://")
        if (schemeEnd <= 0) return "unsupported URL"
        val scheme = trimmed.substring(0, schemeEnd).lowercase()
        if (scheme != "http" && scheme != "https") return "scheme '$scheme' is not allowed"

        val afterScheme = trimmed.substring(schemeEnd + 3)
        // OkHttp and browsers treat a backslash like '/' in http(s) URLs, so it also ends the authority.
        val authorityEnd = afterScheme.indexOfFirst { it == '/' || it == '\\' || it == '?' || it == '#' }
        val authority = if (authorityEnd == -1) afterScheme else afterScheme.substring(0, authorityEnd)
        val hostPort = authority.substringAfterLast('@')
        val host = when {
            hostPort.startsWith("[") -> hostPort.substringAfter('[').substringBefore(']')
            else -> hostPort.substringBefore(':')
        }.lowercase().trimEnd('.')
            .let(::percentDecode)

        if (host.isEmpty()) return "missing host"
        if (isLocalHostname(host)) return "local network host"
        if (host.contains(':')) {
            return if (isBlockedIpv6(host)) "local network address" else null
        }
        val ipv4 = parseIpv4(host)
        if (ipv4 != null && isBlockedIpv4(ipv4)) return "local network address"
        return null
    }

    fun isAllowed(url: String): Boolean = blockReason(url) == null

    /**
     * Resolves a redirect [location] against [base]. Returns null when it cannot be resolved,
     * which callers must treat as a failed redirect.
     */
    fun resolveRedirect(base: String, location: String): String? {
        val target = location.trim()
        if (target.isEmpty()) return null
        if (target.contains("://")) return target
        val schemeEnd = base.indexOf("://")
        if (schemeEnd <= 0) return null
        val scheme = base.substring(0, schemeEnd)
        if (target.startsWith("//")) return "$scheme:$target"
        val rest = base.substring(schemeEnd + 3)
        val pathStart = rest.indexOfFirst { it == '/' || it == '?' || it == '#' }
        val origin = scheme + "://" + if (pathStart == -1) rest else rest.substring(0, pathStart)
        if (target.startsWith("/")) return origin + target
        val basePath = if (pathStart == -1) "/" else rest.substring(pathStart).substringBefore('?').substringBefore('#')
        if (target.startsWith("?")) return origin + basePath + target
        val directory = basePath.substringBeforeLast('/', missingDelimiterValue = "") + "/"
        return origin + directory + target
    }

    private fun isLocalHostname(host: String): Boolean =
        host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.endsWith(".internal") ||
            host.endsWith(".home.arpa") ||
            host == "metadata.google.internal"

    /**
     * Parses IPv4 in the forms browsers and OkHttp-adjacent resolvers accept, so that
     * `2130706433`, `0x7f.1` and `0177.0.0.1` cannot bypass the literal check.
     */
    internal fun parseIpv4(host: String): Long? {
        val parts = host.split('.')
        if (parts.isEmpty() || parts.size > 4) return null
        val values = parts.map { part -> parseIpv4Part(part) ?: return null }
        var result = 0L
        for (index in 0 until values.size - 1) {
            if (values[index] > 255) return null
            result = result or (values[index] shl (8 * (3 - index)))
        }
        val last = values.last()
        val remainingBits = 8 * (4 - (values.size - 1))
        if (last >= (1L shl remainingBits)) return null
        return result or last
    }

    private fun parseIpv4Part(part: String): Long? {
        if (part.isEmpty()) return null
        return when {
            part.startsWith("0x") || part.startsWith("0X") ->
                part.substring(2).ifEmpty { "0" }.takeIf { it.length <= 8 }?.toLongOrNull(16)
            part.length > 1 && part.startsWith("0") ->
                part.substring(1).takeIf { it.length <= 11 && it.all { c -> c in '0'..'7' } }?.toLongOrNull(8)
            else -> part.takeIf { it.length <= 10 && it.all(Char::isDigit) }?.toLongOrNull()
        }
    }

    private fun isBlockedIpv4(address: Long): Boolean {
        val a = (address shr 24) and 0xFF
        val b = (address shr 16) and 0xFF
        return a == 0L || // "this network"
            a == 10L ||
            a == 127L ||
            (a == 100L && b in 64L..127L) || // carrier-grade NAT
            (a == 169L && b == 254L) || // link-local, cloud metadata
            (a == 172L && b in 16L..31L) ||
            (a == 192L && b == 168L) ||
            (a == 192L && b == 0L && ((address shr 8) and 0xFF) == 0L) ||
            (a == 198L && (b == 18L || b == 19L)) || // benchmarking
            a >= 224L // multicast, reserved, broadcast
    }

    private fun isBlockedIpv6(rawHost: String): Boolean {
        val host = rawHost.substringBefore('%') // zone id
        val groups = expandIpv6(host) ?: return true // unparsable literal: refuse
        if (groups.all { it == 0 }) return true // ::
        if (groups.take(7).all { it == 0 } && groups[7] == 1) return true // ::1
        val first = groups[0]
        if (first and 0xFE00 == 0xFC00) return true // fc00::/7 unique local
        if (first and 0xFFC0 == 0xFE80) return true // fe80::/10 link-local
        if (first and 0xFFC0 == 0xFEC0) return true // fec0::/10 site-local (deprecated)
        if (first and 0xFF00 == 0xFF00) return true // multicast
        // IPv4-mapped (::ffff:a.b.c.d), IPv4-compatible (::a.b.c.d) and NAT64 (64:ff9b::/96).
        val embedsIpv4 = (groups.take(5).all { it == 0 } && (groups[5] == 0xFFFF || groups[5] == 0)) ||
            (groups[0] == 0x64 && groups[1] == 0xFF9B && groups.subList(2, 6).all { it == 0 })
        if (embedsIpv4) {
            val v4 = (groups[6].toLong() shl 16) or groups[7].toLong()
            return isBlockedIpv4(v4)
        }
        return false
    }

    private fun expandIpv6(host: String): List<Int>? {
        // Rewrite a trailing dotted IPv4 part (::ffff:127.0.0.1) as two hex groups.
        val lastColon = host.lastIndexOf(':')
        val text = if (lastColon >= 0 && host.substring(lastColon + 1).contains('.')) {
            val v4 = parseIpv4(host.substring(lastColon + 1)) ?: return null
            host.substring(0, lastColon + 1) +
                ((v4 shr 16) and 0xFFFF).toString(16) + ":" + (v4 and 0xFFFF).toString(16)
        } else {
            host
        }
        val halves = text.split("::")
        if (halves.size > 2) return null
        fun parse(part: String): List<Int>? =
            if (part.isEmpty()) {
                emptyList()
            } else {
                part.split(':').map { group ->
                    if (group.isEmpty() || group.length > 4) return null
                    group.toIntOrNull(16) ?: return null
                }
            }
        val head = parse(halves[0]) ?: return null
        val groups = if (halves.size == 2) {
            val back = parse(halves[1]) ?: return null
            val zeros = 8 - head.size - back.size
            if (zeros < 1) return null
            head + List(zeros) { 0 } + back
        } else {
            head
        }
        return groups.takeIf { it.size == 8 }
    }

    private fun percentDecode(value: String): String {
        if (!value.contains('%')) return value
        val out = StringBuilder()
        var index = 0
        while (index < value.length) {
            val c = value[index]
            if (c == '%' && index + 2 < value.length) {
                val code = value.substring(index + 1, index + 3).toIntOrNull(16)
                if (code != null) {
                    out.append(code.toChar())
                    index += 3
                    continue
                }
            }
            out.append(c)
            index++
        }
        return out.toString().lowercase()
    }
}
