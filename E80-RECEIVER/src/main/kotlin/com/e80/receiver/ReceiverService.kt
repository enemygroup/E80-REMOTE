package com.e80.receiver

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.e80.receiver.commands.CommandExecutor
import com.e80.receiver.discovery.NsdAdvertiser
import com.e80.receiver.net.E80Server
import com.e80.receiver.pairing.PairingController
import com.e80.receiver.security.TrustStore
import com.e80.receiver.util.LocalNetwork
import com.e80.shared.pairing.PairingSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ReceiverService : LifecycleService() {

    private var server: E80Server? = null
    private var nsd: NsdAdvertiser? = null
    private val pairing = PairingController()
    private var pinJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        createChannel()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        )
        if (server == null) startReceiver()
        return START_STICKY
    }

    private fun startReceiver() {
        val store = TrustStore(this)
        val executor = CommandExecutor(this)
        val deviceName = "E80 RECEIVER (${Build.MODEL})"

        val newServer = E80Server(
            trust = store,
            pairing = pairing,
            executor = executor,
            deviceName = deviceName,
            model = Build.MODEL,
            onPhoneChanged = { name -> ReceiverState.update { it.copy(connectedPhone = name) } },
            onPaired = {
                lifecycleScope.launch {
                    ReceiverState.refreshTrusted(store)
                    restartPinLoop() // a PIN is single-use: issue a fresh one
                }
            }
        )
        newServer.setReuseAddr(true)
        newServer.start()
        server = newServer
        currentServer = newServer

        nsd = NsdAdvertiser(this).also { it.register(E80Server.PORT, deviceName) }

        ReceiverState.update {
            it.copy(
                running = true,
                ipAddress = LocalNetwork.ipv4Address(),
                port = E80Server.PORT,
                lastError = null,
                accessibilityEnabled = com.e80.receiver.accessibility.E80AccessibilityService.instance != null
            )
        }
        ReceiverState.refreshTrusted(store)
        ReceiverState.log("receiver started")
        restartPinLoop()
    }

    /** Issues a PIN now and rotates it every PIN lifetime while the receiver runs. */
    private fun restartPinLoop() {
        pinJob?.cancel()
        pinJob = lifecycleScope.launch {
            while (isActive) {
                val pin = pairing.rotate()
                ReceiverState.update {
                    it.copy(
                        pin = pin,
                        pinExpiresAtMillis = System.currentTimeMillis() + PairingSession.DEFAULT_TTL_MILLIS
                    )
                }
                delay(PairingSession.DEFAULT_TTL_MILLIS)
            }
        }
    }

    override fun onDestroy() {
        pinJob?.cancel()
        runCatching { server?.stop(1000) }
        nsd?.unregister()
        server = null
        nsd = null
        currentServer = null
        ReceiverState.update {
            ReceiverUiState(trusted = it.trusted, logs = it.logs, lastError = it.lastError)
        }
        super.onDestroy()
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Receiver", NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("E80 RECEIVER is running")
            .setContentText("Waiting for E80 REMOTE on this Wi-Fi network")
            .setSmallIcon(R.drawable.ic_launcher)
            .setOngoing(true)
            .build()

    companion object {
        const val ACTION_START = "com.e80.receiver.START"
        const val ACTION_STOP = "com.e80.receiver.STOP"
        private const val CHANNEL_ID = "e80_receiver"
        private const val NOTIFICATION_ID = 8701

        @Volatile
        var currentServer: E80Server? = null
            private set

        fun start(context: Context) {
            context.startForegroundService(
                Intent(context, ReceiverService::class.java).setAction(ACTION_START)
            )
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, ReceiverService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}
