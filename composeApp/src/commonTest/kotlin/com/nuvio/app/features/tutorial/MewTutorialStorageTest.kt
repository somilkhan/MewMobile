package com.nuvio.app.features.tutorial

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MewTutorialStorageTest {

    private class FakeStorage : MewTutorialStorage {
        val payloads = mutableMapOf<Int, String>()
        var saves = 0

        override fun load(profileId: Int): String? = payloads[profileId]

        override fun save(profileId: Int, payload: String) {
            payloads[profileId] = payload
            saves++
        }
    }

    @Test
    fun payloadRoundTripsBothTours() {
        val all = MewTutorialTour.entries.toSet()

        assertEquals(all, MewTutorialStorageFormat.decode(MewTutorialStorageFormat.encode(all)))
    }

    @Test
    fun missingAndEmptyPayloadsAreUnseen() {
        assertEquals(emptySet<MewTutorialTour>(), MewTutorialStorageFormat.decode(null))
        assertEquals(
            emptySet<MewTutorialTour>(),
            MewTutorialStorageFormat.decode(MewTutorialStorageFormat.encode(emptySet())),
        )
    }

    @Test
    fun corruptPayloadsAreUnseen() {
        val corrupt = listOf(
            "",
            "garbage",
            "mew-tutorial-v1:",
            "mew-tutorial-v1:APP,NOPE",
            "mew-tutorial-v1:APP,",
            "mew-tutorial-v1:app",
        )

        for (payload in corrupt) {
            assertEquals(emptySet<MewTutorialTour>(), MewTutorialStorageFormat.decode(payload), payload)
        }
    }

    @Test
    fun keysAreProfileScoped() {
        val first = MewTutorialStorageFormat.seenToursKey(1)
        val second = MewTutorialStorageFormat.seenToursKey(2)

        assertNotEquals(first, second)
        assertTrue(first.contains(MewTutorialStorageFormat.SEEN_TOURS_KEY))
        assertTrue(first.endsWith("_1"))
        assertTrue(second.endsWith("_2"))
    }

    @Test
    fun sessionPersistsSeenToursAndRestoresThem() {
        val storage = FakeStorage()
        val session = MewTutorialSession(storage, profileId = 1)

        session.start(MewTutorialTour.APP)
        session.skip()

        assertTrue(session.isSeen(MewTutorialTour.APP))
        assertTrue(MewTutorialSession(storage, profileId = 1).isSeen(MewTutorialTour.APP))
    }

    @Test
    fun profilesDoNotShareSeenTours() {
        val storage = FakeStorage()
        val first = MewTutorialSession(storage, profileId = 1)
        first.start(MewTutorialTour.APP)
        first.complete()

        val second = MewTutorialSession(storage, profileId = 2)
        assertFalse(second.isSeen(MewTutorialTour.APP))

        second.reload(1)
        assertTrue(second.isSeen(MewTutorialTour.APP))
    }

    @Test
    fun reloadAfterProfileChangeReadsTheNewPayload() {
        val storage = FakeStorage()
        storage.payloads[1] = MewTutorialStorageFormat.encode(setOf(MewTutorialTour.APP))
        storage.payloads[2] = MewTutorialStorageFormat.encode(setOf(MewTutorialTour.CLOUDSTREAM))
        val session = MewTutorialSession(storage, profileId = 1)
        session.start(MewTutorialTour.APP)

        session.reload(2)

        assertEquals(2, session.profileId)
        assertTrue(session.isSeen(MewTutorialTour.CLOUDSTREAM))
        assertFalse(session.isSeen(MewTutorialTour.APP))
        assertNull(session.state.activeTour)
    }

    @Test
    fun replayClearsTheSavedFlag() {
        val storage = FakeStorage()
        val session = MewTutorialSession(storage, profileId = 1)
        session.start(MewTutorialTour.APP)
        session.complete()

        session.replay(MewTutorialTour.APP)

        assertFalse(session.isSeen(MewTutorialTour.APP))
        assertFalse(MewTutorialSession(storage, profileId = 1).isSeen(MewTutorialTour.APP))
    }

    @Test
    fun dismissKeepsTheTourUnseenAndSavesNothing() {
        val storage = FakeStorage()
        val session = MewTutorialSession(storage, profileId = 1)

        session.start(MewTutorialTour.APP)
        session.dismiss()

        assertFalse(session.isSeen(MewTutorialTour.APP))
        assertEquals(0, storage.saves)
    }

    @Test
    fun corruptSavedPayloadLoadsAsUnseen() {
        val storage = FakeStorage()
        storage.payloads[1] = "not a payload"

        val session = MewTutorialSession(storage, profileId = 1)

        assertFalse(session.isSeen(MewTutorialTour.APP))
        assertFalse(session.isSeen(MewTutorialTour.CLOUDSTREAM))
    }
}
