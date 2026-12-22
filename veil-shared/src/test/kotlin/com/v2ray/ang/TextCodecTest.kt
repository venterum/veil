package com.v2ray.ang

import com.v2ray.ang.util.JsonUtil
import com.v2ray.ang.util.TextCodec
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TextCodecTest {

    @Test
    fun base64RoundTripWithAndWithoutPadding() {
        val text = "vmess://тест"
        val encoded = TextCodec.encode(text)
        assertEquals(text, TextCodec.decode(encoded))
        assertEquals(text, TextCodec.decode(encoded.trimEnd('=')))
    }

    @Test
    fun decodesUrlSafeWithoutPadding() {
        val bytes = byteArrayOf(0xfb.toByte(), 0xff.toByte(), 0x01)
        val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        assertEquals(String(bytes), TextCodec.tryDecodeBase64(encoded))
    }

    @Test
    fun uriComponentKeepsLiteralPlus() {
        assertEquals("a+b c", TextCodec.decodeURIComponent("a%2Bb%20c"))
        assertEquals("a%2Bb%20c", TextCodec.encodeURIComponent("a+b c"))
    }

    @Test
    fun jsonPrettyKeepsFractionsAndWholeNumbers() {
        val json = JsonUtil.toJsonPretty(mapOf("fraction" to 0.4, "whole" to 2.0))!!
        assertTrue(json.contains("0.4"))
        assertTrue(json.contains(": 2"))
    }

    @Test
    fun idnAndIpFormatting() {
        assertEquals("1.1.1.1", TextCodec.toIdnDomain("1.1.1.1"))
        assertTrue(TextCodec.toIdnDomain("пример.рф").startsWith("xn--"))
        assertEquals("[::1]", TextCodec.getIpv6Address("::1"))
        assertEquals("[::1]", TextCodec.getIpv6Address("[::1]"))
        assertTrue(TextCodec.isPureIpAddress("2001:db8::1"))
    }
}
