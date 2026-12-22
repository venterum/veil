package com.v2ray.ang.handler

import android.content.Context
import android.graphics.Bitmap
import android.text.TextUtils
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.AndroidCoreEnvironment
import com.v2ray.ang.dto.HttpResponseWithHeaders
import com.v2ray.ang.dto.SubscriptionUpdateResult
import com.v2ray.ang.dto.UrlContentRequest
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.SubscriptionCache
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.enums.NetworkType
import com.v2ray.ang.extension.isNotNullEmpty
import com.v2ray.ang.fmt.AmneziaVpnKeyParser
import com.v2ray.ang.fmt.AmneziaWgFmt
import com.v2ray.ang.fmt.CustomFmt
import com.v2ray.ang.fmt.CustomOutboundFmt
import com.v2ray.ang.fmt.Hysteria2Fmt
import com.v2ray.ang.fmt.MasqueFmt
import com.v2ray.ang.fmt.OlcrtcFmt
import com.v2ray.ang.fmt.OpenFluxFmt
import com.v2ray.ang.fmt.ShadowsocksFmt
import com.v2ray.ang.fmt.SocksFmt
import com.v2ray.ang.fmt.TrojanFmt
import com.v2ray.ang.fmt.V2rayNFmt
import com.v2ray.ang.fmt.VlessFmt
import com.v2ray.ang.fmt.VmessFmt
import com.v2ray.ang.fmt.WgConfParser
import com.v2ray.ang.fmt.WireguardFmt
import com.v2ray.ang.util.HttpUtil
import com.v2ray.ang.util.JsonUtil
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.QRCodeDecoder
import com.v2ray.ang.util.Utils
import java.net.URI

object AngConfigManager {

    // Parser mapping for different config types (lazy initialized)
    private val configFmtParsers: Map<String, (String) -> ProfileItem?> by lazy {
        mapOf(
            EConfigType.VMESS.protocolScheme to VmessFmt::parse,
            EConfigType.SHADOWSOCKS.protocolScheme to ShadowsocksFmt::parse,
            EConfigType.SOCKS.protocolScheme to SocksFmt::parse,
            AppConfig.SOCKS4 to SocksFmt::parse,
            AppConfig.SOCKS5 to SocksFmt::parse,
            EConfigType.TROJAN.protocolScheme to TrojanFmt::parse,
            EConfigType.VLESS.protocolScheme to VlessFmt::parse,
            EConfigType.WIREGUARD.protocolScheme to WireguardFmt::parse,
            EConfigType.AMNEZIAWG.protocolScheme to AmneziaWgFmt::parse,
            EConfigType.HYSTERIA2.protocolScheme to Hysteria2Fmt::parse,
            AppConfig.HY2 to Hysteria2Fmt::parse,
            EConfigType.OLCRTC.protocolScheme to OlcrtcFmt::parse,
            EConfigType.OPENFLUX.protocolScheme to OpenFluxFmt::parse,
            EConfigType.MASQUE.protocolScheme to MasqueFmt::parse
        )
    }

    /**
     * Shares the configuration to the clipboard.
     *
     * @param context The context.
     * @param guid The GUID of the configuration.
     * @return The result code.
     */
    fun share2Clipboard(context: Context, guid: String): Int {
        try {
            val conf = shareConfig(guid)
            if (TextUtils.isEmpty(conf)) {
                return -1
            }

            Utils.setClipboard(context, conf)

        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to share config to clipboard", e)
            return -1
        }
        return 0
    }

    /**
     * Shares non-custom configurations to the clipboard.
     *
     * @param context The context.
     * @param serverList The list of server GUIDs.
     * @return The number of configurations shared.
     */
    fun shareNonCustomConfigsToClipboard(context: Context, serverList: List<String>): Int {
        try {
            val sb = StringBuilder()
            for (guid in serverList) {
                val url = shareConfig(guid)
                if (TextUtils.isEmpty(url)) {
                    continue
                }
                sb.append(url)
                sb.appendLine()
            }
            if (sb.count() > 0) {
                Utils.setClipboard(context, sb.toString())
            }
            return sb.lines().count() - 1
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to share non-custom configs to clipboard", e)
            return -1
        }
    }

    /**
     * Shares the configuration as a QR code.
     *
     * @param guid The GUID of the configuration.
     * @return The QR code bitmap.
     */
    fun share2QRCode(guid: String): Bitmap? {
        try {
            val conf = shareConfig(guid)
            if (TextUtils.isEmpty(conf)) {
                return null
            }
            return QRCodeDecoder.createQRCode(conf)

        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to share config as QR code", e)
            return null
        }
    }

    /**
     * Shares the full content of the configuration to the clipboard.
     *
     * @param context The context.
     * @param guid The GUID of the configuration.
     * @return The result code.
     */
    fun shareFullContent2Clipboard(context: Context, guid: String?): Int {
        try {
            if (guid == null) return -1
            val result = AndroidCoreEnvironment.configManager.getV2rayConfig(guid)
            if (result.status) {
                Utils.setClipboard(context, result.content)
            } else {
                return -1
            }
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to share full content to clipboard", e)
            return -1
        }
        return 0
    }

    /**
     * Shares the configuration.
     *
     * @param guid The GUID of the configuration.
     * @return The configuration string.
     */
    private fun shareConfig(guid: String): String {
        try {
            val config = MmkvManager.decodeServerConfig(guid) ?: return ""
            if (config.configType == EConfigType.CUSTOM_OUTBOUND) return ""
            if (config.configType == EConfigType.VLESS && config.network == NetworkType.XDRIVE.type) return ""

            val uri = when (config.configType) {
                EConfigType.VMESS -> VmessFmt.toUri(config)
                EConfigType.SHADOWSOCKS -> ShadowsocksFmt.toUri(config)
                EConfigType.SOCKS -> SocksFmt.toUri(config)
                EConfigType.VLESS -> VlessFmt.toUri(config)
                EConfigType.TROJAN -> TrojanFmt.toUri(config)
                EConfigType.WIREGUARD -> WireguardFmt.toUri(config)
                EConfigType.AMNEZIAWG -> AmneziaWgFmt.toUri(config)
                EConfigType.HYSTERIA2 -> Hysteria2Fmt.toUri(config)
                EConfigType.OLCRTC -> OlcrtcFmt.toUri(config)
                EConfigType.OPENFLUX -> OpenFluxFmt.toUri(config)
                EConfigType.MASQUE -> MasqueFmt.toUri(config)
                else -> return ""
            }
            return config.configType.protocolScheme + uri
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to share config for GUID: $guid", e)
            return ""
        }
    }

    /**
     * Imports a batch of configurations.
     *
     * @param server The server string.
     * @param subid The subscription ID.
     * @param append Whether to append the configurations.
     * @return A pair containing the number of configurations and subscriptions imported.
     */
    fun importBatchConfig(server: String?, subid: String, append: Boolean): Pair<Int, Int> {
        var count = parseBatchConfig(Utils.decode(server), subid, append)
        if (count <= 0) {
            count = parseBatchConfig(server, subid, append)
        }
        if (count <= 0) {
            count = parseCustomConfigServer(server, subid, append)
        }

        var countSub = parseBatchSubscription(server)
        if (countSub <= 0) {
            countSub = parseBatchSubscription(Utils.decode(server))
        }
        if (countSub > 0) {
            updateConfigViaSubAll()
        }

        return count to countSub
    }

    /**
     * Preview of what will be imported from clipboard content.
     */
    data class ImportPreview(
        val configCount: Int,
        val subscriptionCount: Int,
        val configLabels: List<String>,
        val subscriptionUrls: List<String>
    )

    /**
     * Analyzes clipboard content and returns a preview of what will be imported,
     * without performing any actual import.
     *
     * @param server The clipboard content.
     * @return A preview describing the detected configurations and subscriptions.
     */
    fun previewImport(server: String?): ImportPreview {
        var configCount = 0
        var subscriptionCount = 0
        val configLabels = mutableListOf<String>()
        val subscriptionUrls = mutableListOf<String>()

        fun analyze(text: String) {
            val v2raynLines = mutableListOf<String>()
            text.lines().distinct().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@forEach
                if (trimmed.startsWith(AppConfig.V2RAYNFMTS, ignoreCase = true)) {
                    v2raynLines.add(trimmed)
                    return@forEach
                }
                val config = parseConfig(trimmed, "", null)
                if (config != null) {
                    configCount++
                    configLabels.add(config.remarks.ifBlank { config.description.orEmpty() })
                } else if (Utils.isValidSubUrl(trimmed)) {
                    subscriptionCount++
                    subscriptionUrls.add(trimmed)
                }
            }
            V2rayNFmt.parse(v2raynLines, "").forEach { config ->
                configCount++
                configLabels.add(config.remarks.ifBlank { config.description.orEmpty() })
            }
        }

        if (server.isNullOrBlank()) {
            return ImportPreview(0, 0, emptyList(), emptyList())
        }

        val decoded = Utils.decode(server)
        if (decoded.isNotBlank()) {
            analyze(decoded)
        }
        if (configCount == 0 && subscriptionCount == 0) {
            analyze(server)
        }

        // Detect custom config / WireGuard file
        if (configCount == 0 && subscriptionCount == 0) {
            val trimmed = server.trim()
            val isCustom = trimmed.contains("inbounds") &&
                    trimmed.contains("outbounds") &&
                    trimmed.contains("routing")
            val isCustomOutbound = !trimmed.contains("outbounds") && trimmed.contains("protocol")
            val isWgConf = trimmed.startsWith("[Interface]") && trimmed.contains("[Peer]")
            if (isCustom || isCustomOutbound || isWgConf) {
                configCount = 1
            }
        }

        return ImportPreview(
            configCount,
            subscriptionCount,
            configLabels.filter { it.isNotBlank() }.distinct(),
            subscriptionUrls.distinct()
        )
    }

    /**
     * Parses a batch of subscriptions.
     *
     * @param servers The servers string.
     * @return The number of subscriptions parsed.
     */
    private fun parseBatchSubscription(servers: String?): Int {
        try {
            if (servers == null) {
                return 0
            }

            var count = 0
            servers.lines()
                .distinct()
                .forEach { str ->
                    if (Utils.isValidSubUrl(str)) {
                        count += importUrlAsSubscription(str)
                    }
                }
            return count
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to parse batch subscription", e)
        }
        return 0
    }

    /**
     * Parses a batch of configurations.
     *
     * @param servers The servers string.
     * @param subid The subscription ID.
     * @param append Whether to append the configurations.
     * @return The number of configurations parsed.
     */
    private fun parseBatchConfig(servers: String?, subid: String, append: Boolean): Int {
        try {
            if (servers == null) {
                return 0
            }
            // Find the currently selected server that belongs to the same subscription before replacement.
            val removedSelected = getRemovedSelectedProfile(subid, append)

            val subItem = MmkvManager.decodeSubscription(subid)

            // Parse all configs first (no I/O during parsing)
            val configs = mutableListOf<ParsedProfile>()
            val v2raynLines = mutableListOf<String>()
            servers.lines()
                .distinct()
                .reversed()
                .forEach {
                    if (it.startsWith(AppConfig.V2RAYNFMTS, ignoreCase = true)) {
                        v2raynLines.add(it)
                    } else {
                        val config = parseConfig(it, subid, subItem)
                        if (config != null) {
                            configs.add(ParsedProfile(config))
                        }
                    }
                }

            if (v2raynLines.isNotEmpty()) {
                V2rayNFmt.parse(v2raynLines, subid).forEach { config ->
                    config.subscriptionId = subid
                    if (config.description.isNullOrBlank()) {
                        config.description = generateDescription(config)
                    }
                    configs.add(ParsedProfile(config))
                }
            }

            // Batch save all parsed configs (only one serverList read/write)
            if (configs.isNotEmpty()) {
                if (!append) {
                    MmkvManager.removeServerViaSubid(subid)
                }
                val keyToProfile = batchSaveConfigs(configs, subid)
                val matchKey = findMatchedProfileKey(keyToProfile, removedSelected)
                matchKey?.let { MmkvManager.setSelectServer(it) }
            }

            return configs.size
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to parse batch config", e)
        }
        return 0
    }

    /**
     * Batch save configurations to reduce serverList read/write operations.
     * Reads serverList once, saves all configs, then writes serverList once.
     *
     * @param configs The list of ProfileItem to save.
     * @param subid The subscription ID.
     * @return Map of generated keys to their corresponding ProfileItem.
     */
    private data class ParsedProfile(
        val profile: ProfileItem,
        val rawConfig: String? = null,
    )

    private fun batchSaveConfigs(configs: List<ParsedProfile>, subid: String): Map<String, ProfileItem> {
        val keyToProfile = mutableMapOf<String, ProfileItem>()

        val serverList = MmkvManager.decodeServerList(subid)

        configs.forEach { parsed ->
            val config = parsed.profile
            val key = Utils.getUuid()
            MmkvManager.encodeProfileDirect(key, JsonUtil.toJson(config))
            parsed.rawConfig?.let { MmkvManager.encodeServerRaw(key, it) }

            if (!serverList.contains(key)) {
                serverList.add(0, key)
            }
            keyToProfile[key] = config
        }

        // Write serverList once
        MmkvManager.encodeServerList(serverList, subid)
        return keyToProfile
    }

    /**
     * Finds a matched profile key from the given key-profile map using multi-level matching.
     * Matching priority (from highest to lowest):
     * 1. Exact match: server + port + password
     * 2. Match by remarks (exact match)
     * 3. Match by server + port
     * 4. Match by server only
     *
     * @param keyToProfile Map of server keys to their ProfileItem
     * @param target Target profile to match
     * @return Matched key or null
     */
    private fun findMatchedProfileKey(keyToProfile: Map<String, ProfileItem>, target: ProfileItem?): String? {
        if (keyToProfile.isEmpty()) return null
        if (target == null) return null

        // Level 0: Full match (remarks + server + port + password)
        if (target.remarks.isNotBlank()) {
            keyToProfile.entries.firstOrNull { (_, saved) ->
                isSameText(saved.remarks, target.remarks) &&
                        isSameText(saved.server, target.server) &&
                        isSameText(saved.serverPort, target.serverPort) &&
                        isSameText(saved.password, target.password)
            }?.key?.let { return it }
        }

        // Level 1: Match by remarks
        if (target.remarks.isNotBlank()) {
            keyToProfile.entries.firstOrNull { (_, saved) ->
                isSameText(saved.remarks, target.remarks)
            }?.key?.let { return it }
        }

        // Level 2: Exact match (server + port + password)
        keyToProfile.entries.firstOrNull { (_, saved) ->
            isSameText(saved.server, target.server) &&
                    isSameText(saved.serverPort, target.serverPort) &&
                    isSameText(saved.password, target.password)
        }?.key?.let { return it }

        // Level 3: Match by server + port
        keyToProfile.entries.firstOrNull { (_, saved) ->
            isSameText(saved.server, target.server) &&
                    isSameText(saved.serverPort, target.serverPort)
        }?.key?.let { return it }

        // Level 4: Match by server only
        keyToProfile.entries.firstOrNull { (_, saved) ->
            isSameText(saved.server, target.server)
        }?.key?.let { return it }

        // If old selected node cannot be matched, fall back to the first imported config.
        return keyToProfile.keys.firstOrNull()
    }

    /**
     * Returns the currently selected profile if it belongs to the target subscription and will be replaced.
     */
    private fun getRemovedSelectedProfile(subid: String, append: Boolean): ProfileItem? {
        if (subid.isBlank() || append) return null

        return MmkvManager.getSelectServer()
            .takeIf { it?.isNotBlank() == true }
            ?.let { MmkvManager.decodeServerConfig(it) }
            ?.takeIf { it.subscriptionId == subid }
    }

    /**
     * Case-insensitive trimmed string comparison.
     *
     * @param left First string
     * @param right Second string
     * @return True if both are non-empty and equal (case-insensitive, trimmed)
     */
    private fun isSameText(left: String?, right: String?): Boolean {
        if (left.isNullOrBlank() || right.isNullOrBlank()) return false
        return left.trim().equals(right.trim(), ignoreCase = true)
    }

    /**
     * Parses a custom configuration server.
     *
     * @param server The server string.
     * @param subid The subscription ID.
     * @param append Whether to append the configurations.
     * @return The number of configurations parsed.
     */
    private fun parseCustomConfigServer(server: String?, subid: String, append: Boolean): Int {
        if (server == null) {
            return 0
        }
        if (server.contains("inbounds")
            && server.contains("outbounds")
            && server.contains("routing")
        ) {
            try {
                val serverList: Array<Any> =
                    JsonUtil.fromJson(server, Array<Any>::class.java) ?: arrayOf()

                if (serverList.isNotEmpty()) {
                    val removedSelected = getRemovedSelectedProfile(subid, append)
                    if (!append) {
                        MmkvManager.removeServerViaSubid(subid)
                    }
                    val parsed = serverList.reversed().mapNotNull { srv ->
                        val config = CustomFmt.parse(JsonUtil.toJson(srv)) ?: return@mapNotNull null
                        config.subscriptionId = subid
                        config.description = generateDescription(config)
                        ParsedProfile(config, JsonUtil.toJsonPretty(srv) ?: "")
                    }
                    if (parsed.isNotEmpty()) {
                        val keyToProfile = batchSaveConfigs(parsed, subid)
                        val matchKey = findMatchedProfileKey(keyToProfile, removedSelected)
                        matchKey?.let { MmkvManager.setSelectServer(it) }
                    }
                    return parsed.size
                }
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to parse custom config server JSON array", e)
            }

            try {
                // For compatibility
                val config = CustomFmt.parse(server) ?: return 0
                config.subscriptionId = subid
                config.description = generateDescription(config)
                if (!append) {
                    MmkvManager.removeServerViaSubid(subid)
                }
                val key = MmkvManager.encodeServerConfig("", config)
                MmkvManager.encodeServerRaw(key, server)
                return 1
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to parse custom config server as single config", e)
            }
            return 0
        } else if (!server.contains("outbounds") && server.contains("protocol")) {
            try {
                val (config, rawOutbound) = CustomOutboundFmt.parse(server)
                config.subscriptionId = subid
                config.description = generateDescription(config)
                if (!append) {
                    MmkvManager.removeServerViaSubid(subid)
                }
                val key = MmkvManager.encodeServerConfig("", config)
                MmkvManager.encodeServerRaw(key, rawOutbound)
                return 1
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to parse custom outbound", e)
            }
            return 0
        } else if (server.trimStart().startsWith("[Interface]") && server.contains("[Peer]")) {
            try {
                val config = WgConfParser.parse(server) ?: return 0
                config.subscriptionId = subid
                config.description = generateDescription(config)
                if (!append) {
                    MmkvManager.removeServerViaSubid(subid)
                }
                val key = MmkvManager.encodeServerConfig("", config)
                MmkvManager.encodeServerRaw(key, server)
                return 1
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to parse WireGuard/AmneziaWG config file", e)
            }
            return 0
        } else {
            return 0
        }
    }

    /**
     * Parses the configuration from a QR code or string.
     * Only parses and returns ProfileItem, does not save.
     *
     * @param str The configuration string.
     * @param subid The subscription ID.
     * @param subItem The subscription item.
     * @return The parsed ProfileItem or null if parsing fails or filtered out.
     */
    private fun parseConfig(
        str: String?,
        subid: String,
        subItem: SubscriptionItem?
    ): ProfileItem? {
        try {
            if (str == null || TextUtils.isEmpty(str)) {
                return null
            }

            val value = str.trim()
            val config = if (AmneziaVpnKeyParser.isVpnKey(value)) {
                AmneziaVpnKeyParser.parse(value)
            } else {
                configFmtParsers.firstNotNullOfOrNull { (scheme, parser) ->
                    if (value.startsWith(scheme)) parser(value) else null
                }
            }

            if (config == null) {
                return null
            }

            // Apply filter
            if (subItem?.filter.isNotNullEmpty() && config.remarks.isNotNullEmpty()) {
                val matched = Regex(pattern = subItem?.filter.orEmpty())
                    .containsMatchIn(input = config.remarks)
                if (!matched) return null
            }

            config.subscriptionId = subid
            config.description = generateDescription(config)

            return config
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to parse config", e)
            return null
        }
    }

    /**
     * Updates the configuration via all subscriptions.
     *
     * @return Detailed result of the subscription update operation.
     */
    fun updateConfigViaSubAll(): SubscriptionUpdateResult {
        return try {
            val subscriptions = MmkvManager.decodeSubscriptions()
            subscriptions.fold(SubscriptionUpdateResult()) { acc, subscription ->
                acc + updateConfigViaSub(subscription)
            }
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to update config via all subscriptions", e)
            SubscriptionUpdateResult()
        }
    }

    /**
     * Updates the configuration via a subscription.
     *
     * @param it The subscription item.
     * @return Subscription update result.
     */
    fun updateConfigViaSub(it: SubscriptionCache): SubscriptionUpdateResult {
        try {
            // Check if disabled
            if (!it.subscription.enabled) {
                return SubscriptionUpdateResult(skipCount = 1)
            }

            // Validate subscription info
            if (TextUtils.isEmpty(it.guid)
                || TextUtils.isEmpty(it.subscription.remarks)
                || TextUtils.isEmpty(it.subscription.url)
            ) {
                return SubscriptionUpdateResult(skipCount = 1)
            }

            val url = HttpUtil.toIdnUrl(it.subscription.url)
            if (!Utils.isValidUrl(url)) {
                return SubscriptionUpdateResult(failureCount = 1)
            }
            if (!it.subscription.allowInsecureUrl) {
                if (!Utils.isValidSubUrl(url)) {
                    return SubscriptionUpdateResult(failureCount = 1)
                }
            }
            LogUtil.i(AppConfig.TAG, url)
            val userAgent = it.subscription.userAgent
            val hwid = it.subscription.hwid
            val customHeaders = it.subscription.customHeaders
            val proxyUsername = SettingsManager.getSocksUsername()
            val proxyPassword = SettingsManager.getSocksPassword()

            val httpPort = SettingsManager.getHttpPort()
            var response = try {
                HttpUtil.getUrlContentWithHeaders(
                    UrlContentRequest(
                        url = url,
                        userAgent = userAgent,
                        hwid = hwid,
                        headers = customHeaders,
                        timeout = 15000,
                        httpPort = httpPort,
                        proxyUsername = proxyUsername,
                        proxyPassword = proxyPassword
                    )
                )
            } catch (e: Exception) {
                LogUtil.e(AppConfig.ANG_PACKAGE, "Update subscription: proxy not ready or other error", e)
                HttpResponseWithHeaders()
            }
            if (response.body.isEmpty()) {
                response = try {
                    HttpUtil.getUrlContentWithHeaders(
                        UrlContentRequest(
                            url = url,
                            userAgent = userAgent,
                            hwid = hwid,
                            headers = customHeaders
                        )
                    )
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Update subscription: Failed to get URL content with user agent", e)
                    HttpResponseWithHeaders()
                }
            }
            val configText = response.body
            if (configText.isEmpty()) {
                val hdr = response.headers
                val hwidRejected = hdr.containsKey("x-hwid-max-devices-reached") || hdr.containsKey("x-hwid-limit")
                val hwidRequired = hdr.containsKey("x-hwid-not-supported")
                if (hwidRejected) {
                    return SubscriptionUpdateResult(hwidRejectedCount = 1)
                }
                if (hwidRequired) {
                    LogUtil.w(AppConfig.TAG, "Subscription requires HWID but none sent: ${it.subscription.remarks}")
                }
                return SubscriptionUpdateResult(failureCount = 1)
            }

            parseSubscriptionMetadata(configText, it.subscription)
            parseSubscriptionHeaders(response.headers, it.subscription)

            if (it.subscription.profileTitle.isNotEmpty()
                && (it.subscription.remarks.isEmpty() || it.subscription.remarks == "import sub")
            ) {
                it.subscription.remarks = it.subscription.profileTitle
            }

            val count = parseConfigViaSub(configText, it.guid, false)
            if (count > 0) {
                it.subscription.lastUpdated = System.currentTimeMillis()
                MmkvManager.encodeSubscription(it.guid, it.subscription)
                LogUtil.i(AppConfig.TAG, "Subscription updated: ${it.subscription.remarks}, $count configs")
                return SubscriptionUpdateResult(
                    configCount = count,
                    successCount = 1
                )
            } else {
                // Got response but no valid configs parsed
                return SubscriptionUpdateResult(failureCount = 1)
            }
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to update config via subscription", e)
            return SubscriptionUpdateResult(failureCount = 1)
        }
    }

    /**
     * Parses the configuration via a subscription.
     *
     * @param server The server string.
     * @param subid The subscription ID.
     * @param append Whether to append the configurations.
     * @return The number of configurations parsed.
     */
    private fun parseConfigViaSub(server: String?, subid: String, append: Boolean): Int {
        var count = parseBatchConfig(Utils.decode(server), subid, append)
        if (count <= 0) {
            count = parseBatchConfig(server, subid, append)
        }
        if (count <= 0) {
            count = parseCustomConfigServer(server, subid, append)
        }
        return count
    }

    /**
     * Imports a URL as a subscription.
     *
     * @param url The URL.
     * @return The number of subscriptions imported.
     */
    private fun importUrlAsSubscription(url: String): Int {
        val subscriptions = MmkvManager.decodeSubscriptions()
        subscriptions.forEach {
            if (it.subscription.url == url) {
                return 0
            }
        }
        val uri = URI(Utils.fixIllegalUrl(url))
        val subItem = SubscriptionItem()
        subItem.remarks = uri.fragment ?: "import sub"
        subItem.url = url
        MmkvManager.encodeSubscription("", subItem)
        return 1
    }

    private val metadataKeys = setOf(
        "profile-title", "subscription-userinfo", "support-url",
        "profile-web-page-url", "announce", "profile-update-interval"
    )

    private fun parseSubscriptionMetadata(body: String, subItem: SubscriptionItem) {
        body.lines().forEach { line ->
            val trimmed = line.trim()
            if (!trimmed.startsWith("#")) return@forEach
            val content = trimmed.removePrefix("#").trim()
            val colonIndex = content.indexOf(':')
            if (colonIndex < 0) return@forEach
            val key = content.substring(0, colonIndex).trim().lowercase()
            val value = content.substring(colonIndex + 1).trim()
            if (key !in metadataKeys) return@forEach
            when (key) {
                "profile-title" -> {
                    subItem.profileTitle = decodeMetadataValue(value)
                }
                "subscription-userinfo" -> {
                    subItem.subscriptionUserinfo = value
                }
                "support-url" -> {
                    subItem.supportUrl = value
                }
                "profile-web-page-url" -> {
                    subItem.profileWebPageUrl = value
                }
                "announce" -> {
                    subItem.announce = decodeMetadataValue(value)
                }
                "profile-update-interval" -> {
                    val hours = value.toLongOrNull()
                    if (hours != null && hours > 0) {
                        subItem.updateInterval = hours * 60
                    }
                }
            }
        }
    }

    private fun decodeMetadataValue(value: String): String {
        val prefix = "base64:"
        if (value.startsWith(prefix, ignoreCase = true)) {
            return try {
                val encoded = value.removePrefix(prefix).removePrefix(prefix.uppercase())
                String(android.util.Base64.decode(encoded, android.util.Base64.DEFAULT))
            } catch (_: Exception) {
                value
            }
        }
        return value
    }

    private fun parseSubscriptionHeaders(headers: Map<String, String>, subItem: SubscriptionItem) {
        headers.forEach { (key, value) ->
            when (key) {
                "profile-title" -> {
                    subItem.profileTitle = decodeMetadataValue(value)
                }
                "subscription-userinfo" -> {
                    subItem.subscriptionUserinfo = value
                }
                "support-url" -> {
                    subItem.supportUrl = value
                }
                "profile-web-page-url" -> {
                    subItem.profileWebPageUrl = value
                }
                "announce" -> {
                    subItem.announce = decodeMetadataValue(value)
                }
                "profile-update-interval" -> {
                    val hours = value.toLongOrNull()
                    if (hours != null && hours > 0) {
                        subItem.updateInterval = hours * 60
                    }
                }
            }
        }
    }

    /** Generates a description for the profile.
     *
     * @param profile The profile item.
     * @return The generated description.
     */
    fun generateDescription(profile: ProfileItem): String {
        // Hide xxx:xxx:***/xxx.xxx.xxx.***
        val server = profile.server
        val port = profile.serverPort
        if (server.isNullOrBlank() && port.isNullOrBlank()) return ""

        val addrPart = server?.let {
            if (it.contains(":"))
                it.split(":").take(2).joinToString(":", postfix = ":***")
            else
                it.split('.').dropLast(1).joinToString(".", postfix = ".***")
        } ?: ""

        return "$addrPart : ${port ?: ""}"
    }
}
