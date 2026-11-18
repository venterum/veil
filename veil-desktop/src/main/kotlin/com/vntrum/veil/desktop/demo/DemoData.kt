package com.vntrum.veil.desktop.demo

/** Static data mirroring docs/mockups until profiles land in the desktop store. */
data class DemoServer(
    val code: String,
    val name: String,
    val protocol: String,
    val latencyMs: Int?,
    val live: Boolean = false,
)

val demoServers = listOf(
    DemoServer("AT", "AT / direct / awg", "AmneziaWG / obfuscated", 1098),
    DemoServer("DE", "DE / direct / hy2", "HYSTERIA2 / tls", 191, live = true),
    DemoServer("AT", "AT / direct / hy2", "HYSTERIA2 / tls", 1146),
    DemoServer("DE", "DE / direct / vless", "VLESS / xhttp / reality", 1638),
    DemoServer("AT", "AT / relay / hy2", "HYSTERIA2 / tls", 204),
    DemoServer("RU", "RU / olcRTC", "olcRTC / jitsi / datachannel", null),
    DemoServer("DE", "DE / olcRTC", "olcRTC / jitsi / datachannel", null),
)

data class DemoConnection(
    val ip: String = "203.0.113.42",
    val city: String = "Frankfurt, DE",
    val provider: String = "ExampleNet · AS64500",
    val mode: String = "Hybrid · TUN on",
    val dns: String = "Through tunnel",
)

data class DemoRates(val down: String = "777.0 B/s", val up: String = "813.0 B/s", val uptime: String = "1:43:34")
