package com.v2ray.ang.core

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.ProfileEntry
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.RulesetItem
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.util.TextCodec

/**
 * Platform seam for config generation. The Android app implements it over
 * MMKV/assets/PackageManager; desktop and CLI builds over their own store.
 * Preference-derived defaults live here so both platforms cannot drift.
 */
interface CoreEnvironment {
    fun settingsBool(key: String, default: Boolean = false): Boolean

    fun settingsString(key: String, default: String? = null): String?

    fun serverConfig(guid: String): ProfileItem?

    fun serverConfigRaw(guid: String): String?

    fun allServerGuids(): List<String>

    fun subscription(id: String): SubscriptionItem?

    fun routingRulesets(): List<RulesetItem>?

    fun readAsset(name: String): String?

    fun packageNamesToUids(packages: List<String>): List<String>

    val isXray: Boolean

    /** Ports are runtime state: the platform may allocate them per session. */
    fun socksPort(): Int

    fun httpPort(): Int

    fun canUseProcessRouting(): Boolean

    fun vpnMtu(): Int =
        TextCodec.parseInt(settingsString(AppConfig.PREF_VPN_MTU), AppConfig.VPN_MTU)

    fun isRootMode(): Boolean = settingsBool(AppConfig.PREF_ROOT_MODE_ENABLE, false)

    fun isVpnMode(): Boolean {
        val mode = settingsString(AppConfig.PREF_MODE)
        return mode == null || mode == AppConfig.VPN
    }

    fun isUsingHevTun(): Boolean = settingsBool(AppConfig.PREF_USE_HEV_TUNNEL, true)

    fun remoteDnsServers(): List<String> =
        dnsServers(AppConfig.PREF_REMOTE_DNS, AppConfig.DNS_PROXY)

    fun domesticDnsServers(): List<String> =
        dnsServers(AppConfig.PREF_DOMESTIC_DNS, AppConfig.DNS_DIRECT)

    fun socksUsername(): String? =
        settingsString(AppConfig.PREF_SOCKS_USERNAME)?.trim()?.takeIf { it.isNotEmpty() }

    fun socksPassword(): String? =
        settingsString(AppConfig.PREF_SOCKS_PASSWORD)?.trim()?.takeIf { it.isNotEmpty() }

    fun serverViaRemarks(remarks: String?): ProfileItem? =
        serverEntryViaRemarks(remarks)?.profile

    fun serverEntryViaRemarks(remarks: String?): ProfileEntry? {
        if (remarks.isNullOrEmpty()) return null
        return allServerGuids()
            .firstNotNullOfOrNull { guid ->
                serverConfig(guid)?.takeIf { it.remarks == remarks }?.let { ProfileEntry(guid, it) }
            }
    }

    private fun dnsServers(key: String, default: String): List<String> {
        val configured = settingsString(key) ?: default
        val servers = configured.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() && (TextCodec.isPureIpAddress(it) || TextCodec.isCoreDNSAddress(it)) }
        return servers.ifEmpty { listOf(default) }
    }
}
