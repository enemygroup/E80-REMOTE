package com.e80.remote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.e80.remote.data.AppSettings
import com.e80.remote.viewmodel.Conn
import com.e80.remote.viewmodel.RemoteUiState
import com.e80.remote.viewmodel.RemoteViewModel

/** Settings tab, laid out like the mockup: rows with toggles and chevrons. */
@Composable
fun SettingsTab(
    vm: RemoteViewModel,
    state: RemoteUiState,
    settings: AppSettings,
    onOpen: (Sub) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("⚙", color = Color.White, fontSize = 24.sp)
            Spacer(Modifier.width(10.dp))
            Text("Settings", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        SettingRow("🎙", "Voice Control", "Speak commands to your TV", onClick = { onOpen(Sub.VOICE) }) {
            Text("›", color = Color.White, fontSize = 22.sp)
        }
        SettingRow("⌨", "Keyboard (TV)", "Type on your TV", onClick = { onOpen(Sub.KEYBOARD) }) {
            Text("›", color = Color.White, fontSize = 22.sp)
        }
        SettingRow("◐", "Theme", "Black & White") { }
        SettingRow("♡", "Auto Connect", "Reconnect to the last TV", onClick = { vm.setAutoReconnect(!settings.autoReconnect) }) {
            ToggleSwitch(settings.autoReconnect) { vm.setAutoReconnect(it) }
        }
        SettingRow("▯", "Vibration", "Haptic feedback on keys", onClick = { vm.setHaptics(!settings.haptics) }) {
            ToggleSwitch(settings.haptics) { vm.setHaptics(it) }
        }
        SettingRow("◎", "Touchpad", "Touchpad sensitivity: ${"%.1f".format(settings.sensitivity)}x", onClick = { onOpen(Sub.TOUCHPAD) }) {
            Text("›", color = Color.White, fontSize = 22.sp)
        }
        Slider(
            value = settings.sensitivity,
            onValueChange = { vm.setSensitivity(it) },
            valueRange = 0.5f..2f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color(0xFF333333)
            ),
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        SettingRow("ⓘ", "About", "Version, developer and info", onClick = { onOpen(Sub.ABOUT) }) {
            Text("›", color = Color.White, fontSize = 22.sp)
        }

        Panel {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Connection", color = Color.White, fontWeight = FontWeight.Bold)
                Text(state.tvName ?: "No TV connected", color = Dim, fontSize = 13.sp)
                GlowPill(
                    label = "Disconnect",
                    onClick = { vm.disconnect() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.conn != Conn.IDLE
                )
            }
        }
    }
}

@Composable
private fun SettingRow(
    glyph: String,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit
) {
    Panel(modifier = Modifier.clickable(enabled = onClick != null) { onClick?.invoke() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(glyph, color = Color.White, fontSize = 18.sp, modifier = Modifier.width(30.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(subtitle, color = Dim, fontSize = 12.sp)
            }
            trailing()
        }
    }
}

@Composable
private fun ToggleSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.Black,
            checkedTrackColor = Color.White,
            uncheckedThumbColor = Color(0xFF9E9E9E),
            uncheckedTrackColor = Color(0xFF2A2A2A),
            uncheckedBorderColor = Color(0xFF555555)
        )
    )
}

/** About screen from the mockup: logo, version, developer and signature. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopBar("About", onBack)
        Spacer(Modifier.height(8.dp))
        E80Logo(200.dp)
        Text("Control Your TV Smartly", color = Color.White, fontSize = 16.sp)

        Panel {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoLine("Version", com.e80.remote.BuildConfig.VERSION_NAME)
                InfoLine("Developer", "Rohit Raj")
                InfoLine("Powered by", "E80 Group")
            }
        }

        Text(
            "E80 Remote is a TV remote app with Voice Control and a Smart Keyboard. It connects to E80 RECEIVER on the same Wi-Fi. " +
                "Pairing keys are encrypted with the Android Keystore on this phone.",
            color = Dim,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
        Text(
            "Works on local Wi-Fi only. Traffic is not encrypted yet, so pair only on a network you trust.",
            color = Dim,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )

        Text(
            "Rohit Raj",
            color = Color.White,
            fontFamily = FontFamily.Cursive,
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            fontSize = 36.sp
        )
        Text("Made with ♥ by Rohit Raj", color = Dim, fontSize = 12.sp)
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Dim, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
