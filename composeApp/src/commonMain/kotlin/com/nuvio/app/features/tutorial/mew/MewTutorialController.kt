package com.nuvio.app.features.tutorial

import com.nuvio.app.features.profiles.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Mew: app-wide holder of the guided tours. Follows the profile-scoped repositories
// (EpisodeShuffleRepository): ensureLoaded() reads the active profile, changing
// profile rebuilds the session from that profile's payload, and every action mirrors
// MewTutorialSession.state into a StateFlow Compose can observe.

/** One profile's tutorial session with an observable state; the app uses [MewTutorials]. */
internal class MewTutorialController(
    storage: MewTutorialStorage,
    profileId: Int,
) {
    private var session = MewTutorialSession(storage, profileId)
    private val _state = MutableStateFlow(session.state)
    val state: StateFlow<MewTutorialState> = _state.asStateFlow()

    val activeTour: MewTutorialTour? get() = _state.value.activeTour
    val step: MewTutorialStep? get() = _state.value.step

    /** Reads another profile's payload and drops any tour that was on screen. */
    fun reload(profileId: Int) {
        session.reload(profileId)
        _state.value = session.state
    }

    fun start(tour: MewTutorialTour) = update { it.start(tour) }
    fun autoStart(tour: MewTutorialTour) = update { it.autoStart(tour) }
    fun next() = update { it.next() }
    fun back() = update { it.back() }
    fun dismiss() = update { it.dismiss() }
    fun skip() = update { it.skip() }
    fun complete() = update { it.complete() }
    fun replay(tour: MewTutorialTour) = update { it.replay(tour) }

    private fun update(action: (MewTutorialSession) -> Unit) {
        action(session)
        _state.value = session.state
    }
}

/**
 * The process-wide controller behind the overlay and the settings replay rows.
 * [ensureLoaded] is the same lazy profile check the other repositories do.
 */
internal object MewTutorials {
    private var controller: MewTutorialController? = null
    private var loadedProfileId: Int? = null

    fun ensureLoaded(): MewTutorialController {
        val profileId = ProfileRepository.activeProfileId
        val current = controller
        if (current != null && loadedProfileId == profileId) return current
        return MewTutorialController(MewTutorialPlatformStorage, profileId).also {
            controller = it
            loadedProfileId = profileId
        }
    }

    val state: StateFlow<MewTutorialState>
        get() = ensureLoaded().state

    fun start(tour: MewTutorialTour) = ensureLoaded().start(tour)
    fun next() = ensureLoaded().next()
    fun back() = ensureLoaded().back()
    fun skip() = ensureLoaded().skip()
    fun complete() = ensureLoaded().complete()
    fun replay(tour: MewTutorialTour) = ensureLoaded().replay(tour)

    /** Starts the app tour when the trigger allows it: ready, idle Home, nothing on screen. */
    fun maybeStartAppTour(
        ready: Boolean,
        onMainTabs: Boolean,
        onHome: Boolean,
        playbackActive: Boolean,
        switchingProfile: Boolean,
    ) {
        val controller = ensureLoaded()
        val state = controller.state.value
        val input = MewTutorialTriggerInput(
            appReady = ready,
            onMainTabs = onMainTabs,
            onHome = onHome,
            playbackActive = playbackActive,
            switchingProfile = switchingProfile,
            cloudStreamSettingsVisible = false,
            activeTour = state.activeTour,
            seenTours = state.seenTours,
        )
        if (MewTutorialTrigger.shouldStartAppTour(input)) controller.autoStart(MewTutorialTour.APP)
    }

    /** Starts the CloudStream tour when its settings page is on screen and it was not seen. */
    fun maybeStartCloudStreamTour() {
        val controller = ensureLoaded()
        val state = controller.state.value
        val input = MewTutorialTriggerInput(
            appReady = true,
            onMainTabs = false,
            onHome = false,
            playbackActive = false,
            switchingProfile = false,
            cloudStreamSettingsVisible = true,
            activeTour = state.activeTour,
            seenTours = state.seenTours,
        )
        if (MewTutorialTrigger.shouldStartCloudStreamTour(input)) controller.autoStart(MewTutorialTour.CLOUDSTREAM)
    }
}
