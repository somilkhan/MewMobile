package com.nuvio.app.features.cloudstream

import com.lagradost.api.Log
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.utils.ExtractorApi
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.loadExtractor
import com.lagradost.cloudstream3.utils.newExtractorLink
import io.ktor.http.Url
import java.net.URI

/**
 * Override for the bundled CloudStream HubCloud extractor.
 *
 * HubCloud changed its /drive/<id> flow to an interstitial JS page that points
 * to gamerxyt.com/hubcloud.php, which renders the actual buttons. The upstream
 * 4.9.1 extractor follows "#download" -> .card-body buttons and therefore fails
 * on this layout, letting the unresolved /drive/zd page-URL reach the player.
 */
internal class MewHubCloudOverride : ExtractorApi() {
    override val name = "Hub-Cloud"
    override val mainUrl = "https://hubcloud.*"
    override val requiresReferer = false

    override suspend fun getUrl(
        url: String,
        referer: String?,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit,
    ) {
        val tag = "MewHubCloud"
        val realUrl = url.takeIf {
            try {
                Url(it); true
            } catch (e: Exception) {
                Log.e(tag, "Invalid URL: ${e.message}"); false
            }
        } ?: return

        val baseUrl = getBaseUrl(realUrl)
        val href = try {
            if ("hubcloud.php" in realUrl) {
                realUrl
            } else {
                val doc = app.get(realUrl).document
                val rawHref = doc.select("#download").attr("href")
                val fromDownload = when {
                    rawHref.startsWith("http", ignoreCase = true) -> rawHref
                    rawHref.isNotBlank() -> baseUrl.trimEnd('/') + "/" + rawHref.trimStart('/')
                    else -> ""
                }
                if (fromDownload.isNotBlank()) {
                    fromDownload
                } else {
                    // New HubCloud /drive/<id> interstitial: JS sets S.link to gamerxyt hubcloud.php
                    // or directly to a workers.dev/r2 download URL (TBOX countdown page).
                    val scriptText = doc.select("script").joinToString("\n") { it.data() }
                    val fromSLink = Regex("""(?:\"link\"|'link')\s*:\s*\"((?:[^\"\\]|\\.)*)\"""")
                        .find(scriptText)?.groupValues?.getOrNull(1)
                        ?.replace("\\/", "/")
                        ?.takeIf { it.startsWith("http") }
                    val fromHubCloudPhp = Regex("""https?://[^\s\"'\\]+hubcloud\.php\?[^\s\"'\\]+""")
                        .find(scriptText)?.value?.replace("\\/", "/")
                    (fromSLink ?: fromHubCloudPhp).orEmpty()
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to extract href: ${e.message}")
            ""
        }

        if (href.isBlank()) {
            Log.w(tag, "No valid href found")
            return
        }

        val hrefHost = runCatching { URI(href).host?.lowercase().orEmpty() }.getOrDefault("")
        val hrefIsPage = href.contains("hubcloud.php", ignoreCase = true) ||
            (hrefHost.contains("hubcloud") && runCatching { URI(href).path.orEmpty() }.getOrDefault("").startsWith("/drive/"))
        if (!hrefIsPage) {
            // TBOX /drive/zd pages expose the final worker/R2 URL directly in S.link.
            callback.invoke(
                newExtractorLink(
                    "$referer [TBOX]",
                    "$referer [TBOX]",
                    href,
                ) { this.quality = Qualities.Unknown.value }
            )
            return
        }

        val document = app.get(href).document
        val size = document.selectFirst("i#size")?.text().orEmpty()
        val header = document.selectFirst("div.card-header")?.text().orEmpty()

        val headerDetails = cleanTitle(header)

        val labelExtras = buildString {
            if (headerDetails.isNotEmpty()) append("[$headerDetails]")
            if (size.isNotEmpty()) append("[$size]")
        }
        val quality = getIndexQuality(header)

        val buttons = document.select("div.card-body h2 a.btn, div.card-body a.btn, a.btn[href]")
        if (buttons.isEmpty()) {
            Log.w(tag, "No button links found hrefHost=${runCatching { URI(href).host }.getOrNull()}")
            return
        }

        for (element in buttons) {
            val link = element.attr("href").trim()
            if (link.isBlank()) continue
            val text = element.text().ifBlank { element.attr("id") }

            when {
                text.contains("FSL Server", ignoreCase = true) || text.equals("FSL", ignoreCase = true) || element.attr("id")
                    .equals("fsl", ignoreCase = true) -> {
                    callback.invoke(
                        newExtractorLink(
                            "$referer [FSL Server]",
                            "$referer [FSL Server] $labelExtras",
                            link,
                        ) { this.quality = quality }
                    )
                }

                text.contains("Download File", ignoreCase = true) || element.attr("id").equals("download", ignoreCase = true) -> {
                    callback.invoke(
                        newExtractorLink(
                            "$referer",
                            "$referer $labelExtras",
                            link,
                        ) { this.quality = quality }
                    )
                }

                text.contains("BuzzServer", ignoreCase = true) -> {
                    val buzzResp = app.get("$link/download", referer = link, allowRedirects = false)
                    val dlink = buzzResp.headers["hx-redirect"].orEmpty()
                    if (dlink.isNotBlank()) {
                        callback.invoke(
                            newExtractorLink(
                                "$referer [BuzzServer]",
                                "$referer [BuzzServer] $labelExtras",
                                dlink,
                            ) { this.quality = quality }
                        )
                    } else {
                        Log.w(tag, "BuzzServer: No redirect")
                    }
                }

                text.contains("pixeldra", ignoreCase = true) || text.contains("pixel", ignoreCase = true) -> {
                    val baseUrlLink = getBaseUrl(link)
                    val finalURL = if (link.contains("download", true)) link
                    else "$baseUrlLink/api/file/${link.substringAfterLast("/")}?download"

                    callback(
                        newExtractorLink(
                            "Pixeldrain",
                            "Pixeldrain $labelExtras",
                            finalURL
                        ) { this.quality = quality }
                    )
                }

                text.contains("S3 Server", ignoreCase = true) || element.attr("id").equals("s3", ignoreCase = true) -> {
                    callback.invoke(
                        newExtractorLink(
                            "$referer S3 Server",
                            "$referer S3 Server $labelExtras",
                            link,
                        ) { this.quality = quality }
                    )
                }

                text.contains("FSLv2", ignoreCase = true) -> {
                    callback.invoke(
                        newExtractorLink(
                            "$referer FSLv2",
                            "$referer FSLv2 $labelExtras",
                            link,
                        ) { this.quality = quality }
                    )
                }

                text.contains("Mega Server", ignoreCase = true) -> {
                    callback.invoke(
                        newExtractorLink(
                            "$referer [Mega Server]",
                            "$referer [Mega Server] $labelExtras",
                            link,
                        ) { this.quality = quality }
                    )
                }

                else -> {
                    loadExtractor(link, "", subtitleCallback, callback)
                }
            }
        }
    }

    private fun getIndexQuality(str: String?): Int {
        return Regex("(\\d{3,4})[pP]").find(str.orEmpty())?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: Qualities.P2160.value
    }

    private fun getBaseUrl(url: String): String {
        return try {
            Url(url).let { "${it.protocol.name}://${it.host}" }
        } catch (_: Exception) {
            ""
        }
    }

    fun cleanTitle(title: String): String {
        val parts = title.split(".", "-", "_")

        val qualityTags = listOf(
            "WEBRip", "WEB-DL", "WEB", "BluRay", "HDRip", "DVDRip", "HDTV",
            "CAM", "TS", "R5", "DVDScr", "BRRip", "BDRip", "DVD", "PDTV",
            "HD"
        )

        val audioTags = listOf(
            "AAC", "AC3", "DTS", "MP3", "FLAC", "DD5", "EAC3", "Atmos"
        )

        val subTags = listOf(
            "ESub", "ESubs", "Subs", "MultiSub", "NoSub", "EnglishSub", "HindiSub"
        )

        val codecTags = listOf(
            "x264", "x265", "H264", "HEVC", "AVC"
        )

        val startIndex = parts.indexOfFirst { part ->
            qualityTags.any { tag -> part.contains(tag, ignoreCase = true) }
        }

        val endIndex = parts.indexOfLast { part ->
            subTags.any { tag -> part.contains(tag, ignoreCase = true) } ||
                audioTags.any { tag -> part.contains(tag, ignoreCase = true) } ||
                codecTags.any { tag -> part.contains(tag, ignoreCase = true) }
        }

        return if (startIndex != -1 && endIndex != -1 && endIndex >= startIndex) {
            parts.subList(startIndex, endIndex + 1).joinToString(".")
        } else if (startIndex != -1) {
            parts.subList(startIndex, parts.size).joinToString(".")
        } else {
            parts.takeLast(3).joinToString(".")
        }
    }
}
