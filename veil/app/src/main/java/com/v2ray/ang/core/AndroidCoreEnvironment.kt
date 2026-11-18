package com.v2ray.ang.core

import com.v2ray.ang.AngApplication
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.RulesetItem
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.util.PackageUidResolver
import com.v2ray.ang.util.Utils

/**
 * Android implementation of the shared config-generation seam.
 * Config generation is stateless apart from the template cache, so one
 * manager instance is reused for the whole process.
 */
object AndroidCoreEnvironment : CoreEnvironment {

    val configManager: CoreConfigManager by lazy { CoreConfigManager(this) }

    override fun settingsBool(key: String, default: Boolean): Boolean {
        return MmkvManager.decodeSettingsBool(key, default)
    }

    override fun settingsString(key: String, default: String?): String? {
        return MmkvManager.decodeSettingsString(key, default)
    }

    override fun serverConfig(guid: String): ProfileItem? {
        return MmkvManager.decodeServerConfig(guid)
    }

    override fun serverConfigRaw(guid: String): String? {
        return MmkvManager.decodeServerRaw(guid)
    }

    override fun allServerGuids(): List<String> {
        return MmkvManager.decodeAllServerList()
    }

    override fun subscription(id: String): SubscriptionItem? {
        return MmkvManager.decodeSubscription(id)
    }

    override fun routingRulesets(): List<RulesetItem>? {
        return MmkvManager.decodeRoutingRulesets()
    }

    override fun readAsset(name: String): String? {
        // readTextFromAssets returns "" when the asset is missing.
        return Utils.readTextFromAssets(AngApplication.application, name).takeIf { it.isNotEmpty() }
    }

    override fun packageNamesToUids(packages: List<String>): List<String> {
        return PackageUidResolver.packageNamesToUids(AngApplication.application, packages)
    }

    override val isXray: Boolean
        get() = Utils.isXray()

    override fun socksPort(): Int = SettingsManager.getSocksPort()

    override fun httpPort(): Int = SettingsManager.getHttpPort()

    override fun canUseProcessRouting(): Boolean = SettingsManager.canUseProcessRouting()
}
