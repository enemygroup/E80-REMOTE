package com.e80.remote.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.e80.neumorph.NeuButton
import com.e80.neumorph.NeuCard
import com.e80.neumorph.NeuPalette
import com.e80.neumorph.neu
import com.e80.remote.data.AppSettings
import com.e80.remote.viewmodel.Conn
import com.e80.remote.viewmodel.RemoteUiState
import com.e80.remote.viewmodel.RemoteViewModel
import com.e80.shared.protocol.Action
import com.e80.shared.protocol.MAX_TEXT_LENGTH
import kotlin.math.abs

@Composable
fun RemoteScreen(
    vm: RemoteViewModel,
    state: RemoteUiState,
    haptic: Boolean,
    onBack: () -> Unit
) {
    val connected = state.conn == Conn.CONNECTED
    val press: (Action) -> Unit = { vm.sendAction(it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader("Remote", onBack)
        Text(state.tvName ?: "Not connected", color = NeuPalette.TextDim)
        state.commandError?.let { Text(it, color = NeuPalette.Error) }

        NeuCard {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Spacer(Modifier.weight(1f))
                KeyButton("▲", Action.DPAD_UP, connected, haptic, press, Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KeyButton("◀", Action.DPAD_LEFT, connected, haptic, press, Modifier.weight(1f))
                KeyButton("OK", Action.DPAD_OK, connected, haptic, press, Modifier.weight(1f))
                KeyButton("▶", Action.DPAD_RIGHT, connected, haptic, press, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Spacer(Modifier.weight(1f))
                KeyButton("▼", Action.DPAD_DOWN, connected, haptic, press, Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
            }
        }

        NeuCard {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KeyButton("Back", Action.BACK, connected, haptic, press, Modifier.weight(1f))
                KeyButton("Home", Action.HOME, connected, haptic, press, Modifier.weight(1f))
                KeyButton("Menu", Action.MENU, connected, haptic, press, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KeyButton("Vol −", Action.VOLUME_DOWN, connected, haptic, press, Modifier.weight(1f))
                KeyButton("Mute", Action.MUTE, connected, haptic, press, Modifier.weight(1f))
                KeyButton("Vol +", Action.VOLUME_UP, connected, haptic, press, Modifier.weight(1f))
            }
        }

        NeuCard {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KeyButton("Prev", Action.PREVIOUS, connected, haptic, press, Modifier.weight(1f))
                KeyButton("Rew", Action.REWIND, connected, haptic, press, Modifier.weight(1f))
                KeyButton("Play/Pause", Action.PLAY_PAUSE, connected, haptic, press, Modifier.weight(1f))
                KeyButton("FF", Action.FAST_FORWARD, connected, haptic, press, Modifier.weight(1f))
                KeyButton("Next", Action.NEXT, connected, haptic, press, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KeyButton("Play", Action.PLAY, connected, haptic, press, Modifier.weight(1f))
                KeyButton("Pause", Action.PAUSE, connected, haptic, press, Modifier.weight(1f))
            }
        }

        Text(
            "Currently working on E80 RECEIVER: Back, Home, Volume and Mute. D-pad, Menu and media keys " +
                "are not supported by the receiver yet, so they report an error instead of doing nothing.",
            color = NeuPalette.TextDim,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun KeyButton(
    label: String,
    action: Action,
    enabled: Boolean,
    haptic: Boolean,
    onAction: (Action) -> Unit,
    modifier: Modifier
) {
    NeuButton(label, { onAction(action) }, modifier, enabled = enabled, haptic = haptic)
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
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader("Touchpad", onBack)
        Text(
            "Swipe to move. Tap for OK. Double tap for Back. Long press for Menu.",
            color = NeuPalette.TextDim
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(12.dp)
                .neu(radius = 28.dp)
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
            Text("TOUCHPAD", color = NeuPalette.Accent.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun KeyboardScreen(vm: RemoteViewModel, state: RemoteUiState, onBack: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val connected = state.conn == Conn.CONNECTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader("Keyboard", onBack)

        OutlinedTextField(
            value = text,
            onValueChange = { if (it.length <= MAX_TEXT_LENGTH) text = it },
            label = { Text("Type in Hindi or English") },
            minLines = 2,
            keyboardOptions = KeyboardOptions(),
            modifier = Modifier.fillMaxWidth()
        )
        Text("${text.length} / $MAX_TEXT_LENGTH", color = NeuPalette.TextDim)

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            NeuButton(
                "Send",
                { vm.sendAction(Action.TEXT_INPUT, text) },
                Modifier.weight(1f),
                enabled = connected && text.isNotEmpty()
            )
            NeuButton("Clear", { text = "" }, Modifier.weight(1f))
        }
        NeuButton("Enter (OK)", { vm.sendAction(Action.DPAD_OK) }, enabled = connected)

        Text(
            "Text input needs receiver support. E80 RECEIVER does not support it yet, so Send reports that.",
            color = NeuPalette.TextDim,
            style = MaterialTheme.typography.bodySmall
        )
        state.commandError?.let { Text(it, color = NeuPalette.Error) }
    }
}
