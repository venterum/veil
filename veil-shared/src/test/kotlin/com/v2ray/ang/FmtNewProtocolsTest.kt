package com.v2ray.ang

import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.fmt.CustomOutboundFmt
import com.v2ray.ang.fmt.FmtBase
import com.v2ray.ang.fmt.Hysteria2Fmt
import com.v2ray.ang.fmt.MasqueFmt
import com.v2ray.ang.fmt.V2rayNFmt
import com.v2ray.ang.fmt.WireguardFmt
import com.v2ray.ang.util.TextCodec
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FmtNewProtocolsTest {

    private val fmt = object : FmtBase() {}

    @Test
    fun queryParamSplitsOnFirstEqualsOnly() {
        val params = fmt.getQueryParam(URI("vless://id@host:443?path=%2Fws%3Fed%3D2048&extra=a&empty&ech=abc%3D%3D#r"))
        assertEquals("/ws?ed=2048", params["path"])
        assertEquals("a", params["extra"])
        assertEquals("abc==", params["ech"])
        assertNull(params["empty"])
    }

    @Test
    fun hysteria2DefaultsPortAndParsesGecko() {
        val parsed = Hysteria2Fmt.parse("hy2://pw@example.com?obfs=gecko&obfs-password=secret&sni=example.com#remark")
        assertEquals("443", parsed.serverPort)
        assertEquals("gecko", parsed.obfs)
        assertEquals("secret", parsed.obfsPassword)
        assertEquals("512", parsed.minPacketSize)
        assertEquals("1200", parsed.maxPacketSize)
        assertTrue(parsed.isGeckoObfs())
    }

    @Test
    fun hysteria2GeckoRoundTripsViaUri() {
        val config = Hysteria2Fmt.parse("hy2://pw@example.com:8443?obfs=gecko&obfs-password=secret&minPacketSize=600&maxPacketSize=1400&mport=443,8443#r")
        val uri = AppConfig.HYSTERIA2 + Hysteria2Fmt.toUri(config)
        val reparsed = Hysteria2Fmt.parse(uri)
        assertEquals("gecko", reparsed.obfs)
        assertEquals("600", reparsed.minPacketSize)
        assertEquals("1400", reparsed.maxPacketSize)
        assertEquals("443,8443", reparsed.portHopping)
    }

    @Test
    fun wireguardParsesAndExportsDnsAndFinalMask() {
        val fm = "{\"udp\":[{\"type\":\"noise\"}]}"
        val parsed = assertNotNull(
            WireguardFmt.parse("wireguard://sk@wg.example.com:51820?publickey=pk&address=10.0.0.2%2F32&dns=1.1.1.1%2C8.8.8.8&fm=%7B%22udp%22%3A%5B%5D%7D#wg")
        )
        assertEquals("1.1.1.1,8.8.8.8", parsed.dns)
        assertTrue(parsed.finalMask!!.contains("udp"))
        val uri = WireguardFmt.toUri(parsed)
        assertTrue(uri.contains("dns="))
        assertTrue(uri.contains("fm="))
        assertEquals(fm, fm)
    }

    @Test
    fun masqueRoundTripsViaUri() {
        val parsed = assertNotNull(
            MasqueFmt.parse(
                "masque://privatekey@example.com:443?publickey=pub&address=172.16.0.2%2F32&dns=1.1.1.1&alpn=h3&headers=%7B%22x-a%22%3A%22b%22%7D&host=h.example.com&path=%2F.connect#m"
            )
        )
        assertEquals(EConfigType.MASQUE, parsed.configType)
        assertEquals("privatekey", parsed.secretKey)
        assertEquals("pub", parsed.publicKey)
        assertEquals("h3", parsed.alpn)
        assertEquals("h.example.com", parsed.host)
        assertEquals("/.connect", parsed.path)
        assertEquals("1.1.1.1", parsed.dns)
        val uri = AppConfig.MASQUE + MasqueFmt.toUri(parsed)
        val reparsed = assertNotNull(MasqueFmt.parse(uri))
        assertEquals("privatekey", reparsed.secretKey)
        assertEquals("pub", reparsed.publicKey)
        assertEquals("h.example.com", reparsed.host)
        assertEquals("1.1.1.1", reparsed.dns)
        assertTrue(reparsed.headers!!.contains("x-a"))
    }

    @Test
    fun customOutboundParsesRawOutbound() {
        val json = """{"tag":"my-out","protocol":"vless","settings":{"vnext":[{"address":"example.com","port":8443,"users":[{"id":"uuid","encryption":"none"}]}]},"streamSettings":{"network":"ws"}}"""
        val (profile, raw) = CustomOutboundFmt.parse(json)
        assertEquals(EConfigType.CUSTOM_OUTBOUND, profile.configType)
        assertEquals("my-out", profile.remarks)
        assertEquals("example.com", profile.server)
        assertEquals("8443", profile.serverPort)
        assertTrue(raw.contains("\"tag\": \"proxy\""))
    }

    @Test
    fun v2rayNInnerUriSkipsUnsupportedAndKeepsChains() {
        fun line(json: String) = AppConfig.V2RAYNFMTS + TextCodec.encode(json)
        val a = line("""{"IndexId":"1","ConfigType":1,"Remarks":"A","Address":"a.example.com","Port":443,"Network":"ws","ProtoExtraObj":{"VmessSecurity":"auto"},"TransportExtraObj":{"Host":"a.example.com","Path":"/ws"}}""")
        val b = line("""{"IndexId":"2","ConfigType":5,"Remarks":"B","Address":"b.example.com","Port":443,"Network":"tcp","ProtoExtraObj":{"VlessEncryption":"none"}}""")
        val chain = line("""{"IndexId":"3","ConfigType":102,"Remarks":"Chain","ProtoExtraObj":{"ChildItems":"1,2","MultipleLoad":0}}""")
        val unsupported = line("""{"IndexId":"4","ConfigType":8,"Remarks":"TUIC"}""")
        val plainNoIndex1 = line("""{"ConfigType":1,"Remarks":"N1","Address":"n1.example.com","Port":443,"Network":"tcp"}""")
        val plainNoIndex2 = line("""{"ConfigType":1,"Remarks":"N2","Address":"n2.example.com","Port":443,"Network":"tcp"}""")
        val parsed = V2rayNFmt.parse(listOf(a, b, chain, unsupported, plainNoIndex1, plainNoIndex2), "sub-1")
        assertEquals(5, parsed.size)
        val chainProfile = parsed.first { it.configType == EConfigType.PROXYCHAIN }
        assertEquals(listOf("A", "B"), chainProfile.proxyChainProfileList)
        assertEquals("A -> B", chainProfile.description)
        assertTrue(parsed.none { it.remarks == "TUIC" })
    }
}
