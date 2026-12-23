package com.e80.remote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.e80.neumorph.NeuPalette
import com.e80.remote.viewmodel.HistoryEntry
import com.e80.remote.viewmodel.RemoteViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** History tab: commands sent to the TV during this app session. */
@Composable
fun HistoryTab(vm: RemoteViewModel, entries: List<HistoryEntry>) {
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("◷", color = Color.White, fontSize = 24.sp)
            Spacer(Modifier.width(10.dp))
            Text("History", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (entries.isNotEmpty()) {
                GlowPill(label = "Clear", onClick = { vm.clearHistory() }, modifier = Modifier.width(96.dp), fontSize = 13.sp)
            }
        }

        if (entries.isEmpty()) {
            Panel {
                Text("No commands yet. Commands you send from the Remote tab will show here.", color = Dim, fontSize = 13.sp)
            }
        } else {
            entries.forEach { entry ->
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.label.replaceFirstChar { it.uppercase() }, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(fmt.format(Date(entry.time)), color = Dim, fontSize = 12.sp)
                        }
                        Text(
                            if (entry.ok) "✓" else "✕",
                            color = if (entry.ok) Color.White else NeuPalette.Error,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
