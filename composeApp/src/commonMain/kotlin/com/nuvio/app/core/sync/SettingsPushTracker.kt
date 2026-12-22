package com.nuvio.app.core.sync

import kotlin.concurrent.Volatile

internal enum class SettingsPushObservation {
    /** The signature matches the last synced state (or the pending one). */
    UpToDate,

    /** The signature was applied from the server and must not be pushed back. */
    Suppressed,

    /** The signature differs and is worth pushing. */
    Changed,
}

/**
 * Tracks which settings signature was last synced and which local change was deferred
 * because a push or pull was already in flight. A deferred signature is retried once
 * after the in-flight sync finishes instead of being dropped.
 *
 * The state is shared between the observer coroutine and the sync caller, so fields are
 * volatile; pushes themselves are serialized by the caller's mutex.
 */
internal class SettingsPushTracker(initialSignature: String = "") {

    @Volatile
    var lastSyncedSignature: String = initialSignature
        private set

    @Volatile
    var pendingSignature: String? = null
        private set

    @Volatile
    var skipNextPushSignature: String? = null
        private set

    fun resetLastSynced(signature: String) {
        lastSyncedSignature = signature
    }

    /** Marks [signature] as applied remotely so its echo is not pushed back. */
    fun skipNext(signature: String) {
        skipNextPushSignature = signature
    }

    fun onObserved(signature: String): SettingsPushObservation {
        if (signature == skipNextPushSignature) {
            skipNextPushSignature = null
            lastSyncedSignature = signature
            pendingSignature = null
            return SettingsPushObservation.Suppressed
        }
        if (signature == lastSyncedSignature) {
            if (pendingSignature == signature) pendingSignature = null
            return SettingsPushObservation.UpToDate
        }
        return SettingsPushObservation.Changed
    }

    /** Remembers a change that could not be pushed because a sync was in flight. */
    fun defer(signature: String) {
        if (signature != lastSyncedSignature) pendingSignature = signature
    }

    /** Records the outcome of a push of [signature]. */
    fun onPushFinished(signature: String, success: Boolean) {
        if (!success) return
        lastSyncedSignature = signature
        if (pendingSignature == signature) pendingSignature = null
    }

    /**
     * Returns the deferred signature to push now, or null when there is nothing left to do.
     * The pending value is cleared either way, so a retry happens at most once per change.
     */
    fun takePending(): String? {
        val pending = pendingSignature ?: return null
        pendingSignature = null
        if (pending == lastSyncedSignature) return null
        if (pending == skipNextPushSignature) {
            skipNextPushSignature = null
            lastSyncedSignature = pending
            return null
        }
        return pending
    }
}
