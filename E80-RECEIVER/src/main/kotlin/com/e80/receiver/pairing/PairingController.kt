package com.e80.receiver.pairing

import com.e80.shared.pairing.PairingRateLimiter
import com.e80.shared.pairing.PairingSession
import com.e80.shared.pairing.PinGenerator

enum class PairResult { OK, WRONG_PIN, EXPIRED, LOCKED }

/** Owns the active one-time PIN and enforces expiry and rate limiting. */
class PairingController(
    private val pinGenerator: PinGenerator = PinGenerator(),
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val limiter = PairingRateLimiter()
    private var session: PairingSession? = null

    /** Creates a new PIN, invalidating any previous one. Returns the PIN. */
    @Synchronized
    fun rotate(): String {
        val newSession = PairingSession(pinGenerator.generate(6), clock())
        session = newSession
        return newSession.pin
    }

    @Synchronized
    fun attempt(pin: String): PairResult {
        val now = clock()
        if (limiter.isLocked(now)) return PairResult.LOCKED
        val current = session
        if (current == null || current.isExpired(now)) return PairResult.EXPIRED
        if (current.verify(pin, now)) {
            session = null // one-time use
            limiter.recordSuccess()
            return PairResult.OK
        }
        limiter.recordFailure(now)
        return PairResult.WRONG_PIN
    }
}
