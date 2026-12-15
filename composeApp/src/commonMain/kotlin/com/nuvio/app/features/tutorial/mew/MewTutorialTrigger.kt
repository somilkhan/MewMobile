package com.nuvio.app.features.tutorial

// Mew: when each guided tour may start. Pure decisions over one input snapshot so
// the screen only has to collect the facts and act on the result.

/**
 * Everything the tutorial triggers look at in one snapshot.
 *
 * @param activeTour the tour currently on screen, if any.
 * @param seenTours the tours already seen for the active profile.
 */
internal data class MewTutorialTriggerInput(
    val appReady: Boolean,
    val onMainTabs: Boolean,
    val onHome: Boolean,
    val playbackActive: Boolean,
    val switchingProfile: Boolean,
    val cloudStreamSettingsVisible: Boolean,
    val activeTour: MewTutorialTour? = null,
    val seenTours: Set<MewTutorialTour> = emptySet(),
)

internal object MewTutorialTrigger {

    /** The app tour waits for a ready, idle Home screen and never overlaps another tour. */
    fun shouldStartAppTour(input: MewTutorialTriggerInput): Boolean =
        input.appReady &&
            input.onMainTabs &&
            input.onHome &&
            !input.playbackActive &&
            !input.switchingProfile &&
            input.activeTour == null &&
            MewTutorialTour.APP !in input.seenTours

    /** The CloudStream tour waits for its settings page and never overlaps another tour. */
    fun shouldStartCloudStreamTour(input: MewTutorialTriggerInput): Boolean =
        input.cloudStreamSettingsVisible &&
            input.activeTour == null &&
            MewTutorialTour.CLOUDSTREAM !in input.seenTours

    /** The tour to auto-start now, or null; the app tour goes first when both qualify. */
    fun nextTour(input: MewTutorialTriggerInput): MewTutorialTour? = when {
        shouldStartAppTour(input) -> MewTutorialTour.APP
        shouldStartCloudStreamTour(input) -> MewTutorialTour.CLOUDSTREAM
        else -> null
    }
}
