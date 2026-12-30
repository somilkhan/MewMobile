package com.nuvio.app.features.cloudstream

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/**
 * Bounded TTL + LRU cache shared by the CloudStream result caches (main page,
 * search, load, loadLinks). Thread-safe and non-suspending, so a profile switch
 * can clear it unconditionally instead of skipping the clear when a request
 * happens to hold the lock.
 */
internal class CloudStreamTtlLruCache<K : Any, V : Any>(
    private val maxEntries: Int,
    private val ttlMs: Long,
    private val now: () -> Long,
) {
    private class Entry<V>(val value: V, val expiresAtEpochMs: Long)

    private val lock = SynchronizedObject()
    // Insertion order is the LRU order: hits are re-inserted at the end.
    private val entries = LinkedHashMap<K, Entry<V>>()

    init {
        require(maxEntries > 0) { "maxEntries must be positive" }
    }

    val size: Int get() = synchronized(lock) { entries.size }

    fun get(key: K): V? = synchronized(lock) {
        val entry = entries.remove(key) ?: return@synchronized null
        if (entry.expiresAtEpochMs <= now()) return@synchronized null
        entries[key] = entry
        entry.value
    }

    fun put(key: K, value: V) {
        putAll(listOf(key), value)
    }

    /** Stores one value under several keys (e.g. request data and canonical data). */
    fun putAll(keys: Collection<K>, value: V) {
        synchronized(lock) {
            val entry = Entry(value, now() + ttlMs)
            keys.forEach { key ->
                entries.remove(key)
                entries[key] = entry
            }
            while (entries.size > maxEntries) {
                entries.remove(entries.keys.first())
            }
        }
    }

    fun clear() {
        synchronized(lock) { entries.clear() }
    }
}

/**
 * Serializes CloudStream state persistence off the caller thread.
 *
 * - Writes are conflated per profile (only the newest snapshot of a profile is
 *   written), but a pending write for profile A is never dropped because
 *   profile B was saved afterwards.
 * - A sequence number per profile guarantees that an older snapshot can never
 *   overwrite a newer one, even when [flush] races with a scheduled drain.
 * - [discardPendingAndRun] drops queued writes and runs its block while no
 *   write can be in progress, so a sign-out wipe cannot be undone by a write
 *   that was still queued.
 */
internal class CloudStreamStateWriter<T>(
    private val schedule: (() -> Unit) -> Unit,
    private val write: (profileId: Int, snapshot: T) -> Unit,
    private val onWriteFailure: (Throwable) -> Unit = {},
) {
    private class Pending<T>(val sequence: Long, val generation: Long, val snapshot: T)

    private val queueLock = SynchronizedObject()
    private val writeLock = SynchronizedObject()
    private val pending = LinkedHashMap<Int, Pending<T>>()
    private val lastWrittenSequence = mutableMapOf<Int, Long>()
    private var nextSequence = 0L
    private var generation = 0L
    private var drainScheduled = false

    fun submit(profileId: Int, snapshot: T) {
        synchronized(queueLock) {
            nextSequence += 1
            pending[profileId] = Pending(nextSequence, generation, snapshot)
        }
        scheduleDrainIfNeeded()
    }

    /** Writes everything still pending on the calling thread. */
    fun flush() {
        drainAll()
    }

    fun hasPending(profileId: Int): Boolean = synchronized(queueLock) { profileId in pending }

    fun discardPendingAndRun(block: () -> Unit) {
        synchronized(writeLock) {
            synchronized(queueLock) {
                generation += 1
                pending.clear()
                lastWrittenSequence.clear()
            }
            block()
        }
    }

    private fun scheduleDrainIfNeeded() {
        val shouldSchedule = synchronized(queueLock) {
            if (drainScheduled || pending.isEmpty()) {
                false
            } else {
                drainScheduled = true
                true
            }
        }
        if (!shouldSchedule) return
        try {
            schedule(::scheduledDrain)
        } catch (error: Throwable) {
            synchronized(queueLock) { drainScheduled = false }
            // Never lose a write because the scheduler refused it.
            drainAll()
        }
    }

    private fun scheduledDrain() {
        try {
            drainAll()
        } finally {
            synchronized(queueLock) { drainScheduled = false }
            // A submit that arrived while this drain was finishing saw
            // drainScheduled == true and did not schedule; pick it up now.
            scheduleDrainIfNeeded()
        }
    }

    private fun drainAll() {
        while (true) {
            val next: Pair<Int, Pending<T>> = synchronized(queueLock) {
                val key = pending.keys.firstOrNull()
                if (key == null) null else key to pending.remove(key)!!
            } ?: break
            val profileId = next.first
            val item = next.second
            synchronized(writeLock) {
                val stale = synchronized(queueLock) {
                    item.generation != generation ||
                        (lastWrittenSequence[profileId] ?: 0L) > item.sequence
                }
                if (!stale) {
                    try {
                        write(profileId, item.snapshot)
                        synchronized(queueLock) { lastWrittenSequence[profileId] = item.sequence }
                    } catch (error: Throwable) {
                        onWriteFailure(error)
                    }
                }
            }
        }
    }
}

/**
 * Applies a repository refresh to the plugin list.
 *
 * UPSTREAM: installed plugins are tracked independently of the repository listing
 * (PluginManager keeps PluginData for every downloaded file). A plugin that the
 * repository stops listing therefore stays installed and loaded; it just no longer
 * receives updates. Only never-installed entries disappear with the listing.
 *
 * The user's enable choice is carried over unchanged; a Down status or an
 * incompatibility only affects [CloudStreamPluginItem.isRunnable].
 */
internal fun mergeCloudStreamRepositoryRefresh(
    current: List<CloudStreamPluginItem>,
    repositoryUrl: String,
    refreshed: List<CloudStreamPluginMetadata>,
    resolveCompatibility: (CloudStreamPluginMetadata) -> CloudStreamCompatibility,
): List<CloudStreamPluginItem> {
    val previousById = current
        .filter { it.metadata.repositoryManifestUrl == repositoryUrl }
        .associateBy { it.metadata.id.value }
    val refreshedIds = refreshed.mapTo(hashSetOf()) { it.id.value }
    val refreshedItems = refreshed.map { metadata ->
        val compatibility = resolveCompatibility(metadata)
        previousById[metadata.id.value]?.copy(
            metadata = metadata,
            compatibility = compatibility,
            errorMessage = null,
            delisted = false,
        ) ?: CloudStreamPluginItem(metadata = metadata, compatibility = compatibility)
    }
    val keptDelisted = previousById.values
        .filter { it.isInstalled && it.metadata.id.value !in refreshedIds }
        .map { it.copy(delisted = true) }
    return (current.filterNot { it.metadata.repositoryManifestUrl == repositoryUrl } + refreshedItems + keptDelisted)
        .distinctBy { it.metadata.id.value }
        .sortedBy { it.metadata.name.lowercase() }
}

/** Plugin ids that were runnable before a state change and are not runnable after it. */
internal fun cloudStreamPluginsThatStoppedRunning(
    before: List<CloudStreamPluginItem>,
    after: List<CloudStreamPluginItem>,
): List<CloudStreamPluginItem> {
    val afterById = after.associateBy { it.metadata.id.value }
    return before.filter { previous ->
        previous.isRunnable && afterById[previous.metadata.id.value]?.isRunnable != true
    }
}

/**
 * Enabled state after a successful package install. Upstream CloudStream makes a
 * freshly installed plugin active immediately; a first install here must do the
 * same or the plugin is "Installed" yet never runs. Updates and reinstalls keep the
 * user's existing choice.
 */
internal fun cloudStreamEnabledAfterInstall(wasInstalled: Boolean, currentEnabled: Boolean): Boolean =
    if (wasInstalled) currentEnabled else true

/**
 * UPSTREAM: a plugin is NSFW when its tvTypes contain "NSFW" (PluginAdapter's
 * nsfwMarker, PluginsViewModel and PluginManager's auto-download filter all use it).
 * Repositories carry no separate adult flag.
 */
internal fun isCloudStreamNsfw(metadata: CloudStreamPluginMetadata): Boolean =
    CloudStreamTvType.Nsfw in metadata.tvTypes ||
        metadata.rawTvTypes.any { it.trim().equals("NSFW", ignoreCase = true) }

/** Sets [CloudStreamPluginItem.hiddenByContentFilter]; returns the same list when nothing changed. */
internal fun List<CloudStreamPluginItem>.withCloudStreamContentFilter(hideNsfw: Boolean): List<CloudStreamPluginItem> {
    var changed = false
    val result = map { item ->
        val hidden = hideNsfw && isCloudStreamNsfw(item.metadata)
        if (item.hiddenByContentFilter == hidden) {
            item
        } else {
            changed = true
            item.copy(hiddenByContentFilter = hidden)
        }
    }
    return if (changed) result else this
}

internal fun CloudStreamUiState.withCloudStreamContentFilter(): CloudStreamUiState {
    val filtered = plugins.withCloudStreamContentFilter(hideNsfw)
    return if (filtered === plugins) this else copy(plugins = filtered)
}

