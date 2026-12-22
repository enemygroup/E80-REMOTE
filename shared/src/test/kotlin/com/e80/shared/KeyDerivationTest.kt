package com.e80.shared

import com.e80.shared.pairing.KeyDerivation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KeyDerivationTest {
    @Test
    fun sameInputsGiveSameKey() {
        val a = KeyDerivation.pairingKey("123456", "dev-1")
        val b = KeyDerivation.pairingKey("123456", "dev-1")
        assertTrue(a.contentEquals(b))
        assertEquals(32, a.size)
    }

    @Test
    fun differentPinOrDeviceGivesDifferentKey() {
        val base = KeyDerivation.pairingKey("123456", "dev-1")
        assertFalse(base.contentEquals(KeyDerivation.pairingKey("123457", "dev-1")))
        assertFalse(base.contentEquals(KeyDerivation.pairingKey("123456", "dev-2")))
    }
}
