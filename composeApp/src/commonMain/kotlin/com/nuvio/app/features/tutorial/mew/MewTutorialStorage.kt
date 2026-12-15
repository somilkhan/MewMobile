package com.nuvio.app.features.tutorial

import com.nuvio.app.core.storage.ProfileScopedKey

// Mew: persistence of the tutorial seen flags. The app stores per-profile preferences
// the same way the other features do (SharedPreferences / NSUserDefaults under
// ProfileScopedKey), so the payload is one string per profile and the platform
// implementation only has to provide load/save.

/** Where [MewTutorialSession] keeps the seen tours; the app plugs in per-profile preferences. */
internal interface MewTutorialStorage {
    fun load(profileId: Int): String?
    fun save(profileId: Int, payload: String)
}

/** Key and payload format of the stored seen tours. */
internal object MewTutorialStorageFormat {
    const val PREFERENCES_NAME = "nuvio_mew_tutorial"
    const val SEEN_TOURS_KEY = "mew_tutorial_seen_tours"

    private const val PREFIX = "mew-tutorial-v1:"

    /** Same profile scoping as every other stored preference (`<key>_<profileId>`). */
    fun seenToursKey(profileId: Int): String = ProfileScopedKey.of(SEEN_TOURS_KEY, profileId)

    fun encode(tours: Set<MewTutorialTour>): String =
        PREFIX + MewTutorialTour.entries.filter { it in tours }.joinToString(",") { it.name }

    /** Missing, unknown or malformed payloads count as unseen. */
    fun decode(payload: String?): Set<MewTutorialTour> {
        if (payload == null || !payload.startsWith(PREFIX)) return emptySet()
        val body = payload.removePrefix(PREFIX)
        if (body.isEmpty()) return emptySet()
        val tours = mutableSetOf<MewTutorialTour>()
        for (token in body.split(',')) {
            val tour = MewTutorialTour.entries.firstOrNull { it.name == token } ?: return emptySet()
            tours += tour
        }
        return tours
    }
}

/**
 * Holds the tutorial state for one profile and writes seen flags through [storage].
 * Switching profiles calls [reload], which reads the new profile's payload and
 * drops any tour that was on screen.
 */
internal class MewTutorialSession(
    private val storage: MewTutorialStorage,
    profileId: Int,
) {
    var profileId: Int = profileId
        private set

    var state: MewTutorialState = MewTutorialState(
        seenTours = MewTutorialStorageFormat.decode(storage.load(profileId)),
    )
        private set

    fun isSeen(tour: MewTutorialTour): Boolean = tour in state.seenTours

    fun start(tour: MewTutorialTour) = update(MewTutorialEngine.start(state, tour))

    fun autoStart(tour: MewTutorialTour) = update(MewTutorialEngine.autoStart(state, tour))

    fun next() = update(MewTutorialEngine.next(state))

    fun back() = update(MewTutorialEngine.back(state))

    fun dismiss() = update(MewTutorialEngine.dismiss(state))

    fun skip() = update(MewTutorialEngine.skip(state))

    fun complete() = update(MewTutorialEngine.complete(state))

    fun replay(tour: MewTutorialTour) = update(MewTutorialEngine.replay(state, tour))

    /** Reads the payload of [profileId] after a profile change. */
    fun reload(profileId: Int) {
        this.profileId = profileId
        state = MewTutorialState(seenTours = MewTutorialStorageFormat.decode(storage.load(profileId)))
    }

    private fun update(next: MewTutorialState) {
        if (next.seenTours != state.seenTours) {
            storage.save(profileId, MewTutorialStorageFormat.encode(next.seenTours))
        }
        state = next
    }
}
