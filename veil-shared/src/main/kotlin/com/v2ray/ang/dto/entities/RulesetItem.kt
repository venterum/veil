package com.v2ray.ang.dto.entities

data class RulesetItem(
    var id: String = "",
    var remarks: String? = "",
    var ip: List<String>? = null,
    var domain: List<String>? = null,
    var process: List<String>? = null,
    var outboundTag: String = "",
    var port: String? = null,
    var network: String? = null,
    var protocol: List<String>? = null,
    var enabled: Boolean = true,
    var locked: Boolean? = false,
) {
    // Shared DNS and VPN routes cannot retain an app-specific match.
    val appliesToAllApps: Boolean get() = enabled && process.isNullOrEmpty()
}

/** Keep the first occurrence: locked rules precede imported rules when the lists are combined. */
fun List<RulesetItem>.ensureUniqueIds(): Boolean {
    val seen = mutableSetOf<String>()
    var changed = false
    for (rule in this) {
        if (rule.id.isNullOrBlank() || !seen.add(rule.id)) {
            rule.id = java.util.UUID.randomUUID().toString()
            seen.add(rule.id)
            changed = true
        }
    }
    return changed
}