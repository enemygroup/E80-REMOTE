package com.e80.shared

import com.e80.shared.protocol.Action
import com.e80.shared.protocol.CommandMessage
import com.e80.shared.protocol.E80Json
import com.e80.shared.protocol.Message
import com.e80.shared.protocol.MessageValidator
import com.e80.shared.protocol.PairRequest
import com.e80.shared.protocol.LaunchApp
import com.e80.shared.protocol.AppsList
import com.e80.shared.protocol.TvApp
import com.e80.shared.protocol.PROTOCOL_VERSION
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class ProtocolValidationTest {

    @Test
    fun commandRoundTripsThroughJson() {
        val original: Message = CommandMessage(id = "cmd-1", action = Action.DPAD_UP)
        val json = E80Json.encodeToString(Message.serializer(), original)
        assertTrue(json.contains("\"type\":\"command\""))
        val decoded = MessageValidator.decode(json).getOrThrow()
        assertEquals(original, decoded)
    }

    @Test
    fun validCommandPasses() {
        assertNull(MessageValidator.validate(CommandMessage("cmd-2", Action.VOLUME_UP)))
    }

    @Test
    fun textInputRequiresText() {
        assertNotNull(MessageValidator.validate(CommandMessage("cmd-3", Action.TEXT_INPUT, text = null)))
        assertNull(MessageValidator.validate(CommandMessage("cmd-4", Action.TEXT_INPUT, text = "नमस्ते")))
    }

    @Test
    fun textRejectedForNonTextActions() {
        assertNotNull(MessageValidator.validate(CommandMessage("cmd-5", Action.HOME, text = "x")))
    }

    @Test
    fun controlCharactersInTextAreRejected() {
        assertNotNull(MessageValidator.validate(CommandMessage("cmd-6", Action.TEXT_INPUT, text = "a\u0000b")))
    }

    @Test
    fun overlongTextIsRejected() {
        val tooLong = "a".repeat(501)
        assertNotNull(MessageValidator.validate(CommandMessage("cmd-7", Action.TEXT_INPUT, text = tooLong)))
    }

    @Test
    fun invalidIdsAreRejected() {
        assertNotNull(MessageValidator.validate(CommandMessage("", Action.BACK)))
        assertNotNull(MessageValidator.validate(CommandMessage("../etc", Action.BACK)))
        assertNotNull(MessageValidator.validate(CommandMessage("a".repeat(65), Action.BACK)))
    }

    @Test
    fun wrongProtocolVersionIsRejected() {
        val msg = PairRequest(id = "p-1", deviceName = "Phone", protocolVersion = PROTOCOL_VERSION + 1)
        assertNotNull(MessageValidator.validate(msg))
    }

    @Test
    fun controlCharactersInDeviceNameAreRejected() {
        val msg = PairRequest(id = "p-2", deviceName = "Pho\nne", protocolVersion = PROTOCOL_VERSION)
        assertNotNull(MessageValidator.validate(msg))
    }

    @Test
    fun unknownActionIsRejectedAtDecode() {
        val raw = """{"type":"command","id":"x-1","action":"shell_exec"}"""
        assertTrue(MessageValidator.decode(raw).isFailure)
    }

    @Test
    fun unknownFieldIsRejectedAtDecode() {
        val raw = """{"type":"heartbeat","id":"h-1","extra":"nope"}"""
        assertTrue(MessageValidator.decode(raw).isFailure)
    }

    @Test
    fun oversizedMessageIsRejectedBeforeParsing() {
        val raw = "{" + "\"a\":\"" + "x".repeat(9_000) + "\"}"
        assertTrue(MessageValidator.decode(raw).isFailure)
    }

    @Test
    fun malformedJsonIsRejected() {
        assertFalse(MessageValidator.decode("not json").isSuccess)
    }

    @Test
    fun appLaunchAcceptsOnlyPackageNames() {
        assertNull(MessageValidator.validate(LaunchApp("launch-1", "com.google.android.youtube.tv")))
        assertNotNull(MessageValidator.validate(LaunchApp("launch-2", "../../shell")))
    }

    @Test
    fun appListValidatesNamesAndBounds() {
        assertNull(MessageValidator.validate(AppsList("apps-1", listOf(TvApp("com.example.tv", "Example TV")))))
        assertNotNull(MessageValidator.validate(AppsList("apps-2", listOf(TvApp("bad package", "Example")))))
        assertNotNull(MessageValidator.validate(AppsList("apps-3", (1..31).map { TvApp("com.example.app$it", "App $it") })))
    }
}
