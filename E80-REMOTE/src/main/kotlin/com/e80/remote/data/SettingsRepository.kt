package com.e80.remote.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/** A TV this phone has paired with. The key is encrypted with the Android Keystore. */
@Serializable
data class PairedTv(
    val tvName: String,
    val host: String,
    val port: Int,
    val encryptedKey: String
)

data class AppSettings(
    val haptics: Boolean = true,
    val sensitivity: Float = 1f,
    val autoReconnect: Boolean = true
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "e80_remote_prefs")

class SettingsRepository(private val context: Context) {

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            haptics = p[HAPTICS] ?: true,
            sensitivity = p[SENSITIVITY] ?: 1f,
            autoReconnect = p[AUTO_RECONNECT] ?: true
        )
    }

    val paired: Flow<List<PairedTv>> = context.dataStore.data.map { p -> readPaired(p) }

    suspend fun setHaptics(value: Boolean) {
        context.dataStore.edit { it[HAPTICS] = value }
    }

    suspend fun setSensitivity(value: Float) {
        context.dataStore.edit { it[SENSITIVITY] = value }
    }

    suspend fun setAutoReconnect(value: Boolean) {
        context.dataStore.edit { it[AUTO_RECONNECT] = value }
    }

    /** Stable random identifier for this phone, created on first use. */
    suspend fun phoneId(): String {
        context.dataStore.edit { if (it[PHONE_ID] == null) it[PHONE_ID] = UUID.randomUUID().toString() }
        return context.dataStore.data.first()[PHONE_ID]!!
    }

    suspend fun savePaired(tv: PairedTv) {
        context.dataStore.edit { p ->
            val updated = readPaired(p).filterNot { it.tvName == tv.tvName } + tv
            p[PAIRED] = Json.encodeToString(updated)
        }
    }

    suspend fun removePaired(tvName: String) {
        context.dataStore.edit { p ->
            p[PAIRED] = Json.encodeToString(readPaired(p).filterNot { it.tvName == tvName })
        }
    }

    private fun readPaired(p: Preferences): List<PairedTv> =
        p[PAIRED]?.let { raw -> runCatching { Json.decodeFromString<List<PairedTv>>(raw) }.getOrNull() }
            ?: emptyList()

    companion object {
        private val HAPTICS = booleanPreferencesKey("haptics")
        private val SENSITIVITY = floatPreferencesKey("sensitivity")
        private val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        private val PHONE_ID = stringPreferencesKey("phone_id")
        private val PAIRED = stringPreferencesKey("paired_tvs")
    }
}
