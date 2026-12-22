package com.e80.shared.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val PROTOCOL_VERSION = 1
const val MAX_MESSAGE_BYTES = 8 * 1024
const val MAX_ID_LENGTH = 64
const val MAX_DEVICE_NAME_LENGTH = 64
const val MAX_TEXT_LENGTH = 500

val E80Json: Json = Json {
    classDiscriminator = "type"
    ignoreUnknownKeys = false
    explicitNulls = false
}

@Serializable
sealed class Message {
    abstract val id: String
}

@Serializable
@SerialName("pair_request")
data class PairRequest(
    override val id: String,
    val deviceName: String,
    val protocolVersion: Int,
    val deviceId: String? = null,
    val pin: String? = null
) : Message()

@Serializable
@SerialName("pair_response")
data class PairResponse(
    override val id: String,
    val accepted: Boolean,
    val reason: String? = null
) : Message()

@Serializable
@SerialName("authenticate")
data class Authenticate(
    override val id: String,
    val deviceId: String,
    val nonce: String,
    val mac: String
) : Message()

@Serializable
@SerialName("command")
data class CommandMessage(
    override val id: String,
    val action: Action,
    val text: String? = null
) : Message()

@Serializable
@SerialName("command_ack")
data class CommandAck(
    override val id: String,
    val ok: Boolean,
    val error: String? = null
) : Message()

@Serializable
@SerialName("heartbeat")
data class Heartbeat(override val id: String) : Message()

@Serializable
@SerialName("device_info")
data class DeviceInfo(
    override val id: String,
    val deviceName: String,
    val model: String
) : Message()

@Serializable
@SerialName("connection_error")
data class ConnectionError(
    override val id: String,
    val code: String,
    val message: String
) : Message()

@Serializable
@SerialName("challenge")
data class Challenge(override val id: String, val nonce: String) : Message()

@Serializable
@SerialName("get_apps")
data class GetApps(override val id: String) : Message()

@Serializable
data class TvApp(val packageName: String, val label: String)

@Serializable
@SerialName("apps_list")
data class AppsList(override val id: String, val apps: List<TvApp>) : Message()

@Serializable
@SerialName("launch_app")
data class LaunchApp(override val id: String, val packageName: String) : Message()

/** Remote actions the receiver is allowed to perform. Anything else is rejected. */
@Serializable
enum class Action {
    @SerialName("dpad_up") DPAD_UP,
    @SerialName("dpad_down") DPAD_DOWN,
    @SerialName("dpad_left") DPAD_LEFT,
    @SerialName("dpad_right") DPAD_RIGHT,
    @SerialName("dpad_ok") DPAD_OK,
    @SerialName("back") BACK,
    @SerialName("home") HOME,
    @SerialName("menu") MENU,
    @SerialName("volume_up") VOLUME_UP,
    @SerialName("volume_down") VOLUME_DOWN,
    @SerialName("mute") MUTE,
    @SerialName("play") PLAY,
    @SerialName("pause") PAUSE,
    @SerialName("play_pause") PLAY_PAUSE,
    @SerialName("previous") PREVIOUS,
    @SerialName("next") NEXT,
    @SerialName("rewind") REWIND,
    @SerialName("fast_forward") FAST_FORWARD,
    @SerialName("text_input") TEXT_INPUT
}
