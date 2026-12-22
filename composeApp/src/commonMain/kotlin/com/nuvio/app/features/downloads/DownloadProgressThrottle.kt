package com.nuvio.app.features.downloads

internal const val DOWNLOAD_PROGRESS_THROTTLE_MS = 250L

/** Fraction of the total size that may bypass the time throttle. */
internal const val DOWNLOAD_PROGRESS_MIN_FRACTION = 0.01

internal data class DownloadProgressSample(
    val downloadedBytes: Long,
    val totalBytes: Long?,
)

/**
 * Coalesces the high-frequency byte callbacks of a download transfer into at most one
 * update per [minIntervalMs], or earlier when progress advanced by [minFractionDelta]
 * of the total size. One instance lives per download and is dropped when it ends.
 */
internal class DownloadProgressThrottle(
    private val minIntervalMs: Long = DOWNLOAD_PROGRESS_THROTTLE_MS,
    private val minFractionDelta: Double = DOWNLOAD_PROGRESS_MIN_FRACTION,
) {
    private var lastPublishedAt: Long? = null
    private var lastPublished: DownloadProgressSample? = null
    private var pending: DownloadProgressSample? = null

    /** Returns the sample to publish now, or null when it should be coalesced. */
    fun onProgress(downloadedBytes: Long, totalBytes: Long?, nowMillis: Long): DownloadProgressSample? {
        val sample = DownloadProgressSample(
            downloadedBytes = downloadedBytes.coerceAtLeast(0L),
            totalBytes = totalBytes?.takeIf { it > 0L },
        )
        pending = sample
        if (sample == lastPublished) return null
        if (!shouldPublish(sample, nowMillis)) return null
        return publish(sample, nowMillis)
    }

    /** Publishes the latest coalesced sample; call once when the transfer ends. */
    fun flush(nowMillis: Long): DownloadProgressSample? {
        val sample = pending ?: return null
        if (sample == lastPublished) {
            pending = null
            return null
        }
        return publish(sample, nowMillis)
    }

    private fun shouldPublish(sample: DownloadProgressSample, nowMillis: Long): Boolean {
        val lastAt = lastPublishedAt ?: return true
        if (nowMillis - lastAt >= minIntervalMs) return true
        val total = sample.totalBytes ?: return false
        val previous = lastPublished?.downloadedBytes ?: return false
        val delta = sample.downloadedBytes - previous
        return delta > 0L && delta.toDouble() / total.toDouble() >= minFractionDelta
    }

    private fun publish(sample: DownloadProgressSample, nowMillis: Long): DownloadProgressSample {
        lastPublished = sample
        lastPublishedAt = nowMillis
        pending = null
        return sample
    }
}
