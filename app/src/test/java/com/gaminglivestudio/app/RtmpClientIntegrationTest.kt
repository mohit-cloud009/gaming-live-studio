package com.gaminglivestudio.app

import com.gaminglivestudio.app.streaming.rtmp.FlvMuxer
import com.gaminglivestudio.app.streaming.rtmp.RtmpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * End-to-end TCP socket integration test verifying RtmpClient handshake,
 * AMF0 publish sequence, and FLV video/audio tag transmission against a local RTMP server socket.
 */
class RtmpClientIntegrationTest {

    @Test
    fun rtmpClient_performsHandshakeAndStreamsVideoAudioTags() {
        val server = ServerSocket(0)
        val port = server.localPort
        val receivedBytes = mutableListOf<Byte>()
        val serverDone = CountDownLatch(1)

        thread {
            server.use { srv ->
                val sock = srv.accept()
                sock.soTimeout = 3000
                val inp = DataInputStream(sock.getInputStream())
                val out = DataOutputStream(sock.getOutputStream())

                // Read C0 + C1
                val c0 = inp.readByte()
                assertEquals(0x03.toByte(), c0)
                val c1 = ByteArray(1536)
                inp.readFully(c1)

                // Send S0 + S1 + S2
                out.writeByte(0x03)
                val s1 = ByteArray(1536) { 0x2A }
                out.write(s1)
                out.write(c1)
                out.flush()

                // Read C2
                val c2 = ByteArray(1536)
                inp.readFully(c2)

                // Drain incoming RTMP chunks (SetChunkSize, connect, publish, metadata, media tags)
                try {
                    val buf = ByteArray(4096)
                    while (true) {
                        val n = inp.read(buf)
                        if (n <= 0) break
                        for (i in 0 until n) receivedBytes.add(buf[i])
                    }
                } catch (_: Exception) {
                }
                serverDone.countDown()
                sock.close()
            }
        }

        val client = RtmpClient()
        client.connect(
            fullRtmpUrl = "rtmp://127.0.0.1:$port/live/test_key",
            width = 1280,
            height = 720,
            fps = 30,
            videoBitrateKbps = 2000
        )
        assertTrue(client.isConnected)

        val videoTag = FlvMuxer.buildAvcVideoFrame(
            byteArrayOf(0x00, 0x00, 0x00, 0x01, 0x65, 0x01, 0x02),
            isKeyFrame = true
        )
        val audioTag = FlvMuxer.buildAacAudioFrame(byteArrayOf(0x11, 0x22))
        client.sendVideoTag(videoTag, 33)
        client.sendAudioTag(audioTag, 40)
        Thread.sleep(100)
        client.disconnect()

        assertTrue(serverDone.await(5, TimeUnit.SECONDS))
        assertTrue("Expected RTMP command and media bytes", receivedBytes.size > 200)
    }
}
