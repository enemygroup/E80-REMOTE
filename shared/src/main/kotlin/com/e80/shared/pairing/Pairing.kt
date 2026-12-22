package com.e80.shared.pairing

import java.security.MessageDigest
import java.security.SecureRandom

/** Generates a cryptographically secure numeric PIN. No fixed or universal PINs. */
class PinGenerator(private val random: SecureRandom = SecureRandom()) {
    fun generate(digits: Int = 6): String {
        require(digits in 4..10) { "digits must be between 4 and 10" }
        if (digits <= 9) {
            var bound = 1
            repeat(digits) { bound *= 10 }
            return random.nextInt(bound).toString().padStart(digits, '0')
        }
        return buildString(digits) {
            repeat(digits) { append(random.nextInt(10)) }
        }
    }
}

/** A single pairing attempt window. Expires after [ttlMillis]. */
class PairingSession(
    val pin: String,
    private val createdAtMillis: Long,
    private val ttlMillis: Long = DEFAULT_TTL_MILLIS
) {
    fun isExpired(nowMillis: Long): Boolean =
        nowMillis < createdAtMillis || nowMillis - createdAtMillis >= ttlMillis

    /** Constant-time comparison; false when expired or wrong. */
    fun verify(candidate: String, nowMillis: Long): Boolean {
        if (isExpired(nowMillis)) return false
        return MessageDigest.isEqual(pin.toByteArray(Charsets.UTF_8), candidate.toByteArray(Charsets.UTF_8))
    }

    companion object {
        const val DEFAULT_TTL_MILLIS = 120_000L
    }
}

/** Locks pairing after repeated failures to slow brute-force attempts. */
class PairingRateLimiter(
    private val maxFailures: Int = 5,
    private val lockoutMillis: Long = 60_000L
) {
    init {
        require(maxFailures > 0) { "maxFailures must be positive" }
        require(lockoutMillis > 0) { "lockoutMillis must be positive" }
    }

    private var failures = 0
    private var lockedUntilMillis = 0L

    @Synchronized
    fun isLocked(nowMillis: Long): Boolean = nowMillis < lockedUntilMillis

    @Synchronized
    fun recordFailure(nowMillis: Long) {
        failures++
        if (failures >= maxFailures) {
            lockedUntilMillis = nowMillis + lockoutMillis
            failures = 0
        }
    }

    @Synchronized
    fun recordSuccess() {
        failures = 0
    }
}
