package com.v2ray.ang.fmt

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import java.util.Base64

/**
 * OpenFlux share-URI codec. The payload is a URL-safe base64 JSON object:
 * `openflux://<base64>`. Kept opaque for forward compatibility.
 */
object OpenFluxFmt {

    fun parse(text: String): ProfileItem? {
        val uri = text.trim()
        if (!uri.startsWith(AppConfig.OPENFLUX)) return null

        val json = try {
            String(Base64.getUrlDecoder().decode(uri.removePrefix(AppConfig.OPENFLUX)))
        } catch (_: Exception) {
            return null
        }
        val obj = try {
            JsonParser.parseString(json).asJsonObject
        } catch (_: Exception) {
            return null
        }

        fun optString(key: String): String? =
            obj.get(key)?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }

        val config = ProfileItem.create(EConfigType.OPENFLUX)
        config.openfluxTransport = optString("transport") ?: "yandex"
        config.openfluxUrl = optString("url")
        config.openfluxMaxToken = optString("token")
        config.openfluxMaxUid = optString("uid")
        config.openfluxKey = optString("key")
        config.serverPort = optString("socks") ?: AppConfig.PORT_OPENFLUX_SOCKS
        config.remarks = optString("remarks") ?: "OpenFlux"

        return config
    }

    fun toUri(config: ProfileItem): String {
        val obj = JsonObject()
        obj.addProperty("transport", config.openfluxTransport ?: "yandex")
        config.openfluxUrl?.takeIf { it.isNotBlank() }?.let { obj.addProperty("url", it) }
        config.openfluxMaxToken?.takeIf { it.isNotBlank() }?.let { obj.addProperty("token", it) }
        config.openfluxMaxUid?.takeIf { it.isNotBlank() }?.let { obj.addProperty("uid", it) }
        config.openfluxKey?.takeIf { it.isNotBlank() }?.let { obj.addProperty("key", it) }
        config.serverPort?.takeIf { it.isNotBlank() }?.let { obj.addProperty("socks", it) }
        config.remarks.takeIf { it.isNotBlank() }?.let { obj.addProperty("remarks", it) }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(obj.toString().toByteArray())
    }
}
