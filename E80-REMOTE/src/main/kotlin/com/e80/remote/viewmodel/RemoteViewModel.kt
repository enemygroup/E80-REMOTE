package com.e80.remote.viewmodel

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.e80.remote.data.AppSettings
import com.e80.remote.data.PairedTv
import com.e80.remote.data.SettingsRepository
import com.e80.remote.net.ClientEvent
import com.e80.remote.net.Discovery
import com.e80.remote.net.RemoteClient
import com.e80.remote.security.KeystoreVault
import com.e80.shared.pairing.HmacAuth
import com.e80.shared.pairing.KeyDerivation
import com.e80.shared.protocol.Action
import com.e80.shared.protocol.Authenticate
import com.e80.shared.protocol.Challenge
import com.e80.shared.protocol.CommandAck
import com.e80.shared.protocol.CommandMessage
import com.e80.shared.protocol.ConnectionError
import com.e80.shared.protocol.DeviceInfo
import com.e80.shared.protocol.E80Json
import com.e80.shared.protocol.Heartbeat
import com.e80.shared.protocol.GetApps
import com.e80.shared.protocol.AppsList
import com.e80.shared.protocol.LaunchApp
import com.e80.shared.protocol.Message
import com.e80.shared.protocol.PROTOCOL_VERSION
import com.e80.shared.protocol.PairRequest
import com.e80.shared.protocol.PairResponse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URI
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class RemoteViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SettingsRepository(app)
    private val discovery = Discovery(app)
    private val deviceLabel = "E80 REMOTE (${Build.MODEL})"

    private val _state = MutableStateFlow(RemoteUiState())
    val state: StateFlow<RemoteUiState> = _state.asStateFlow()

    val settings: StateFlow<AppSettings> =
        repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val paired: StateFlow<List<PairedTv>> =
        repo.paired.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private class Target(val host: String, val port: Int)

    private var phoneId: String? = null
    private var client: RemoteClient? = null
    private var generation = 0
    private var target: Target? = null
    private var tvName: String? = null
    private var pendingPin: String? = null
    private var authInFlight = false
    private var userDisconnected = false
    private var wasConnected = false
    private var reconnectAttempt = 0
    private var scanJob: Job? = null
    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null
    private val pending = ConcurrentHashMap<String, CompletableDeferred<CommandAck>>()

    init {
        viewModelScope.launch { phoneId = repo.phoneId() }
    }

    // ---------- discovery ----------

    fun startScan() {
        if (scanJob?.isActive == true) return
        _state.update { it.copy(scanning = true) }
        scanJob = viewModelScope.launch {
            discovery.discover()
                .catch { e -> setError("discovery failed: ${e.message}") }
                .collect { list -> _state.update { it.copy(discovered = list) } }
            _state.update { it.copy(scanning = false) }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        _state.update { it.copy(scanning = false) }
    }

    // ---------- connection ----------

    fun connect(host: String, port: Int) {
        if (host.isBlank() || port !in 1..65535) {
            setError("enter a valid IP address and port")
            return
        }
        userDisconnected = false
        wasConnected = false
        reconnectAttempt = 0
        openSocket(host.trim(), port)
    }

    fun reconnect() {
        val t = target ?: return
        userDisconnected = false
        openSocket(t.host, t.port)
    }

    fun disconnect() {
        userDisconnected = true
        reconnectJob?.cancel()
        closeSocket()
        _state.update { it.copy(conn = Conn.IDLE, tvName = null, error = null, commandError = null) }
    }

    fun forget(tvName: String) {
        viewModelScope.launch { repo.removePaired(tvName) }
    }

    /** Sends the PIN from the TV screen. The phone derives its key only after the TV accepts. */
    fun pair(pin: String) {
        if (!Regex("^[0-9]{4,10}$").matches(pin)) {
            setError("enter the PIN shown on the TV")
            return
        }
        val id = phoneId
        if (id == null) {
            setError("starting up, try again")
            return
        }
        pendingPin = pin
        val sent = sendMessage(
            PairRequest(
                id = newId(),
                deviceName = deviceLabel,
                protocolVersion = PROTOCOL_VERSION,
                deviceId = id,
                pin = pin
            )
        )
        if (!sent) {
            pendingPin = null
            setError("not connected to a TV")
        }
    }

    private fun openSocket(host: String, port: Int) {
        closeSocket()
        val uri = runCatching { URI("ws://$host:$port") }.getOrElse {
            setError("invalid address")
            return
        }
        target = Target(host, port)
        val gen = generation
        _state.update {
            it.copy(
                conn = if (it.conn == Conn.RECONNECTING) Conn.RECONNECTING else Conn.CONNECTING,
                host = host,
                port = port,
                error = null,
                commandError = null
            )
        }
        val socket = RemoteClient(uri) { event ->
            if (gen == generation) handleEvent(event)
        }
        client = socket
        socket.connect()
    }

    private fun closeSocket() {
        generation++
        heartbeatJob?.cancel()
        heartbeatJob = null
        authInFlight = false
        pendingPin = null
        val old = client
        client = null
        runCatching { old?.close() }
        pending.values.forEach { it.complete(CommandAck("closed", false, "disconnected")) }
        pending.clear()
    }

    private fun handleEvent(event: ClientEvent) {
        when (event) {
            is ClientEvent.Opened -> Unit
            is ClientEvent.Received -> handleMessage(event.message)
            is ClientEvent.Closed -> onClosed()
            is ClientEvent.Failed -> setError("connection problem (${event.reason})")
        }
    }

    private fun onClosed() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        client = null
        if (wasConnected && !userDisconnected && settings.value.autoReconnect && target != null) {
            _state.update { it.copy(conn = Conn.RECONNECTING, error = "connection lost, retrying") }
            scheduleReconnect()
        } else if (!userDisconnected) {
            _state.update { it.copy(conn = Conn.IDLE, error = it.error ?: "connection closed") }
        }
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        reconnectAttempt++
        val delayMs = minOf(30_000L, 1_000L shl minOf(reconnectAttempt, 5))
        reconnectJob = viewModelScope.launch {
            delay(delayMs)
            target?.let { openSocket(it.host, it.port) }
        }
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = viewModelScope.launch {
            while (isActive) {
                delay(HEARTBEAT_MS)
                sendMessage(Heartbeat(id = newId()))
            }
        }
    }

    // ---------- protocol handling ----------

    private fun handleMessage(message: Message) {
        when (message) {
            is DeviceInfo -> {
                val changedDevice = tvName != null && tvName != message.deviceName
                tvName = message.deviceName
                _state.update {
                    it.copy(
                        tvName = message.deviceName,
                        tvApps = if (changedDevice) emptyList() else it.tvApps,
                        appsLoading = false
                    )
                }
            }
            is Challenge -> onChallenge(message)
            is PairResponse -> onPairResponse(message)
            is CommandAck -> pending.remove(message.id)?.complete(message)
            is AppsList -> _state.update { it.copy(tvApps = message.apps, appsLoading = false, error = null) }
            is ConnectionError -> _state.update { it.copy(error = message.message, appsLoading = false) }
            else -> Unit
        }
    }

    private fun onChallenge(challenge: Challenge) {
        val name = tvName
        val saved = paired.value.firstOrNull { it.tvName == name }
        val id = phoneId
        if (saved == null || name == null) {
            _state.update { it.copy(conn = Conn.AWAITING_PIN) }
            return
        }
        val key = runCatching { KeystoreVault.decrypt(saved.encryptedKey) }.getOrNull()
        if (key == null || id == null) {
            viewModelScope.launch { repo.removePaired(name) }
            _state.update { it.copy(conn = Conn.AWAITING_PIN, error = "saved pairing unreadable, pair again") }
            return
        }
        authInFlight = true
        sendMessage(
            Authenticate(
                id = newId(),
                deviceId = id,
                nonce = challenge.nonce,
                mac = HmacAuth.sign(key, challenge.nonce)
            )
        )
        _state.update { it.copy(conn = Conn.AUTHENTICATING) }
    }

    private fun onPairResponse(response: PairResponse) {
        val pin = pendingPin
        pendingPin = null
        val wasAuth = authInFlight
        authInFlight = false
        val name = tvName

        if (response.accepted) {
            val id = phoneId
            val t = target
            if (pin != null && name != null && id != null && t != null) {
                val key = KeyDerivation.pairingKey(pin, id)
                val entry = PairedTv(name, t.host, t.port, KeystoreVault.encrypt(key))
                viewModelScope.launch { repo.savePaired(entry) }
            }
            wasConnected = true
            reconnectAttempt = 0
            _state.update { it.copy(conn = Conn.CONNECTED, error = null) }
            startHeartbeat()
        } else if (wasAuth && name != null) {
            // The TV rejected the saved key. Forget it and stop reconnecting.
            viewModelScope.launch { repo.removePaired(name) }
            wasConnected = false
            _state.update {
                it.copy(conn = Conn.IDLE, error = "saved pairing is no longer valid. Pair again from Devices.")
            }
        } else {
            _state.update { it.copy(conn = Conn.AWAITING_PIN, error = response.reason ?: "pairing failed") }
        }
    }

    // ---------- commands ----------

    // ---------- history (this app session only) ----------

    private val _history = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    fun clearHistory() {
        _history.value = emptyList()
    }

    fun sendAction(action: Action, text: String? = null) {
        viewModelScope.launch {
            val ack = sendCommand(action, text)
            val label = action.name.lowercase().replace('_', ' ')
            _history.update { (listOf(HistoryEntry(label, ack.ok, System.currentTimeMillis())) + it).take(100) }
            _state.update { it.copy(commandError = if (ack.ok) null else (ack.error ?: "command failed")) }
        }
    }

    private suspend fun sendCommand(action: Action, text: String?): CommandAck {
        if (_state.value.conn != Conn.CONNECTED) return CommandAck("local", false, "not connected to a TV")
        val id = newId()
        val waiter = CompletableDeferred<CommandAck>()
        pending[id] = waiter
        if (!sendMessage(CommandMessage(id = id, action = action, text = text))) {
            pending.remove(id)
            return CommandAck(id, false, "not connected to a TV")
        }
        return withTimeoutOrNull(COMMAND_TIMEOUT_MS) { waiter.await() }
            ?: run {
                pending.remove(id)
                CommandAck(id, false, "the TV did not respond")
            }
    }

    private fun sendMessage(message: Message): Boolean {
        val socket = client?.takeIf { it.isOpen } ?: return false
        socket.send(E80Json.encodeToString(Message.serializer(), message))
        return true
    }

    // ---------- TV app launcher ----------

    fun refreshTvApps() {
        if (_state.value.conn != Conn.CONNECTED) {
            setError("connect to E80 RECEIVER to load TV apps")
            return
        }
        _state.update { it.copy(appsLoading = true, error = null) }
        if (!sendMessage(GetApps(newId()))) {
            _state.update { it.copy(appsLoading = false, error = "could not request TV apps") }
        } else {
            viewModelScope.launch {
                delay(5_000L)
                if (_state.value.appsLoading) {
                    _state.update { it.copy(appsLoading = false, error = "TV app list request timed out") }
                }
            }
        }
    }

    fun launchTvApp(packageName: String) {
        viewModelScope.launch {
            if (_state.value.conn != Conn.CONNECTED) {
                setError("not connected to a TV")
                return@launch
            }
            val id = newId()
            val waiter = CompletableDeferred<CommandAck>()
            pending[id] = waiter
            if (!sendMessage(LaunchApp(id, packageName))) {
                pending.remove(id)
                setError("could not send app launch request")
                return@launch
            }
            val ack = withTimeoutOrNull(COMMAND_TIMEOUT_MS) { waiter.await() }
            if (ack == null) {
                pending.remove(id)
                _state.update { it.copy(commandError = "TV did not confirm app launch") }
            } else {
                _state.update { it.copy(commandError = if (ack.ok) null else ack.error) }
            }
        }
    }

    // ---------- settings ----------

    fun setHaptics(value: Boolean) {
        viewModelScope.launch { repo.setHaptics(value) }
    }

    fun setSensitivity(value: Float) {
        viewModelScope.launch { repo.setSensitivity(value) }
    }

    fun setAutoReconnect(value: Boolean) {
        viewModelScope.launch { repo.setAutoReconnect(value) }
    }

    // ---------- helpers ----------

    private fun setError(message: String) {
        _state.update { it.copy(error = message) }
    }

    private fun newId(): String = UUID.randomUUID().toString()

    override fun onCleared() {
        stopScan()
        reconnectJob?.cancel()
        closeSocket()
        super.onCleared()
    }

    companion object {
        private const val COMMAND_TIMEOUT_MS = 3_000L
        private const val HEARTBEAT_MS = 10_000L
    }
}
