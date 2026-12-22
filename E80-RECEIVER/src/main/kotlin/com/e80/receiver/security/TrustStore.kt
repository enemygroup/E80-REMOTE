package com.e80.receiver.security

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class StoredDevice(val deviceId: String, val name: String, val encryptedKey: String)

/**
 * Trusted phones. Keys are encrypted with the Keystore before being written.
 * Stored in SharedPreferences as JSON (the spec asked for DataStore; this is a documented deviation
 * because the data is small and synchronous access simplifies the server thread).
 */
class TrustStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized
    fun all(): List<StoredDevice> {
        val raw = prefs.getString(KEY_DEVICES, null) ?: return emptyList()
        return runCatching { Json.decodeFromString<List<StoredDevice>>(raw) }.getOrDefault(emptyList())
    }

    @Synchronized
    fun save(deviceId: String, name: String, key: ByteArray) {
        val updated = all().filterNot { it.deviceId == deviceId } +
            StoredDevice(deviceId, name.take(64), KeystoreVault.encrypt(key))
        prefs.edit().putString(KEY_DEVICES, Json.encodeToString(updated)).apply()
    }

    @Synchronized
    fun keyFor(deviceId: String): ByteArray? =
        all().firstOrNull { it.deviceId == deviceId }
            ?.let { runCatching { KeystoreVault.decrypt(it.encryptedKey) }.getOrNull() }

    @Synchronized
    fun nameFor(deviceId: String): String? = all().firstOrNull { it.deviceId == deviceId }?.name

    @Synchronized
    fun remove(deviceId: String) {
        val updated = all().filterNot { it.deviceId == deviceId }
        prefs.edit().putString(KEY_DEVICES, Json.encodeToString(updated)).apply()
    }

    @Synchronized
    fun clear() {
        prefs.edit().remove(KEY_DEVICES).apply()
    }

    companion object {
        private const val PREFS = "e80_trust"
        private const val KEY_DEVICES = "devices"
    }
}
