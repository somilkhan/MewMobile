package com.nuvio.app.features.sources.catalog

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface RecommendedSourceStateStorage {
    fun load(): String?
    fun save(payload: String)
}

class InMemoryRecommendedSourceStateStorage : RecommendedSourceStateStorage {
    private var payload: String? = null

    override fun load(): String? = payload

    override fun save(payload: String) {
        this.payload = payload
    }
}

class RecommendedSourceStateStore(
    private val storage: RecommendedSourceStateStorage = InMemoryRecommendedSourceStateStorage(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun getState(): RecommendedSourceState {
        val raw = storage.load()?.trim().orEmpty()
        if (raw.isEmpty()) return RecommendedSourceState()
        val stored = runCatching {
            json.decodeFromString<StoredRecommendedSourceState>(raw)
        }.getOrNull() ?: return RecommendedSourceState()
        return RecommendedSourceState(
            dismissedDefaultIds = normalizeIds(stored.dismissedDefaultIds),
        )
    }

    fun isDismissed(sourceId: String): Boolean {
        val normalized = sourceId.trim()
        if (normalized.isEmpty()) return false
        return normalized in getState().dismissedDefaultIds
    }

    fun dismiss(sourceId: String): RecommendedSourceState {
        val normalized = sourceId.trim()
        if (normalized.isEmpty()) return getState()
        val current = getState()
        if (normalized in current.dismissedDefaultIds) return current
        val updated = current.copy(dismissedDefaultIds = current.dismissedDefaultIds + normalized)
        persist(updated)
        return updated
    }

    fun restore(sourceId: String): RecommendedSourceState {
        val normalized = sourceId.trim()
        if (normalized.isEmpty()) return getState()
        val current = getState()
        if (normalized !in current.dismissedDefaultIds) return current
        val updated = current.copy(dismissedDefaultIds = current.dismissedDefaultIds - normalized)
        persist(updated)
        return updated
    }

    fun clear(): RecommendedSourceState {
        val cleared = RecommendedSourceState()
        persist(cleared)
        return cleared
    }

    private fun persist(state: RecommendedSourceState) {
        storage.save(
            json.encodeToString(
                StoredRecommendedSourceState(
                    dismissedDefaultIds = normalizeIds(state.dismissedDefaultIds),
                ),
            ),
        )
    }

    private fun normalizeIds(ids: Set<String>): Set<String> =
        ids.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    @Serializable
    private data class StoredRecommendedSourceState(
        val dismissedDefaultIds: Set<String> = emptySet(),
    )
}
