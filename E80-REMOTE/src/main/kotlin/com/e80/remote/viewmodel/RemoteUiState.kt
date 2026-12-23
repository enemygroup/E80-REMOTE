package com.e80.remote.viewmodel

import com.e80.remote.net.TvEndpoint
import com.e80.shared.protocol.TvApp

enum class Conn { IDLE, CONNECTING, AWAITING_PIN, AUTHENTICATING, CONNECTED, RECONNECTING }

data class RemoteUiState(
    val conn: Conn = Conn.IDLE,
    val tvName: String? = null,
    val host: String? = null,
    val port: Int = 8765,
    val discovered: List<TvEndpoint> = emptyList(),
    val scanning: Boolean = false,
    val tvApps: List<TvApp> = emptyList(),
    val appsLoading: Boolean = false,
    val error: String? = null,
    val commandError: String? = null
)

data class HistoryEntry(val label: String, val ok: Boolean, val time: Long)
