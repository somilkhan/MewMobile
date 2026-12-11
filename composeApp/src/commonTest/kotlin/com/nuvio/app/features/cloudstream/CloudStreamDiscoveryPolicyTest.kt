package com.nuvio.app.features.cloudstream

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamDiscoveryPolicyTest {
    @Test
    fun tmdbEnabledDoesNotDisableCloudStreamDiscovery() {
        assertTrue(isCloudStreamDiscoveryAllowed(tmdbEnabled = true))
    }

    @Test
    fun tmdbDisabledAlsoAllowsCloudStreamDiscovery() {
        assertTrue(isCloudStreamDiscoveryAllowed(tmdbEnabled = false))
    }

    @Test
    fun discoveryStageTimeoutDefaultsAndClamps() {
        // Absent hint and legacy 5s default both resolve to the 30s host default.
        assertEquals(30_000L, cloudStreamDiscoveryStageTimeoutMs(null))
        assertEquals(30_000L, cloudStreamDiscoveryStageTimeoutMs(5_000L))
        // Explicit hints are preserved within [5s, 120s].
        assertEquals(10_000L, cloudStreamDiscoveryStageTimeoutMs(10_000L))
        assertEquals(60_000L, cloudStreamDiscoveryStageTimeoutMs(60_000L))
        assertEquals(120_000L, cloudStreamDiscoveryStageTimeoutMs(120_000L))
        // Out-of-range hints clamp to the stage bounds.
        assertEquals(5_000L, cloudStreamDiscoveryStageTimeoutMs(1L))
        assertEquals(120_000L, cloudStreamDiscoveryStageTimeoutMs(600_000L))
    }

    @Test
    fun loadStageTimeoutDefaultsAndClamps() {
        assertEquals(120_000L, cloudStreamLoadStageTimeoutMs(null))
        assertEquals(120_000L, cloudStreamLoadStageTimeoutMs(5_000L))
        assertEquals(45_000L, cloudStreamLoadStageTimeoutMs(45_000L))
        assertEquals(480_000L, cloudStreamLoadStageTimeoutMs(900_000L))
        assertEquals(5_000L, cloudStreamLoadStageTimeoutMs(500L))
    }

    @Test
    fun loadLinksStageTimeoutSharesLoadPolicy() {
        assertEquals(120_000L, cloudStreamLoadLinksStageTimeoutMs(null))
        assertEquals(120_000L, cloudStreamLoadLinksStageTimeoutMs(5_000L))
        assertEquals(90_000L, cloudStreamLoadLinksStageTimeoutMs(90_000L))
        assertEquals(480_000L, cloudStreamLoadLinksStageTimeoutMs(900_000L))
    }
}
