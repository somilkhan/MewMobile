package com.nuvio.app.features.builtinsources

import com.nuvio.app.core.logging.InAppLogger
import com.nuvio.app.features.profiles.ProfileRepository
import com.nuvio.app.features.streams.StreamBehaviorHints
import com.nuvio.app.features.streams.StreamItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeout

/** Platform storage for [BuiltInSourcesRepository]: one JSON string per profile. */
internal expect object BuiltInSourcesStorage {
    fun load(): String?
    fun save(payload: String)
}

internal data class BuiltInSourcesUiState(
    val preferences: BuiltInSourcePreferences = BuiltInSourcePreferences(),
    /** Every bundled source in the user's order. */
    val sources: List<BuiltInSource> = emptyList(),
    val health: Map<String, BuiltInSourceHealth> = emptyMap(),
    /** Ids whose Test button is running. */
    val testing: Set<String> = emptySet(),
)

internal object BuiltInSourcesRepository {
    private const val LOG_TAG = "Streams/BuiltIn"

    /** Every built-in source, in default order. Add new ones at the end. */
    private val registry: List<BuiltInSource> = listOf(InternetArchiveSource(), WikimediaCommonsSource())

    private val _uiState = MutableStateFlow(BuiltInSourcesUiState(sources = registry))
    /** Profile whose choices are loaded; choices are saved per profile. */
    private var loadedProfileId: Int? = null

    val uiState: StateFlow<BuiltInSourcesUiState>
        get() {
            ensureLoaded()
            return _uiState.asStateFlow()
        }

    fun ensureLoaded() {
        val profileId = ProfileRepository.activeProfileId
        if (loadedProfileId == profileId) return
        loadedProfileId = profileId
        val preferences = BuiltInSourcePreferences.decode(runCatching { BuiltInSourcesStorage.load() }.getOrNull())
        _uiState.update { it.copy(preferences = preferences, sources = preferences.ordered(registry)) }
    }

    /** Enabled, ready sources that answer for [type], in the user's order. */
    fun activeSourcesFor(type: String): List<BuiltInSource> {
        ensureLoaded()
        val state = _uiState.value
        if (!state.preferences.enabled) return emptyList()
        return state.sources.filter { source ->
            state.preferences.isSourceEnabled(source) &&
                source.supports(type) &&
                source.readiness() == BuiltInSourceReadiness.Ready
        }
    }

    fun setAllEnabled(enabled: Boolean) = updatePreferences { it.copy(enabled = enabled) }

    fun setSourceEnabled(sourceId: String, enabled: Boolean) =
        updatePreferences { it.withSourceEnabled(sourceId, enabled) }

    fun move(sourceId: String, delta: Int) = updatePreferences { it.moved(registry, sourceId, delta) }

    private fun updatePreferences(change: (BuiltInSourcePreferences) -> BuiltInSourcePreferences) {
        ensureLoaded()
        val next = change(_uiState.value.preferences)
        if (next == _uiState.value.preferences) return
        _uiState.update { it.copy(preferences = next, sources = next.ordered(registry)) }
        runCatching { BuiltInSourcesStorage.save(next.encode()) }
            .onFailure { InAppLogger.warn(LOG_TAG, "Could not save built-in source settings: ${InAppLogger.throwableSummary(it)}") }
    }

    /**
     * Runs one source with its timeout, records its health and returns its streams as
     * stream-screen items. Failures become an empty list plus a health entry, never a crash.
     */
    suspend fun run(source: BuiltInSource, request: BuiltInSourceRequest): BuiltInSourceRunResult {
        val started = nowMs()
        InAppLogger.info(LOG_TAG, "Searching source=${source.id} type=${request.type} year=${request.year ?: -1}")
        val outcome = try {
            val streams = withTimeout(source.timeoutMs) { source.resolve(request) }
            BuiltInSourceRunResult(
                streams = streams.map { it.toStreamItem(source) },
                health = BuiltInSourceHealth(
                    status = if (streams.isEmpty()) BuiltInSourceStatus.NoResults else BuiltInSourceStatus.Working,
                    resultCount = streams.size,
                ),
            )
        } catch (error: TimeoutCancellationException) {
            BuiltInSourceRunResult(
                streams = emptyList(),
                health = BuiltInSourceHealth(status = BuiltInSourceStatus.TimedOut, error = "${source.name} timed out"),
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            BuiltInSourceRunResult(
                streams = emptyList(),
                health = BuiltInSourceHealth(
                    status = BuiltInSourceStatus.Failed,
                    error = InAppLogger.throwableSummary(error).take(160),
                ),
            )
        }
        val finished = nowMs()
        val health = outcome.health.copy(durationMs = finished - started, checkedAtEpochMs = finished)
        _uiState.update { it.copy(health = it.health + (source.id to health)) }
        InAppLogger.info(
            LOG_TAG,
            "Finished source=${source.id} status=${health.status} count=${health.resultCount} ms=${health.durationMs}" +
                (health.error?.let { " error=$it" } ?: ""),
        )
        return outcome.copy(health = health)
    }

    /** Runs a source against its known-good sample title, for the Test button. */
    suspend fun test(sourceId: String): BuiltInSourceHealth? {
        ensureLoaded()
        val source = registry.firstOrNull { it.id == sourceId } ?: return null
        if (sourceId in _uiState.value.testing) return _uiState.value.health[sourceId]
        _uiState.update { it.copy(testing = it.testing + sourceId) }
        return try {
            run(source, source.testRequest).health
        } finally {
            _uiState.update { it.copy(testing = it.testing - sourceId) }
        }
    }

    private fun nowMs(): Long = kotlin.time.Clock.System.now().toEpochMilliseconds()
}

internal data class BuiltInSourceRunResult(
    val streams: List<StreamItem>,
    val health: BuiltInSourceHealth,
)

internal fun BuiltInStream.toStreamItem(source: BuiltInSource): StreamItem =
    StreamItem(
        name = source.name,
        title = title,
        description = description,
        url = url,
        sourceName = source.name,
        addonName = source.name,
        addonId = builtInSourceGroupId(source.id),
        behaviorHints = StreamBehaviorHints(
            bingeGroup = "mew-builtin-${source.id}",
            filename = filename,
            videoSize = sizeBytes,
        ),
    )
