package com.e80.remote.net

import com.e80.shared.protocol.Message
import com.e80.shared.protocol.MessageValidator
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import java.net.URI

sealed class ClientEvent {
    object Opened : ClientEvent()
    data class Received(val message: Message) : ClientEvent()
    data class Closed(val reason: String) : ClientEvent()
    data class Failed(val reason: String) : ClientEvent()
}

/** WebSocket client for one TV. Invalid inbound messages are dropped before reaching the app. */
class RemoteClient(uri: URI, private val onEvent: (ClientEvent) -> Unit) : WebSocketClient(uri) {

    init {
        setConnectionLostTimeout(30)
    }

    override fun onOpen(handshake: ServerHandshake?) {
        onEvent(ClientEvent.Opened)
    }

    override fun onMessage(message: String?) {
        if (message == null) return
        val decoded = MessageValidator.decode(message).getOrNull() ?: return
        if (MessageValidator.validate(decoded) != null) return
        onEvent(ClientEvent.Received(decoded))
    }

    override fun onClose(code: Int, reason: String?, remote: Boolean) {
        onEvent(ClientEvent.Closed(reason.orEmpty()))
    }

    override fun onError(ex: Exception?) {
        onEvent(ClientEvent.Failed(ex?.javaClass?.simpleName ?: "error"))
    }
}
