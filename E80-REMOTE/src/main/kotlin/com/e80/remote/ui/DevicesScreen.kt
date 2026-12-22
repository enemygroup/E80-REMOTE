package com.e80.remote.ui

import android.net.Uri
import com.google.android.gms.mlkit.vision.codescanner.GmsBarcodeScanning
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.e80.neumorph.NeuButton
import com.e80.neumorph.NeuCard
import com.e80.neumorph.NeuPalette
import com.e80.remote.data.PairedTv
import com.e80.remote.viewmodel.Conn
import com.e80.remote.viewmodel.RemoteUiState
import com.e80.remote.viewmodel.RemoteViewModel

@Composable
fun DevicesScreen(
    vm: RemoteViewModel,
    state: RemoteUiState,
    paired: List<PairedTv>,
    onBack: () -> Unit
) {
    var host by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf("8765") }
    var pin by rememberSaveable { mutableStateOf("") }
    var scannedPin by rememberSaveable { mutableStateOf("") }
    val context = androidx.compose.ui.platform.LocalContext.current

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader("Devices", onBack)

        NeuCard {
            Text("Quick QR connection", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            Text("On your TV, open E80 RECEIVER and scan the QR shown on its screen.", color = NeuPalette.TextDim)
            NeuButton("Scan TV QR", {
                GmsBarcodeScanning.getClient(context).startScan()
                    .addOnSuccessListener { barcode ->
                        val raw = barcode.rawValue ?: return@addOnSuccessListener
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
                    .addOnFailureListener { error ->
                        android.widget.Toast.makeText(context, "QR scan failed: ${error.message}", android.widget.Toast.LENGTH_LONG).show()
                    }
            })
        }

        NeuCard {
            Text("Nearby TVs", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            when {
                state.discovered.isNotEmpty() -> state.discovered.forEach { tv ->
                    NeuButton("${tv.name}  ·  ${tv.host}", { vm.connect(tv.host, tv.port) })
                }
                state.scanning -> Text("Searching Wi-Fi…", color = NeuPalette.TextDim)
                else -> Text(
                    "No TVs found. Make sure E80 RECEIVER is running on the same Wi-Fi.",
                    color = NeuPalette.TextDim
                )
            }
            NeuButton("Scan again", { vm.startScan() })
        }

        NeuCard {
            Text("Manual connection", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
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
            NeuButton("Connect", { vm.connect(host, port.toIntOrNull() ?: 0) })
        }

        if (state.conn == Conn.AWAITING_PIN) {
            NeuCard {
                Text(
                    "Pair with ${state.tvName ?: "this TV"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeuPalette.Accent
                )
                Text("Enter the PIN shown on the TV.", color = NeuPalette.TextDim)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(10) },
                    label = { Text("PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                NeuButton("Pair", { vm.pair(pin) }, enabled = pin.length >= 4)
            }
        }

        NeuCard {
            Text("Paired TVs", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            if (paired.isEmpty()) Text("None yet.", color = NeuPalette.TextDim)
            paired.forEach { tv ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tv.tvName, modifier = Modifier.weight(1f))
                    NeuButton("Connect", { vm.connect(tv.host, tv.port) })
                    Spacer(Modifier.width(8.dp))
                    NeuButton("Forget", { vm.forget(tv.tvName) })
                }
            }
        }

        state.error?.let { Text(it, color = NeuPalette.Error) }
    }
}
