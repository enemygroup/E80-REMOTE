package com.e80.remote.ui

import android.os.BatteryManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.e80.neumorph.NeuButton
import com.e80.neumorph.NeuCard
import com.e80.neumorph.NeuPalette
import com.e80.neumorph.NeuStatusDot
import com.e80.neumorph.NeuTheme
import com.e80.remote.data.PairedTv
import com.e80.remote.viewmodel.Conn
import com.e80.remote.viewmodel.RemoteUiState
import com.e80.remote.viewmodel.RemoteViewModel

enum class Screen { HOME, DEVICES, REMOTE, TOUCHPAD, KEYBOARD, VOICE, APPS, SETTINGS }

@Composable
fun E80App(vm: RemoteViewModel) {
    NeuTheme {
        var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
        val state by vm.state.collectAsState()
        val settings by vm.settings.collectAsState()
        val paired by vm.paired.collectAsState()

        BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

        Box(
            Modifier
                .fillMaxSize()
                .background(NeuPalette.Base)
                .safeDrawingPadding()
        ) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "screen"
            ) { current ->
                when (current) {
                    Screen.HOME -> HomeScreen(state, onNavigate = { screen = it })
                    Screen.DEVICES -> DevicesScreen(vm, state, paired, onBack = { screen = Screen.HOME })
                    Screen.REMOTE -> RemoteScreen(vm, state, settings.haptics, onBack = { screen = Screen.HOME })
                    Screen.TOUCHPAD -> TouchpadScreen(vm, settings, onBack = { screen = Screen.HOME })
                    Screen.KEYBOARD -> KeyboardScreen(vm, state, onBack = { screen = Screen.HOME })
                    Screen.VOICE -> VoiceControlScreen(vm, state, onBack = { screen = Screen.HOME })
                    Screen.APPS -> TvAppsScreen(vm, state, onBack = { screen = Screen.HOME })
                    Screen.SETTINGS -> SettingsScreen(vm, state, settings, onBack = { screen = Screen.HOME })
                }
            }
        }
    }
}

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NeuButton("Back", onBack)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, color = NeuPalette.Accent)
    }
}

fun connLabel(conn: Conn): String = when (conn) {
    Conn.IDLE -> "Not connected"
    Conn.CONNECTING -> "Connecting…"
    Conn.AWAITING_PIN -> "Pairing needed"
    Conn.AUTHENTICATING -> "Authenticating…"
    Conn.CONNECTED -> "Connected"
    Conn.RECONNECTING -> "Reconnecting…"
}

fun connColor(conn: Conn): Color = when (conn) {
    Conn.CONNECTED -> NeuPalette.Accent
    Conn.IDLE -> NeuPalette.TextDim
    else -> NeuPalette.AccentBlue
}

@Composable
private fun HomeScreen(state: RemoteUiState, onNavigate: (Screen) -> Unit) {
    val context = LocalContext.current
    val battery = remember {
        context.getSystemService(BatteryManager::class.java)
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
    }
    val connected = state.conn == Conn.CONNECTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("E80 REMOTE", style = MaterialTheme.typography.headlineLarge, color = NeuPalette.Accent)

        NeuCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NeuStatusDot(connected = connected, color = connColor(state.conn))
                Spacer(Modifier.width(10.dp))
                Text(connLabel(state.conn), style = MaterialTheme.typography.titleMedium)
            }
            Text(state.tvName ?: "No TV selected", color = NeuPalette.TextDim)
            Text(
                if (battery >= 0) "Phone battery $battery%" else "Phone battery unknown",
                color = NeuPalette.TextDim
            )
            state.error?.let { Text(it, color = NeuPalette.Error) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            NeuButton("Remote", { onNavigate(Screen.REMOTE) }, Modifier.weight(1f), enabled = connected)
            NeuButton("Touchpad", { onNavigate(Screen.TOUCHPAD) }, Modifier.weight(1f), enabled = connected)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            NeuButton("Keyboard", { onNavigate(Screen.KEYBOARD) }, Modifier.weight(1f), enabled = connected)
            NeuButton("Devices", { onNavigate(Screen.DEVICES) }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            NeuButton("Settings", { onNavigate(Screen.SETTINGS) }, Modifier.weight(1f))
            NeuButton("Voice", { onNavigate(Screen.VOICE) }, Modifier.weight(1f), enabled = connected)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            NeuButton("TV app launcher", { onNavigate(Screen.APPS) }, Modifier.weight(1f), enabled = connected)
        }

        if (!connected) {
            Text(
                "Remote, Touchpad and Keyboard unlock when a TV is connected.",
                color = NeuPalette.TextDim
            )
        }
    }
}
