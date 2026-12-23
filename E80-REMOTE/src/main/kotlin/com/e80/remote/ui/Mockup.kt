package com.e80.remote.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.e80.remote.R
import com.e80.shared.protocol.Action

val Ink = Color(0xFF000000)
val PanelColor = Color(0xFF0B0B0B)
val Rim = Color(0xFFEDEDED)
val Dim = Color(0xFF8C8C8C)
val Faint = Color(0xFF444444)

/** Bottom navigation tabs. */
enum class Tab(val label: String, val glyph: String) {
    REMOTE("Remote", "⌁"),
    DEVICES("Devices", "▭"),
    HISTORY("History", "◷"),
    SETTINGS("Settings", "⚙")
}

@Composable
fun E80Logo(size: Dp) {
    Image(
        painter = painterResource(R.drawable.e80_logo),
        contentDescription = "E80 Remote logo",
        modifier = Modifier.size(size),
        contentScale = ContentScale.Fit
    )
}

/** Pill-shaped glowing button, like the mockup's Connect / Cancel / Add Device buttons. */
@Composable
fun GlowPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    fontSize: androidx.compose.ui.unit.TextUnit = 15.sp
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(if (selected) Color.White else PanelColor, shape)
            .border(1.5.dp, if (enabled) Rim else Faint, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = when {
                selected -> Ink
                enabled -> Color.White
                else -> Faint
            },
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/** Round key, used for media controls and the OK/Mute style keys. */
@Composable
fun RoundKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(PanelColor, CircleShape)
            .border(1.5.dp, if (enabled) Rim else Faint, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (enabled) Color.White else Faint,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

/** Circular D-pad with OK in the middle. Keys do nothing while `enabled` is false. */
@Composable
fun DPad(enabled: Boolean, onAction: (Action) -> Unit, size: Dp = 190.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(PanelColor, CircleShape)
            .border(2.dp, if (enabled) Rim else Faint, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        DPadArrow("▲", Alignment.TopCenter, enabled) { onAction(Action.DPAD_UP) }
        DPadArrow("▼", Alignment.BottomCenter, enabled) { onAction(Action.DPAD_DOWN) }
        DPadArrow("◀", Alignment.CenterStart, enabled) { onAction(Action.DPAD_LEFT) }
        DPadArrow("▶", Alignment.CenterEnd, enabled) { onAction(Action.DPAD_RIGHT) }
        Box(
            modifier = Modifier
                .size(size * 0.46f)
                .clip(CircleShape)
                .background(Ink, CircleShape)
                .border(2.dp, if (enabled) Rim else Faint, CircleShape)
                .clickable(enabled = enabled) { onAction(Action.DPAD_OK) },
            contentAlignment = Alignment.Center
        ) {
            Text("OK", color = if (enabled) Color.White else Faint, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

@Composable
private fun BoxScope.DPadArrow(glyph: String, align: Alignment, enabled: Boolean, onClick: () -> Unit) {
    Text(
        glyph,
        color = if (enabled) Color.White else Faint,
        fontSize = 20.sp,
        modifier = Modifier
            .align(align)
            .padding(14.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(4.dp)
    )
}

/** Title row with a back arrow, like "← Voice Control ✕" in the mockup. */
@Composable
fun TopBar(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "←",
            color = Color.White,
            fontSize = 24.sp,
            modifier = Modifier.clickable(onClick = onBack).padding(horizontal = 8.dp, vertical = 4.dp)
        )
        Text(
            title,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
            maxLines = 1
        )
        Text("✕", color = Color.White, fontSize = 20.sp, modifier = Modifier.clickable(onClick = onBack).padding(8.dp))
    }
}

/** Bottom navigation: Remote / Devices / History / Settings. */
@Composable
fun BottomTabs(current: Tab, onSelect: (Tab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .background(Color(0xFF050505))
            .border(1.dp, Faint, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        Tab.values().forEach { tab ->
            val selected = tab == current
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(tab) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    tab.glyph,
                    color = if (selected) Color.White else Dim,
                    fontSize = 20.sp
                )
                Text(
                    tab.label,
                    color = if (selected) Color.White else Dim,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

/** Dark panel with a thin white rim, used for list rows and cards. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(PanelColor, RoundedCornerShape(22.dp))
            .border(1.dp, Faint, RoundedCornerShape(22.dp))
            .padding(14.dp)
    ) { content() }
}
