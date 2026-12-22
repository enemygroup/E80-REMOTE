package com.e80.receiver.util

import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Collections

object LocalNetwork {
    /** Returns the first non-loopback IPv4 address, or null when offline. */
    fun ipv4Address(): String? = runCatching {
        Collections.list(NetworkInterface.getNetworkInterfaces())
            .filter { it.isUp && !it.isLoopback }
            .flatMap { Collections.list(it.inetAddresses) }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress }
            ?.hostAddress
    }.getOrNull()
}
