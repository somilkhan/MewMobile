package com.nuvio.app.features.downloads

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DownloadWifiPolicyTest {
    private fun item(
        id: String,
        status: DownloadStatus = DownloadStatus.Queued,
        queueMode: DownloadQueueMode = DownloadQueueMode.AllAtOnce,
        createdAt: Long = 0,
        show: String? = "show",
        episode: Int? = 1,
    ) = DownloadItem(
        id = id,
        contentType = if (episode == null) "movie" else "series",
        parentMetaId = show.orEmpty(),
        parentMetaType = if (episode == null) "movie" else "series",
        videoId = id,
        title = id,
        seasonNumber = episode?.let { 1 },
        episodeNumber = episode,
        streamTitle = "stream",
        providerName = "provider",
        sourceUrl = "https://example.test/video.mkv",
        fileName = "$id.mkv",
        status = status,
        queueMode = queueMode,
        createdAtEpochMs = createdAt,
        updatedAtEpochMs = createdAt,
    )

    @Test
    fun oneAtATimeQueueModeBlocksConcurrentStartEvenAcrossDifferentShows() {
        val policy = DownloadQueuePolicy(maxDownloads = 4, maxEpisodesPerShow = 2, maxShows = 3, isNetworkAllowed = true)
        val running = listOf(
            item("running", status = DownloadStatus.Downloading, queueMode = DownloadQueueMode.OneAtATime, show = "showA"),
        )
        assertFalse(policy.canStart("showB", running, DownloadQueueMode.AllAtOnce))
        assertFalse(policy.canStart(null, running, DownloadQueueMode.OneAtATime))

        val runningAllAtOnce = listOf(
            item("running", status = DownloadStatus.Downloading, queueMode = DownloadQueueMode.AllAtOnce, show = "showA"),
        )
        assertFalse(policy.canStart("showB", runningAllAtOnce, DownloadQueueMode.OneAtATime))
        assertTrue(policy.canStart("showB", runningAllAtOnce, DownloadQueueMode.AllAtOnce))
    }

    @Test
    fun nextToStartSkipsOneAtATimeWhenAnotherDownloadIsActive() {
        val items = listOf(
            item("running", status = DownloadStatus.Downloading, queueMode = DownloadQueueMode.AllAtOnce, show = "showA", createdAt = 1),
            item("queued-seq", status = DownloadStatus.Queued, queueMode = DownloadQueueMode.OneAtATime, show = "showB", createdAt = 2),
        )
        val policy = DownloadQueuePolicy(maxDownloads = 3, maxEpisodesPerShow = 2, maxShows = 3, isNetworkAllowed = true)
        assertNull(policy.nextToStart(items))

        val idleItems = listOf(
            item("queued-seq", status = DownloadStatus.Queued, queueMode = DownloadQueueMode.OneAtATime, show = "showB", createdAt = 2),
        )
        assertEquals("queued-seq", policy.nextToStart(idleItems)?.id)
    }
}
