package com.nuvio.app.features.tutorial

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MewTutorialControllerTest {

    private class FakeStorage : MewTutorialStorage {
        val payloads = mutableMapOf<Int, String>()
        var saves = 0

        override fun load(profileId: Int): String? = payloads[profileId]

        override fun save(profileId: Int, payload: String) {
            payloads[profileId] = payload
            saves++
        }
    }

    private val appSteps = MewTutorialStep.stepsOf(MewTutorialTour.APP)

    @Test
    fun startShowsTheFirstStep() {
        val controller = MewTutorialController(FakeStorage(), 1)

        controller.start(MewTutorialTour.APP)

        assertEquals(MewTutorialTour.APP, controller.activeTour)
        assertEquals(MewTutorialStep.APP_HOME, controller.step)
        assertEquals(0, controller.state.value.stepIndex)
    }

    @Test
    fun nextWalksEveryStepAndCompletesOnTheLast() {
        val storage = FakeStorage()
        val controller = MewTutorialController(storage, 1)
        controller.start(MewTutorialTour.APP)
        val visited = mutableListOf(controller.step)

        repeat(appSteps.size - 1) {
            controller.next()
            visited += controller.step
        }

        assertEquals(appSteps, visited.filterNotNull())
        assertTrue(controller.state.value.isLastStep)
        controller.next()
        assertNull(controller.activeTour)
        assertTrue(MewTutorialTour.APP in controller.state.value.seenTours)
        assertEquals(1, storage.saves)
    }

    @Test
    fun backStopsAtTheFirstStep() {
        val controller = MewTutorialController(FakeStorage(), 1)
        controller.start(MewTutorialTour.APP)

        controller.back()
        assertEquals(0, controller.state.value.stepIndex)

        controller.next()
        controller.back()
        assertEquals(0, controller.state.value.stepIndex)
    }

    @Test
    fun skipClosesAndPersistsTheTour() {
        val storage = FakeStorage()
        val controller = MewTutorialController(storage, 1)
        controller.start(MewTutorialTour.APP)

        controller.skip()

        assertNull(controller.activeTour)
        assertTrue(MewTutorialTour.APP in controller.state.value.seenTours)
        assertEquals(1, storage.saves)
        assertTrue(MewTutorialController(storage, 1).state.value.seenTours.contains(MewTutorialTour.APP))
    }

    @Test
    fun replayClearsSeenAndRestarts() {
        val storage = FakeStorage()
        val controller = MewTutorialController(storage, 1)
        controller.start(MewTutorialTour.APP)
        controller.complete()

        controller.replay(MewTutorialTour.APP)

        assertEquals(MewTutorialTour.APP, controller.activeTour)
        assertEquals(0, controller.state.value.stepIndex)
        assertFalse(MewTutorialTour.APP in controller.state.value.seenTours)

        controller.skip()
        assertTrue(MewTutorialController(storage, 1).state.value.seenTours.contains(MewTutorialTour.APP))
    }

    @Test
    fun autoStartIgnoresSeenAndActiveTours() {
        val controller = MewTutorialController(FakeStorage(), 1)
        controller.start(MewTutorialTour.APP)

        controller.autoStart(MewTutorialTour.CLOUDSTREAM)
        assertEquals(MewTutorialTour.APP, controller.activeTour)

        controller.skip()
        controller.autoStart(MewTutorialTour.APP)
        assertNull(controller.activeTour)

        controller.autoStart(MewTutorialTour.CLOUDSTREAM)
        assertEquals(MewTutorialTour.CLOUDSTREAM, controller.activeTour)
    }

    @Test
    fun reloadSwitchesToTheOtherProfilesSeenTours() {
        val storage = FakeStorage()
        val first = MewTutorialController(storage, 1)
        first.start(MewTutorialTour.APP)
        first.skip()

        val second = MewTutorialController(storage, 2)
        assertFalse(MewTutorialTour.APP in second.state.value.seenTours)

        second.reload(1)

        assertTrue(MewTutorialTour.APP in second.state.value.seenTours)
        assertNull(second.activeTour)
    }
}
