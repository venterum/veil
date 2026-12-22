package com.v2ray.ang.dto

import com.v2ray.ang.dto.entities.ProfileEntry
import com.v2ray.ang.enums.CoreResolvedType

data class CoreConfigContext(
    val guid: String,
    val isCustom: Boolean = false,
    val routingRegion: String? = null,
    val resolvedOutbounds: List<ResolvedOutbound> = emptyList(),
    val routingDomainRules: List<RoutingDomainRule> = emptyList(),
) {
    data class ResolvedOutbound(
        val tag: String,
        val entry: ProfileEntry,
        val resolvedEntries: List<ProfileEntry>,
        val resolvedType: CoreResolvedType,
    ) {
        val profile get() = entry.profile
        val resolvedProfiles get() = resolvedEntries.map { it.profile }
    }

    data class RoutingDomainRule(
        val domain: List<String>,
        val outboundTag: String,
    )
}
