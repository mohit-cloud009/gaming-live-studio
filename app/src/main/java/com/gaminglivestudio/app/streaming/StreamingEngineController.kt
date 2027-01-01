package com.gaminglivestudio.app.streaming

import android.content.Context
import android.media.projection.MediaProjection
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.NetworkQuality
import com.gaminglivestudio.app.domain.model.StreamHealthMetrics
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamState
import com.gaminglivestudio.app.domain.recommender.StreamSettingsRecommender
import com.gaminglivestudio.app.streaming.audio.DualAudioCaptureEngine
import com.gaminglivestudio.app.streaming.rtmp.FlvMuxer
import com.gaminglivestudio.app.streaming.rtmp.RtmpClient
import com.gaminglivestudio.app.streaming.video.ScreenVideoEncoder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Decoupled streaming engine controller managing MediaProjection screen encoding,
 * dual audio capture & mixing, FLV muxing, RTMP transport, adaptive bitrate,
 * health monitoring, and automatic reconnection.
 */
object StreamingEngineController {

    private sealed class MediaPacket(val timestampMs: Int) {
        class Video(val payload: ByteArray, ts: Int) : MediaPacket(ts)
        class Audio(val payload: ByteArray, ts: Int) : MediaPacket(ts)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _health = MutableStateFlow(StreamHealthMetrics())
    val health: StateFlow<StreamHealthMetrics> = _health.asStateFlow()

    private var rtmpClient: RtmpClient? = null
    private var videoEncoder: ScreenVideoEncoder? = null
    private var audioEngine: DualAudioCaptureEngine? = null
    private var mediaProjection: MediaProjection? = null

    private var packetQueue: Channel<MediaPacket>? = null
    private var senderJob: Job? = null
    private var telemetryJob: Job? = null

    private var activeTargetUrl: String = ""
    private var activeStreamSettings: StreamSettings = StreamSettings()
    private var activeAudioSettings: AudioSettings = AudioSettings()
    private var activeDensityDpi: Int = 320

    private val framesSentInWindow = AtomicInteger(0)
    private val bytesSentInWindow = AtomicLong(0L)
    private val droppedFramesCounter = AtomicInteger(0)

    private var cachedVideoSeqHeader: ByteArray? = null
    private var cachedAudioSeqHeader: ByteArray? = null

    @Volatile
    private var stopRequested = false

    fun startStreaming(
        context: Context,
        projection: MediaProjection,
        densityDpi: Int,
        rtmpTargetUrl: String,
        streamSettings: StreamSettings,
        audioSettings: AudioSettings,
        cameraActive: Boolean
    ) {
        stopStreaming()
        stopRequested = false
        mediaProjection = projection
        activeDensityDpi = densityDpi
        activeTargetUrl = rtmpTargetUrl
        activeStreamSettings = streamSettings
        activeAudioSettings = audioSettings
        droppedFramesCounter.set(0)
        cachedVideoSeqHeader = null
        cachedAudioSeqHeader = null

        _health.value = StreamHealthMetrics(
            state = StreamState.CONNECTING,
            currentBitrateKbps = streamSettings.effectiveBitrateKbps,
            cameraActive = cameraActive
        )

        val queue = Channel<MediaPacket>(capacity = 120)
        packetQueue = queue

        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                if (!stopRequested) {
                    stopStreaming()
                }
            }
        }, null)

        // Start Video Encoder
        val vEnc = ScreenVideoEncoder(
            mediaProjection = projection,
            densityDpi = densityDpi,
            streamSettings = streamSettings,
            onVideoConfig = { sps, pps ->
                val seqHeader = FlvMuxer.buildAvcSequenceHeader(sps, pps)
                cachedVideoSeqHeader = seqHeader
                enqueuePacket(MediaPacket.Video(seqHeader, 0))
            },
            onVideoFrame = { data, isKeyFrame, tsMs ->
                val framePayload = FlvMuxer.buildAvcVideoFrame(data, isKeyFrame)
                enqueuePacket(MediaPacket.Video(framePayload, tsMs.toInt()))
                framesSentInWindow.incrementAndGet()
            }
        )
        videoEncoder = vEnc
        vEnc.start(scope)

        // Start Dual Audio Capture & AAC Encoder
        val aEng = DualAudioCaptureEngine(
            mediaProjection = projection,
            initialSettings = audioSettings,
            onAudioConfig = { asc ->
                val seqHeader = FlvMuxer.buildAacSequenceHeader(asc)
                cachedAudioSeqHeader = seqHeader
                enqueuePacket(MediaPacket.Audio(seqHeader, 0))
            },
            onAudioFrame = { data, tsMs ->
                val framePayload = FlvMuxer.buildAacAudioFrame(data)
                enqueuePacket(MediaPacket.Audio(framePayload, tsMs.toInt()))
            },
            onStatusUpdate = { micOk, intOk, intSupported ->
                _health.update {
                    it.copy(
                        micActive = micOk && audioSettings.micEnabled,
                        internalAudioActive = intOk && audioSettings.internalAudioEnabled,
                        internalAudioSupported = intSupported
                    )
                }
            }
        )
        audioEngine = aEng
        aEng.start(scope)

        startTransportLoop(context, queue)
        startTelemetryLoop(context)
    }

    private fun enqueuePacket(packet: MediaPacket) {
        val queue = packetQueue ?: return
        val result = queue.trySend(packet)
        if (result.isFailure) {
            val dropped = droppedFramesCounter.incrementAndGet()
            _health.update { it.copy(droppedFrames = dropped) }
        }
    }

    private fun startTransportLoop(context: Context, queue: Channel<MediaPacket>) {
        senderJob = scope.launch {
            var attempt = 0
            val backoffDelaysMs = longArrayOf(1000L, 2000L, 4000L, 8000L, 15000L)

            while (isActive && !stopRequested) {
                val client = RtmpClient()
                rtmpClient = client
                try {
                    _health.update {
                        it.copy(
                            state = if (attempt == 0) StreamState.CONNECTING else StreamState.RECONNECTING,
                            reconnectAttempts = attempt,
                            lastError = null
                        )
                    }
                    client.connect(
                        fullRtmpUrl = activeTargetUrl,
                        width = activeStreamSettings.resolution.width,
                        height = activeStreamSettings.resolution.height,
                        fps = activeStreamSettings.fps.value,
                        videoBitrateKbps = activeStreamSettings.effectiveBitrateKbps
                    )
                    attempt = 0
                    _health.update {
                        it.copy(
                            state = StreamState.LIVE,
                            reconnectAttempts = 0,
                            lastError = null
                        )
                    }

                    // Send cached sequence headers on initial connect or reconnect
                    cachedVideoSeqHeader?.let { client.sendVideoTag(it, 0) }
                    cachedAudioSeqHeader?.let { client.sendAudioTag(it, 0) }

                    for (packet in queue) {
                        if (stopRequested) break
                        if (_health.value.state == StreamState.PAUSED) continue
                        when (packet) {
                            is MediaPacket.Video -> {
                                client.sendVideoTag(packet.payload, packet.timestampMs)
                                bytesSentInWindow.addAndGet(packet.payload.size.toLong())
                            }
                            is MediaPacket.Audio -> {
                                client.sendAudioTag(packet.payload, packet.timestampMs)
                                bytesSentInWindow.addAndGet(packet.payload.size.toLong())
                            }
                        }
                    }
                } catch (e: Exception) {
                    client.disconnect()
                    if (stopRequested) break
                    if (!activeStreamSettings.autoReconnectEnabled) {
                        _health.update {
                            it.copy(
                                state = StreamState.ERROR,
                                lastError = e.message ?: "RTMP connection failed"
                            )
                        }
                        break
                    }
                    val waitMs = backoffDelaysMs[attempt.coerceAtMost(backoffDelaysMs.lastIndex)]
                    attempt++
                    _health.update {
                        it.copy(
                            state = StreamState.RECONNECTING,
                            reconnectAttempts = attempt,
                            lastError = e.message ?: "Connection lost. Reconnecting..."
                        )
                    }
                    delay(waitMs)
                } finally {
                    client.disconnect()
                }
            }
        }
    }

    private fun startTelemetryLoop(context: Context) {
        telemetryJob = scope.launch {
            var currentTargetBitrate = activeStreamSettings.effectiveBitrateKbps
            while (isActive && !stopRequested) {
                delay(1000L)
                val state = _health.value.state
                val fps = framesSentInWindow.getAndSet(0).toFloat()
                val bytes = bytesSentInWindow.getAndSet(0L)
                val actualBitrateKbps = ((bytes * 8L) / 1000L).toInt()
                val (_, netQuality) = StreamSettingsRecommender.estimateNetworkUploadKbps(context)

                // Adaptive bitrate: step down on poor network or rising drops, step up gently when healthy
                if (activeStreamSettings.adaptiveBitrateEnabled && state == StreamState.LIVE) {
                    val drops = droppedFramesCounter.get()
                    if (netQuality == NetworkQuality.POOR || drops > 15) {
                        val lowered = (currentTargetBitrate * 0.8f).toInt().coerceAtLeast(500)
                        if (lowered != currentTargetBitrate) {
                            currentTargetBitrate = lowered
                            videoEncoder?.updateBitrateKbps(lowered)
                        }
                    } else if (netQuality == NetworkQuality.EXCELLENT && currentTargetBitrate < activeStreamSettings.effectiveBitrateKbps) {
                        val raised = (currentTargetBitrate * 1.1f).toInt()
                            .coerceAtMost(activeStreamSettings.effectiveBitrateKbps)
                        if (raised != currentTargetBitrate) {
                            currentTargetBitrate = raised
                            videoEncoder?.updateBitrateKbps(raised)
                        }
                    }
                }

                _health.update { prev ->
                    val nextDuration = if (state == StreamState.LIVE) prev.durationSeconds + 1 else prev.durationSeconds
                    prev.copy(
                        durationSeconds = nextDuration,
                        currentFps = fps,
                        currentBitrateKbps = if (actualBitrateKbps > 0) actualBitrateKbps else currentTargetBitrate,
                        networkQuality = netQuality
                    )
                }
            }
        }
    }

    fun pauseStreaming() {
        videoEncoder?.setPaused(true)
        audioEngine?.setPaused(true)
        _health.update { it.copy(state = StreamState.PAUSED) }
    }

    fun resumeStreaming() {
        videoEncoder?.setPaused(false)
        audioEngine?.setPaused(false)
        _health.update { it.copy(state = StreamState.LIVE) }
    }

    fun updateAudioSettings(settings: AudioSettings) {
        activeAudioSettings = settings
        audioEngine?.updateSettings(settings)
        _health.update {
            it.copy(
                micActive = settings.micEnabled,
                internalAudioActive = settings.internalAudioEnabled && it.internalAudioSupported
            )
        }
    }

    fun updateCameraActive(active: Boolean) {
        _health.update { it.copy(cameraActive = active) }
    }

    fun stopStreaming() {
        stopRequested = true
        telemetryJob?.cancel()
        telemetryJob = null
        senderJob?.cancel()
        senderJob = null
        packetQueue?.close()
        packetQueue = null

        videoEncoder?.stop()
        videoEncoder = null

        audioEngine?.stop()
        audioEngine = null

        rtmpClient?.disconnect()
        rtmpClient = null

        try {
            mediaProjection?.stop()
        } catch (_: Exception) {
        } finally {
            mediaProjection = null
        }

        _health.value = StreamHealthMetrics(state = StreamState.IDLE)
    }
}
