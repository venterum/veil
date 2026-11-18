package com.v2ray.ang.core

import com.google.gson.JsonParser
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.RulesetItem
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.enums.EConfigType
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CoreConfigManagerTest {

    private val assetsDir = File("../veil/app/src/main/assets")

    private class FakeEnvironment(
        private val servers: Map<String, ProfileItem> = emptyMap(),
        private val rawConfigs: Map<String, String> = emptyMap(),
        private val bools: Map<String, Boolean> = emptyMap(),
        private val strings: Map<String, String> = emptyMap(),
        private val assets: File,
    ) : CoreEnvironment {
        override fun settingsBool(key: String, default: Boolean): Boolean = bools[key] ?: default
        override fun settingsString(key: String, default: String?): String? = strings[key] ?: default
        override fun serverConfig(guid: String): ProfileItem? = servers[guid]
        override fun serverConfigRaw(guid: String): String? = rawConfigs[guid]
        override fun allServerGuids(): List<String> = servers.keys.toList()
        override fun subscription(id: String): SubscriptionItem? = null
        override fun routingRulesets(): List<RulesetItem>? = null
        override fun readAsset(name: String): String? =
            File(assets, name).takeIf { it.exists() }?.readText()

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
        network = "tcp"
        remarks = "test"
    }

    @Test
    fun buildsConfigForVmessProfile() {
        val env = FakeEnvironment(servers = mapOf("s1" to vmessProfile()), assets = assetsDir)
        val result = CoreConfigManager(env).getV2rayConfig("s1")

        assertTrue(result.status, result.errorMessage)
        val json = JsonParser.parseString(result.content).asJsonObject
        val inbounds = json.getAsJsonArray("inbounds").map { it.asJsonObject }
        val outbounds = json.getAsJsonArray("outbounds").map { it.asJsonObject }

        assertTrue(inbounds.any { it.get("protocol")?.asString == "socks" })
        val proxy = outbounds.first { it.get("protocol")?.asString == "vmess" }
        assertEquals("proxy", proxy.get("tag").asString)
        assertEquals("example.com", proxy.getAsJsonObject("settings")
            .getAsJsonArray("vnext")[0].asJsonObject.get("address").asString)
    }

    @Test
    fun customProfileKeepsRawJson() {
        val raw = """{"inbounds":[],"outbounds":[{"tag":"proxy","protocol":"freedom"}]}"""
        val custom = ProfileItem.create(EConfigType.CUSTOM)
        val env = FakeEnvironment(
            servers = mapOf("c1" to custom),
            rawConfigs = mapOf("c1" to raw),
            assets = assetsDir,
        )
        val result = CoreConfigManager(env).getV2rayConfig("c1")

        assertTrue(result.status, result.errorMessage)
        assertEquals(raw, result.content)
    }

    @Test
    fun hevDisabledSwitchesToTunTemplate() {
        val env = FakeEnvironment(
            servers = mapOf("s1" to vmessProfile()),
            bools = mapOf(AppConfig.PREF_USE_HEV_TUNNEL to false),
            assets = assetsDir,
        )
        val result = CoreConfigManager(env).getV2rayConfig("s1")

        assertTrue(result.status, result.errorMessage)
        val inbounds = JsonParser.parseString(result.content).asJsonObject.getAsJsonArray("inbounds")
        assertTrue(inbounds.any { it.asJsonObject.get("protocol")?.asString == "tun" })
    }
}
