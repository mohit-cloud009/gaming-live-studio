package com.gaminglivestudio.app.streaming.rtmp

import com.gaminglivestudio.app.domain.model.MultistreamDestination
import com.gaminglivestudio.app.domain.model.MultistreamMode
import com.gaminglivestudio.app.domain.model.StreamState
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages RTMP broadcasting across one or multiple destinations.
 * Clearly distinguishes:
 *  - DIRECT_MULTI_OUTPUT: independent RtmpClient connections per enabled destination with isolated failure handling.
 *  - SERVER_RELAY: single upstream RtmpClient connection to a user-configured relay server (SRS / Nginx-RTMP / Restream).
 */
class MultiRtmpManager {

    private val clients = ConcurrentHashMap<StreamingPlatform, RtmpClient>()
    private val _destinationStates = MutableStateFlow<Map<StreamingPlatform, Pair<StreamState, String?>>>(emptyMap())
    val destinationStates: StateFlow<Map<StreamingPlatform, Pair<StreamState, String?>>> = _destinationStates.asStateFlow()

    fun connectDestinations(
        mode: MultistreamMode,
        relayUrl: String,
        destinations: List<Pair<MultistreamDestination, String>>, // destination + full RTMP URL
        width: Int,
        height: Int,
        fps: Int,
        defaultBitrateKbps: Int,
        videoSeqHeader: ByteArray?,
        audioSeqHeader: ByteArray?
    ): Int {
        disconnectAll()
        var successCount = 0

        if (mode == MultistreamMode.SERVER_RELAY && relayUrl.isNotBlank()) {
            val client = RtmpClient()
            try {
                client.connect(relayUrl, width, height, fps, defaultBitrateKbps)
                videoSeqHeader?.let { client.sendVideoTag(it, 0) }
                audioSeqHeader?.let { client.sendAudioTag(it, 0) }
                clients[StreamingPlatform.CUSTOM] = client
                updateState(StreamingPlatform.CUSTOM, StreamState.LIVE, null)
                successCount = 1
            } catch (e: Exception) {
                client.disconnect()
                updateState(StreamingPlatform.CUSTOM, StreamState.ERROR, e.message ?: "Relay failed")
            }
            return successCount
        }

        for ((dest, fullUrl) in destinations) {
            if (!dest.enabled || fullUrl.isBlank()) continue
            val client = RtmpClient()
            val bitrate = if (dest.customBitrateKbps > 0) dest.customBitrateKbps else defaultBitrateKbps
            try {
                updateState(dest.platform, StreamState.CONNECTING, null)
                client.connect(fullUrl, width, height, fps, bitrate)
                videoSeqHeader?.let { client.sendVideoTag(it, 0) }
                audioSeqHeader?.let { client.sendAudioTag(it, 0) }
                clients[dest.platform] = client
                updateState(dest.platform, StreamState.LIVE, null)
                successCount++
            } catch (e: Exception) {
                client.disconnect()
                updateState(dest.platform, StreamState.ERROR, e.message ?: "Connection failed")
            }
        }
        return successCount
    }

    fun sendVideoTag(payload: ByteArray, timestampMs: Int): Int {
        var active = 0
        for ((platform, client) in clients.entries) {
            if (!client.isConnected) continue
            try {
                client.sendVideoTag(payload, timestampMs)
                active++
            } catch (e: Exception) {
                client.disconnect()
                clients.remove(platform)
                updateState(platform, StreamState.ERROR, e.message ?: "Disconnected")
            }
        }
        return active
    }

    fun sendAudioTag(payload: ByteArray, timestampMs: Int): Int {
        var active = 0
        for ((platform, client) in clients.entries) {
            if (!client.isConnected) continue
            try {
                client.sendAudioTag(payload, timestampMs)
                active++
            } catch (e: Exception) {
                client.disconnect()
                clients.remove(platform)
                updateState(platform, StreamState.ERROR, e.message ?: "Disconnected")
            }
        }
        return active
    }

    fun hasActiveConnection(): Boolean = clients.values.any { it.isConnected }

    fun disconnectAll() {
        for ((platform, client) in clients.entries) {
            client.disconnect()
            updateState(platform, StreamState.IDLE, null)
        }
        clients.clear()
    }

    private fun updateState(platform: StreamingPlatform, state: StreamState, error: String?) {
        _destinationStates.update { current ->
            current + (platform to (state to error))
        }
    }
}
