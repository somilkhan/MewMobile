package com.nuvio.app.features.downloads

import com.nuvio.app.features.addons.httpGetTextWithHeaders
import com.nuvio.app.features.player.PlayerSubtitleCueParser
import com.nuvio.app.features.player.loadAddonSubtitles
import com.nuvio.app.features.streams.StreamSubtitle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal object DownloadSubtitles {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun prepare(item: DownloadItem, localVideoUri: String): Unit = withContext(Dispatchers.Default) {
        val storage = DownloadSubtitleStorage(localVideoUri)
        val manifest = readManifest(storage)
        var saved = manifest.tracks
            .filter { storage.localFileUri(it.fileName) != null }
            .distinctBy { it.sourceUrl }
            .toList()
        if (manifest.complete && saved.size == manifest.tracks.size) return@withContext
        var nextFileIndex = (saved.maxOfOrNull { it.fileName.substringBefore('.').toIntOrNull() ?: -1 } ?: -1) + 1
        val addonSubtitles = loadAddonSubtitles(item.subtitleRequests).map {
            StreamSubtitle(url = it.url, language = it.language, name = it.display)
        }
        val pending = (item.sourceSubtitles + addonSubtitles)
            .distinctBy { it.url }
            .filter { subtitle ->
                (subtitle.url.startsWith("https://", true) || subtitle.url.startsWith("http://", true)) &&
                    saved.none { it.sourceUrl == subtitle.url }
            }
        var hadFailure = false
        for (batch in pending.chunked(4)) {
            val fetched = coroutineScope {
                batch.map { subtitle ->
                    async {
                        val body = try {
                            withTimeoutOrNull(15_000L) {
                                httpGetTextWithHeaders(subtitle.url, subtitle.headers.orEmpty())
                            }?.takeIf { it.isNotBlank() && PlayerSubtitleCueParser.parse(it, subtitle.url).isNotEmpty() }
                        } catch (error: Exception) {
                            if (error is CancellationException) throw error
                            null
                        }
                        subtitle to body
                    }
                }.awaitAll()
            }
            for ((subtitle, body) in fetched) {
                currentCoroutineContext().ensureActive()
                if (body == null) {
                    hadFailure = true
                    continue
                }
                val extension = PlayerSubtitleCueParser.fileExtension(body, subtitle.url)
                val fileName = "${nextFileIndex++}.$extension"
                try {
                    storage.write(fileName, body)
                    // One track per source: a retry replaces the old entry instead
                    // of appending a duplicate.
                    val track = DownloadedSubtitle(subtitle.url, fileName, subtitle.language, subtitle.name)
                    saved = mergeDownloadedSubtitle(saved, track)
                    storage.write("manifest.json", json.encodeToString(SubtitleManifest(tracks = saved)))
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    hadFailure = true
                }
            }
        }
        currentCoroutineContext().ensureActive()
        // Only a run where every pending source succeeded may be marked complete;
        // otherwise the failed sources stay pending for the next attempt. With
        // nothing pending and an incomplete manifest, a previously failed source
        // may simply have disappeared from the addon list: do not claim success.
        val complete = downloadedSubtitleManifestComplete(
            hadFailure = hadFailure,
            attemptedPending = pending.isNotEmpty(),
            previouslyComplete = manifest.complete,
        )
        runCatching {
            storage.write(
                "manifest.json",
                json.encodeToString(SubtitleManifest(complete = complete, tracks = saved)),
            )
        }
        Unit
    }

    fun localSubtitles(localVideoUri: String): List<StreamSubtitle> {
        val storage = DownloadSubtitleStorage(localVideoUri)
        return readManifest(storage).tracks.mapNotNull { track ->
            val uri = storage.localFileUri(track.fileName) ?: return@mapNotNull null
            StreamSubtitle(url = uri, language = track.language, name = track.name)
        }
    }

    private fun readManifest(storage: DownloadSubtitleStorage): SubtitleManifest =
        runCatching {
            storage.read("manifest.json")?.let { json.decodeFromString<SubtitleManifest>(it) }
        }.getOrNull() ?: SubtitleManifest()
}

@Serializable
private data class SubtitleManifest(
    val complete: Boolean = false,
    val tracks: List<DownloadedSubtitle> = emptyList(),
)

@Serializable
internal data class DownloadedSubtitle(
    val sourceUrl: String,
    val fileName: String,
    val language: String,
    val name: String? = null,
)

/** Adds [track], replacing any earlier track from the same source URL. */
internal fun mergeDownloadedSubtitle(
    tracks: List<DownloadedSubtitle>,
    track: DownloadedSubtitle,
): List<DownloadedSubtitle> = tracks.filterNot { it.sourceUrl == track.sourceUrl } + track

/**
 * `complete` only when every pending source succeeded. If nothing was pending and
 * the manifest was not complete, keep it incomplete: a previously failed source
 * may have disappeared from the addon list instead of being fixed.
 */
internal fun downloadedSubtitleManifestComplete(
    hadFailure: Boolean,
    attemptedPending: Boolean,
    previouslyComplete: Boolean,
): Boolean = !hadFailure && (attemptedPending || previouslyComplete)

internal expect class DownloadSubtitleStorage(localVideoUri: String) {
    fun read(fileName: String): String?
    fun write(fileName: String, text: String)
    fun localFileUri(fileName: String): String?
    fun remove()
}
