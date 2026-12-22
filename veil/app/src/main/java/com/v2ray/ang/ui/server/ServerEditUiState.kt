package com.v2ray.ang.ui.server

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.OpenFluxManager
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.enums.NetworkType
import com.v2ray.ang.extension.nullIfBlank
import com.v2ray.ang.util.JsonUtil
import com.v2ray.ang.util.Utils

class ServerEditUiState(
    val configType: EConfigType,
    private val source: ProfileItem?,
    securitys: List<String>,
    private val shadowsocksSecuritys: List<String>,
    val flowOptions: List<String>,
    val networkOptions: List<String>,
    private val tcpTypes: List<String>,
    private val kcpAndQuicTypes: List<String>,
    private val grpcModes: List<String>,
    val streamSecurityOptions: List<String>,
    val allowInsecureOptions: List<String>,
    val fingerprintOptions: List<String>,
    val alpnOptions: List<String>,
    private val xhttpModes: List<String>,
    val browserDialerOptions: List<String>,
) {
    companion object {
        val OLCRTC_CARRIERS = listOf("jitsi", "wbstream", "telemost")
        val OLCRTC_TRANSPORTS = listOf("datachannel", "vp8channel", "seichannel", "videochannel")
        val OPENFLUX_TRANSPORTS = OpenFluxManager.TRANSPORTS
        val MASQUE_ALPN_OPTIONS = listOf("h3", "h2")
        val HYSTERIA_OBFS_OPTIONS = listOf("none", "salamander", "gecko")
        val XDRIVE_SERVICES = listOf("google-drive", "s3", "template", "local")
        private val TRANSPORT_TYPES =
            listOf(EConfigType.VMESS, EConfigType.SHADOWSOCKS, EConfigType.VLESS, EConfigType.TROJAN)
    }

    val securityOptions: List<String> =
        if (configType == EConfigType.SHADOWSOCKS) shadowsocksSecuritys else securitys

    val showAddressPort = configType != EConfigType.OLCRTC && configType != EConfigType.OPENFLUX
    val showCredential = configType !in setOf(
        EConfigType.SOCKS, EConfigType.HTTP, EConfigType.WIREGUARD, EConfigType.AMNEZIAWG,
        EConfigType.OLCRTC, EConfigType.OPENFLUX, EConfigType.MASQUE
    )
    val showSocksAuth = configType == EConfigType.SOCKS || configType == EConfigType.HTTP
    val showVlessExtras = configType == EConfigType.VLESS
    val showSecurityDropdown = configType == EConfigType.VMESS || configType == EConfigType.SHADOWSOCKS
    val showTransport = configType in TRANSPORT_TYPES
    val showFullTlsSection = configType in TRANSPORT_TYPES
    val showHysteriaTlsSection = configType == EConfigType.HYSTERIA2
    val showWireguardSection = configType == EConfigType.WIREGUARD || configType == EConfigType.AMNEZIAWG
    val showAmneziawgSection = configType == EConfigType.AMNEZIAWG
    val showHysteriaSection = configType == EConfigType.HYSTERIA2
    val showOlcrtcSection = configType == EConfigType.OLCRTC
    val showOpenfluxSection = configType == EConfigType.OPENFLUX
    val showMasqueSection = configType == EConfigType.MASQUE

    var remarks by mutableStateOf("")
    var address by mutableStateOf("")
    var port by mutableStateOf(AppConfig.DEFAULT_PORT.toString())
    var password by mutableStateOf("")

    var username by mutableStateOf("")
    var encryption by mutableStateOf(if (configType == EConfigType.VLESS) "none" else "")
    var flowIndex by mutableStateOf(0)
    var securityIndex by mutableStateOf(0)

    var networkIndex by mutableStateOf(0)
    var headerTypeIndex by mutableStateOf(0)
    var requestHost by mutableStateOf("")
    var path by mutableStateOf("")
    var kcpMtu by mutableStateOf("")
    var kcpTti by mutableStateOf("")
    var xhttpExtra by mutableStateOf("")
    var xdriveServiceIndex by mutableStateOf(0)
    var xdriveSecrets by mutableStateOf("")
    var xdriveExtra by mutableStateOf("")
    var finalMask by mutableStateOf("")
    var browserDialerIndex by mutableStateOf(0)

    var streamSecurityIndex by mutableStateOf(0)
    var sni by mutableStateOf("")
    var fingerprintIndex by mutableStateOf(0)
    var alpnIndex by mutableStateOf(0)
    var allowInsecureIndex by mutableStateOf(0)
    var echConfigList by mutableStateOf("")
    var verifyPeerCertByName by mutableStateOf("")
    var pinnedCA256 by mutableStateOf("")

    var realityPublicKey by mutableStateOf("")
    var shortId by mutableStateOf("")
    var spiderX by mutableStateOf("")
    var mldsa65Verify by mutableStateOf("")

    var wireguardSecretKey by mutableStateOf("")
    var wireguardPublicKey by mutableStateOf("")
    var wireguardPreSharedKey by mutableStateOf("")
    var wireguardReserved by mutableStateOf("0,0,0")
    var wireguardLocalAddress by mutableStateOf(AppConfig.WIREGUARD_LOCAL_ADDRESS_V4)
    var wireguardMtu by mutableStateOf(AppConfig.WIREGUARD_LOCAL_MTU)
    var wireguardDns by mutableStateOf("")
    var wireguardAllowedIps by mutableStateOf("")
    var wireguardKeepalive by mutableStateOf("")

    var awgJc by mutableStateOf("")
    var awgJmin by mutableStateOf("")
    var awgJmax by mutableStateOf("")
    var awgS1 by mutableStateOf("")
    var awgS2 by mutableStateOf("")
    var awgS3 by mutableStateOf("")
    var awgS4 by mutableStateOf("")
    var awgH1 by mutableStateOf("")
    var awgH2 by mutableStateOf("")
    var awgH3 by mutableStateOf("")
    var awgH4 by mutableStateOf("")
    var awgI1 by mutableStateOf("")
    var awgI2 by mutableStateOf("")
    var awgI3 by mutableStateOf("")
    var awgI4 by mutableStateOf("")
    var awgI5 by mutableStateOf("")
    var awgHeaderProtectionKey by mutableStateOf("")
    var awgContentPaddingAddition by mutableStateOf("")
    var awgRekeyAfterTime by mutableStateOf("")
    var awgRekeyTimeout by mutableStateOf("")
    var awgRejectAfterTime by mutableStateOf("")
    var awgKeepaliveTimeout by mutableStateOf("")
    var awgMaxHandshakeAttempts by mutableStateOf("")
    var awgRandomTrailers by mutableStateOf(false)
    var awgDisableCookies by mutableStateOf(false)
    var awgAdvancedExpanded by mutableStateOf(false)

    var obfs by mutableStateOf("")
    var obfsPassword by mutableStateOf("")
    var minPacketSize by mutableStateOf("")
    var maxPacketSize by mutableStateOf("")
    var portHopping by mutableStateOf("")
    var portHoppingInterval by mutableStateOf("")
    var bandwidthDown by mutableStateOf("")
    var bandwidthUp by mutableStateOf("")

    var olcrtcCarrierIndex by mutableStateOf(0)
    var olcrtcTransportIndex by mutableStateOf(0)
    var olcrtcServerUrl by mutableStateOf("")
    var olcrtcRoomId by mutableStateOf("")
    var olcrtcClientId by mutableStateOf("")
    var olcrtcKeyHex by mutableStateOf("")
    var olcrtcEngine by mutableStateOf("")

    var openfluxTransportIndex by mutableStateOf(0)
    var openfluxUrl by mutableStateOf("")
    var openfluxMaxToken by mutableStateOf("")
    var openfluxMaxUid by mutableStateOf("")
    var openfluxKey by mutableStateOf("")

    var masquePrivateKey by mutableStateOf("")
    var masquePublicKey by mutableStateOf("")
    var masqueHeaders by mutableStateOf("")
    var masqueLocalAddress by mutableStateOf("")
    var masqueDns by mutableStateOf("")
    var masqueAlpnIndex by mutableStateOf(0)

    val network: String get() = networkOptions.getOrElse(networkIndex) { networkOptions[0] }
    val flow: String get() = flowOptions.getOrElse(flowIndex) { flowOptions[0] }
    val securityMethod: String get() = securityOptions.getOrElse(securityIndex) { securityOptions[0] }
    val streamSecurity: String get() = streamSecurityOptions.getOrElse(streamSecurityIndex) { "" }
    val headerTypeOptions: List<String> get() = transportTypes(network)
    val showXdriveSettings: Boolean get() = showTransport && network == NetworkType.XDRIVE.type
    val xdriveService: String get() = XDRIVE_SERVICES.getOrElse(xdriveServiceIndex) { XDRIVE_SERVICES[0] }
    val masqueAlpn: String get() = MASQUE_ALPN_OPTIONS.getOrElse(masqueAlpnIndex) { MASQUE_ALPN_OPTIONS[0] }
    val selectedObfs: String
        get() = when {
            obfs.equals("none", ignoreCase = true) -> "none"
            obfs.equals("gecko", ignoreCase = true) -> "gecko"
            minPacketSize.isNotBlank() || maxPacketSize.isNotBlank() -> "gecko"
            obfs.equals("salamander", ignoreCase = true) || obfsPassword.isNotBlank() -> "salamander"
            else -> "none"
        }

    init {
        if (source != null) bind(source) else resetForCreate()
    }

    private fun resetForCreate() {
        remarks = ""
        address = ""
        port = AppConfig.DEFAULT_PORT.toString()
        password = ""
        username = ""
        encryption = if (configType == EConfigType.VLESS) "none" else ""
        flowIndex = 0
        securityIndex = 0
        networkIndex = 0
        browserDialerIndex = 0
        streamSecurityIndex = 0
        wireguardReserved = "0,0,0"
        wireguardLocalAddress = AppConfig.WIREGUARD_LOCAL_ADDRESS_V4
        wireguardMtu = AppConfig.WIREGUARD_LOCAL_MTU
        wireguardDns = ""
        wireguardAllowedIps = ""
        wireguardKeepalive = ""
        obfs = ""
        obfsPassword = ""
        minPacketSize = ""
        maxPacketSize = ""
        xdriveServiceIndex = 0
        xdriveSecrets = ""
        xdriveExtra = ""
        masquePrivateKey = ""
        masquePublicKey = ""
        masqueHeaders = ""
        masqueLocalAddress = "${AppConfig.MASQUE_LOCAL_ADDRESS_V4},${AppConfig.MASQUE_LOCAL_ADDRESS_V6}"
        masqueDns = ""
        masqueAlpnIndex = 0
        awgJc = ""
        awgJmin = ""
        awgJmax = ""
        awgS1 = ""
        awgS2 = ""
        awgS3 = ""
        awgS4 = ""
        awgH1 = ""
        awgH2 = ""
        awgH3 = ""
        awgH4 = ""
        awgI1 = ""
        awgI2 = ""
        awgI3 = ""
        awgI4 = ""
        awgI5 = ""
        awgHeaderProtectionKey = ""
        awgContentPaddingAddition = ""
        awgRekeyAfterTime = ""
        awgRekeyTimeout = ""
        awgRejectAfterTime = ""
        awgKeepaliveTimeout = ""
        awgMaxHandshakeAttempts = ""
        awgRandomTrailers = false
        awgDisableCookies = false
        awgAdvancedExpanded = false
        onNetworkChanged()
    }

    private fun bind(config: ProfileItem) {
        remarks = config.remarks
        address = config.server.orEmpty()
        port = config.serverPort ?: AppConfig.DEFAULT_PORT.toString()
        password = config.password.orEmpty()

        when (config.configType) {
            EConfigType.SOCKS, EConfigType.HTTP -> username = config.username.orEmpty()

            EConfigType.VLESS -> {
                encryption = config.method?.takeIf { it.isNotBlank() } ?: "none"
                val idx = Utils.arrayFind(flowOptions.toTypedArray(), config.flow.orEmpty())
                if (idx >= 0) flowIndex = idx
                xdriveServiceIndex = XDRIVE_SERVICES.indexOf(
                    config.xdriveService?.takeIf { it.isNotBlank() } ?: AppConfig.XDRIVE_SERVICE_GOOGLE_DRIVE
                ).coerceAtLeast(0)
                xdriveSecrets = config.xdriveSecrets.orEmpty()
                xdriveExtra = config.xdriveExtra.orEmpty()
            }

            EConfigType.MASQUE -> {
                masquePrivateKey = config.secretKey.orEmpty()
                masquePublicKey = config.publicKey.orEmpty()
                masqueHeaders = config.headers.orEmpty()
                masqueLocalAddress = config.localAddress?.takeIf { it.isNotBlank() }
                    ?: "${AppConfig.MASQUE_LOCAL_ADDRESS_V4},${AppConfig.MASQUE_LOCAL_ADDRESS_V6}"
                masqueDns = config.dns.orEmpty()
                val alpn = config.alpn?.trim()?.takeIf { it.isNotEmpty() } ?: "h3"
                masqueAlpnIndex = MASQUE_ALPN_OPTIONS.indexOf(alpn).coerceAtLeast(0)
            }

            EConfigType.WIREGUARD, EConfigType.AMNEZIAWG -> {
                wireguardSecretKey = config.secretKey.orEmpty()
                wireguardPublicKey = config.publicKey.orEmpty()
                wireguardPreSharedKey = config.preSharedKey.orEmpty()
                wireguardReserved = config.reserved ?: "0,0,0"
                wireguardLocalAddress = config.localAddress ?: AppConfig.WIREGUARD_LOCAL_ADDRESS_V4
                wireguardMtu = config.mtu?.toString() ?: AppConfig.WIREGUARD_LOCAL_MTU
                wireguardDns = config.dns.orEmpty()
                wireguardAllowedIps = config.allowedIps.orEmpty()
                wireguardKeepalive = config.persistentKeepalive.orEmpty()
                if (config.configType == EConfigType.AMNEZIAWG) {
                    awgJc = config.awgJc?.toString().orEmpty()
                    awgJmin = config.awgJmin?.toString().orEmpty()
                    awgJmax = config.awgJmax?.toString().orEmpty()
                    awgS1 = config.awgS1?.toString().orEmpty()
                    awgS2 = config.awgS2?.toString().orEmpty()
                    awgS3 = config.awgS3?.toString().orEmpty()
                    awgS4 = config.awgS4?.toString().orEmpty()
                    awgH1 = config.awgH1.orEmpty()
                    awgH2 = config.awgH2.orEmpty()
                    awgH3 = config.awgH3.orEmpty()
                    awgH4 = config.awgH4.orEmpty()
                    awgI1 = config.awgI1.orEmpty()
                    awgI2 = config.awgI2.orEmpty()
                    awgI3 = config.awgI3.orEmpty()
                    awgI4 = config.awgI4.orEmpty()
                    awgI5 = config.awgI5.orEmpty()
                    awgHeaderProtectionKey = config.awgHeaderProtectionKey.orEmpty()
                    awgContentPaddingAddition = config.awgContentPaddingAddition.orEmpty()
                    awgRekeyAfterTime = config.awgRekeyAfterTime.orEmpty()
                    awgRekeyTimeout = config.awgRekeyTimeout.orEmpty()
                    awgRejectAfterTime = config.awgRejectAfterTime.orEmpty()
                    awgKeepaliveTimeout = config.awgKeepaliveTimeout.orEmpty()
                    awgMaxHandshakeAttempts = config.awgMaxHandshakeAttempts.orEmpty()
                    awgRandomTrailers = config.awgRandomTrailers == true
                    awgDisableCookies = config.awgDisableCookies == true
                    awgAdvancedExpanded = listOf(
                        awgI1, awgI2, awgI3, awgI4, awgI5,
                        awgHeaderProtectionKey, awgContentPaddingAddition,
                        awgRekeyAfterTime, awgRekeyTimeout, awgRejectAfterTime,
                        awgKeepaliveTimeout, awgMaxHandshakeAttempts, awgS3, awgS4
                    ).any { it.isNotBlank() } || awgRandomTrailers || awgDisableCookies
                }
            }

            EConfigType.HYSTERIA2 -> {
                obfs = config.obfs.orEmpty()
                obfsPassword = config.obfsPassword.orEmpty()
                minPacketSize = config.minPacketSize.orEmpty()
                maxPacketSize = config.maxPacketSize.orEmpty()
                portHopping = config.portHopping.orEmpty()
                portHoppingInterval = config.portHoppingInterval.orEmpty()
                bandwidthDown = config.bandwidthDown.orEmpty()
                bandwidthUp = config.bandwidthUp.orEmpty()
            }

            else -> Unit
        }

        if (config.configType == EConfigType.VMESS || config.configType == EConfigType.SHADOWSOCKS) {
            val idx = Utils.arrayFind(securityOptions.toTypedArray(), config.method.orEmpty())
            if (idx >= 0) securityIndex = idx
        }

        val secIdx = Utils.arrayFind(streamSecurityOptions.toTypedArray(), config.security.orEmpty())
        if (secIdx >= 0) {
            streamSecurityIndex = secIdx
            sni = config.sni.orEmpty()
            val fpIdx = Utils.arrayFind(fingerprintOptions.toTypedArray(), config.fingerPrint.orEmpty())
            fingerprintIndex = if (fpIdx >= 0) fpIdx else 0
            val alpnIdx = Utils.arrayFind(alpnOptions.toTypedArray(), config.alpn.orEmpty())
            alpnIndex = if (alpnIdx >= 0) alpnIdx else 0
            if (config.security == AppConfig.TLS) {
                val aiIdx = Utils.arrayFind(allowInsecureOptions.toTypedArray(), config.insecure.toString())
                if (aiIdx >= 0) allowInsecureIndex = aiIdx
                echConfigList = config.echConfigList.orEmpty()
                verifyPeerCertByName = config.verifyPeerCertByName.orEmpty()
                pinnedCA256 = config.pinnedCA256.orEmpty()
            } else if (config.security == AppConfig.REALITY) {
                realityPublicKey = config.publicKey.orEmpty()
                shortId = config.shortId.orEmpty()
                spiderX = config.spiderX.orEmpty()
                mldsa65Verify = config.mldsa65Verify.orEmpty()
            }
        }

        val netIdx = Utils.arrayFind(networkOptions.toTypedArray(), config.network.orEmpty())
        if (netIdx >= 0) networkIndex = netIdx
        onNetworkChanged()

        val bdIdx = Utils.arrayFind(browserDialerOptions.toTypedArray(), config.browserDialerMode.orEmpty())
        if (bdIdx >= 0) browserDialerIndex = bdIdx

        if (config.configType == EConfigType.OLCRTC) {
            val carrierIdx = OLCRTC_CARRIERS.indexOf(config.olcrtcCarrier.orEmpty())
            if (carrierIdx >= 0) olcrtcCarrierIndex = carrierIdx
            val transportIdx = OLCRTC_TRANSPORTS.indexOf(config.olcrtcTransport.orEmpty())
            if (transportIdx >= 0) olcrtcTransportIndex = transportIdx
            olcrtcServerUrl = config.olcrtcServerUrl.orEmpty()
            olcrtcRoomId = config.olcrtcRoomId.orEmpty()
            olcrtcClientId = config.olcrtcClientId.orEmpty()
            olcrtcKeyHex = config.olcrtcKeyHex.orEmpty()
            olcrtcEngine = config.olcrtcEngine.orEmpty()
        }

        if (config.configType == EConfigType.OPENFLUX) {
            val transportIdx = OPENFLUX_TRANSPORTS.indexOf(
                config.openfluxTransport?.takeIf { it.isNotBlank() } ?: OpenFluxManager.TRANSPORT_YANDEX
            )
            if (transportIdx >= 0) openfluxTransportIndex = transportIdx
            openfluxUrl = config.openfluxUrl.orEmpty()
            openfluxMaxToken = config.openfluxMaxToken.orEmpty()
            openfluxMaxUid = config.openfluxMaxUid.orEmpty()
            openfluxKey = config.openfluxKey.orEmpty()
        }
    }

    fun transportTypes(networkValue: String): List<String> = when (networkValue) {
        NetworkType.TCP.type -> tcpTypes
        NetworkType.KCP.type -> kcpAndQuicTypes
        NetworkType.GRPC.type -> grpcModes
        NetworkType.XHTTP.type -> xhttpModes
        else -> listOf("---")
    }

    fun onNetworkChanged() {
        val types = headerTypeOptions
        val currentRaw = when (network) {
            NetworkType.GRPC.type -> source?.mode
            NetworkType.XHTTP.type -> source?.xhttpMode
            else -> source?.headerType
        }.orEmpty()
        headerTypeIndex = Utils.arrayFind(types.toTypedArray(), currentRaw).coerceIn(0, types.size - 1)

        requestHost = when (network) {
            NetworkType.GRPC.type -> source?.authority
            else -> source?.host
        }.orEmpty()
        path = when (network) {
            NetworkType.KCP.type -> source?.seed
            NetworkType.GRPC.type -> source?.serviceName
            else -> source?.path
        }.orEmpty()
        kcpMtu = source?.kcpMtu?.toString().orEmpty()
        kcpTti = source?.kcpTti?.toString().orEmpty()
        xhttpExtra = if (network == NetworkType.XHTTP.type) source?.xhttpExtra.orEmpty() else ""
        finalMask = source?.finalMask.orEmpty()
    }

    val headerTypeLabelRes: Int
        get() = when (network) {
            NetworkType.GRPC.type -> R.string.server_lab_mode_type
            NetworkType.XHTTP.type -> R.string.server_lab_xhttp_mode
            else -> R.string.server_lab_head_type
        }
    val requestHostLabelRes: Int
        get() = when (network) {
            NetworkType.TCP.type -> R.string.server_lab_request_host_http
            NetworkType.WS.type -> R.string.server_lab_request_host_ws
            NetworkType.HTTP_UPGRADE.type -> R.string.server_lab_request_host_httpupgrade
            NetworkType.XHTTP.type -> R.string.server_lab_request_host_xhttp
            NetworkType.H2.type -> R.string.server_lab_request_host_h2
            NetworkType.GRPC.type -> R.string.server_lab_request_host_grpc
            else -> R.string.server_lab_request_host
        }
    val pathLabelRes: Int
        get() = when (network) {
            NetworkType.KCP.type -> R.string.server_lab_path_kcp
            NetworkType.WS.type -> R.string.server_lab_path_ws
            NetworkType.HTTP_UPGRADE.type -> R.string.server_lab_path_httpupgrade
            NetworkType.XHTTP.type -> R.string.server_lab_path_xhttp
            NetworkType.H2.type -> R.string.server_lab_path_h2
            NetworkType.GRPC.type -> R.string.server_lab_path_grpc
            NetworkType.XDRIVE.type -> R.string.server_lab_xdrive_remote_folder
            else -> R.string.server_lab_path
        }

    val headerTypeEnabled: Boolean get() = headerTypeOptions.size > 1
    val showKcpSettings: Boolean get() = network == NetworkType.KCP.type
    val showXhttpExtra: Boolean get() = network == NetworkType.XHTTP.type
    val showBrowserDialer: Boolean get() = network == NetworkType.WS.type || network == NetworkType.XHTTP.type

    val showStreamSubFields: Boolean get() = streamSecurity.isNotBlank()
    val showAlpn: Boolean get() = streamSecurity == AppConfig.TLS && !showHysteriaTlsSection
    val showAllowInsecure: Boolean get() = streamSecurity == AppConfig.TLS
    val showEchAndVerifyPeer: Boolean get() = streamSecurity == AppConfig.TLS && !showHysteriaTlsSection
    val showPinnedCa256: Boolean get() = streamSecurity == AppConfig.TLS
    val showRealityFields: Boolean get() = streamSecurity == AppConfig.REALITY && !showHysteriaTlsSection

    val showOlcrtcServerUrl: Boolean
        get() = OLCRTC_CARRIERS.getOrElse(olcrtcCarrierIndex) { "" } in setOf("jitsi", "telemost")
    val showOlcrtcEngine: Boolean
        get() = OLCRTC_TRANSPORTS.getOrElse(olcrtcTransportIndex) { "" } != "datachannel"

    val openfluxTransport: String
        get() = OPENFLUX_TRANSPORTS.getOrElse(openfluxTransportIndex) { OPENFLUX_TRANSPORTS[0] }
    val showOpenfluxUrl: Boolean
        get() = OpenFluxManager.usesUrl(openfluxTransport)
    val showOpenfluxMaxCredentials: Boolean
        get() = !showOpenfluxUrl
    val openfluxUrlLabelRes: Int
        get() = when (openfluxTransport) {
            OpenFluxManager.TRANSPORT_MAILRU -> R.string.openflux_lab_url_mailru
            OpenFluxManager.TRANSPORT_CUPSONLINE -> R.string.openflux_lab_url_cups
            OpenFluxManager.TRANSPORT_AVITO -> R.string.openflux_lab_url_avito
            else -> R.string.openflux_lab_url_document
        }
    val openfluxUrlHintRes: Int
        get() = when (openfluxTransport) {
            OpenFluxManager.TRANSPORT_VYANDEX -> R.string.openflux_hint_url_vyandex
            OpenFluxManager.TRANSPORT_BOARDS -> R.string.openflux_hint_url_boards
            OpenFluxManager.TRANSPORT_MAILRU -> R.string.openflux_hint_url_mailru
            OpenFluxManager.TRANSPORT_CUPSONLINE -> R.string.openflux_hint_url_cups
            OpenFluxManager.TRANSPORT_AVITO -> R.string.openflux_hint_url_avito
            else -> R.string.openflux_hint_url_yandex
        }

    fun validate(): Int? {
        if (remarks.isBlank()) return R.string.server_lab_remarks
        if (showAddressPort) {
            if (address.isBlank()) return R.string.server_lab_address
            if (configType != EConfigType.HYSTERIA2 && Utils.parseInt(port) <= 0) {
                return R.string.server_lab_port
            }
        }
        if (showCredential && password.isBlank()) {
            return if (configType in setOf(EConfigType.TROJAN, EConfigType.SHADOWSOCKS, EConfigType.HYSTERIA2)) {
                R.string.server_lab_id3
            } else {
                R.string.server_lab_id
            }
        }
        if (configType == EConfigType.OLCRTC) {
            if (olcrtcRoomId.isBlank()) return R.string.olcrtc_lab_room_id
            if (olcrtcKeyHex.isBlank()) return R.string.olcrtc_lab_key_hex
        }
        if (configType == EConfigType.OPENFLUX) {
            if (showOpenfluxUrl && openfluxUrl.isBlank()) {
                return openfluxUrlLabelRes
            }
            if (showOpenfluxMaxCredentials && openfluxMaxToken.isBlank()) {
                return R.string.openflux_lab_max_token
            }
        }
        if (configType == EConfigType.AMNEZIAWG) {
            if (wireguardSecretKey.isBlank()) return R.string.server_lab_secret_key
            if (wireguardPublicKey.isBlank()) return R.string.server_lab_public_key
            if (wireguardLocalAddress.isBlank()) return R.string.server_lab_local_address
            val integerFields = listOf(awgJc, awgJmin, awgJmax, awgS1, awgS2, awgS3, awgS4)
            if (integerFields.any {
                    it.isNotBlank() && (it.toIntOrNull() == null || it.toInt() !in 0..65535)
                }) {
                return R.string.server_lab_awg_number
            }
            val jmin = awgJmin.toIntOrNull()
            val jmax = awgJmax.toIntOrNull()
            if (jmin != null && jmax != null && jmin > jmax) {
                return R.string.server_lab_awg_junk_range
            }
            listOf(awgH1, awgH2, awgH3, awgH4).forEach {
                if (!isValidRange(it, 0xFFFFFFFFL)) return R.string.server_lab_awg_range
            }
            listOf(
                awgContentPaddingAddition, awgRekeyAfterTime, awgRekeyTimeout,
                awgRejectAfterTime, awgKeepaliveTimeout, awgMaxHandshakeAttempts
            ).forEach {
                if (!isValidRange(it, 0xFFFFL)) return R.string.server_lab_awg_range
            }
            if (awgHeaderProtectionKey.isNotBlank()) {
                if (!isValidWireGuardKey(awgHeaderProtectionKey)) {
                    return R.string.server_lab_awg_header_key
                }
                val paddings = listOf(awgS1, awgS2, awgS3, awgS4).map { it.toIntOrNull() ?: 0 }
                if (paddings.any { it < 12 }) {
                    return R.string.server_lab_awg_header_padding
                }
            }
            val headerRanges = listOf(awgH1, awgH2, awgH3, awgH4).mapNotNull { parseRange(it) }
            for (i in headerRanges.indices) {
                for (j in i + 1 until headerRanges.size) {
                    if (!(headerRanges[i].last < headerRanges[j].first || headerRanges[j].last < headerRanges[i].first)) {
                        return R.string.server_lab_awg_h_overlap
                    }
                }
            }
        }
        if (configType == EConfigType.TROJAN && streamSecurity.isBlank()) {
            return R.string.server_lab_stream_security
        }
        if (showXhttpExtra && xhttpExtra.isNotBlank() && JsonUtil.parseString(xhttpExtra) == null) {
            return R.string.server_lab_xhttp_extra
        }
        if (showXdriveSettings && xdriveExtra.isNotBlank() && JsonUtil.parseString(xdriveExtra) == null) {
            return R.string.server_lab_xdrive_extra_invalid
        }
        if (configType == EConfigType.MASQUE && masqueHeaders.isNotBlank()) {
            val headers = JsonUtil.parseString(masqueHeaders)
            if (headers == null || headers.entrySet().any { !it.value.isJsonPrimitive || !it.value.asJsonPrimitive.isString }) {
                return R.string.server_lab_masque_headers_invalid
            }
        }
        if (configType == EConfigType.HYSTERIA2 && selectedObfs == "gecko") {
            val min = minPacketSize.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
            val max = maxPacketSize.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
            if ((minPacketSize.isNotBlank() && (min == null || min <= 0)) ||
                (maxPacketSize.isNotBlank() && (max == null || max <= 0)) ||
                (min != null && max != null && min > max)) {
                return R.string.server_lab_packet_size_invalid
            }
        }
        if (finalMask.isNotBlank() && JsonUtil.parseString(finalMask) == null) {
            return R.string.server_lab_final_mask
        }
        return null
    }

    private fun isValidRange(value: String, max: Long): Boolean {
        return parseRange(value, max) != null || value.isBlank() || value.equals("off", ignoreCase = true)
    }

    private fun parseRange(value: String, max: Long = 0xFFFFFFFFL): LongRange? {
        if (value.isBlank() || value.equals("off", ignoreCase = true)) return null
        val parts = value.trim().split("-")
        if (parts.size !in 1..2) return null
        val numbers = parts.map { it.trim().toLongOrNull() ?: return null }
        if (numbers.any { it < 0 || it > max }) return null
        val first = numbers.first()
        val last = numbers.last()
        if (first > last) return null
        return first..last
    }

    private fun isValidWireGuardKey(value: String): Boolean {
        val trimmed = value.trim()
        val decoders = listOf(
            runCatching { java.util.Base64.getDecoder() }.getOrNull(),
            runCatching { java.util.Base64.getUrlDecoder() }.getOrNull()
        )
        return decoders.filterNotNull().any { decoder ->
            runCatching { decoder.decode(trimmed).size == 32 }.getOrDefault(false)
        }
    }

    fun applyTo(config: ProfileItem) {
        saveCommon(config)
        saveStreamSettings(config)
        saveTls(config)
    }

    private fun saveCommon(config: ProfileItem) {
        config.remarks = remarks.trim()
        config.password = password.trim()

        when (config.configType) {
            EConfigType.VMESS -> config.method = securityMethod

            EConfigType.VLESS -> {
                config.method = encryption.trim()
                config.flow = flow
            }

            EConfigType.SHADOWSOCKS -> config.method = securityMethod

            EConfigType.SOCKS, EConfigType.HTTP -> {
                if (username.isNotBlank() || password.isNotBlank()) {
                    config.username = username.trim()
                }
            }

            EConfigType.WIREGUARD, EConfigType.AMNEZIAWG -> {
                config.secretKey = wireguardSecretKey.trim()
                config.publicKey = wireguardPublicKey.trim()
                config.preSharedKey = wireguardPreSharedKey.trim()
                config.reserved = wireguardReserved.trim()
                config.localAddress = wireguardLocalAddress.trim()
                config.mtu = Utils.parseInt(wireguardMtu)
                config.dns = wireguardDns.trim().ifBlank { null }
                config.allowedIps = wireguardAllowedIps.trim().ifBlank { null }
                config.persistentKeepalive = wireguardKeepalive.trim().ifBlank { null }
                if (config.configType == EConfigType.AMNEZIAWG) {
                    config.awgJc = awgJc.toIntOrNull()
                    config.awgJmin = awgJmin.toIntOrNull()
                    config.awgJmax = awgJmax.toIntOrNull()
                    config.awgS1 = awgS1.toIntOrNull()
                    config.awgS2 = awgS2.toIntOrNull()
                    config.awgS3 = awgS3.toIntOrNull()
                    config.awgS4 = awgS4.toIntOrNull()
                    config.awgH1 = awgH1.trim().ifBlank { null }
                    config.awgH2 = awgH2.trim().ifBlank { null }
                    config.awgH3 = awgH3.trim().ifBlank { null }
                    config.awgH4 = awgH4.trim().ifBlank { null }
                    config.awgI1 = awgI1.trim().ifBlank { null }
                    config.awgI2 = awgI2.trim().ifBlank { null }
                    config.awgI3 = awgI3.trim().ifBlank { null }
                    config.awgI4 = awgI4.trim().ifBlank { null }
                    config.awgI5 = awgI5.trim().ifBlank { null }
                    config.awgHeaderProtectionKey = awgHeaderProtectionKey.trim().ifBlank { null }
                    config.awgContentPaddingAddition = awgContentPaddingAddition.trim().ifBlank { null }
                    config.awgRekeyAfterTime = awgRekeyAfterTime.trim().ifBlank { null }
                    config.awgRekeyTimeout = awgRekeyTimeout.trim().ifBlank { null }
                    config.awgRejectAfterTime = awgRejectAfterTime.trim().ifBlank { null }
                    config.awgKeepaliveTimeout = awgKeepaliveTimeout.trim().ifBlank { null }
                    config.awgMaxHandshakeAttempts = awgMaxHandshakeAttempts.trim().ifBlank { null }
                    config.awgRandomTrailers = awgRandomTrailers
                    config.awgDisableCookies = awgDisableCookies
                }
            }

            EConfigType.HYSTERIA2 -> {
                val selected = selectedObfs
                config.obfs = if (selected == "none") null else selected
                config.obfsPassword = if (selected == "none") null else obfsPassword.ifBlank { null }
                config.minPacketSize = if (selected == "gecko") minPacketSize.trim().ifBlank { null } else null
                config.maxPacketSize = if (selected == "gecko") maxPacketSize.trim().ifBlank { null } else null
                config.portHopping = portHopping.ifBlank { null }
                config.portHoppingInterval = portHoppingInterval.trim().ifBlank { null }
                config.bandwidthDown = bandwidthDown.ifBlank { null }
                config.bandwidthUp = bandwidthUp.ifBlank { null }
            }

            EConfigType.MASQUE -> {
                config.network = NetworkType.MASQUE.type
                config.security = AppConfig.TLS
                config.insecure = false
                config.alpn = masqueAlpn
                config.sni = sni.trim()
                config.fingerPrint = if (masqueAlpn == "h2") {
                    fingerprintOptions.getOrElse(fingerprintIndex) { fingerprintOptions[0] }
                } else {
                    null
                }
                config.pinnedCA256 = pinnedCA256.trim().ifBlank { null }
                config.secretKey = masquePrivateKey.trim()
                config.publicKey = masquePublicKey.trim()
                config.host = requestHost.trim()
                config.path = path.trim()
                config.headers = masqueHeaders.trim().ifBlank { null }
                config.localAddress = masqueLocalAddress.trim().ifBlank { null }
                config.dns = masqueDns.trim().ifBlank { null }
                config.finalMask = finalMask.trim().ifBlank { null }
            }

            EConfigType.OLCRTC -> {
                config.olcrtcCarrier = OLCRTC_CARRIERS.getOrElse(olcrtcCarrierIndex) { OLCRTC_CARRIERS[0] }
                config.olcrtcTransport = OLCRTC_TRANSPORTS.getOrElse(olcrtcTransportIndex) { OLCRTC_TRANSPORTS[0] }
                config.olcrtcRoomId = olcrtcRoomId.trim()
                config.olcrtcServerUrl = olcrtcServerUrl.trim().nullIfBlank()
                config.olcrtcClientId = olcrtcClientId.trim().nullIfBlank()
                config.olcrtcKeyHex = olcrtcKeyHex.trim()
                config.olcrtcEngine = olcrtcEngine.trim().nullIfBlank()
            }

            EConfigType.OPENFLUX -> {
                config.openfluxTransport = openfluxTransport
                config.openfluxUrl = openfluxUrl.trim().nullIfBlank()
                config.openfluxMaxToken = openfluxMaxToken.trim().nullIfBlank()
                config.openfluxMaxUid = openfluxMaxUid.trim().nullIfBlank()
                config.openfluxKey = openfluxKey.trim().nullIfBlank()
            }

            else -> Unit
        }

        if (showAddressPort) {
            config.server = address.trim()
            config.serverPort = port.trim()
        }
    }

    private fun saveStreamSettings(profileItem: ProfileItem) {
        if (!showTransport) return
        val types = headerTypeOptions
        val typeValue = types.getOrElse(headerTypeIndex) { types[0] }

        profileItem.network = network
        profileItem.headerType = if (network == NetworkType.XDRIVE.type) null else typeValue
        profileItem.host = requestHost.trim()
        profileItem.path = path.trim()
        profileItem.seed = path.trim()
        profileItem.quicSecurity = requestHost.trim()
        profileItem.quicKey = path.trim()
        profileItem.mode = typeValue
        profileItem.serviceName = path.trim()
        profileItem.authority = requestHost.trim()
        profileItem.xhttpMode = typeValue
        profileItem.xhttpExtra = xhttpExtra.trim().nullIfBlank()
        profileItem.finalMask = finalMask.trim().nullIfBlank()
        if (network == NetworkType.XDRIVE.type) {
            profileItem.host = ""
            profileItem.xdriveService = xdriveService
            profileItem.xdriveSecrets = xdriveSecrets.trim().ifBlank { null }
            profileItem.xdriveExtra = xdriveExtra.trim().ifBlank { null }
        } else {
            profileItem.xdriveService = null
            profileItem.xdriveSecrets = null
            profileItem.xdriveExtra = null
        }
        profileItem.kcpMtu = kcpMtu.toIntOrNull()
        profileItem.kcpTti = kcpTti.toIntOrNull()
        if (network == NetworkType.WS.type || network == NetworkType.XHTTP.type) {
            val mode = browserDialerOptions.getOrElse(browserDialerIndex) { browserDialerOptions[0] }
            profileItem.browserDialerMode = if (mode != browserDialerOptions[0]) mode else null
        } else {
            profileItem.browserDialerMode = null
        }
    }

    private fun saveTls(config: ProfileItem) {
        if (!showFullTlsSection && !showHysteriaTlsSection) return

        val allowInsecure = allowInsecureOptions.getOrNull(allowInsecureIndex)
            ?.takeIf { it.isNotBlank() }?.toBoolean() ?: false
        val utlsValue = fingerprintOptions.getOrElse(fingerprintIndex) { fingerprintOptions[0] }
        val alpnValue = alpnOptions.getOrElse(alpnIndex) { alpnOptions[0] }

        config.security = streamSecurity
        config.insecure = allowInsecure
        config.sni = sni.trim()
        config.fingerPrint = utlsValue
        config.alpn = alpnValue
        config.publicKey = realityPublicKey
        config.shortId = shortId
        config.spiderX = spiderX
        config.mldsa65Verify = mldsa65Verify
        config.echConfigList = echConfigList
        config.verifyPeerCertByName = verifyPeerCertByName
        config.pinnedCA256 = pinnedCA256
    }
}
