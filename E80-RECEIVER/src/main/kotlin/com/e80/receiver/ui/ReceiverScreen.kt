package com.e80.receiver.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.e80.neumorph.NeuButton
import com.e80.neumorph.NeuCard
import com.e80.neumorph.NeuPalette
import com.e80.neumorph.NeuTheme
import com.e80.receiver.ReceiverUiState

@Composable
fun ReceiverTheme(content: @Composable () -> Unit) {
    NeuTheme(content)
}

@Composable
fun ReceiverScreen(
    state: ReceiverUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRemove: (String) -> Unit,
    onDisconnectAll: () -> Unit,
    onOpenAccessibility: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("E80 RECEIVER", style = MaterialTheme.typography.headlineLarge, color = NeuPalette.Accent)

        NeuCard {
            Text("Network", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            Text(
                if (state.running) "Listening on ${state.ipAddress ?: "no Wi-Fi address"}:${state.port}"
                else "Receiver stopped"
            )
            Text(
                if (state.running) "Advertised on Wi-Fi as E80 RECEIVER"
                else "Start the receiver so E80 REMOTE can find this TV",
                color = NeuPalette.TextDim
            )
        }

        NeuCard {
            Text("Pairing PIN", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            val pin = state.pin
            if (state.running && pin != null) {
                Text(pin, style = MaterialTheme.typography.displayMedium, color = NeuPalette.Accent, letterSpacing = 8.sp)
                Text(
                    "Enter this on E80 REMOTE. It changes every 2 minutes and after each pairing.",
                    color = NeuPalette.TextDim
                )
            } else {
                Text("Start the receiver to show a PIN.", color = NeuPalette.TextDim)
            }
        }

        NeuCard {
            Text("Scan to connect · QR pairing", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            val qrBitmap = remember(state.running, state.ipAddress, state.port, state.pin) {
                val host = state.ipAddress
                val pin = state.pin
                if (state.running && !host.isNullOrBlank() && !pin.isNullOrBlank()) {
                    runCatching {
                        val payload = Uri.Builder().scheme("e80").authority("pair")
                            .appendQueryParameter("host", host)
                            .appendQueryParameter("port", state.port.toString())
                            .appendQueryParameter("pin", pin)
                            .appendQueryParameter("name", "E80 RECEIVER")
                            .build().toString()
                        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 480, 480)
                        Bitmap.createBitmap(480, 480, Bitmap.Config.RGB_565).also { bitmap ->
                            for (x in 0 until 480) for (y in 0 until 480) {
                                bitmap.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
                            }
                        }
                    }.getOrNull()
                } else null
            }
            if (qrBitmap != null) {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = "One-time E80 pairing QR code. Scan using E80 REMOTE.",
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(12.dp).size(240.dp),
                    contentScale = ContentScale.Fit
                )
                Text("Open E80 REMOTE → Scan QR. This QR contains the temporary pairing PIN and expires with it.", color = NeuPalette.TextDim)
            } else {
                Text("Start E80 RECEIVER and connect this TV to Wi-Fi. A temporary pairing QR will appear here automatically.", color = NeuPalette.TextDim)
            }
        }

        NeuCard {
            Text("Connected phone", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            Text(state.connectedPhone ?: "No phone connected")
        }

        NeuCard {
            Text("Back and Home control", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            if (state.accessibilityEnabled) {
                Text("Enabled. Back and Home work from E80 REMOTE.")
            } else {
                Text(
                    "Optional. Volume and mute work without this. Turn on E80 RECEIVER in Accessibility to allow Back and Home.",
                    color = NeuPalette.TextDim
                )
                NeuButton("Open Accessibility settings", onOpenAccessibility)
            }
        }

        NeuCard {
            Text(
                "Trusted phones (${state.trusted.size})",
                style = MaterialTheme.typography.titleMedium,
                color = NeuPalette.Accent
            )
            if (state.trusted.isEmpty()) Text("No phones paired yet.", color = NeuPalette.TextDim)
            state.trusted.forEach { device ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(device.name, modifier = Modifier.weight(1f))
                    NeuButton("Forget", { onRemove(device.deviceId) })
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (state.running) {
                NeuButton("Stop receiver", onStop)
            } else {
                NeuButton("Start receiver", onStart)
            }
            Spacer(Modifier.width(8.dp))
            NeuButton("Disconnect phones", onDisconnectAll, enabled = state.running)
        }

        state.lastError?.let { Text(it, color = NeuPalette.Error) }

        NeuCard {
            Text("About E80 RECEIVER", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            Text("App: E80 RECEIVER", color = NeuPalette.TextDim)
            Text("Package: com.e80.receiver", color = NeuPalette.TextDim)
            Text("Version ${com.e80.receiver.BuildConfig.VERSION_NAME} (code ${com.e80.receiver.BuildConfig.VERSION_CODE})", color = NeuPalette.TextDim)
            Text("Application ID: ${com.e80.receiver.BuildConfig.APPLICATION_ID}", color = NeuPalette.TextDim)
            Text("Platform: Google TV / Android TV", color = NeuPalette.TextDim)
            Text("Developer: ROHIT RAJ", color = NeuPalette.Accent)
            Text("Displays a temporary QR pairing code for E80 REMOTE. On the phone, open Devices → Scan TV QR while both devices are on the same Wi-Fi.", color = NeuPalette.TextDim)
        }

        NeuCard {
            Text("Activity", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            state.logs.take(6).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
