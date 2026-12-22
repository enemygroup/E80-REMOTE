package com.e80.shared.pairing

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Derives the per-phone pairing key from the PIN both sides know.
 * Phase 2 limitation: the PIN is low-entropy and the pairing request is not yet
 * encrypted, so an eavesdropper on the Wi-Fi who sees the PIN exchange can derive
 * this key. Transport encryption is planned.
 */
object KeyDerivation {
    private const val ALGORITHM = "HmacSHA256"

    fun pairingKey(pin: String, deviceId: String): ByteArray {
        val mac = Mac.getInstance(ALGORITHM)
        mac.init(SecretKeySpec(pin.toByteArray(Charsets.UTF_8), ALGORITHM))
        return mac.doFinal("e80-pair-v1|$deviceId".toByteArray(Charsets.UTF_8))
    }
}
