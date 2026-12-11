package com.nuvio.app.features.downloads

import com.nuvio.app.core.logging.InAppLogger
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.MetaVideo
import com.nuvio.app.features.profiles.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** One planned episode (or a movie) with the source chosen for it. */
internal data class BatchQueueItem(
    val season: Int,
    val episode: MetaVideo,
    val option: DownloadSourceOption,
)

/**
 * Turns the sources chosen in the batch download dialog into downloads,
 * through the same enqueue path as the episode download sheet.
 */
internal object BatchDownloadQueuer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Parent of every running queue job; replaced when queued work must stop. */
    private var queueJob = SupervisorJob()

    fun queue(meta: MetaDetails, items: List<BatchQueueItem>) {
        val startingProfileId = ProfileRepository.activeProfileId
        val queueMode = EpisodeDownloadSettingsStorage.load().downloadMode
        scope.launch(queueJob) {
            for (item in items) {
                if (ProfileRepository.activeProfileId != startingProfileId) break
                val target = meta.episodeDownloadTargetFor(item.episode, item.season)
                val result = try {
                    EpisodeDownloadCoordinator.enqueue(
                        contentType = meta.type,
                        parentMetaId = meta.id,
                        parentMetaType = meta.type,
                        title = meta.name,
                        logo = meta.logo,
                        poster = meta.poster,
                        background = meta.background,
                        targets = listOf(target),
                        selectedOption = item.option,
                        queueMode = queueMode,
                    )
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    InAppLogger.warn("Downloads/Batch", "enqueue failed for S${target.seasonNumber}E${target.episodeNumber}: ${error.message}")
                    null
                }
                if (result == null || result.started + result.replaced == 0) {
                    InAppLogger.warn("Downloads/Batch", "enqueue returned nothing for S${target.seasonNumber}E${target.episodeNumber}")
                }
            }
        }
    }

    /** Stops queue work that hasn't finished, e.g. when the profile changes. */
    fun clearLocalState() {
        queueJob.cancel()
        queueJob = SupervisorJob()
    }
}
