package com.e80.remote.ui

import android.content.Context
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.e80.neumorph.NeuPalette
import com.e80.remote.data.PairedTv
import com.e80.remote.viewmodel.Conn
import com.e80.remote.viewmodel.RemoteUiState
import com.e80.remote.viewmodel.RemoteViewModel
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/** Devices tab: paired TVs with Connect / Forget, and an Add Device button. */
@Composable
fun DevicesTab(
    vm: RemoteViewModel,
    state: RemoteUiState,
    paired: List<PairedTv>,
    onAddDevice: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("▭", color = Color.White, fontSize = 24.sp)
            Spacer(Modifier.width(10.dp))
            Text("Devices", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(
                "+",
                color = Color.White,
                fontSize = 28.sp,
                modifier = Modifier.clickable(onClick = onAddDevice).padding(horizontal = 8.dp)
            )
        }

        if (paired.isEmpty()) {
            Text("No TVs added yet. Tap Add Device to connect one.", color = Dim, fontSize = 13.sp)
        }

        paired.forEach { tv ->
            val isConnected = state.conn == Conn.CONNECTED && state.tvName == tv.tvName
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tv.tvName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            if (isConnected) "Connected" else "Not connected",
                            color = if (isConnected) Color.White else Dim,
                            fontSize = 12.sp
                        )
                    }
                    if (isConnected) {
                        Text("✓", color = Color.White, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 6.dp))
                    } else {
                        GlowPill(
                            label = "Connect",
                            onClick = { vm.connect(tv.host, tv.port) },
                            modifier = Modifier.width(110.dp),
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        "✕",
                        color = Dim,
                        fontSize = 18.sp,
                        modifier = Modifier.clickable { vm.forget(tv.tvName) }.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        GlowPill(label = "+  Add Device", onClick = onAddDevice, modifier = Modifier.fillMaxWidth())

        state.error?.let { Text(it, color = NeuPalette.Error, fontSize = 12.sp) }
    }
}

/** Connect Device screen: WiFi discovery (radar), QR scan, or manual code. */
@Composable
fun ConnectDeviceScreen(vm: RemoteViewModel, state: RemoteUiState, onBack: () -> Unit) {
    val context = LocalContext.current
    var mode by rememberSaveable { mutableStateOf("WiFi") }
    var host by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf("8765") }
    var pin by rememberSaveable { mutableStateOf("") }
    var scannedPin by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state.conn, scannedPin) {
        if (state.conn == Conn.AWAITING_PIN && scannedPin.isNotBlank()) {
            val oneTimePin = scannedPin
            scannedPin = ""
            vm.pair(oneTimePin)
        }
    }

    DisposableEffect(Unit) {
        vm.startScan()
        onDispose { vm.stopScan() }
    }

    fun handleQr(raw: String) {
        runCatching {
            val uri = Uri.parse(raw)
            require(uri.scheme == "e80" && uri.host == "pair")
            val scannedHost = uri.getQueryParameter("host") ?: error("Missing TV address")
            val scannedPort = uri.getQueryParameter("port")?.toIntOrNull() ?: 8765
            val scannedOneTimePin = uri.getQueryParameter("pin") ?: error("Missing pairing code")
            require(scannedOneTimePin.matches(Regex("^[0-9]{4,10}$")))
            host = scannedHost
            port = scannedPort.toString()
            pin = scannedOneTimePin
            scannedPin = scannedOneTimePin
            vm.connect(scannedHost, scannedPort)
        }.onFailure { error ->
            android.widget.Toast.makeText(context, "Invalid E80 QR: ${error.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TopBar("Connect Device", onBack)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("WiFi", "QR Scan", "Code").forEach { m ->
                GlowPill(label = m, onClick = { mode = m }, modifier = Modifier.weight(1f), selected = mode == m, fontSize = 13.sp)
            }
        }

        if (state.conn == Conn.AWAITING_PIN) {
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pair with ${state.tvName ?: "this TV"}", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Enter the PIN shown on the TV.", color = Dim, fontSize = 13.sp)
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it.filter(Char::isDigit).take(10) },
                        label = { Text("PIN") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    GlowPill(label = "Pair", onClick = { vm.pair(pin) }, modifier = Modifier.fillMaxWidth(), enabled = pin.length >= 4)
                }
            }
        }

        when (mode) {
            "WiFi" -> Panel {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(180.dp)
                            .clip(CircleShape)
                            .background(PanelColor, CircleShape)
                            .border(2.dp, Rim, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("▭", color = Color.White, fontSize = 48.sp)
                    }
                    Text(
                        if (state.scanning) "Searching for TV…" else "Nearby TVs",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text("Make sure E80 RECEIVER is on the same Wi-Fi.", color = Dim, fontSize = 12.sp)
                    state.discovered.forEach { tv ->
                        GlowPill(
                            label = "${tv.name}  ·  ${tv.host}",
                            onClick = { vm.connect(tv.host, tv.port) },
                            modifier = Modifier.fillMaxWidth(),
                            fontSize = 13.sp
                        )
                    }
                    GlowPill(
                        label = if (state.scanning) "■  Stop Search" else "↻  Scan again",
                        onClick = { if (state.scanning) vm.stopScan() else vm.startScan() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            "QR Scan" -> Panel {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "On your TV, open E80 RECEIVER and scan the QR code shown on its screen.",
                        color = Dim,
                        fontSize = 13.sp
                    )
                    GlowPill(
                        label = "⌗  Scan QR",
                        onClick = {
                            GmsBarcodeScanning.getClient(context).startScan()
                                .addOnSuccessListener { barcode ->
                                    val raw = barcode.rawValue
                                    if (raw != null) handleQr(raw)
                                }
                                .addOnFailureListener { error ->
                                    android.widget.Toast.makeText(context, "QR scan failed: ${error.message}", android.widget.Toast.LENGTH_LONG).show()
                                }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            else -> Panel {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter TV address", color = Color.White, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("TV IP address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { port = it.filter(Char::isDigit).take(5) },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    GlowPill(
                        label = "Connect",
                        onClick = { vm.connect(host, port.toIntOrNull() ?: 0) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        state.error?.let { Text(it, color = NeuPalette.Error, fontSize = 12.sp) }
    }
}
