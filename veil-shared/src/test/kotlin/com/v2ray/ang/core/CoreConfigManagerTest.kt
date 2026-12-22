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
        private val rulesets: List<RulesetItem>? = null,
        private val processRouting: Boolean = false,
    ) : CoreEnvironment {
        override fun settingsBool(key: String, default: Boolean): Boolean = bools[key] ?: default
        override fun settingsString(key: String, default: String?): String? = strings[key] ?: default
        override fun serverConfig(guid: String): ProfileItem? = servers[guid]
        override fun serverConfigRaw(guid: String): String? = rawConfigs[guid]
        override fun allServerGuids(): List<String> = servers.keys.toList()
        override fun subscription(id: String): SubscriptionItem? = null
        override fun routingRulesets(): List<RulesetItem>? = rulesets
        override fun readAsset(name: String): String? =
            File(assets, name).takeIf { it.exists() }?.readText()

        override fun packageNamesToUids(packages: List<String>): List<String> = emptyList()
        override val isXray: Boolean = true
        override fun socksPort(): Int = 10808
        override fun httpPort(): Int = 10808
        override fun canUseProcessRouting(): Boolean = processRouting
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
    fun speedDisabledKeepsPolicyLevels() {
        val env = FakeEnvironment(
            servers = mapOf("s1" to vmessProfile()),
            bools = mapOf(AppConfig.PREF_SPEED_ENABLED to false),
            assets = assetsDir,
        )
        val result = CoreConfigManager(env).getV2rayConfig("s1")
        assertTrue(result.status, result.errorMessage)
        val policy = JsonParser.parseString(result.content).asJsonObject
            .getAsJsonObject("policy")
        assertTrue(policy.has("levels"))
        assertTrue(policy.get("system") == null || policy.get("system").isJsonNull)
    }

    @Test
    fun processScopedRuleIsSkippedWhenProcessRoutingUnavailable() {
        val rule = RulesetItem(
            id = "r1",
            remarks = "app",
            domain = listOf("example.org"),
            process = listOf("com.example.app"),
            outboundTag = "proxy",
        )
        val env = FakeEnvironment(
            servers = mapOf("s1" to vmessProfile()),
            assets = assetsDir,
            rulesets = listOf(rule),
        )
        val result = CoreConfigManager(env).getV2rayConfig("s1")
        assertTrue(result.status, result.errorMessage)
        val rules = JsonParser.parseString(result.content).asJsonObject
            .getAsJsonObject("routing").getAsJsonArray("rules")
        val hasProcessRule = rules.any { elem ->
            val obj = elem.asJsonObject
            obj.getAsJsonArray("domain")?.any { it.asString == "example.org" } == true
        }
        assertTrue(!hasProcessRule)
    }

    @Test
    fun xdriveMuxIsKeptInSpeedtestConfig() {
        val profile = ProfileItem.create(EConfigType.VLESS).apply {
            server = "example.com"
            serverPort = "443"
            password = "uuid"
            network = "xdrive"
            xdriveService = "google-drive"
            xdriveSecrets = "a,b,c"
        }
        val env = FakeEnvironment(servers = mapOf("s1" to profile), assets = assetsDir)
        val result = CoreConfigManager(env).getV2rayConfig4Speedtest("s1")
        assertTrue(result.status, result.errorMessage)
        val outbounds = JsonParser.parseString(result.content).asJsonObject
            .getAsJsonArray("outbounds").map { it.asJsonObject }
        val xdrive = outbounds.first { it.get("protocol").asString == "vless" }
        assertTrue(xdrive.getAsJsonObject("mux").get("enabled").asBoolean)
        val stream = xdrive.getAsJsonObject("streamSettings")
        assertEquals("xdrive", stream.get("network").asString)
        assertTrue(stream.getAsJsonObject("xdriveSettings").has("secrets"))
    }

    @Test
    fun customOutboundProfileUsesRawOutboundJson() {
        val profile = ProfileItem.create(EConfigType.CUSTOM_OUTBOUND).apply {
            remarks = "raw"
            server = "example.com"
            serverPort = "443"
        }
        val raw = """{"tag":"proxy","protocol":"freedom","settings":{"domainStrategy":"UseIP"}}"""
        val env = FakeEnvironment(
            servers = mapOf("c1" to profile),
            rawConfigs = mapOf("c1" to raw),
            assets = assetsDir,
        )
        val result = CoreConfigManager(env).getV2rayConfig("c1")
        assertTrue(result.status, result.errorMessage)
        val outbounds = JsonParser.parseString(result.content).asJsonObject
            .getAsJsonArray("outbounds").map { it.asJsonObject }
        val proxy = outbounds.first { it.get("tag").asString == "proxy" }
        assertEquals("freedom", proxy.get("protocol").asString)
    }

    @Test
    fun dnsSettingsAreApplied() {
        val env = FakeEnvironment(
            servers = mapOf("s1" to vmessProfile()),
            bools = mapOf(
                AppConfig.PREF_DNS_SERVE_STALE to true,
                AppConfig.PREF_DNS_PARALLEL_QUERY to true,
            ),
            assets = assetsDir,
        )
        val result = CoreConfigManager(env).getV2rayConfig("s1")
        assertTrue(result.status, result.errorMessage)
        val dns = JsonParser.parseString(result.content).asJsonObject.getAsJsonObject("dns")
        assertTrue(dns.get("serveStale").asBoolean)
        assertTrue(dns.get("enableParallelQuery").asBoolean)
    }

    @Test
    fun policyGroupEmitsFallbackTagAndObservatory() {
        val memberA = vmessProfile().apply { remarks = "A" }
        val memberB = vmessProfile().apply { remarks = "B"; server = "b.example.com" }
        val group = ProfileItem.create(EConfigType.POLICYGROUP).apply {
            remarks = "group"
            policyGroupType = "2"
            policyGroupTestOutbounds = true
        }
        val env = FakeEnvironment(
            servers = mapOf("p" to group, "a" to memberA, "b" to memberB),
            assets = assetsDir,
        )
        val result = CoreConfigManager(env).getV2rayConfig("p")
        assertTrue(result.status, result.errorMessage)
        val json = JsonParser.parseString(result.content).asJsonObject
        val balancer = json.getAsJsonObject("routing").getAsJsonArray("balancers")[0].asJsonObject
        assertTrue(!balancer.get("fallbackTag").asString.isNullOrBlank())
        assertTrue(json.has("observatory"))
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
