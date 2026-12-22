package com.nuvio.app.features.profiles

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfilePinThrottleTest {
    private val correctPin = "1234"
    private val correctDigest = "digest-correct"

    /** In-memory stand-in for the Keystore-encrypted cache plus a counting hasher. */
    private class FakePinStorage(
        private val correctPin: String,
        private val correctDigest: String,
    ) {
        var payload: CachedProfilePinPayload = CachedProfilePinPayload(
            salt = "salt",
            digest = correctDigest,
        )
        var hashCalls = 0

        fun verify(pin: String, nowEpochMs: Long): PinAttemptOutcome {
            val outcome = verifyPinWithThrottle(payload, pin, nowEpochMs) { candidate ->
                hashCalls += 1
                if (candidate == correctPin) correctDigest else "digest-wrong"
            }
            outcome.updatedPayload?.let { payload = it }
            return outcome
        }
    }

    @Test
    fun `correct pin unlocks and clears the counter`() {
        val storage = FakePinStorage(correctPin, correctDigest)
        storage.verify("0000", nowEpochMs = 1_000L)
        assertEquals(1, storage.payload.failedAttempts)

        val result = storage.verify(correctPin, nowEpochMs = 2_000L)

        assertTrue(result.unlocked)
        assertEquals(0, storage.payload.failedAttempts)
        assertEquals(0L, storage.payload.blockedUntilEpochMs)
    }

    @Test
    fun `first three wrong pins do not lock`() {
        val storage = FakePinStorage(correctPin, correctDigest)

        repeat(3) { attempt ->
            val result = storage.verify("0000", nowEpochMs = 1_000L)
            assertFalse(result.unlocked)
            assertEquals(0, result.retryAfterSeconds, "attempt ${attempt + 1} should not lock")
        }
        assertEquals(3, storage.payload.failedAttempts)
    }

    @Test
    fun `fourth wrong pin starts the backoff`() {
        val storage = FakePinStorage(correctPin, correctDigest)
        repeat(3) { storage.verify("0000", nowEpochMs = 1_000L) }

        val result = storage.verify("0000", nowEpochMs = 1_000L)

        assertFalse(result.unlocked)
        assertEquals(PIN_BASE_BACKOFF_SECONDS, result.retryAfterSeconds)
        assertEquals(1_000L + PIN_BASE_BACKOFF_SECONDS * 1000L, storage.payload.blockedUntilEpochMs)
    }

    @Test
    fun `backoff doubles per failure and caps at one hour`() {
        val storage = FakePinStorage(correctPin, correctDigest)
        val retries = mutableListOf<Int>()
        var nowEpochMs = 0L
        repeat(12) {
            retries += storage.verify("0000", nowEpochMs = nowEpochMs).retryAfterSeconds
            // Move past the resulting lock so the next attempt counts again.
            nowEpochMs += PIN_MAX_BACKOFF_SECONDS * 1000L
        }

        assertEquals(
            listOf(0, 0, 0, 30, 60, 120, 240, 480, 960, 1920, 3600, 3600),
            retries,
        )
    }

    @Test
    fun `locked profile rejects without hashing until the lock expires`() {
        val storage = FakePinStorage(correctPin, correctDigest)
        repeat(4) { storage.verify("0000", nowEpochMs = 10_000L) }
        val hashesBeforeLock = storage.hashCalls

        val blocked = storage.verify(correctPin, nowEpochMs = 20_000L)

        assertFalse(blocked.unlocked)
        assertEquals(PIN_BASE_BACKOFF_SECONDS - 10, blocked.retryAfterSeconds)
        assertEquals(hashesBeforeLock, storage.hashCalls, "a locked profile must not hash")

        val afterExpiry = storage.verify(correctPin, nowEpochMs = 10_000L + PIN_BASE_BACKOFF_SECONDS * 1000L)

        assertTrue(afterExpiry.unlocked)
        assertEquals(0, storage.payload.failedAttempts)
    }

    @Test
    fun `admin reset of the cached payload clears an active lock`() {
        val storage = FakePinStorage(correctPin, correctDigest)
        repeat(4) { storage.verify("0000", nowEpochMs = 0L) }
        assertEquals(30, pinRemainingBlockSeconds(storage.payload.blockedUntilEpochMs, 0L))

        // Rewriting the cache (new salt/digest) starts from a clean throttle.
        storage.payload = CachedProfilePinPayload(salt = "new-salt", digest = correctDigest)

        assertTrue(storage.verify(correctPin, nowEpochMs = 1L).unlocked)
    }

    @Test
    fun `legacy payload without throttle fields is unlocked`() {
        val legacy = CachedProfilePinPayload(salt = "salt", digest = correctDigest)

        assertEquals(0, legacy.failedAttempts)
        assertEquals(0, pinRemainingBlockSeconds(legacy.blockedUntilEpochMs, 123L))
    }

    @Test
    fun `constant time comparison matches equal digests only`() {
        assertTrue(constantTimeEquals("abcdef", "abcdef"))
        assertFalse(constantTimeEquals("abcdef", "abcdeg"))
        assertFalse(constantTimeEquals("abcdef", "abcde"))
        assertFalse(constantTimeEquals("abcdef", "abcdef0"))
        assertFalse(constantTimeEquals("abcdef", ""))
        assertTrue(constantTimeEquals("", ""))
    }
}
