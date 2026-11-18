package com.v2ray.ang.extension

import com.v2ray.ang.enums.EConfigType

/** Custom, PolicyGroup and ProxyChain are resolved into multiple profiles. */
fun EConfigType.isComplexType(): Boolean {
    return this == EConfigType.CUSTOM || this == EConfigType.POLICYGROUP || this == EConfigType.PROXYCHAIN
}
