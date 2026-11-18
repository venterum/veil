package com.vntrum.veil.desktop

import com.google.gson.Gson
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.SocketChannel
import java.nio.file.Files
import java.nio.file.Path

data class CtlRequest(val cmd: String, val config: String? = null)

// Gson fills these reflectively; `var` avoids the JDK 27 final-field warning.
data class CtlStatus(
    var running: Boolean = false,
    var uptime: Long = 0,
    var config: String = "",
    var tun: Boolean = false,
    var xray: String = "",
)

data class CtlResponse(
    var ok: Boolean = false,
    var error: String = "",
    var version: String = "",
    var status: CtlStatus? = null,
)

/** Mirrors veil-daemon/internal/ctl: one JSON line in, one JSON line out. */
object DaemonClient {
    private val gson = Gson()

    fun defaultSocketPath(): String {
        System.getenv("VEIL_SOCKET")?.takeIf { it.isNotBlank() }?.let { return it }
        val system = Path.of("/run/veil/veil.sock")
        if (Files.exists(system)) return system.toString()
        val xdg = System.getenv("XDG_RUNTIME_DIR")
        if (!xdg.isNullOrBlank()) return Path.of(xdg, "veil-daemon.sock").toString()
        val user = System.getProperty("user.name") ?: "user"
        return Path.of(System.getProperty("java.io.tmpdir"), "veil-daemon-$user.sock").toString()
    }

    fun request(socket: String, cmd: String, config: String? = null): CtlResponse {
        val payload = gson.toJson(CtlRequest(cmd, config)) + "\n"
        SocketChannel.open(StandardProtocolFamily.UNIX).use { channel ->
            channel.connect(UnixDomainSocketAddress.of(socket))
            val out = ByteBuffer.wrap(payload.toByteArray())
            while (out.hasRemaining()) {
                channel.write(out)
            }
            return gson.fromJson(readLine(channel), CtlResponse::class.java)
        }
    }

    private fun readLine(channel: SocketChannel): String {
        val sb = StringBuilder()
        val buffer = ByteBuffer.allocate(1024)
        while (true) {
            buffer.clear()
            val read = channel.read(buffer)
            if (read < 0) break
            buffer.flip()
            while (buffer.hasRemaining()) {
                val ch = buffer.get().toInt().toChar()
                if (ch == '\n') return sb.toString()
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
