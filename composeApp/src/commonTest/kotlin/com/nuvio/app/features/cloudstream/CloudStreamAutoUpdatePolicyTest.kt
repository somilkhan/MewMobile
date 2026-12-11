package com.nuvio.app.features.cloudstream

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamAutoUpdatePolicyTest {
    @Test
    fun profileGuardRejectsResultsFromAnInactiveProfile() {
        assertTrue(isCloudStreamProfileCurrent(2, 2))
        assertFalse(isCloudStreamProfileCurrent(1, 2))
    }

    @Test
    fun operationGuardRejectsResultsAfterProfileResetOrGenerationChange() {
        assertTrue(isCloudStreamOperationCurrent(1, 1, 4L, 4L))
        assertFalse(isCloudStreamOperationCurrent(1, 1, 4L, 5L))
        assertFalse(isCloudStreamOperationCurrent(1, 2, 4L, 4L))
    }

    @Test
    fun updateCheckCooldownAppliesOnlyToRecentSuccessfulCheckTimestamp() {
        val cooldownMs = 6 * 60 * 60 * 1_000L
        assertTrue(shouldThrottleCloudStreamAutoUpdateCheck(2, 2, 10_000L, 10_001L, cooldownMs))
        assertFalse(shouldThrottleCloudStreamAutoUpdateCheck(2, 2, 0L, 10_001L, cooldownMs))
        assertFalse(shouldThrottleCloudStreamAutoUpdateCheck(1, 2, 10_000L, 10_001L, cooldownMs))
        assertFalse(shouldThrottleCloudStreamAutoUpdateCheck(2, 2, 10_000L, 10_000L + cooldownMs, cooldownMs))
        assertFalse(shouldThrottleCloudStreamAutoUpdateCheck(2, 2, 10_000L, 9_999L, cooldownMs))
    }

    @Test
    fun allowsRunOnlyWhenProfilePreferenceAndGenerationStillMatch() {
        assertTrue(
            shouldContinueCloudStreamAutoUpdate(
                checkProfileId = 2,
                currentProfileId = 2,
                autoUpdatesEnabled = true,
                checkGeneration = 4L,
                currentGeneration = 4L,
            ),
        )
    }

    @Test
    fun stopsRunWhenPreferenceIsDisabled() {
        assertFalse(
            shouldContinueCloudStreamAutoUpdate(
                checkProfileId = 2,
                currentProfileId = 2,
                autoUpdatesEnabled = false,
                checkGeneration = 4L,
                currentGeneration = 4L,
            ),
        )
    }

    @Test
    fun stopsRunWhenProfileChanges() {
        assertFalse(
            shouldContinueCloudStreamAutoUpdate(
                checkProfileId = 1,
                currentProfileId = 2,
                autoUpdatesEnabled = true,
                checkGeneration = 4L,
                currentGeneration = 4L,
            ),
        )
    }

    @Test
    fun stopsStaleRunAfterRapidPreferenceToggle() {
        assertFalse(
            shouldContinueCloudStreamAutoUpdate(
                checkProfileId = 2,
                currentProfileId = 2,
                autoUpdatesEnabled = true,
                checkGeneration = 4L,
                currentGeneration = 5L,
            ),
        )
    }

    @Test
    fun repositoryRefreshDisablesEnabledPluginWhenItBecomesIncompatible() {
        assertFalse(shouldKeepCloudStreamPluginEnabled(true, statusCanInstall = true, compatibilityIsRunnable = false))
    }

    @Test
    fun pluginLoadBackoffDoublesAndCapsAtFiveMinutes() {
        assertEquals(30_000L, cloudStreamPluginLoadBackoffMs(1))
        assertEquals(60_000L, cloudStreamPluginLoadBackoffMs(2))
        assertEquals(120_000L, cloudStreamPluginLoadBackoffMs(3))
        assertEquals(240_000L, cloudStreamPluginLoadBackoffMs(4))
        assertEquals(300_000L, cloudStreamPluginLoadBackoffMs(5))
        assertEquals(300_000L, cloudStreamPluginLoadBackoffMs(9))
        assertEquals(30_000L, cloudStreamPluginLoadBackoffMs(0))
        assertEquals(30_000L, cloudStreamPluginLoadBackoffMs(-3))
    }

    @Test
    fun pluginLoadRetryWaitsForBackoffUnlessFingerprintChanged() {
        // Same fingerprint: blocked before the deadline, allowed at/after it.
        assertFalse(shouldRetryCloudStreamPluginLoad(true, nowMs = 999L, nextRetryAtMs = 1_000L))
        assertTrue(shouldRetryCloudStreamPluginLoad(true, nowMs = 1_000L, nextRetryAtMs = 1_000L))
        assertTrue(shouldRetryCloudStreamPluginLoad(true, nowMs = 1_001L, nextRetryAtMs = 1_000L))
        // Changed fingerprint retries immediately, even inside the backoff window.
        assertTrue(shouldRetryCloudStreamPluginLoad(false, nowMs = 0L, nextRetryAtMs = 1_000L))
    }

    @Test
    fun repositoryRefreshPreservesEnabledStateOnlyForRunnableInstallablePlugin() {
        assertTrue(shouldKeepCloudStreamPluginEnabled(true, statusCanInstall = true, compatibilityIsRunnable = true))
        assertFalse(shouldKeepCloudStreamPluginEnabled(false, statusCanInstall = true, compatibilityIsRunnable = true))
        assertFalse(shouldKeepCloudStreamPluginEnabled(true, statusCanInstall = false, compatibilityIsRunnable = true))
    }
}
