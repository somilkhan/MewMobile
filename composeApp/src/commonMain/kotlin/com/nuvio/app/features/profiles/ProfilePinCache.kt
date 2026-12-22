package com.nuvio.app.features.profiles

import kotlinx.serialization.Serializable

@Serializable
internal data class CachedProfilePinPayload(
    val salt: String,
    val digest: String,
    val profileUserId: String = "",
    val profileUpdatedAt: String = "",
    // Offline verification throttle. Older payloads deserialize with no lockout.
    val failedAttempts: Int = 0,
    val blockedUntilEpochMs: Long = 0L,
)

/** Wrong PINs accepted before any lockout is applied. */
internal const val PIN_FREE_ATTEMPTS = 3

/** First lockout after the free attempts, doubled for every further failure. */
internal const val PIN_BASE_BACKOFF_SECONDS = 30

/** Lockouts never exceed one hour, so a forgotten PIN cannot brick a profile forever. */
internal const val PIN_MAX_BACKOFF_SECONDS = 3600

internal fun generateProfilePinSalt(): String =
    ProfilePinCrypto.secureRandomBytes(32)
        .joinToString(separator = "") { byte ->
            byte.toUByte().toString(16).padStart(2, '0')
        }

internal fun hashProfilePin(profileIndex: Int, salt: String, pin: String): String =
    ProfilePinCrypto.sha256Hex("profile:$profileIndex:$salt:$pin")

/**
 * Lockout length for a number of consecutive failures: none for the first
 * [PIN_FREE_ATTEMPTS], then 30s, 60s, 120s, ... capped at one hour.
 */
internal fun pinBackoffSeconds(failedAttempts: Int): Int {
    if (failedAttempts <= PIN_FREE_ATTEMPTS) return 0
    var seconds = PIN_BASE_BACKOFF_SECONDS.toLong()
    repeat(failedAttempts - PIN_FREE_ATTEMPTS - 1) {
        seconds = (seconds * 2).coerceAtMost(PIN_MAX_BACKOFF_SECONDS.toLong())
    }
    return seconds.toInt()
}

/** Seconds left on an active lockout, rounded up; 0 when the lock expired. */
internal fun pinRemainingBlockSeconds(blockedUntilEpochMs: Long, nowEpochMs: Long): Int {
    if (blockedUntilEpochMs <= nowEpochMs) return 0
    return ((blockedUntilEpochMs - nowEpochMs + 999L) / 1000L)
        .coerceAtMost(PIN_MAX_BACKOFF_SECONDS.toLong())
        .toInt()
}

internal fun CachedProfilePinPayload.withFailedAttempt(nowEpochMs: Long): CachedProfilePinPayload {
    val attempts = failedAttempts + 1
    val backoffSeconds = pinBackoffSeconds(attempts)
    return copy(
        failedAttempts = attempts,
        blockedUntilEpochMs = if (backoffSeconds > 0) nowEpochMs + backoffSeconds * 1000L else 0L,
    )
}

internal fun CachedProfilePinPayload.withSuccessfulAttempt(): CachedProfilePinPayload =
    copy(failedAttempts = 0, blockedUntilEpochMs = 0L)

internal data class PinAttemptOutcome(
    val unlocked: Boolean = false,
    val retryAfterSeconds: Int = 0,
    /** Payload to persist, or null when nothing changed. */
    val updatedPayload: CachedProfilePinPayload? = null,
)

/**
 * Applies the offline throttle around one PIN attempt. The hash is only
 * invoked when the payload is not locked, and the returned payload carries
 * the failure counter or the reset after a success.
 */
internal fun verifyPinWithThrottle(
    cached: CachedProfilePinPayload,
    pin: String,
    nowEpochMs: Long,
    hash: (String) -> String,
): PinAttemptOutcome {
    val blockedSeconds = pinRemainingBlockSeconds(cached.blockedUntilEpochMs, nowEpochMs)
    if (blockedSeconds > 0) {
        return PinAttemptOutcome(unlocked = false, retryAfterSeconds = blockedSeconds)
    }

    if (constantTimeEquals(cached.digest, hash(pin))) {
        val cleared = cached.withSuccessfulAttempt()
        return PinAttemptOutcome(unlocked = true, updatedPayload = cleared.takeIf { it != cached })
    }

    val throttled = cached.withFailedAttempt(nowEpochMs)
    return PinAttemptOutcome(
        unlocked = false,
        retryAfterSeconds = pinRemainingBlockSeconds(throttled.blockedUntilEpochMs, nowEpochMs),
        updatedPayload = throttled,
    )
}

/**
 * Compares two digests without an early exit so the time spent does not reveal
 * how many leading characters of a guessed digest were correct.
 */
internal fun constantTimeEquals(expected: String, actual: String): Boolean {
    val expectedBytes = expected.encodeToByteArray()
    val actualBytes = actual.encodeToByteArray()
    var difference = expectedBytes.size xor actualBytes.size
    val length = maxOf(expectedBytes.size, actualBytes.size)
    for (index in 0 until length) {
        val left = if (index < expectedBytes.size) expectedBytes[index].toInt() else 0
        val right = if (index < actualBytes.size) actualBytes[index].toInt() else 0
        difference = difference or (left xor right)
    }
    return difference == 0
}
