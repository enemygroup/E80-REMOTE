package com.e80.remote.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.e80.neumorph.NeuTheme
import com.e80.remote.data.AppSettings
import com.e80.remote.viewmodel.RemoteUiState
import com.e80.remote.viewmodel.RemoteViewModel
import kotlinx.coroutines.delay

/** Sub-screens opened from a tab. They hide the bottom bar and return to the tab on back. */
enum class Sub { VOICE, KEYBOARD, CHANNELS, TOUCHPAD, ADD_DEVICE, ABOUT, APPS }

@Composable
fun E80App(vm: RemoteViewModel) {
    NeuTheme {
        var tab by rememberSaveable { mutableStateOf(Tab.REMOTE) }
        var sub by rememberSaveable { mutableStateOf<Sub?>(null) }
        var splash by rememberSaveable { mutableStateOf(true) }
        val state by vm.state.collectAsState()
        val settings by vm.settings.collectAsState()
        val paired by vm.paired.collectAsState()
        val history by vm.history.collectAsState()

        LaunchedEffect(Unit) {
            delay(1600)
            splash = false
        }
        BackHandler(enabled = sub != null) { sub = null }

        val open: (Sub) -> Unit = { sub = it }
        val close: () -> Unit = { sub = null }

        Box(
            Modifier
                .fillMaxSize()
                .background(Ink)
                .safeDrawingPadding()
        ) {
            if (splash) {
                SplashScreen()
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AnimatedContent(
                            targetState = Pair(sub, tab),
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                            label = "screen"
                        ) { (current, currentTab) ->
                            if (current != null) {
                                when (current) {
                                    Sub.VOICE -> VoiceControlScreen(vm, state, onBack = close)
                                    Sub.KEYBOARD -> KeyboardScreen(vm, state, onBack = close)
                                    Sub.CHANNELS -> ChannelsScreen(vm, state, onBack = close)
                                    Sub.TOUCHPAD -> TouchpadScreen(vm, settings, onBack = close)
                                    Sub.ADD_DEVICE -> ConnectDeviceScreen(vm, state, onBack = close)
                                    Sub.ABOUT -> AboutScreen(onBack = close)
                                    Sub.APPS -> TvAppsScreen(vm, state, onBack = close)
                                }
                            } else {
                                when (currentTab) {
                                    Tab.REMOTE -> RemoteTab(
                                        vm = vm,
                                        state = state,
                                        haptic = settings.haptics,
                                        onOpenDevices = { tab = Tab.DEVICES },
                                        onOpenSettings = { tab = Tab.SETTINGS },
                                        onOpen = open
                                    )
                                    Tab.DEVICES -> DevicesTab(
                                        vm = vm,
                                        state = state,
                                        paired = paired,
                                        onAddDevice = { open(Sub.ADD_DEVICE) }
                                    )
                                    Tab.HISTORY -> HistoryTab(vm = vm, entries = history)
                                    Tab.SETTINGS -> SettingsTab(
                                        vm = vm,
                                        state = state,
                                        settings = settings,
                                        onOpen = open
                                    )
                                }
                            }
                        }
                    }

                    if (sub == null) {
                        BottomTabs(current = tab, onSelect = { tab = it })
                    }
                }
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        E80Logo(260.dp)
        Text("Control Your TV Smartly", color = Color.White, fontSize = 18.sp)
        Spacer8()
        Text("Powered by E80 Group", color = Dim, fontSize = 12.sp)
    }
}

@Composable
private fun Spacer8() {
    Box(Modifier.padding(top = 8.dp))
}
