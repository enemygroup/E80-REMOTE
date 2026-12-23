package com.e80.remote.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.e80.remote.data.AppSettings
import com.e80.remote.viewmodel.Conn
import com.e80.remote.viewmodel.RemoteUiState
import com.e80.remote.viewmodel.RemoteViewModel
import com.e80.shared.protocol.Action
import com.e80.shared.protocol.MAX_TEXT_LENGTH
import kotlin.math.abs

/** Remote tab: header, TV selector, D-pad, side keys, media keys and shortcuts. */
@Composable
fun RemoteTab(
    vm: RemoteViewModel,
    state: RemoteUiState,
    haptic: Boolean,
    onOpenDevices: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpen: (Sub) -> Unit
) {
    val connected = state.conn == Conn.CONNECTED
    val haptics = LocalHapticFeedback.current
    fun press(action: Action) {
        if (haptic) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        vm.sendAction(action)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            E80Logo(54.dp)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("E80 REMOTE", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                Text("Control • Anywhere • Anytime", color = Dim, fontSize = 11.sp)
            }
            Text(
                "⚙",
                color = Color.White,
                fontSize = 24.sp,
                modifier = Modifier.clickable(onClick = onOpenSettings).padding(6.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            GlowPill(
                label = "▭  ${state.tvName ?: "No TV"}  ⌄",
                onClick = onOpenDevices,
                modifier = Modifier.weight(1f)
            )
            GlowPill(
                label = if (connected) "✓ Connected" else "⏻ Connect",
                onClick = {
                    when {
                        connected -> vm.disconnect()
                        state.host != null -> vm.reconnect()
                        else -> onOpenDevices()
                    }
                },
                modifier = Modifier.weight(1f),
                selected = connected
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SideKey("Home", connected) { press(Action.HOME) }
                SideKey("Back", connected) { press(Action.BACK) }
                SideKey("Menu", connected) { press(Action.MENU) }
                SideKey("More", true) { onOpen(Sub.TOUCHPAD) }
            }
            DPad(enabled = connected, onAction = { press(it) }, size = 186.dp)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SideKey("Exit", connected) { press(Action.BACK) }
                SideKey("VOL +", connected) { press(Action.VOLUME_UP) }
                SideKey("VOL −", connected) { press(Action.VOLUME_DOWN) }
                SideKey("Mute", connected) { press(Action.MUTE) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundKey("⏪", { press(Action.REWIND) }, enabled = connected, size = 58.dp)
            RoundKey("⏯", { press(Action.PLAY_PAUSE) }, enabled = connected, size = 58.dp)
            RoundKey("⏩", { press(Action.FAST_FORWARD) }, enabled = connected, size = 58.dp)
            RoundKey("■", { press(Action.PAUSE) }, enabled = connected, size = 58.dp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShortcutTile("Voice", Modifier.weight(1f)) { onOpen(Sub.VOICE) }
            ShortcutTile("Keyboard", Modifier.weight(1f)) { onOpen(Sub.KEYBOARD) }
            ShortcutTile("Channels", Modifier.weight(1f)) { onOpen(Sub.CHANNELS) }
            ShortcutTile("Fav", Modifier.weight(1f)) { onOpen(Sub.APPS) }
        }

        state.commandError?.let { Text(it, color = com.e80.neumorph.NeuPalette.Error, fontSize = 12.sp) }
        Text(
            "Some keys depend on E80 RECEIVER support. Keys that the receiver does not handle report an error.",
            color = Dim,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SideKey(label: String, enabled: Boolean, onClick: () -> Unit) {
    GlowPill(
        label = label,
        onClick = onClick,
        modifier = Modifier.width(72.dp),
        enabled = enabled,
        fontSize = 12.sp
    )
}

@Composable
private fun ShortcutTile(label: String, modifier: Modifier, onClick: () -> Unit) {
    GlowPill(label = label, onClick = onClick, modifier = modifier, fontSize = 12.sp)
}

@Composable
fun TouchpadScreen(vm: RemoteViewModel, settings: AppSettings, onBack: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val threshold = with(density) { (80.dp / settings.sensitivity).toPx() }

    fun fire(action: Action) {
        if (settings.haptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        vm.sendAction(action)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TopBar("Touchpad", onBack)
        Text("Swipe to move. Tap for OK. Double tap for Back. Long press for Menu.", color = Dim, fontSize = 13.sp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(28.dp))
                .border(2.dp, Color.White, RoundedCornerShape(28.dp))
                .background(PanelColor, RoundedCornerShape(28.dp))
                .pointerInput(settings) {
                    detectTapGestures(
                        onTap = { fire(Action.DPAD_OK) },
                        onDoubleTap = { fire(Action.BACK) },
                        onLongPress = { fire(Action.MENU) }
                    )
                }
                .pointerInput(settings) {
                    var total = Offset.Zero
                    detectDragGestures(
                        onDragStart = { total = Offset.Zero },
                        onDragEnd = {
                            val x = total.x
                            val y = total.y
                            val action = when {
                                abs(x) > abs(y) && abs(x) > threshold -> if (x > 0) Action.DPAD_RIGHT else Action.DPAD_LEFT
                                abs(y) > threshold -> if (y > 0) Action.DPAD_DOWN else Action.DPAD_UP
                                else -> null
                            }
                            action?.let { fire(it) }
                        },
                        onDragCancel = { total = Offset.Zero },
                        onDrag = { change, drag ->
                            change.consume()
                            total += drag
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text("TOUCHPAD", color = Dim, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private val KEY_ROWS_ABC = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
private val KEY_ROWS_123 = listOf("1234567890", "@#\$%&-+()", "*\"':;!?,.")
private val KEY_ROWS_SYM = listOf("~`|•√π÷×¶∆", "£¢€¥^°=\\{}", "©®™✓[]<>/")

@Composable
fun KeyboardScreen(vm: RemoteViewModel, state: RemoteUiState, onBack: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf("ABC") }
    var shift by rememberSaveable { mutableStateOf(false) }
    val connected = state.conn == Conn.CONNECTED
    val rows = when (mode) {
        "123" -> KEY_ROWS_123
        "Symbols" -> KEY_ROWS_SYM
        else -> KEY_ROWS_ABC
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TopBar("Keyboard", onBack)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(50))
                .border(1.5.dp, Rim, RoundedCornerShape(50))
                .background(PanelColor, RoundedCornerShape(50))
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                if (text.isEmpty()) "Search on TV…" else text,
                color = if (text.isEmpty()) Dim else Color.White,
                fontSize = 15.sp,
                maxLines = 1
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ABC", "123", "Symbols").forEach { m ->
                GlowPill(label = m, onClick = { mode = m }, modifier = Modifier.weight(1f), selected = mode == m, fontSize = 13.sp)
            }
        }

        rows.forEachIndexed { index, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                if (index == 2) {
                    KeyBox(if (shift) "⇧" else "⇪", Modifier.weight(1.4f)) { shift = !shift }
                }
                row.forEach { ch ->
                    val label = if (mode == "ABC" && shift) ch.uppercaseChar().toString() else ch.toString()
                    KeyBox(label, Modifier.weight(1f)) {
                        if (text.length < MAX_TEXT_LENGTH) text += label
                    }
                }
                if (index == 2) {
                    KeyBox("⌫", Modifier.weight(1.4f)) { if (text.isNotEmpty()) text = text.dropLast(1) }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            KeyBox("123", Modifier.weight(1.4f)) { mode = if (mode == "ABC") "123" else "ABC" }
            KeyBox("Space", Modifier.weight(3f)) { if (text.length < MAX_TEXT_LENGTH) text += " " }
            KeyBox("Enter", Modifier.weight(1.6f), enabled = connected && text.isNotEmpty()) {
                vm.sendAction(Action.TEXT_INPUT, text)
            }
        }

        GlowPill(
            label = "▭  Use this keyboard for TV only",
            onClick = { vm.sendAction(Action.TEXT_INPUT, text) },
            modifier = Modifier.fillMaxWidth(),
            enabled = connected && text.isNotEmpty()
        )

        state.commandError?.let { Text(it, color = com.e80.neumorph.NeuPalette.Error, fontSize = 12.sp) }
        Text(
            "Text input needs E80 RECEIVER support. Until then, Send reports an error.",
            color = Dim,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun KeyBox(label: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(PanelColor, RoundedCornerShape(10.dp))
            .border(1.dp, if (enabled) Rim else Faint, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (enabled) Color.White else Faint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun ChannelsScreen(vm: RemoteViewModel, state: RemoteUiState, onBack: () -> Unit) {
    var number by rememberSaveable { mutableStateOf("") }
    val connected = state.conn == Conn.CONNECTED

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TopBar("Channels", onBack)

        Text(
            if (number.isEmpty()) "Enter channel number" else number,
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { d ->
                    RoundKey(d, { if (number.length < 6) number += d }, Modifier.weight(1f), size = 82.dp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
            RoundKey("⌫", { number = number.dropLast(1) }, Modifier.weight(1f), size = 82.dp)
            RoundKey("0", { if (number.length < 6) number += "0" }, Modifier.weight(1f), size = 82.dp)
            RoundKey("✕", { number = "" }, Modifier.weight(1f), size = 82.dp)
        }

        GlowPill(
            label = "✓  OK",
            onClick = { if (number.isNotEmpty()) vm.sendAction(Action.TEXT_INPUT, number) },
            modifier = Modifier.fillMaxWidth(),
            enabled = connected && number.isNotEmpty()
        )

        state.commandError?.let { Text(it, color = com.e80.neumorph.NeuPalette.Error, fontSize = 12.sp) }
    }
}
