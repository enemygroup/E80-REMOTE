package com.e80.receiver

import com.e80.receiver.security.TrustStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalTime

data class TrustedDeviceUi(val deviceId: String, val name: String)

data class ReceiverUiState(
    val running: Boolean = false,
    val ipAddress: String? = null,
    val port: Int = 8765,
    val pin: String? = null,
    val pinExpiresAtMillis: Long? = null,
    val connectedPhone: String? = null,
    val trusted: List<TrustedDeviceUi> = emptyList(),
    val accessibilityEnabled: Boolean = false,
    val lastError: String? = null,
    val logs: List<String> = emptyList()
)

/** Single source of truth shared by the service (writer) and the UI (reader). */
object ReceiverState {
    private val _state = MutableStateFlow(ReceiverUiState())
    val state: StateFlow<ReceiverUiState> = _state.asStateFlow()

    fun update(transform: (ReceiverUiState) -> ReceiverUiState) {
        _state.update(transform)
    }

    /** Never pass PINs or keys to this function. */
    fun log(message: String) {
        _state.update { it.copy(logs = (listOf("${LocalTime.now().withNano(0)} $message") + it.logs).take(50)) }
    }

    fun refreshTrusted(store: TrustStore) {
        _state.update { state ->
            state.copy(trusted = store.all().map { TrustedDeviceUi(it.deviceId, it.name) })
        }
    }
}
