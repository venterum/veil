package com.v2ray.ang.util

import com.v2ray.ang.AppConfig
import java.net.Inet6Address
import java.net.InetAddress

/** DNS resolution used when a profile asks to bake resolved IPs into the outbound. */
object HostResolver {

    fun resolveHostToIP(host: String, ipv6Preferred: Boolean = false): List<String>? {
        try {
            if (TextCodec.isPureIpAddress(host)) {
                return null
            }

            val addresses = InetAddress.getAllByName(host)
            if (addresses.isEmpty()) {
                return null
            }

            val sortedAddresses = if (ipv6Preferred) {
                addresses.sortedWith(compareByDescending { it is Inet6Address })
            } else {
                addresses.sortedWith(compareBy { it is Inet6Address })
            }

            val ipList = sortedAddresses.mapNotNull { it.hostAddress }
            SharedLog.i(AppConfig.TAG, "Resolved IPs for $host: ${ipList.joinToString()}")
            return ipList
        } catch (e: Exception) {
            SharedLog.e(AppConfig.TAG, "Failed to resolve host to IP", e)
            return null
        }
    }
}
