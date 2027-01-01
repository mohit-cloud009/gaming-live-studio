package com.gaminglivestudio.app.streaming.rtmp

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.SSLSocketFactory

data class RtmpEndpoint(
    val host: String,
    val port: Int,
    val app: String,
    val streamKey: String,
    val useTls: Boolean
) {
    val tcUrl: String
        get() = "${if (useTls) "rtmps" else "rtmp"}://$host:$port/$app"

    companion object {
        fun parse(fullUrl: String): RtmpEndpoint {
            val trimmed = fullUrl.trim()
            require(trimmed.startsWith("rtmp://") || trimmed.startsWith("rtmps://")) {
                "RTMP URL must start with rtmp:// or rtmps://"
            }
            val uri = URI(trimmed)
            val useTls = uri.scheme.equals("rtmps", ignoreCase = true)
            val host = uri.host ?: throw IllegalArgumentException("Missing RTMP host")
            val port = if (uri.port > 0) uri.port else if (useTls) 443 else 1935
            val pathSegments = (uri.path ?: "").trim('/').split('/').filter { it.isNotEmpty() }
            require(pathSegments.size >= 2) {
                "RTMP URL must include app and stream key (e.g. rtmp://host/app/key)"
            }
            val app = pathSegments.dropLast(1).joinToString("/")
            val streamKey = pathSegments.last()
            return RtmpEndpoint(
                host = host,
                port = port,
                app = app,
                streamKey = streamKey,
                useTls = useTls
            )
        }
    }
}

/**
 * Pure Kotlin RTMP 1.0 client supporting plain RTMP and RTMPS (TLS),
 * C0/C1/C2 handshake, AMF0 command signaling, SetChunkSize, onMetaData,
 * and audio/video tag transmission.
 */
class RtmpClient {

    private var socket: Socket? = null
    private var input: DataInputStream? = null
    private var output: DataOutputStream? = null
    private val connected = AtomicBoolean(false)
    private val writeLock = Any()
    private var chunkSize = 128
    private var transactionId = 1.0
    private var streamId = 1

    val isConnected: Boolean
        get() = connected.get()

    @Throws(IOException::class)
    fun connect(
        fullRtmpUrl: String,
        width: Int,
        height: Int,
        fps: Int,
        videoBitrateKbps: Int,
        audioBitrateKbps: Int = 128
    ) {
        val endpoint = RtmpEndpoint.parse(fullRtmpUrl)
        val rawSocket = Socket()
        rawSocket.tcpNoDelay = true
        rawSocket.soTimeout = 10_000
        rawSocket.connect(InetSocketAddress(endpoint.host, endpoint.port), 10_000)

        val activeSocket = if (endpoint.useTls) {
            val sslFactory = SSLSocketFactory.getDefault() as SSLSocketFactory
            sslFactory.createSocket(rawSocket, endpoint.host, endpoint.port, true)
        } else {
            rawSocket
        }

        socket = activeSocket
        input = DataInputStream(BufferedInputStream(activeSocket.getInputStream()))
        output = DataOutputStream(BufferedOutputStream(activeSocket.getOutputStream()))

        performHandshake()

        // Set Chunk Size to 4096 for efficient media streaming
        sendSetChunkSize(4096)
        chunkSize = 4096

        // 1. connect command
        sendConnectCommand(endpoint)
        drainServerResponses(expectedTransaction = 1.0)

        // 2. releaseStream & FCPublish (standard ingest handshake)
        sendAmfCommand(
            csid = 3,
            name = "releaseStream",
            txId = nextTxId(),
            args = listOf(null, endpoint.streamKey)
        )
        sendAmfCommand(
            csid = 3,
            name = "FCPublish",
            txId = nextTxId(),
            args = listOf(null, endpoint.streamKey)
        )

        // 3. createStream
        val createTx = nextTxId()
        sendAmfCommand(
            csid = 3,
            name = "createStream",
            txId = createTx,
            args = listOf(null)
        )
        drainServerResponses(expectedTransaction = createTx)

        // 4. publish
        sendAmfCommand(
            csid = 8,
            name = "publish",
            txId = 0.0,
            args = listOf(null, endpoint.streamKey, "live"),
            messageStreamId = streamId
        )

        // 5. @setDataFrame / onMetaData
        sendMetadata(width, height, fps, videoBitrateKbps, audioBitrateKbps)
        connected.set(true)
    }

    @Throws(IOException::class)
    fun sendVideoTag(payload: ByteArray, timestampMs: Int) {
        if (!connected.get()) throw IOException("RTMP client not connected")
        sendRtmpMessage(
            csid = 6,
            messageTypeId = 9,
            messageStreamId = streamId,
            timestamp = timestampMs.coerceAtLeast(0),
            payload = payload
        )
    }

    @Throws(IOException::class)
    fun sendAudioTag(payload: ByteArray, timestampMs: Int) {
        if (!connected.get()) throw IOException("RTMP client not connected")
        sendRtmpMessage(
            csid = 4,
            messageTypeId = 8,
            messageStreamId = streamId,
            timestamp = timestampMs.coerceAtLeast(0),
            payload = payload
        )
    }

    fun disconnect() {
        connected.set(false)
        try {
            socket?.close()
        } catch (_: Exception) {
        } finally {
            socket = null
            input = null
            output = null
            chunkSize = 128
            transactionId = 1.0
        }
    }

    private fun nextTxId(): Double {
        transactionId += 1.0
        return transactionId
    }

    @Throws(IOException::class)
    private fun performHandshake() {
        val out = output ?: throw IOException("Output stream closed")
        val inp = input ?: throw IOException("Input stream closed")

        // C0 (version 3) + C1 (1536 bytes)
        val c0c1 = ByteArray(1537)
        c0c1[0] = 0x03
        val rand = ByteArray(1528)
        SecureRandom().nextBytes(rand)
        System.arraycopy(rand, 0, c0c1, 9, rand.size)
        out.write(c0c1)
        out.flush()

        // Read S0 + S1 + S2
        val s0 = inp.readByte()
        if (s0.toInt() != 0x03) {
            throw IOException("Unsupported RTMP version from server: $s0")
        }
        val s1 = ByteArray(1536)
        inp.readFully(s1)
        val s2 = ByteArray(1536)
        inp.readFully(s2)

        // Send C2 (echo S1)
        out.write(s1)
        out.flush()
    }

    @Throws(IOException::class)
    private fun sendSetChunkSize(newSize: Int) {
        val payload = byteArrayOf(
            ((newSize ushr 24) and 0x7F).toByte(),
            ((newSize ushr 16) and 0xFF).toByte(),
            ((newSize ushr 8) and 0xFF).toByte(),
            (newSize and 0xFF).toByte()
        )
        sendRtmpMessage(
            csid = 2,
            messageTypeId = 1,
            messageStreamId = 0,
            timestamp = 0,
            payload = payload
        )
    }

    @Throws(IOException::class)
    private fun sendConnectCommand(endpoint: RtmpEndpoint) {
        val props = mapOf(
            "app" to endpoint.app,
            "type" to "nonprivate",
            "flashVer" to "FMLE/3.0 (compatible; GamingLiveStudio/1.0)",
            "tcUrl" to endpoint.tcUrl
        )
        sendAmfCommand(
            csid = 3,
            name = "connect",
            txId = 1.0,
            args = listOf(props)
        )
    }

    @Throws(IOException::class)
    private fun sendMetadata(
        width: Int,
        height: Int,
        fps: Int,
        videoBitrateKbps: Int,
        audioBitrateKbps: Int
    ) {
        val meta = mapOf(
            "width" to width.toDouble(),
            "height" to height.toDouble(),
            "framerate" to fps.toDouble(),
            "videocodecid" to 7.0,
            "videodatarate" to videoBitrateKbps.toDouble(),
            "audiocodecid" to 10.0,
            "audiodatarate" to audioBitrateKbps.toDouble(),
            "audiosamplerate" to 44100.0,
            "audiosamplesize" to 16.0,
            "stereo" to true,
            "encoder" to "Gaming Live Studio 1.0"
        )
        val baos = ByteArrayOutputStream()
        writeAmfString(baos, "@setDataFrame")
        writeAmfString(baos, "onMetaData")
        writeAmfEcmaArray(baos, meta)
        sendRtmpMessage(
            csid = 4,
            messageTypeId = 18,
            messageStreamId = streamId,
            timestamp = 0,
            payload = baos.toByteArray()
        )
    }

    @Throws(IOException::class)
    private fun sendAmfCommand(
        csid: Int,
        name: String,
        txId: Double,
        args: List<Any?>,
        messageStreamId: Int = 0
    ) {
        val baos = ByteArrayOutputStream()
        writeAmfString(baos, name)
        writeAmfNumber(baos, txId)
        for (arg in args) {
            writeAmfValue(baos, arg)
        }
        sendRtmpMessage(
            csid = csid,
            messageTypeId = 20,
            messageStreamId = messageStreamId,
            timestamp = 0,
            payload = baos.toByteArray()
        )
    }

    @Throws(IOException::class)
    private fun drainServerResponses(expectedTransaction: Double) {
        val inp = input ?: return
        val deadline = System.currentTimeMillis() + 3000
        while (System.currentTimeMillis() < deadline) {
            if (inp.available() <= 0) {
                try {
                    Thread.sleep(30)
                } catch (_: InterruptedException) {
                    break
                }
                if (inp.available() <= 0) break
            }
            val basicHeader = inp.readUnsignedByte()
            val fmt = (basicHeader ushr 6) and 0x03
            val headerLen = when (fmt) {
                0 -> 11
                1 -> 7
                2 -> 3
                else -> 0
            }
            val headerBytes = ByteArray(headerLen)
            if (headerLen > 0) inp.readFully(headerBytes)
            val msgLen = if (fmt == 0 || fmt == 1) {
                ((headerBytes[3].toInt() and 0xFF) shl 16) or
                    ((headerBytes[4].toInt() and 0xFF) shl 8) or
                    (headerBytes[5].toInt() and 0xFF)
            } else {
                0
            }
            if (msgLen in 1..65536) {
                val toSkip = minOf(msgLen, chunkSize)
                val skipBuf = ByteArray(toSkip)
                inp.readFully(skipBuf)
            }
            if (expectedTransaction > 0.0 && inp.available() == 0) break
        }
    }

    @Throws(IOException::class)
    private fun sendRtmpMessage(
        csid: Int,
        messageTypeId: Int,
        messageStreamId: Int,
        timestamp: Int,
        payload: ByteArray
    ) {
        synchronized(writeLock) {
            val out = output ?: throw IOException("Output stream closed")
            val totalLen = payload.size
            var offset = 0
            var firstChunk = true

            while (offset < totalLen || (totalLen == 0 && firstChunk)) {
                val toWrite = minOf(chunkSize, totalLen - offset)
                if (firstChunk) {
                    // fmt = 0 (11-byte header)
                    out.writeByte(csid and 0x3F)
                    val clampedTs = if (timestamp >= 0xFFFFFF) 0xFFFFFF else timestamp
                    out.writeByte((clampedTs ushr 16) and 0xFF)
                    out.writeByte((clampedTs ushr 8) and 0xFF)
                    out.writeByte(clampedTs and 0xFF)

                    out.writeByte((totalLen ushr 16) and 0xFF)
                    out.writeByte((totalLen ushr 8) and 0xFF)
                    out.writeByte(totalLen and 0xFF)

                    out.writeByte(messageTypeId and 0xFF)

                    // message stream id (little endian)
                    out.writeByte(messageStreamId and 0xFF)
                    out.writeByte((messageStreamId ushr 8) and 0xFF)
                    out.writeByte((messageStreamId ushr 16) and 0xFF)
                    out.writeByte((messageStreamId ushr 24) and 0xFF)

                    if (timestamp >= 0xFFFFFF) {
                        out.writeInt(timestamp)
                    }
                    firstChunk = false
                } else {
                    // fmt = 3 (0-byte header)
                    out.writeByte(0xC0 or (csid and 0x3F))
                }

                if (toWrite > 0) {
                    out.write(payload, offset, toWrite)
                    offset += toWrite
                } else {
                    break
                }
            }
            out.flush()
        }
    }

    private fun writeAmfValue(out: ByteArrayOutputStream, value: Any?) {
        when (value) {
            null -> out.write(0x05)
            is Number -> writeAmfNumber(out, value.toDouble())
            is Boolean -> {
                out.write(0x01)
                out.write(if (value) 1 else 0)
            }
            is String -> writeAmfString(out, value)
            is Map<*, *> -> writeAmfObject(out, value)
            else -> writeAmfString(out, value.toString())
        }
    }

    private fun writeAmfNumber(out: ByteArrayOutputStream, value: Double) {
        out.write(0x00)
        val buf = ByteBuffer.allocate(8).putDouble(value).array()
        out.write(buf)
    }

    private fun writeAmfString(out: ByteArrayOutputStream, value: String) {
        out.write(0x02)
        val bytes = value.toByteArray(Charsets.UTF_8)
        out.write((bytes.size ushr 8) and 0xFF)
        out.write(bytes.size and 0xFF)
        out.write(bytes)
    }

    private fun writeAmfObject(out: ByteArrayOutputStream, map: Map<*, *>) {
        out.write(0x03)
        writeAmfProperties(out, map)
    }

    private fun writeAmfEcmaArray(out: ByteArrayOutputStream, map: Map<*, *>) {
        out.write(0x08)
        val count = map.size
        out.write((count ushr 24) and 0xFF)
        out.write((count ushr 16) and 0xFF)
        out.write((count ushr 8) and 0xFF)
        out.write(count and 0xFF)
        writeAmfProperties(out, map)
    }

    private fun writeAmfProperties(out: ByteArrayOutputStream, map: Map<*, *>) {
        for ((k, v) in map) {
            val keyBytes = k.toString().toByteArray(Charsets.UTF_8)
            out.write((keyBytes.size ushr 8) and 0xFF)
            out.write(keyBytes.size and 0xFF)
            out.write(keyBytes)
            writeAmfValue(out, v)
        }
        // Object end marker: 0x00 0x00 0x09
        out.write(0x00)
        out.write(0x00)
        out.write(0x09)
    }
}
