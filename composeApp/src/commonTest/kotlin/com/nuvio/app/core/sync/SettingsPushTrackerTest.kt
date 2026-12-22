package com.nuvio.app.core.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SettingsPushTrackerTest {

    /** Mimics the observer loop plus the pull-completion retry with fakes. */
    private class FakeSync(initialSignature: String) {
        val tracker = SettingsPushTracker(initialSignature)
        val pushed = mutableListOf<String>()
        var syncInFlight = false

        fun observe(signature: String) {
            when (tracker.onObserved(signature)) {
                SettingsPushObservation.Suppressed,
                SettingsPushObservation.UpToDate,
                -> return
                SettingsPushObservation.Changed -> Unit
            }
            if (syncInFlight) {
                tracker.defer(signature)
                return
            }
            push(signature)
        }

        fun startSync() {
            syncInFlight = true
        }

        fun finishSync() {
            syncInFlight = false
            val deferred = tracker.takePending() ?: return
            push(deferred)
        }

        private fun push(signature: String) {
            pushed += signature
            tracker.onPushFinished(signature, success = true)
        }
    }

    @Test
    fun changeMadeDuringSyncIsPushedOnceAfterItFinishes() {
        val sync = FakeSync("base")

        sync.observe("A")
        sync.startSync()
        sync.observe("B")
        sync.observe("C")
        sync.finishSync()

        assertEquals(listOf("A", "C"), sync.pushed)
        assertNull(sync.tracker.takePending())
        sync.finishSync()
        assertEquals(listOf("A", "C"), sync.pushed)
    }

    @Test
    fun remoteAppliedChangeIsSuppressedAndNotPushedBack() {
        val sync = FakeSync("base")

        sync.tracker.skipNext("remote")
        sync.observe("remote")

        assertEquals(emptyList(), sync.pushed)
        assertEquals("remote", sync.tracker.lastSyncedSignature)
        assertNull(sync.tracker.skipNextPushSignature)
    }

    @Test
    fun deferredChangeThatMatchesTheRemoteApplyIsNotPushed() {
        val tracker = SettingsPushTracker("base")
        tracker.defer("remote")
        tracker.skipNext("remote")

        assertEquals(SettingsPushObservation.Suppressed, tracker.onObserved("remote"))
        assertNull(tracker.takePending())
        assertEquals("remote", tracker.lastSyncedSignature)
    }

    @Test
    fun alreadySyncedSignatureIsUpToDate() {
        val tracker = SettingsPushTracker("base")
        tracker.onPushFinished("A", success = true)

        assertEquals(SettingsPushObservation.UpToDate, tracker.onObserved("A"))
        assertNull(tracker.pendingSignature)
    }
}
