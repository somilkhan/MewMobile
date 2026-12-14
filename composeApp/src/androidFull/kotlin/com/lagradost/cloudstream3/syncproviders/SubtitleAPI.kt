package com.lagradost.cloudstream3.syncproviders

import com.lagradost.cloudstream3.subtitles.AbstractSubtitleEntities.SubtitleEntity
import com.lagradost.cloudstream3.subtitles.AbstractSubtitleEntities.SubtitleSearch
import com.lagradost.cloudstream3.subtitles.SubtitleResource

/**
 * Host shim for upstream `SubtitleAPI` (recloudstream @ 3496e5f). Faithful surface;
 * operations throw NotImplementedError like an unconfigured upstream service.
 */
abstract class SubtitleAPI : AuthAPI() {
    @Throws(Exception::class)
    open suspend fun search(auth: AuthData?, query: SubtitleSearch): List<SubtitleEntity>? =
        throw NotImplementedError()

    @Throws(Exception::class)
    open suspend fun load(auth: AuthData?, subtitle: SubtitleEntity): String? =
        throw NotImplementedError()

    @Throws(Exception::class)
    open suspend fun SubtitleResource.getResources(auth: AuthData?, subtitle: SubtitleEntity) {
        this.addUrl(load(auth, subtitle))
    }

    @Throws(Exception::class)
    suspend fun resource(auth: AuthData?, subtitle: SubtitleEntity): SubtitleResource {
        return SubtitleResource().apply {
            this.getResources(auth, subtitle)
        }
    }
}

/** Stateless safe abstraction of SubtitleAPI (upstream shape, uncached in Mew). */
class SubtitleRepo(override val api: SubtitleAPI) : AuthRepo(api) {
    @Throws(Exception::class)
    suspend fun search(query: SubtitleSearch): Result<List<SubtitleEntity>> = runCatching {
        api.search(freshAuth(), query) ?: emptyList()
    }

    @Throws(Exception::class)
    suspend fun resource(data: SubtitleEntity): Result<SubtitleResource> = runCatching {
        api.resource(freshAuth(), data)
    }
}
