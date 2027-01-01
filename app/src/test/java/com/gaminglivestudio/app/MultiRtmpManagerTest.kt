package com.gaminglivestudio.app

import com.gaminglivestudio.app.domain.model.MultistreamDestination
import com.gaminglivestudio.app.domain.model.MultistreamMode
import com.gaminglivestudio.app.domain.model.StreamState
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.streaming.rtmp.FlvMuxer
import com.gaminglivestudio.app.streaming.rtmp.MultiRtmpManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.ServerSocket
import kotlin.concurrent.thread

class MultiRtmpManagerTest {

    @Test
    fun directMultiOutput_isolatesFailedDestinationWhileStreamingToHealthyOne() {
        val server = ServerSocket(0)
        val port = server.localPort

        thread {
            server.use { srv ->
                val sock = srv.accept()
                val inp = DataInputStream(sock.getInputStream())
                val out = DataOutputStream(sock.getOutputStream())
                inp.readByte()
                val c1 = ByteArray(1536)
                inp.readFully(c1)
                out.writeByte(0x03)
                out.write(ByteArray(1536) { 0x11 })
                out.write(c1)
                out.flush()
                inp.readFully(ByteArray(1536))
                Thread.sleep(300)
                sock.close()
            }
        }

        val manager = MultiRtmpManager()
        val healthyDest = MultistreamDestination(StreamingPlatform.YOUTUBE, enabled = true)
        val brokenDest = MultistreamDestination(StreamingPlatform.TWITCH, enabled = true)

        val connectedCount = manager.connectDestinations(
            mode = MultistreamMode.DIRECT_MULTI_OUTPUT,
            relayUrl = "",
            destinations = listOf(
                healthyDest to "rtmp://127.0.0.1:$port/live2/yt_key",
                brokenDest to "rtmp://127.0.0.1:1/app/unreachable_key"
            ),
            width = 1280,
            height = 720,
            fps = 30,
            defaultBitrateKbps = 2000,
            videoSeqHeader = null,
            audioSeqHeader = null
        )

        assertEquals(1, connectedCount)
        val states = manager.destinationStates.value
        assertEquals(StreamState.LIVE, states[StreamingPlatform.YOUTUBE]?.first)
        assertEquals(StreamState.ERROR, states[StreamingPlatform.TWITCH]?.first)

        val sent = manager.sendVideoTag(
            FlvMuxer.buildAvcVideoFrame(byteArrayOf(0, 0, 0, 1, 0x65, 1), isKeyFrame = true),
            33
        )
        assertTrue(sent == 1)
        manager.disconnectAll()
    }
}
