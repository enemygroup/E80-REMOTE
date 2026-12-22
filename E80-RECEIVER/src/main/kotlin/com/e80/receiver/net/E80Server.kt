package com.e80.receiver.net

import com.e80.receiver.ReceiverState
import com.e80.receiver.commands.CommandExecutor
import com.e80.receiver.pairing.PairResult
import com.e80.receiver.pairing.PairingController
import com.e80.receiver.security.TrustStore
import com.e80.shared.pairing.HmacAuth
import com.e80.shared.pairing.KeyDerivation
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
import com.e80.shared.protocol.MessageValidator
import com.e80.shared.protocol.PairRequest
import com.e80.shared.protocol.PairResponse
import org.java_websocket.WebSocket
import org.java_websocket.handshake.ClientHandshake
import org.java_websocket.server.WebSocketServer
import java.net.InetSocketAddress
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Local WebSocket server. Every connection must pair or authenticate before it can send commands.
 * Plain WebSocket (ws://) for now: see README for the transport security limitation.
 */
class E80Server(
    private val trust: TrustStore,
    private val pairing: PairingController,
    private val executor: CommandExecutor,
    private val deviceName: String,
    private val model: String,
    private val onPhoneChanged: (String?) -> Unit,
    private val onPaired: () -> Unit
) : WebSocketServer(InetSocketAddress(PORT)) {

    private class ConnState(val nonce: String) {
        var name: String? = null
        var nonceUsed = false
        var authenticated = false
    }

    private val states = ConcurrentHashMap<WebSocket, ConnState>()

    companion object {
        const val PORT = 8765
        const val MAX_CONNECTIONS = 3
    }

    init {
        setConnectionLostTimeout(30)
    }

    override fun onStart() {
        ReceiverState.log("server listening on port $PORT")
    }

    override fun onOpen(conn: WebSocket, handshake: ClientHandshake) {
        if (states.size >= MAX_CONNECTIONS) {
            conn.close(1013, "too many connections")
            return
        }
        val state = ConnState(HmacAuth.newNonce())
        states[conn] = state
        ReceiverState.log("connection opened (${states.size} active)")
        send(conn, DeviceInfo(newId(), deviceName, model))
        send(conn, Challenge(newId(), state.nonce))
    }

    override fun onClose(conn: WebSocket, code: Int, reason: String?, remote: Boolean) {
        val state = states.remove(conn) ?: return
        if (state.authenticated) {
            ReceiverState.log("phone disconnected")
            onPhoneChanged(currentPhoneName())
        }
    }

    override fun onMessage(conn: WebSocket, raw: String) {
        val state = states[conn] ?: return

        val message = MessageValidator.decode(raw).getOrElse {
            send(conn, ConnectionError(newId(), "invalid_message", "could not parse message"))
            conn.close(1003, "invalid message")
            return
        }

        MessageValidator.validate(message)?.let { reason ->
            if (message is CommandMessage) send(conn, CommandAck(message.id, false, reason))
            else send(conn, ConnectionError(message.id, "invalid", reason))
            return
        }

        when (message) {
            is Heartbeat -> send(conn, Heartbeat(message.id))
            is PairRequest -> handlePair(conn, state, message)
            is Authenticate -> handleAuth(conn, state, message)
            is CommandMessage -> {
                if (!state.authenticated) {
                    send(conn, ConnectionError(message.id, "unauthenticated", "pair or authenticate first"))
                    conn.close(1008, "unauthenticated")
                } else {
                    val (ok, error) = executor.execute(message.action, message.text)
                    send(conn, CommandAck(message.id, ok, error))
                }
            }
            is GetApps -> if (state.authenticated) send(conn, AppsList(message.id, executor.listApps()))
                else send(conn, ConnectionError(message.id, "unauthenticated", "pair or authenticate first"))
            is LaunchApp -> if (state.authenticated) {
                val (ok, error) = executor.launchApp(message.packageName)
                send(conn, CommandAck(message.id, ok, error))
            } else send(conn, ConnectionError(message.id, "unauthenticated", "pair or authenticate first"))
            else -> send(conn, ConnectionError(message.id, "unexpected", "message type not accepted"))
        }
    }

    override fun onError(conn: WebSocket?, ex: Exception) {
        ReceiverState.log("network error: ${ex.javaClass.simpleName}")
        if (conn == null) ReceiverState.update { it.copy(lastError = "server error: ${ex.javaClass.simpleName}") }
    }

    /** Closes every connected phone. Trusted entries are kept. */
    fun disconnectAll() {
        states.keys.toList().forEach { it.close(1000, "disconnected by TV") }
    }

    private fun handlePair(conn: WebSocket, state: ConnState, msg: PairRequest) {
        val pin = msg.pin
        val deviceId = msg.deviceId
        if (pin == null || deviceId == null) {
            send(conn, PairResponse(msg.id, false, "missing pin or device id"))
            return
        }
        when (pairing.attempt(pin)) {
            PairResult.OK -> {
                trust.save(deviceId, msg.deviceName, KeyDerivation.pairingKey(pin, deviceId))
                state.name = msg.deviceName
                state.authenticated = true
                send(conn, PairResponse(msg.id, true, null))
                ReceiverState.log("paired with ${msg.deviceName}")
                onPhoneChanged(msg.deviceName)
                onPaired()
            }
            PairResult.WRONG_PIN -> {
                ReceiverState.log("wrong PIN attempt")
                send(conn, PairResponse(msg.id, false, "incorrect PIN"))
            }
            PairResult.LOCKED -> {
                ReceiverState.log("pairing locked after repeated failures")
                send(conn, PairResponse(msg.id, false, "too many attempts, wait one minute"))
            }
            PairResult.EXPIRED -> {
                send(conn, PairResponse(msg.id, false, "no active PIN, check the TV"))
            }
        }
    }

    private fun handleAuth(conn: WebSocket, state: ConnState, msg: Authenticate) {
        val key = trust.keyFor(msg.deviceId)
        val valid = key != null && !state.nonceUsed &&
            msg.nonce == state.nonce && HmacAuth.verify(key, msg.nonce, msg.mac)
        if (!valid) {
            ReceiverState.log("authentication rejected")
            send(conn, PairResponse(msg.id, false, "authentication failed"))
            conn.close(1008, "authentication failed")
            return
        }
        state.nonceUsed = true
        state.name = trust.nameFor(msg.deviceId) ?: "Phone"
        state.authenticated = true
        send(conn, PairResponse(msg.id, true, null))
        ReceiverState.log("authenticated ${state.name}")
        onPhoneChanged(state.name)
    }

    private fun currentPhoneName(): String? = states.values.firstOrNull { it.authenticated }?.name

    private fun send(conn: WebSocket, message: Message) {
        if (conn.isOpen) conn.send(E80Json.encodeToString(Message.serializer(), message))
    }

    private fun newId(): String = UUID.randomUUID().toString()
}
