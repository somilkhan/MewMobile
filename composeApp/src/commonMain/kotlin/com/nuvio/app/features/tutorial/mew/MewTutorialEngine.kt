package com.nuvio.app.features.tutorial

// Mew: the guided tours behind the tutorial feature. Pure step model with no
// Compose or platform dependency, so the whole flow is covered by commonTest.

/** The two guided tours Mew shows: the app basics and the CloudStream setup. */
internal enum class MewTutorialTour {
    APP,
    CLOUDSTREAM,
}

/** One stop of a tour; [tour] groups the stops and their enum order is the tour order. */
internal enum class MewTutorialStep(val tour: MewTutorialTour) {
    APP_HOME(MewTutorialTour.APP),
    APP_SEARCH(MewTutorialTour.APP),
    APP_LIBRARY(MewTutorialTour.APP),
    APP_PROFILE(MewTutorialTour.APP),
    APP_CLOUDSTREAM(MewTutorialTour.APP),
    CLOUDSTREAM_ADD_REPOSITORY(MewTutorialTour.CLOUDSTREAM),
    CLOUDSTREAM_INSTALL_EXTENSIONS(MewTutorialTour.CLOUDSTREAM),
    CLOUDSTREAM_PICK_PROVIDER(MewTutorialTour.CLOUDSTREAM),
    CLOUDSTREAM_SEARCH(MewTutorialTour.CLOUDSTREAM),
    CLOUDSTREAM_PLAY(MewTutorialTour.CLOUDSTREAM),
    ;

    companion object {
        fun stepsOf(tour: MewTutorialTour): List<MewTutorialStep> =
            MewTutorialStep.entries.filter { it.tour == tour }
    }
}

/**
 * The tutorial engine's whole state: the tour on screen (if any), its step, and the
 * tours already seen. Seen flags are kept here so every action stays pure.
 */
internal data class MewTutorialState(
    val activeTour: MewTutorialTour? = null,
    val stepIndex: Int = 0,
    val seenTours: Set<MewTutorialTour> = emptySet(),
) {
    val isActive: Boolean get() = activeTour != null

    val stepCount: Int get() = activeTour?.let { MewTutorialStep.stepsOf(it).size } ?: 0

    val step: MewTutorialStep? get() = activeTour?.let { MewTutorialStep.stepsOf(it).getOrNull(stepIndex) }

    val isLastStep: Boolean get() = isActive && stepIndex == stepCount - 1
}

/**
 * Step machine for both tours.
 *
 * - [next] on the last step completes the tour, the same as [complete].
 * - [dismiss] closes the tour without marking it seen, so it can appear again.
 * - [skip] and [complete] close it and mark it seen.
 * - [replay] clears the seen flag and starts the tour again from the first step.
 */
internal object MewTutorialEngine {

    fun start(state: MewTutorialState, tour: MewTutorialTour): MewTutorialState =
        state.copy(activeTour = tour, stepIndex = 0)

    /** Starts [tour] only when it was not seen yet and no tour is already on screen. */
    fun autoStart(state: MewTutorialState, tour: MewTutorialTour): MewTutorialState =
        if (state.isActive || tour in state.seenTours) state else start(state, tour)

    fun next(state: MewTutorialState): MewTutorialState = when {
        !state.isActive -> state
        state.isLastStep -> complete(state)
        else -> state.copy(stepIndex = state.stepIndex + 1)
    }

    /** Goes back one step; on the first step it does nothing. */
    fun back(state: MewTutorialState): MewTutorialState =
        if (!state.isActive || state.stepIndex <= 0) state else state.copy(stepIndex = state.stepIndex - 1)

    fun dismiss(state: MewTutorialState): MewTutorialState =
        state.copy(activeTour = null, stepIndex = 0)

    fun skip(state: MewTutorialState): MewTutorialState = markSeen(state)

    fun complete(state: MewTutorialState): MewTutorialState = markSeen(state)

    fun replay(state: MewTutorialState, tour: MewTutorialTour): MewTutorialState =
        start(state.copy(seenTours = state.seenTours - tour), tour)

    private fun markSeen(state: MewTutorialState): MewTutorialState {
        val tour = state.activeTour ?: return state
        return MewTutorialState(seenTours = state.seenTours + tour)
    }
}
