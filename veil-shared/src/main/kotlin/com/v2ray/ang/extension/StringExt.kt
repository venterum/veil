package com.v2ray.ang.extension

import java.net.URI

/** Host without the IPv6 brackets, empty when the URI has no host. */
val URI.idnHost: String
    get() = host?.replace("[", "")?.replace("]", "").orEmpty()

fun String?.removeWhiteSpace(): String? = this?.replace(" ", "")

fun String?.nullIfBlank(): String? = this?.takeIf { it.isNotBlank() }

fun CharSequence?.isNotNullEmpty(): Boolean = !this.isNullOrBlank()
