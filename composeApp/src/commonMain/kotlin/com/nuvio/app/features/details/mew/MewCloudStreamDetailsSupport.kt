package com.nuvio.app.features.details

// Mew: CloudStream detail routing (TMDB gate, detail timeout, provider load).
// Kept out of the upstream MetaDetailsRepository.kt (same package, so callers are
// unchanged) to keep luq merges conflict-free. See MEW_INTEGRATION.md.

import co.touchlab.kermit.Logger
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.cloudstream.CloudStreamRouteData
import com.nuvio.app.features.cloudstream.isCloudStreamDiscoveryAllowed
import com.nuvio.app.features.cloudstream.parseCloudStreamRouteId
import com.nuvio.app.features.cloudstream.toMetaDetails
import com.nuvio.app.features.tmdb.TmdbSettingsRepository
import kotlinx.coroutines.withTimeoutOrNull

internal const val CLOUDSTREAM_DETAIL_TIMEOUT_MS = 120_000L

private val cloudStreamDetailsLog = Logger.withTag("CloudStreamDetails")

internal fun isCloudStreamRouteAllowed(id: String): Boolean {
    if (parseCloudStreamRouteId(id) == null) return true
    TmdbSettingsRepository.ensureLoaded()
    return isCloudStreamDiscoveryAllowed(TmdbSettingsRepository.snapshot().enabled)
}

internal suspend fun loadCloudStreamMetaDetails(
    route: CloudStreamRouteData,
    requestedType: String,
    requestedRouteId: String,
): MetaDetails? =
    withTimeoutOrNull(CLOUDSTREAM_DETAIL_TIMEOUT_MS) {
        val item = CloudStreamRepository.load(route.providerId, route.data).getOrNull()
        item?.let { loaded ->
            val meta = loaded.toMetaDetails(requestedRouteId)
            // Device discriminator for the blank-details bug: requested (type, id) vs
            // produced (meta.type, meta.id), plus kind/length only for the requested
            // route data vs the playback data (item.data) — never the raw values.
            cloudStreamDetailsLog.d {
                "CS details load: requestedType=$requestedType requestedIdLength=${requestedRouteId.length} " +
                    "requestedDataKind=${cloudStreamRouteDataKind(route.data)} requestedDataLength=${route.data.length} " +
                    "producedType=${meta.type} producedIdLength=${meta.id.length} idsMatch=${meta.id == requestedRouteId} " +
                    "playbackDataKind=${cloudStreamRouteDataKind(loaded.data)} playbackDataLength=${loaded.data.length}"
            }
            meta
        }
    }

private fun cloudStreamRouteDataKind(data: String): String = when {
    data.isBlank() -> "blank"
    data.startsWith("http://", ignoreCase = true) ||
        data.startsWith("https://", ignoreCase = true) -> "url"
    data.startsWith("[") -> "json-array"
    data.startsWith("{") -> "json-object"
    else -> "other"
}
