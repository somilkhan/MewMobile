package com.nuvio.app.features.tutorial

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MewTutorialTriggerTest {

    private val ready = MewTutorialTriggerInput(
        appReady = true,
        onMainTabs = true,
        onHome = true,
        playbackActive = false,
        switchingProfile = false,
        cloudStreamSettingsVisible = false,
    )

    @Test
    fun appTourStartsWhenEverythingIsReady() {
        assertTrue(MewTutorialTrigger.shouldStartAppTour(ready))
    }

    @Test
    fun appTourWaitsForEveryBlockingCondition() {
        val blocked = listOf(
            "app not ready" to ready.copy(appReady = false),
            "not on main tabs" to ready.copy(onMainTabs = false),
            "not on Home" to ready.copy(onHome = false),
            "playback active" to ready.copy(playbackActive = true),
            "switching profile" to ready.copy(switchingProfile = true),
            "another tour active" to ready.copy(activeTour = MewTutorialTour.CLOUDSTREAM),
            "already seen" to ready.copy(seenTours = setOf(MewTutorialTour.APP)),
        )

        for ((reason, input) in blocked) {
            assertFalse(MewTutorialTrigger.shouldStartAppTour(input), reason)
        }
    }

    @Test
    fun cloudStreamTourStartsFromItsSettingsPage() {
        assertTrue(
            MewTutorialTrigger.shouldStartCloudStreamTour(ready.copy(cloudStreamSettingsVisible = true)),
        )
    }

    @Test
    fun cloudStreamTourWaitsForEveryBlockingCondition() {
        val visible = ready.copy(cloudStreamSettingsVisible = true)
        val blocked = listOf(
            "settings page hidden" to visible.copy(cloudStreamSettingsVisible = false),
            "another tour active" to visible.copy(activeTour = MewTutorialTour.APP),
            "already seen" to visible.copy(seenTours = setOf(MewTutorialTour.CLOUDSTREAM)),
        )

        for ((reason, input) in blocked) {
            assertFalse(MewTutorialTrigger.shouldStartCloudStreamTour(input), reason)
        }
    }

    @Test
    fun nextTourPicksTheAppTourFirst() {
        assertEquals(MewTutorialTour.APP, MewTutorialTrigger.nextTour(ready))
        assertEquals(
            MewTutorialTour.CLOUDSTREAM,
            MewTutorialTrigger.nextTour(ready.copy(onHome = false, cloudStreamSettingsVisible = true)),
        )
        assertNull(MewTutorialTrigger.nextTour(ready.copy(seenTours = MewTutorialTour.entries.toSet())))
    }
}
