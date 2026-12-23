package com.e80.receiver.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.e80.neumorph.NeuPalette
import com.e80.neumorph.NeuTheme
import com.e80.receiver.R
import com.e80.receiver.ReceiverUiState
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.delay

private val Ink = Color(0xFF000000)
private val PanelBg = Color(0xFF0B0B0B)
private val Rim = Color(0xFFEDEDED)
private val Dim = Color(0xFF8C8C8C)
private val Faint = Color(0xFF444444)

private enum class RTab(val label: String, val glyph: String) {
    PAIR("Pair", "⌁"),
    DEVICES("Devices", "▭"),
    HISTORY("History", "◷"),
    SETTINGS("Settings", "⚙")
}

@Composable
fun ReceiverTheme(content: @Composable () -> Unit) {
    NeuTheme(content)
}

/** TV layout: tab bar on the left, content on the right. Same look as the phone app. */
@Composable
fun ReceiverScreen(
    state: ReceiverUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRemove: (String) -> Unit,
    onDisconnectAll: () -> Unit,
    onOpenAccessibility: () -> Unit
) {
    var tab by remember { mutableStateOf(RTab.PAIR) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .padding(28.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        LeftRail(current = tab, running = state.running, onSelect = { tab = it })

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            when (tab) {
                RTab.PAIR -> PairTab(state, onStart, onStop)
                RTab.DEVICES -> DevicesTab(state, onRemove, onDisconnectAll)
                RTab.HISTORY -> HistoryTab(state)
                RTab.SETTINGS -> SettingsTab(state, onStart, onStop, onOpenAccessibility)
            }
        }
    }
}

@Composable
private fun LeftRail(current: RTab, running: Boolean, onSelect: (RTab) -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    Column(
        modifier = Modifier
            .width(230.dp)
            .fillMaxHeight()
            .clip(shape)
            .background(Color(0xFF050505), shape)
            .border(1.dp, Faint, shape)
            .padding(horizontal = 16.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RLogo(130.dp)
        Text(
            if (running) "● Live" else "○ Stopped",
            color = if (running) Color.White else Dim,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(14.dp))
        RTab.values().forEach { t ->
            val selected = t == current
            val itemShape = RoundedCornerShape(50)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(itemShape)
                    .background(if (selected) Color.White else Color.Transparent, itemShape)
                    .clickable { onSelect(t) }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(t.glyph, color = if (selected) Ink else Color.White, fontSize = 22.sp)
                Text(
                    t.label,
                    color = if (selected) Ink else Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PairTab(state: ReceiverUiState, onStart: () -> Unit, onStop: () -> Unit) {
    val now = rememberNow()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text("Pair E80 REMOTE", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black)
        Text(
            if (state.running) "Listening on ${state.ipAddress ?: "no Wi-Fi address"}:${state.port}"
            else "Receiver is stopped. Start it so your phone can find this TV.",
            color = Dim,
            fontSize = 18.sp
        )

        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            RPanel(Modifier.weight(1f)) { QrBlock(state) }
            RPanel(Modifier.weight(1f)) { CodeBlock(state, now) }
        }

        if (!state.running) {
            RPill("▶  Start receiver", onStart, Modifier.width(320.dp))
        }
        state.lastError?.let { Text(it, color = NeuPalette.Error, fontSize = 16.sp) }
    }
}

@Composable
private fun QrBlock(state: ReceiverUiState) {
    val qr = remember(state.running, state.ipAddress, state.port, state.pin) { buildPairingQr(state) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Scan QR", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        if (qr != null) {
            Box(
                modifier = Modifier
                    .size(320.dp)
                    .background(Color.White, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Image(
                    bitmap = qr.asImageBitmap(),
                    contentDescription = "One-time E80 pairing QR code. Scan using E80 REMOTE.",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
            Text(
                "E80 REMOTE → Devices → Add Device → QR Scan",
                color = Dim,
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
        } else {
            Text("QR appears when the receiver is running.", color = Dim, fontSize = 16.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CodeBlock(state: ReceiverUiState, now: Long) {
    val remaining: Long? = state.pinExpiresAtMillis?.let { ((it - now) / 1000).coerceAtLeast(0L) }
    val shape = RoundedCornerShape(18.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Pairing code", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color.Black, shape)
                .border(2.dp, Rim, shape)
                .padding(vertical = 26.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Your TV Pairing Code", color = Dim, fontSize = 15.sp)
            Text(
                state.pin ?: "------",
                color = Color.White,
                fontSize = 52.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 6.sp
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("1. Open E80 REMOTE on your phone", color = Color.White, fontSize = 16.sp)
            Text("2. Go to Devices → Add Device → Code", color = Color.White, fontSize = 16.sp)
            Text("3. Enter the code above", color = Color.White, fontSize = 16.sp)
        }
        if (remaining != null && state.running) {
            Text(
                "Expires in ${remaining / 60}:${"%02d".format(remaining % 60)}",
                color = Dim,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun DevicesTab(state: ReceiverUiState, onRemove: (String) -> Unit, onDisconnectAll: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Devices", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black)

        RPanel {
            Text("Connected phone", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(state.connectedPhone ?: "No phone connected", color = Dim, fontSize = 17.sp)
            RPill("Disconnect phones", onDisconnectAll, Modifier.width(320.dp), enabled = state.running)
        }

        Text("Trusted phones (${state.trusted.size})", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (state.trusted.isEmpty()) {
            Text("No phones paired yet.", color = Dim, fontSize = 16.sp)
        }
        state.trusted.forEach { device ->
            RPanel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(device.name, color = Color.White, fontSize = 18.sp, modifier = Modifier.weight(1f))
                    RPill("Forget", { onRemove(device.deviceId) }, Modifier.width(160.dp))
                }
            }
        }
    }
}

@Composable
private fun HistoryTab(state: ReceiverUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("History", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black)
        RPanel {
            if (state.logs.isEmpty()) {
                Text("No activity yet.", color = Dim, fontSize = 17.sp)
            }
            state.logs.take(30).forEach { line ->
                Text(line, color = Color.White, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun SettingsTab(
    state: ReceiverUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onOpenAccessibility: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black)

        RPanel {
            Text("Receiver", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                if (state.running) "Running. E80 REMOTE can find this TV on Wi-Fi." else "Stopped.",
                color = Dim,
                fontSize = 17.sp
            )
            if (state.running) {
                RPill("■  Stop receiver", onStop, Modifier.width(320.dp))
            } else {
                RPill("▶  Start receiver", onStart, Modifier.width(320.dp))
            }
        }

        RPanel {
            Text("Back and Home control", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (state.accessibilityEnabled) {
                Text("Enabled. Back and Home work from E80 REMOTE.", color = Dim, fontSize = 17.sp)
            } else {
                Text(
                    "Optional. Volume and mute work without this. Turn on E80 RECEIVER in Accessibility to allow Back and Home.",
                    color = Dim,
                    fontSize = 17.sp
                )
                RPill("Open Accessibility settings", onOpenAccessibility, Modifier.width(420.dp))
            }
        }

        RPanel {
            Text("About", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("E80 RECEIVER · Version ${com.e80.receiver.BuildConfig.VERSION_NAME}", color = Dim, fontSize = 17.sp)
            Text("Developer: Rohit Raj", color = Color.White, fontSize = 17.sp)
            Text("Powered by E80 Group", color = Dim, fontSize = 17.sp)
            Text(
                "Rohit Raj",
                color = Color.White,
                fontFamily = FontFamily.Cursive,
                fontStyle = FontStyle.Italic,
                fontSize = 34.sp
            )
        }
    }
}

@Composable
private fun RLogo(size: androidx.compose.ui.unit.Dp) {
    Image(
        painter = painterResource(R.drawable.e80_logo),
        contentDescription = "E80 logo",
        modifier = Modifier.size(size),
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun RPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PanelBg, shape)
            .border(1.dp, Faint, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

/** Pill button. Shows a bright focus ring so the TV remote D-pad can move between buttons. */
@Composable
private fun RPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(if (focused) Color(0xFF2A2A2A) else PanelBg, shape)
            .border(if (focused) 3.dp else 1.5.dp, if (enabled) Rim else Faint, shape)
            .onFocusChanged { focused = it.isFocused }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (enabled) Color.White else Faint,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun rememberNow(): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    return now
}

/** Same payload as before: e80://pair?host=...&port=...&pin=... (one-time, expires with the PIN). */
private fun buildPairingQr(state: ReceiverUiState): Bitmap? {
    val host = state.ipAddress
    val pin = state.pin
    if (!state.running || host.isNullOrBlank() || pin.isNullOrBlank()) return null
    return runCatching {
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
}
