package com.e80.shared.pairing

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * HMAC-SHA256 helpers for proving possession of a session key.
 * Key storage (Android Keystore) and the full handshake are handled by the apps.
 */
object HmacAuth {
    private const val ALGORITHM = "HmacSHA256"
    private val random = SecureRandom()

    fun newNonce(byteCount: Int = 16): String {
        val bytes = ByteArray(byteCount)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun sign(key: ByteArray, data: String): String {
        val mac = Mac.getInstance(ALGORITHM)
        mac.init(SecretKeySpec(key, ALGORITHM))
        return Base64.getUrlEncoder().withoutPadding()
            .encodeToString(mac.doFinal(data.toByteArray(Charsets.UTF_8)))
    }

    fun verify(key: ByteArray, data: String, providedMac: String): Boolean {
        val expected = sign(key, data)
        return MessageDigest.isEqual(expected.toByteArray(Charsets.UTF_8), providedMac.toByteArray(Charsets.UTF_8))
    }
}
