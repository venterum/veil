package com.vntrum.veil.desktop

import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.ServerSocketChannel
import java.nio.channels.SocketChannel
import java.nio.file.Files
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DaemonClientTest {

    @Test
    fun requestReceivesStatus() {
        val socketPath = Files.createTempDirectory("veil-ctl-test").resolve("veil.sock")
        val server = ServerSocketChannel.open(StandardProtocolFamily.UNIX)
        server.bind(UnixDomainSocketAddress.of(socketPath))

        val worker = thread {
            server.accept().use { channel ->
                val request = readLine(channel)
                assertTrue(request.contains("\"cmd\":\"status\""), request)
                val reply = """{"ok":true,"status":{"running":false,"xray":"26.10.17"}}""" + "\n"
                channel.write(ByteBuffer.wrap(reply.toByteArray()))
            }
        }

        val response = DaemonClient.request(socketPath.toString(), "status")
        worker.join()
        server.close()

        assertTrue(response.ok, response.error)
        assertEquals("26.10.17", response.status?.xray)
        assertEquals(false, response.status?.running)
    }

    private fun readLine(channel: SocketChannel): String {
        val sb = StringBuilder()
        val buffer = ByteBuffer.allocate(256)
        while (true) {
            buffer.clear()
            if (channel.read(buffer) < 0) break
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
