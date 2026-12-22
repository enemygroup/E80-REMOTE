package com.e80.shared

import com.e80.shared.pairing.HmacAuth
import com.e80.shared.pairing.PairingRateLimiter
import com.e80.shared.pairing.PairingSession
import com.e80.shared.pairing.PinGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

class PairingTest {

    @Test
    fun pinHasRequestedLengthAndDigitsOnly() {
        repeat(200) {
            val pin = PinGenerator().generate(6)
            assertEquals(6, pin.length)
            assertTrue(pin.all { it.isDigit() })
        }
    }

    @Test
    fun pinRejectsInvalidLength() {
        assertFailsWith<IllegalArgumentException> { PinGenerator().generate(3) }
    }

    @Test
    fun tenDigitPinDoesNotOverflow() {
        val pin = PinGenerator().generate(10)
        assertEquals(10, pin.length)
        assertTrue(pin.all { it.isDigit() })
    }

    @Test
    fun pinKeepsLeadingZeros() {
        val fixed = object : java.security.SecureRandom() {
            override fun nextInt(bound: Int): Int = 7
        }
        assertEquals("000007", PinGenerator(fixed).generate(6))
    }

    @Test
    fun sessionAcceptsCorrectPinBeforeExpiry() {
        val session = PairingSession(pin = "123456", createdAtMillis = 0L, ttlMillis = 1_000L)
        assertTrue(session.verify("123456", nowMillis = 999L))
    }

    @Test
    fun sessionRejectsWrongPin() {
        val session = PairingSession(pin = "123456", createdAtMillis = 0L, ttlMillis = 1_000L)
        assertFalse(session.verify("123457", nowMillis = 10L))
        assertFalse(session.verify("12345", nowMillis = 10L))
    }

    @Test
    fun sessionExpiresAtTtlBoundary() {
        val session = PairingSession(pin = "123456", createdAtMillis = 0L, ttlMillis = 1_000L)
        assertFalse(session.isExpired(999L))
        assertTrue(session.isExpired(1_000L))
        assertFalse(session.verify("123456", nowMillis = 1_000L))
    }

    @Test
    fun clockGoingBackwardsCountsAsExpired() {
        val session = PairingSession(pin = "123456", createdAtMillis = 5_000L, ttlMillis = 1_000L)
        assertTrue(session.isExpired(4_000L))
    }

    @Test
    fun rateLimiterLocksAfterMaxFailuresAndRecovers() {
        val limiter = PairingRateLimiter(maxFailures = 3, lockoutMillis = 100L)
        limiter.recordFailure(0L)
        limiter.recordFailure(0L)
        assertFalse(limiter.isLocked(0L))
        limiter.recordFailure(0L)
        assertTrue(limiter.isLocked(50L))
        assertFalse(limiter.isLocked(100L))
    }

    @Test
    fun rateLimiterSuccessResetsFailureCount() {
        val limiter = PairingRateLimiter(maxFailures = 2, lockoutMillis = 100L)
        limiter.recordFailure(0L)
        limiter.recordSuccess()
        limiter.recordFailure(0L)
        assertFalse(limiter.isLocked(0L))
    }

    @Test
    fun hmacVerifiesOnlyWithCorrectKeyAndData() {
        val key = ByteArray(32) { it.toByte() }
        val mac = HmacAuth.sign(key, "nonce-abc")
        assertTrue(HmacAuth.verify(key, "nonce-abc", mac))
        assertFalse(HmacAuth.verify(key, "nonce-xyz", mac))
        assertFalse(HmacAuth.verify(ByteArray(32), "nonce-abc", mac))
    }

    @Test
    fun noncesAreUniqueAndUrlSafe() {
        val a = HmacAuth.newNonce()
        val b = HmacAuth.newNonce()
        assertTrue(a != b)
        assertTrue(a.all { it.isLetterOrDigit() || it == '-' || it == '_' })
    }
}
