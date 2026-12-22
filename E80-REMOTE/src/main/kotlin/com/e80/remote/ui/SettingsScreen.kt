package com.e80.remote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.e80.neumorph.NeuButton
import com.e80.neumorph.NeuCard
import com.e80.neumorph.NeuPalette
import com.e80.remote.data.AppSettings
import com.e80.remote.viewmodel.Conn
import com.e80.remote.viewmodel.RemoteUiState
import com.e80.remote.viewmodel.RemoteViewModel

@Composable
fun SettingsScreen(
    vm: RemoteViewModel,
    state: RemoteUiState,
    settings: AppSettings,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader("Settings", onBack)

        NeuCard {
            Text("Preferences", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            ToggleRow("Haptic feedback", settings.haptics) { vm.setHaptics(it) }
            ToggleRow("Reconnect automatically", settings.autoReconnect) { vm.setAutoReconnect(it) }
            Text("Touchpad sensitivity: ${"%.1f".format(settings.sensitivity)}x")
            Slider(
                value = settings.sensitivity,
                onValueChange = { vm.setSensitivity(it) },
                valueRange = 0.5f..2f
            )
        }

        NeuCard {
            Text("Connection", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            Text(state.tvName ?: "No TV connected", color = NeuPalette.TextDim)
            NeuButton("Disconnect", { vm.disconnect() }, enabled = state.conn != Conn.IDLE)
        }

        NeuCard {
            Text("About E80 REMOTE", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            Text("App: E80 REMOTE", color = NeuPalette.TextDim)
            Text("Package: com.e80.remote", color = NeuPalette.TextDim)
            Text("Version ${com.e80.remote.BuildConfig.VERSION_NAME} (code ${com.e80.remote.BuildConfig.VERSION_CODE})", color = NeuPalette.TextDim)
            Text("Application ID: ${com.e80.remote.BuildConfig.APPLICATION_ID}", color = NeuPalette.TextDim)
            Text("Platform: Android smartphone", color = NeuPalette.TextDim)
            Text("Developer: ROHIT RAJ", color = NeuPalette.Accent)
            Text("E80 REMOTE connects to E80 RECEIVER on the same local Wi-Fi. Scan the pairing QR displayed on your TV from Devices → Scan TV QR.", color = NeuPalette.TextDim)
            Text(
                "Works on your local Wi-Fi only. Traffic is not encrypted yet, so pair only on a network you trust. " +
                    "Paired-TV keys are encrypted with the Android Keystore on this phone.",
                color = NeuPalette.TextDim,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
