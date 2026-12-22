package com.e80.shared.protocol

import kotlinx.serialization.decodeFromString

/**
 * Validates every incoming message before it is acted on.
 * Returns null when valid, or a short human-readable reason when invalid.
 */
object MessageValidator {

    private val idPattern = Regex("^[A-Za-z0-9_-]+$")
    private val pinPattern = Regex("^[0-9]{4,10}$")

    fun decode(raw: String): Result<Message> {
        if (raw.toByteArray(Charsets.UTF_8).size > MAX_MESSAGE_BYTES) {
            return Result.failure(IllegalArgumentException("message too large"))
        }
        return runCatching { E80Json.decodeFromString<Message>(raw) }
    }

    fun validate(message: Message): String? {
        idError(message.id)?.let { return it }
        return when (message) {
            is PairRequest -> when {
                message.protocolVersion != PROTOCOL_VERSION -> "unsupported protocol version"
                !isSafeName(message.deviceName, MAX_DEVICE_NAME_LENGTH) -> "invalid device name"
                message.pin != null && !pinPattern.matches(message.pin) -> "invalid pin format"
                message.deviceId != null && idError(message.deviceId) != null -> "invalid device id"
                else -> null
            }
            is CommandMessage -> validateCommand(message)
            is LaunchApp -> if (!Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$").matches(message.packageName)) "invalid package name" else null
            is AppsList -> when {
                message.apps.size > 30 -> "too many apps"
                message.apps.any { !isSafeName(it.label, MAX_DEVICE_NAME_LENGTH) || it.packageName.length > 100 || !Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$").matches(it.packageName) } -> "invalid app entry"
                else -> null
            }
            is Authenticate -> when {
                idError(message.deviceId) != null -> "invalid device id"
                message.nonce.length !in 16..128 -> "invalid nonce"
                message.mac.length !in 16..128 -> "invalid mac"
                else -> null
            }
            is Challenge -> if (message.nonce.length !in 16..128) "invalid nonce" else null
            is PairResponse, is CommandAck, is Heartbeat, is DeviceInfo, is ConnectionError, is GetApps -> null
        }
    }

    private fun validateCommand(message: CommandMessage): String? {
        val text = message.text
        return if (message.action == Action.TEXT_INPUT) {
            when {
                text == null -> "text_input requires text"
                text.length > MAX_TEXT_LENGTH -> "text too long"
                text.any { it.isISOControl() } -> "text contains control characters"
                else -> null
            }
        } else {
            if (text != null) "text is only allowed for text_input" else null
        }
    }

    private fun idError(id: String): String? = when {
        id.isEmpty() || id.length > MAX_ID_LENGTH -> "invalid message id length"
        !idPattern.matches(id) -> "invalid message id characters"
        else -> null
    }

    private fun isSafeName(name: String, maxLength: Int): Boolean =
        name.isNotBlank() && name.length <= maxLength && name.none { it.isISOControl() }
}
