package com.e80.receiver

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.e80.receiver.security.TrustStore
import com.e80.receiver.ui.ReceiverScreen
import com.e80.receiver.ui.ReceiverTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReceiverState.refreshTrusted(TrustStore(this))

        setContent {
            ReceiverTheme {
                val state by ReceiverState.state.collectAsState()
                ReceiverScreen(
                    state = state,
                    onStart = { ReceiverService.start(this) },
                    onStop = { ReceiverService.stop(this) },
                    onRemove = { deviceId ->
                        val store = TrustStore(this)
                        store.remove(deviceId)
                        ReceiverState.refreshTrusted(store)
                        ReceiverState.log("forgot a paired phone")
                    },
                    onDisconnectAll = {
                        ReceiverService.currentServer?.disconnectAll()
                        ReceiverState.log("disconnected phones")
                    },
                    onOpenAccessibility = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                )
            }
        }
    }
}
