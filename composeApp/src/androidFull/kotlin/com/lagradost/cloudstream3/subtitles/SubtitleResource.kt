package com.lagradost.cloudstream3.subtitles

/**
 * Minimal host shim for upstream `SubtitleResource` (recloudstream @ 3496e5f,
 * `subtitles/AbstractSubProvider.kt`). Collects subtitle URLs like upstream;
 * file download/unzip hosting is not provided by Mew.
 */
class SubtitleResource {
    data class SingleSubtitleResource(
        val name: String?,
        val url: String,
    )

    private val mutableResources: MutableList<SingleSubtitleResource> = mutableListOf()

    val resources: List<SingleSubtitleResource>
        get() = mutableResources.toList()

    fun addUrl(url: String?) {
        if (!url.isNullOrBlank()) {
            mutableResources += SingleSubtitleResource(name = null, url = url)
        }
    }
}
