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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

private val cloudStreamDetailsLog = Logger.withTag("CloudStreamDetails")

internal fun isCloudStreamRouteAllowed(id: String): Boolean {
    if (parseCloudStreamRouteId(id) == null) return true
    TmdbSettingsRepository.ensureLoaded()
    return isCloudStreamDiscoveryAllowed(TmdbSettingsRepository.snapshot().enabled)
}

/**
 * Loads CloudStream details as a [Result] so the real provider failure is propagated
 * (sanitized: provider display name + reason, URLs stripped) instead of being
 * discarded to null. Caller cancellation still propagates as CancellationException.
 *
 * No outer timeout here: the provider hint (MainAPI.loadTimeoutMs) is not accessible
 * at this layer, and the inner load-stage timeout is the source of truth
 * (CloudStreamModels.cloudStreamLoadStageTimeoutMs: provider hint clamped to
 * [5s, 480s], enforced by the runtime's withTimeout; F-A4 maps an inner timeout
 * while the caller is active to an ordinary Result failure, so it surfaces as a
 * specific provider error and Retry works). The previous fixed 120s outer cap
 * killed loads whose hint legitimately allowed up to 480s. Hang-time implication:
 * Dex loads are bounded by the inner <=480s clamp; the built-in non-Dex provider
 * (KickTr) caps its own load stage with the same Models computation (no hint).
 */
internal suspend fun loadCloudStreamMetaDetails(
    route: CloudStreamRouteData,
    requestedType: String,
    requestedRouteId: String,
): Result<MetaDetails> {
    val loadResult = try {
        CloudStreamRepository.load(route.providerId, route.data)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        return Result.failure(sanitizedCloudStreamDetailFailure(route.providerId, e))
    }
    val item = loadResult.getOrElse { error ->
        return Result.failure(sanitizedCloudStreamDetailFailure(route.providerId, error))
    }
    val meta = try {
        item.toMetaDetails(requestedRouteId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        return Result.failure(sanitizedCloudStreamDetailFailure(route.providerId, e))
    }
    // Device discriminator for the blank-details bug: requested (type, id) vs
    // produced (meta.type, meta.id), plus kind/length only for the requested
    // route data vs the playback data (item.data) — never the raw values.
    cloudStreamDetailsLog.d {
        "CS details load: requestedType=$requestedType requestedIdLength=${requestedRouteId.length} " +
            "requestedDataKind=${cloudStreamRouteDataKind(route.data)} requestedDataLength=${route.data.length} " +
            "producedType=${meta.type} producedIdLength=${meta.id.length} idsMatch=${meta.id == requestedRouteId} " +
            "playbackDataKind=${cloudStreamRouteDataKind(item.data)} playbackDataLength=${item.data.length}"
    }
    // Opt-in add-on presentation (MewCloudStreamAddonMetadata.kt). OFF returns `meta`
    // untouched; ON never fails the load: any add-on problem keeps the CloudStream meta.
    val presented = try {
        MewCloudStreamAddonMetadata.enrichForDetails(item, meta)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        meta
    }
    return Result.success(presented)
}

/**
 * Add-on metadata that arrived after the details page already painted [shown], or null.
 * Called by MetaDetailsRepository's CloudStream branch to swap presentation in place.
 */
internal suspend fun awaitLateCloudStreamAddonMeta(shown: MetaDetails): MetaDetails? =
    try {
        MewCloudStreamAddonMetadata.awaitLate(shown)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        null
    }

/**
 * Lightweight meta lookup for a CloudStream route (Home hero, player/stream logo).
 *
 * Before this, [MetaDetailsRepository.fetchLightweight] only knew Stremio manifests and
 * TMDB, so a CloudStream id always came back Unavailable and the Home hero drew the
 * provider's SearchResponse thumbnail full screen (blurry). UPSTREAM: HomeViewModel loads
 * a LoadResponse for every hero preview item and HomeScrollAdapter draws
 * `backgroundPosterUrl ?: posterUrl`; this gives Mew the same LoadResponse artwork.
 * [CloudStreamRepository.load] caches the result, so opening the title afterwards does
 * not hit the provider again. Returns null for ids that are not CloudStream routes.
 */
internal suspend fun fetchLightweightCloudStreamMeta(type: String, id: String): MetaLookupOutcome? {
    val route = parseCloudStreamRouteId(id) ?: return null
    if (!isCloudStreamRouteAllowed(id)) return MetaLookupOutcome.Unavailable
    val meta = loadCloudStreamMetaDetails(route, type, id).getOrNull() ?: return MetaLookupOutcome.Failed
    // Opt-in add-on metadata: the Home hero keeps the first lightweight meta it gets per
    // item, so a slow add-on must not leave it on the raw CloudStream name/artwork. Wait
    // (bounded) for the in-flight enrichment; OFF or already-enriched returns at once.
    val late = withTimeoutOrNull(LIGHTWEIGHT_ADDON_META_WAIT_MS) { awaitLateCloudStreamAddonMeta(meta) }
    return MetaLookupOutcome.Loaded(late ?: meta)
}

/** Extra wait for add-on metadata in lightweight lookups (hero allows 25 s per item). */
internal const val LIGHTWEIGHT_ADDON_META_WAIT_MS = 12_000L

private fun cloudStreamProviderDisplayName(providerId: String): String {
    val pluginName = CloudStreamRepository.uiState.value.plugins
        .firstOrNull { it.metadata.id.value == providerId }
        ?.metadata?.name
        ?.takeIf { it.isNotBlank() }
    if (pluginName != null) return pluginName
    // providerId is "<repo url>#<internal name>"; only the internal-name segment is a
    // display-safe fallback — never expose the repository URL itself.
    val internalName = providerId.substringAfterLast('#')
        .takeIf { providerId.contains('#') && it.isNotBlank() }
    return internalName ?: "CloudStream"
}

private val cloudStreamUrlInErrorRegex = Regex("""https?://[^\s"']+""")
private val cloudStreamMagnetInErrorRegex = Regex("""(?i)magnet:\?[^\s"']+""")
private val cloudStreamBearerInErrorRegex = Regex("""(?i)\bBearer\s+[^\s"']+""")
private val cloudStreamTokenAssignmentRegex =
    Regex("""(?i)\b(access_?token|refresh_?token|auth_?token|token|api_?key|apikey|secret|password)\s*[:=]\s*[^\s,;"']+""")

private fun sanitizedCloudStreamDetailFailure(providerId: String, error: Throwable): Throwable {
    val providerName = cloudStreamProviderDisplayName(providerId)
    val reason = error.message
        ?.replace(cloudStreamMagnetInErrorRegex, "[magnet]")
        ?.replace(cloudStreamUrlInErrorRegex, "[url]")
        ?.replace(cloudStreamBearerInErrorRegex, "Bearer [token]")
        ?.replace(cloudStreamTokenAssignmentRegex, "$1=[token]")
        ?.replace('\n', ' ')
        ?.trim()
        ?.take(160)
        ?.takeIf { it.isNotBlank() }
    cloudStreamDetailsLog.w {
        "CS details load failed provider=$providerName errorClass=${error.javaClass.simpleName}"
    }
    val message = if (reason != null) {
        "CloudStream provider $providerName failed: $reason"
    } else {
        "CloudStream provider $providerName failed (${error.javaClass.simpleName})"
    }
    // Sanitized message only — the raw cause (may embed URLs/tokens) is not attached.
    return IllegalStateException(message)
}

private fun cloudStreamRouteDataKind(data: String): String = when {
    data.isBlank() -> "blank"
    data.startsWith("http://", ignoreCase = true) ||
        data.startsWith("https://", ignoreCase = true) -> "url"
    data.startsWith("[") -> "json-array"
    data.startsWith("{") -> "json-object"
    else -> "other"
}
