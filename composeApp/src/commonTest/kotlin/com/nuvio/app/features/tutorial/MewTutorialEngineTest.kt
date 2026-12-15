package com.nuvio.app.features.tutorial

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MewTutorialEngineTest {

    private val started = MewTutorialEngine.start(MewTutorialState(), MewTutorialTour.APP)

    @Test
    fun bothToursHaveThreeToFiveSteps() {
        for (tour in MewTutorialTour.entries) {
            assertTrue(MewTutorialStep.stepsOf(tour).size in 3..5, "$tour should have 3-5 steps")
        }
    }

    @Test
    fun startBeginsAtTheFirstStep() {
        assertEquals(MewTutorialTour.APP, started.activeTour)
        assertEquals(0, started.stepIndex)
        assertEquals(MewTutorialStep.APP_HOME, started.step)
    }

    @Test
    fun nextWalksEveryStepInOrder() {
        var state = started
        val visited = mutableListOf(state.step)
        repeat(MewTutorialStep.stepsOf(MewTutorialTour.APP).size - 1) {
            state = MewTutorialEngine.next(state)
            visited += state.step
        }

        assertEquals(MewTutorialStep.stepsOf(MewTutorialTour.APP), visited.filterNotNull())
        assertTrue(state.isLastStep)
    }

    @Test
    fun nextOnTheLastStepCompletesTheTour() {
        var state = started
        repeat(MewTutorialStep.stepsOf(MewTutorialTour.APP).size) {
            state = MewTutorialEngine.next(state)
        }

        assertNull(state.activeTour)
        assertTrue(MewTutorialTour.APP in state.seenTours)
    }

    @Test
    fun backGoesBackOneStepAndStopsAtTheFirst() {
        val second = MewTutorialEngine.next(started)

        assertEquals(0, MewTutorialEngine.back(second).stepIndex)
        assertEquals(0, MewTutorialEngine.back(started).stepIndex)
        assertNull(MewTutorialEngine.back(MewTutorialState()).activeTour)
    }

    @Test
    fun dismissClosesTheTourWithoutMarkingItSeen() {
        val dismissed = MewTutorialEngine.dismiss(started)

        assertNull(dismissed.activeTour)
        assertFalse(MewTutorialTour.APP in dismissed.seenTours)
    }

    @Test
    fun skipAndCompleteMarkTheTourSeen() {
        assertTrue(MewTutorialTour.APP in MewTutorialEngine.skip(started).seenTours)
        assertTrue(MewTutorialTour.APP in MewTutorialEngine.complete(started).seenTours)
        assertNull(MewTutorialEngine.skip(started).activeTour)
        assertNull(MewTutorialEngine.complete(started).activeTour)
    }

    @Test
    fun autoStartStartsAnUnseenTour() {
        val state = MewTutorialEngine.autoStart(MewTutorialState(), MewTutorialTour.CLOUDSTREAM)

        assertEquals(MewTutorialTour.CLOUDSTREAM, state.activeTour)
        assertEquals(0, state.stepIndex)
    }

    @Test
    fun autoStartDoesNothingWhenTheTourWasSeen() {
        val seen = MewTutorialState(seenTours = setOf(MewTutorialTour.APP))

        assertEquals(seen, MewTutorialEngine.autoStart(seen, MewTutorialTour.APP))
    }

    @Test
    fun autoStartDoesNothingWhileAnotherTourIsActive() {
        val active = MewTutorialEngine.start(MewTutorialState(), MewTutorialTour.APP)

        assertEquals(active, MewTutorialEngine.autoStart(active, MewTutorialTour.CLOUDSTREAM))
    }

    @Test
    fun replayClearsTheSeenFlagAndStartsFromTheFirstStep() {
        val seen = MewTutorialState(seenTours = setOf(MewTutorialTour.APP), activeTour = MewTutorialTour.APP, stepIndex = 3)

        val replayed = MewTutorialEngine.replay(seen, MewTutorialTour.APP)

        assertEquals(MewTutorialTour.APP, replayed.activeTour)
        assertEquals(0, replayed.stepIndex)
        assertFalse(MewTutorialTour.APP in replayed.seenTours)
    }
}
