package com.e80.remote.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.e80.neumorph.NeuPalette
import com.e80.remote.viewmodel.Conn
import com.e80.remote.viewmodel.RemoteUiState
import com.e80.remote.viewmodel.RemoteViewModel

/** Fav tab: TV app launcher, styled like the mockup's list cards. */
@Composable
fun TvAppsScreen(vm: RemoteViewModel, state: RemoteUiState, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.refreshTvApps() }
    val apps = state.tvApps.filter { it.label.contains(query, ignoreCase = true) }
    val connected = state.conn == Conn.CONNECTED

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TopBar("Fav · TV Apps", onBack)

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search TV apps") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            GlowPill(
                label = "↻  Refresh",
                onClick = { vm.refreshTvApps() },
                modifier = Modifier.weight(1f),
                enabled = connected && !state.appsLoading,
                fontSize = 13.sp
            )
            Text(
                if (state.appsLoading) "Loading…" else "${state.tvApps.size} apps",
                color = Dim,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
        }

        if (apps.isEmpty()) {
            Panel {
                Text(
                    if (state.appsLoading) "Reading installed TV apps…" else "No matching launcher apps found.",
                    color = Dim,
                    fontSize = 13.sp
                )
            }
        } else {
            apps.forEach { app ->
                Panel {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(app.packageName, color = Dim, fontSize = 11.sp)
                        }
                        GlowPill(
                            label = "Open",
                            onClick = { vm.launchTvApp(app.packageName) },
                            modifier = Modifier.width(96.dp),
                            enabled = connected,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        state.commandError?.let { Text(it, color = NeuPalette.Error, fontSize = 12.sp) }
        state.error?.let { Text(it, color = NeuPalette.Error, fontSize = 12.sp) }
        Text("Only apps that expose a standard or Android TV launcher activity are listed.", color = Dim, fontSize = 11.sp)
    }
}
