package com.e80.remote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.e80.neumorph.NeuButton
import com.e80.neumorph.NeuCard
import com.e80.neumorph.NeuPalette
import com.e80.remote.viewmodel.Conn
import com.e80.remote.viewmodel.RemoteUiState
import com.e80.remote.viewmodel.RemoteViewModel

@Composable
fun TvAppsScreen(vm: RemoteViewModel, state: RemoteUiState, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.refreshTvApps() }
    val apps = state.tvApps.filter { it.label.contains(query, ignoreCase = true) }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader("TV App Launcher", onBack)
        NeuCard {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search TV apps") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeuButton("Refresh", { vm.refreshTvApps() }, Modifier.weight(1f), enabled = state.conn == Conn.CONNECTED && !state.appsLoading)
                Text(if (state.appsLoading) "Loading…" else "${state.tvApps.size} apps", color = NeuPalette.TextDim, modifier = Modifier.weight(1f))
            }
        }
        if (apps.isEmpty()) {
            NeuCard { Text(if (state.appsLoading) "Reading installed TV apps…" else "No matching launcher apps found.", color = NeuPalette.TextDim) }
        } else {
            apps.forEach { app ->
                NeuCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label)
                            Text(app.packageName, color = NeuPalette.TextDim)
                        }
                        NeuButton("Open", { vm.launchTvApp(app.packageName) }, enabled = state.conn == Conn.CONNECTED)
                    }
                }
            }
        }
        state.commandError?.let { Text(it, color = NeuPalette.Error) }
        state.error?.let { Text(it, color = NeuPalette.Error) }
        Text("Only apps that expose a standard or Android TV launcher activity are listed.", color = NeuPalette.TextDim)
    }
}
