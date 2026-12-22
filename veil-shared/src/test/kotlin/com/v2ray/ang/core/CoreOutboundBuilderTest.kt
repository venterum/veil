package com.v2ray.ang.core

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.RulesetItem
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.enums.NetworkType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CoreOutboundBuilderTest {

    private class FakeEnvironment(
        private val bools: Map<String, Boolean> = emptyMap(),
        private val strings: Map<String, String> = emptyMap(),
    ) : CoreEnvironment {
        override fun settingsBool(key: String, default: Boolean): Boolean = bools[key] ?: default
        override fun settingsString(key: String, default: String?): String? = strings[key] ?: default
        override fun serverConfig(guid: String): ProfileItem? = null
        override fun serverConfigRaw(guid: String): String? = null
        override fun allServerGuids(): List<String> = emptyList()
        override fun subscription(id: String): SubscriptionItem? = null
        override fun routingRulesets(): List<RulesetItem>? = null
        override fun readAsset(name: String): String? = null
        override fun packageNamesToUids(packages: List<String>): List<String> = emptyList()
        override val isXray: Boolean = true
        override fun socksPort(): Int = 10808
        override fun httpPort(): Int = 10808
        override fun canUseProcessRouting(): Boolean = false
    }

    private fun vmessProfile() = ProfileItem.create(EConfigType.VMESS).apply {
        server = "example.com"
        serverPort = "443"
        password = "3b0f5a1e-0000-4000-8000-000000000000"
        method = "auto"
        network = "ws"
        host = "example.com"
        path = "/ws"
    }

    @Test
    fun vmessOutboundUsesProfileAddressAndDisablesMuxByDefault() {
        val outbound = assertNotNull(CoreOutboundBuilder(FakeEnvironment()).convert(vmessProfile()))

        assertEquals("vmess", outbound.protocol)
        assertEquals("example.com", outbound.settings?.vnext?.first()?.address)
        assertEquals(443, outbound.settings?.vnext?.first()?.port)
        assertEquals("3b0f5a1e-0000-4000-8000-000000000000", outbound.settings?.vnext?.first()?.users?.first()?.id)
        assertFalse(outbound.mux?.enabled == true)
    }

    @Test
    fun muxSettingsComeFromEnvironment() {
        val env = FakeEnvironment(
            bools = mapOf(AppConfig.PREF_MUX_ENABLED to true),
            strings = mapOf(AppConfig.PREF_MUX_CONCURRENCY to "4"),
        )
        val outbound = assertNotNull(CoreOutboundBuilder(env).convert(vmessProfile()))

        assertTrue(outbound.mux?.enabled == true)
        assertEquals(4, outbound.mux?.concurrency)
        assertEquals(16, outbound.mux?.xudpConcurrency)
        assertEquals("reject", outbound.mux?.xudpProxyUDP443)
    }

    @Test
    fun hysteria2IgnoresMuxAndKeepsProtocolShape() {
        val profile = ProfileItem.create(EConfigType.HYSTERIA2).apply {
            server = "hy.example.com"
            serverPort = "443"
            password = "secret"
            security = AppConfig.TLS
            sni = "hy.example.com"
        }
        val env = FakeEnvironment(bools = mapOf(AppConfig.PREF_MUX_ENABLED to true))
        val outbound = assertNotNull(CoreOutboundBuilder(env).convert(profile))

        assertEquals("hysteria", outbound.protocol)
        assertEquals(2, outbound.settings?.version)
        assertEquals("hy.example.com", outbound.settings?.address)
        assertFalse(outbound.mux?.enabled == true)
        assertEquals(listOf("h3"), outbound.streamSettings?.tlsSettings?.alpn)
    }

    @Test
    fun resolvesDomainWhenConfigured() {
        val env = FakeEnvironment(strings = mapOf(AppConfig.PREF_OUTBOUND_DOMAIN_RESOLVE_METHOD to "2"))
        val outbound = assertNotNull(CoreOutboundBuilder(env).convert(vmessProfile().apply { server = "localhost" }))

        assertEquals("127.0.0.1", outbound.settings?.vnext?.first()?.address)
    }

    @Test
    fun hysteria2GeckoAndUdpHopUseFinalMask() {
        val profile = ProfileItem.create(EConfigType.HYSTERIA2).apply {
            server = "hy.example.com"
            serverPort = "443"
            password = "secret"
            security = AppConfig.TLS
            obfs = "gecko"
            obfsPassword = "pw"
            portHopping = "443,8443"
        }
        val env = FakeEnvironment(strings = mapOf(AppConfig.PREF_HYSTERIA_PORT_HOPPING_INTERVAL to "45"))
        val outbound = assertNotNull(CoreOutboundBuilder(env).convert(profile))
        val mask = outbound.streamSettings?.finalmask as com.v2ray.ang.dto.V2rayConfig.OutboundBean.StreamSettingsBean.FinalMaskBean
        val udp = mask.udp.orEmpty()
        assertEquals(2, udp.size)
        assertEquals("salamander", udp[0].type)
        assertEquals("pw", udp[0].settings?.password)
        assertEquals("512-1200", udp[0].settings?.packetSize)
        assertEquals("udphop", udp[1].type)
        assertEquals("intervallocal,intervalremote", udp[1].settings?.mode)
        assertEquals("45", udp[1].settings?.interval)
        assertEquals("443,8443", udp[1].settings?.remotePorts)
    }

    @Test
    fun hysteria2ObfsNoneSkipsSalamander() {
        val profile = ProfileItem.create(EConfigType.HYSTERIA2).apply {
            server = "hy.example.com"
            serverPort = "443"
            password = "secret"
            security = AppConfig.TLS
            obfs = "none"
            obfsPassword = "pw"
        }
        val outbound = assertNotNull(CoreOutboundBuilder(FakeEnvironment()).convert(profile))
        val mask = outbound.streamSettings?.finalmask as com.v2ray.ang.dto.V2rayConfig.OutboundBean.StreamSettingsBean.FinalMaskBean
        assertTrue(mask.udp.isNullOrEmpty())
    }

    @Test
    fun wireguardEmitsRemoteDnsAndFinalMask() {
        val profile = ProfileItem.create(EConfigType.WIREGUARD).apply {
            server = "wg.example.com"
            serverPort = "51820"
            secretKey = "sk"
            publicKey = "pk"
            localAddress = "10.0.0.2/32"
            dns = "1.1.1.1,2606:4700:4700::1111"
            finalMask = """{"udp":[{"type":"noise"}]}"""
        }
        val outbound = assertNotNull(CoreOutboundBuilder(FakeEnvironment()).convert(profile))
        assertEquals(listOf("1.1.1.1"), outbound.settings?.remoteDNS)
        assertEquals(null, outbound.streamSettings?.network)
        assertNotNull(outbound.streamSettings?.finalmask)
    }

    @Test
    fun wireguardBlankDnsSplitsDefaultAddresses() {
        val profile = ProfileItem.create(EConfigType.WIREGUARD).apply {
            server = "wg.example.com"
            serverPort = "51820"
            secretKey = "sk"
            publicKey = "pk"
            localAddress = "10.0.0.2/32"
        }
        val outbound = assertNotNull(CoreOutboundBuilder(FakeEnvironment()).convert(profile))
        assertEquals(listOf("1.1.1.1", "1.0.0.1"), outbound.settings?.remoteDNS)
    }

    @Test
    fun xdriveVlessForcesMuxDropsFlowAndBuildsSettings() {
        val profile = ProfileItem.create(EConfigType.VLESS).apply {
            server = "example.com"
            serverPort = "443"
            password = "uuid"
            network = NetworkType.XDRIVE.type
            flow = "xtls-rprx-vision"
            xdriveService = "google-drive"
            xdriveSecrets = "cid,secret,token"
            path = "/folder"
        }
        val env = FakeEnvironment(bools = mapOf(AppConfig.PREF_MUX_ENABLED to false))
        val outbound = assertNotNull(CoreOutboundBuilder(env).convert(profile))
        assertEquals("xdrive", outbound.streamSettings?.network)
        assertTrue(outbound.mux?.enabled == true)
        assertNull(outbound.settings?.vnext?.first()?.users?.first()?.flow)
        val xd = assertNotNull(outbound.streamSettings?.xdriveSettings)
        assertEquals("google-drive", xd.service)
        assertEquals("/folder", xd.remoteFolder)
        assertEquals(listOf("cid", "secret", "token"), xd.secrets)
    }

    @Test
    fun masqueBuildsWarpAndTlsSettings() {
        val profile = ProfileItem.create(EConfigType.MASQUE).apply {
            server = "example.com"
            serverPort = "443"
            secretKey = "private"
            publicKey = "public"
            host = "h.example.com"
            path = "/.connect"
            dns = "1.1.1.1"
            headers = """{"x-a":"b"}"""
        }
        val outbound = assertNotNull(CoreOutboundBuilder(FakeEnvironment()).convert(profile))
        assertEquals("masque", outbound.protocol)
        assertEquals("masque", outbound.streamSettings?.network)
        assertEquals("tls", outbound.streamSettings?.security)
        assertEquals("example.com", outbound.settings?.address)
        assertEquals(443, outbound.settings?.port)
        assertEquals(listOf("1.1.1.1"), outbound.settings?.remoteDNS)
        val ms = assertNotNull(outbound.streamSettings?.masqueSettings)
        assertEquals("h.example.com", ms.host)
        assertEquals("/.connect", ms.path)
        assertEquals("private", ms.warp?.privateKey)
        assertEquals("public", ms.warp?.publicKey)
        assertEquals(mapOf("x-a" to "b"), ms.headers)
        assertEquals(listOf("h3"), outbound.streamSettings?.tlsSettings?.alpn)
    }

    @Test
    fun wireguardDropsIpv6AddressesUnlessEnabled() {
        val profile = ProfileItem.create(EConfigType.WIREGUARD).apply {
            server = "wg.example.com"
            serverPort = "51820"
            secretKey = "sk"
            publicKey = "pk"
            localAddress = "10.0.0.2/32,fd00::2/128"
        }

        val v4 = assertNotNull(CoreOutboundBuilder(FakeEnvironment()).convert(profile))
        assertEquals(listOf("10.0.0.2/32"), v4.settings?.address)

        val both = assertNotNull(
            CoreOutboundBuilder(FakeEnvironment(bools = mapOf(AppConfig.PREF_IPV6_ENABLED to true))).convert(profile)
        )
        assertEquals(listOf("10.0.0.2/32", "fd00::2/128"), both.settings?.address)
    }
}
