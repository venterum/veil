package com.v2ray.ang.util

import com.v2ray.ang.AppConfig
import java.net.IDN
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Base64

/**
 * Platform-neutral replacements for the Android-only helpers in Utils. The
 * Android Utils delegates here, so app behaviour and desktop behaviour cannot
 * drift apart.
 */
object TextCodec {

    private val IPV4_REGEX =
        Regex("^([01]?[0-9]?[0-9]|2[0-4][0-9]|25[0-5])\\.([01]?[0-9]?[0-9]|2[0-4][0-9]|25[0-5])\\.([01]?[0-9]?[0-9]|2[0-4][0-9]|25[0-5])\\.([01]?[0-9]?[0-9]|2[0-4][0-9]|25[0-5])$")
    private val IPV6_REGEX = Regex("^((?:[0-9A-Fa-f]{1,4}))?((?::[0-9A-Fa-f]{1,4}))*::((?:[0-9A-Fa-f]{1,4}))?((?::[0-9A-Fa-f]{1,4}))*|((?:[0-9A-Fa-f]{1,4}))((?::[0-9A-Fa-f]{1,4})){7}$")
    private val DOMAIN_REGEX =
        Regex("^(?=.{1,253}$)(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+[A-Za-z]{2,63}\\.?$")

    fun parseInt(str: String?, default: Int = 0): Int = str?.toIntOrNull() ?: default

    fun decode(text: String?): String {
        return tryDecodeBase64(text) ?: text?.trimEnd('=')?.let { tryDecodeBase64(it) }.orEmpty()
    }

    fun tryDecodeBase64(text: String?): String? {
        if (text.isNullOrEmpty()) return null

        // Android's Base64 ignores whitespace, java.util.Base64 does not.
        val compact = text.filterNot { it.isWhitespace() }
        try {
            return Base64.getDecoder().decode(compact).toString(Charsets.UTF_8)
        } catch (e: Exception) {
            SharedLog.e(AppConfig.TAG, "Failed to decode standard base64", e)
        }
        try {
            return Base64.getUrlDecoder().decode(compact).toString(Charsets.UTF_8)
        } catch (e: Exception) {
            SharedLog.e(AppConfig.TAG, "Failed to decode URL-safe base64", e)
        }
        return null
    }

    fun encode(text: String, removePadding: Boolean = false): String {
        return try {
            val encoded = Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
            if (removePadding) encoded.trimEnd('=') else encoded
        } catch (e: Exception) {
            SharedLog.e(AppConfig.TAG, "Failed to encode text to base64", e)
            ""
        }
    }

    fun decodeURIComponent(url: String): String {
        return try {
            // '+' is a literal plus in encodeURIComponent, not a space.
            URLDecoder.decode(url.replace("+", "%2B"), Charsets.UTF_8.toString())
        } catch (e: Exception) {
            SharedLog.e(AppConfig.TAG, "Failed to decode encodeURIComponent", e)
            url
        }
    }

    fun encodeURIComponent(url: String): String {
        return try {
            URLEncoder.encode(url, Charsets.UTF_8.toString()).replace("+", "%20")
        } catch (e: Exception) {
            SharedLog.e(AppConfig.TAG, "Failed to encode encodeURIComponent", e)
            url
        }
    }

    fun isPureIpAddress(value: String): Boolean = isIpv4Address(value) || isIpv6Address(value)

    fun isIpv4Address(value: String): Boolean = IPV4_REGEX.matches(value)

    fun isIpv6Address(value: String): Boolean {
        var addr = value
        if (addr.startsWith("[") && addr.endsWith("]")) {
            addr = addr.drop(1).dropLast(1)
        }
        return IPV6_REGEX.matches(addr)
    }

    fun getIpv6Address(address: String?): String {
        if (address.isNullOrEmpty()) return ""

        return if (isIpv6Address(address) && !address.contains('[') && !address.contains(']')) {
            "[$address]"
        } else {
            address
        }
    }

    fun fixIllegalUrl(str: String): String {
        return str.replace(" ", "%20")
            .replace("|", "%7C")
    }

    fun toIdnDomain(domain: String): String {
        if (isPureIpAddress(domain)) return domain
        if (domain.all { it.code < 128 }) return domain
        return IDN.toASCII(domain, IDN.ALLOW_UNASSIGNED)
    }

    /**
     * Pure replacement for Utils.isDomainName, which relied on android.util.Patterns.
     * Accepts dotted hostnames only, never IP literals.
     */
    fun isDomainName(input: String?): Boolean {
        if (input.isNullOrEmpty()) return false
        return !isPureIpAddress(input) && DOMAIN_REGEX.matches(input)
    }

    /** CoreDNS forms accepted in the DNS preference: DoH/DoT/DoQ URLs or localhost. */
    fun isCoreDNSAddress(s: String): Boolean =
        s.startsWith("https") || s.startsWith("tcp") || s.startsWith("quic") || s == "localhost"

    /** Pure replacement for Utils.isValidUrl: IP literal, dotted hostname or scheme://host. */
    fun isValidUrl(value: String?): Boolean {
        if (value.isNullOrEmpty()) return false
        if (isPureIpAddress(value) || isDomainName(value)) return true
        return try {
            val uri = URI(value)
            !uri.scheme.isNullOrEmpty() && !uri.host.isNullOrEmpty()
        } catch (_: Exception) {
            false
        }
    }
}
