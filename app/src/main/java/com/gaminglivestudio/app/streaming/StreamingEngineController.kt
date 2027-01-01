package com.gaminglivestudio.app.streaming

import android.content.Context
import android.graphics.Bitmap
import android.media.projection.MediaProjection
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.CameraOverlayConfig
import com.gaminglivestudio.app.domain.model.MultistreamDestination
import com.gaminglivestudio.app.domain.model.MultistreamMode
import com.gaminglivestudio.app.domain.model.NetworkQuality
import com.gaminglivestudio.app.domain.model.StreamHealthMetrics
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamState
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.domain.recommender.StreamSettingsRecommender
import com.gaminglivestudio.app.streaming.audio.DualAudioCaptureEngine
import com.gaminglivestudio.app.streaming.recording.LocalMp4Recorder
import com.gaminglivestudio.app.streaming.rtmp.FlvMuxer
import com.gaminglivestudio.app.streaming.rtmp.MultiRtmpManager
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
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Decoupled streaming & recording engine controller managing:
 * - ScreenVideoEncoder (MediaProjection + GlStreamCompositor + MediaCodec H.264)
 * - DualAudioCaptureEngine (Mic + AudioPlaybackCapture + AAC + Mic RMS level)
 * - MultiRtmpManager (Single RTMP, Direct Multi-Output, or Server-Side Relay)
 * - LocalMp4Recorder (Simultaneous or standalone MP4 recording)
 * - Adaptive bitrate, health telemetry, and exponential-backoff reconnection.
 */
object StreamingEngineController {

    private sealed class MediaPacket(val timestampMs: Int) {
        class Video(val payload: ByteArray, ts: Int) : MediaPacket(ts)
        class Audio(val payload: ByteArray, ts: Int) : MediaPacket(ts)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _health = MutableStateFlow(StreamHealthMetrics())
    val health: StateFlow<StreamHealthMetrics> = _health.asStateFlow()

    private val _micLevel = MutableStateFlow(0f)
    val micLevel: StateFlow<Float> = _micLevel.asStateFlow()

    private val multiRtmpManager = MultiRtmpManager()
    val destinationStates: StateFlow<Map<StreamingPlatform, Pair<StreamState, String?>>> =
        multiRtmpManager.destinationStates

    private var videoEncoder: ScreenVideoEncoder? = null
    private var audioEngine: DualAudioCaptureEngine? = null
    private var mediaProjection: MediaProjection? = null
    private var mp4Recorder: LocalMp4Recorder? = null

    private var packetQueue: Channel<MediaPacket>? = null
    private var senderJob: Job? = null
    private var telemetryJob: Job? = null

    private var activeDestinations: List<Pair<MultistreamDestination, String>> = emptyList()
    private var activeMultistreamMode: MultistreamMode = MultistreamMode.DIRECT_MULTI_OUTPUT
    private var activeRelayUrl: String = ""
    private var activeStreamSettings: StreamSettings = StreamSettings()
    private var activeAudioSettings: AudioSettings = AudioSettings()

    private val framesSentInWindow = AtomicInteger(0)
    private val bytesSentInWindow = AtomicLong(0L)
    private val droppedFramesCounter = AtomicInteger(0)

    private var cachedVideoSeqHeader: ByteArray? = null
    private var cachedAudioSeqHeader: ByteArray? = null

    @Volatile
    private var stopRequested = false

    fun startStreaming(
        context: Context,
        projection: MediaProjection?,
        densityDpi: Int,
        rtmpTargetUrl: String,
        streamSettings: StreamSettings,
        audioSettings: AudioSettings,
        cameraConfig: CameraOverlayConfig,
        multistreamMode: MultistreamMode = MultistreamMode.DIRECT_MULTI_OUTPUT,
        relayUrl: String = "",
        extraDestinations: List<Pair<MultistreamDestination, String>> = emptyList(),
        alsoRecordLocally: Boolean = false
    ) {
        stopStreaming()
        stopRequested = false
        mediaProjection = projection
        activeStreamSettings = streamSettings
        activeAudioSettings = audioSettings
        activeMultistreamMode = multistreamMode
        activeRelayUrl = relayUrl
        activeDestinations = if (extraDestinations.isNotEmpty()) {
            extraDestinations
        } else {
            listOf(
                MultistreamDestination(
                    platform = StreamingPlatform.CUSTOM,
                    enabled = true,
                    rtmpUrl = rtmpTargetUrl,
                    hasStreamKey = true
                ) to rtmpTargetUrl
            )
        }
        droppedFramesCounter.set(0)
        cachedVideoSeqHeader = null
        cachedAudioSeqHeader = null

        _health.value = StreamHealthMetrics(
            state = StreamState.CONNECTING,
            currentBitrateKbps = streamSettings.effectiveBitrateKbps,
            cameraActive = cameraConfig.enabled
        )

        val recorder = LocalMp4Recorder(context.applicationContext)
        mp4Recorder = recorder
        if (alsoRecordLocally) {
            recorder.startRecording()
            _health.update { it.copy(isRecording = true) }
        }

        val queue = Channel<MediaPacket>(capacity = 120)
        packetQueue = queue

        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                if (!stopRequested) {
                    stopStreaming()
                }
            }
        }, null)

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
            },
            onVideoFormatReady = { fmt -> recorder.setVideoFormat(fmt) },
            onRawVideoSample = { buf, info -> recorder.writeVideoSample(buf, info) }
        )
        vEnc.updateCameraConfig(cameraConfig)
        videoEncoder = vEnc
        vEnc.start(scope)

        val aEng = DualAudioCaptureEngine(
            mediaProjection = projection,
            initialSettings = audioSettings,
            audioBitrateKbps = streamSettings.audioBitrateKbps,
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
            },
            onAudioFormatReady = { fmt -> recorder.setAudioFormat(fmt) },
            onRawAudioSample = { buf, info -> recorder.writeAudioSample(buf, info) },
            onMicLevel = { level -> _micLevel.value = level }
        )
        audioEngine = aEng
        aEng.start(scope)

        startTransportLoop(queue)
        startTelemetryLoop(context)
    }

    fun startLocalRecordingOnly(
        context: Context,
        projection: MediaProjection?,
        densityDpi: Int,
        streamSettings: StreamSettings,
        audioSettings: AudioSettings,
        cameraConfig: CameraOverlayConfig
    ): File? {
        if (_health.value.state != StreamState.IDLE) {
            return toggleRecordingDuringStream(context)
        }
        stopStreaming()
        stopRequested = false
        mediaProjection = projection
        activeStreamSettings = streamSettings
        activeAudioSettings = audioSettings

        val recorder = LocalMp4Recorder(context.applicationContext)
        mp4Recorder = recorder
        val file = recorder.startRecording()

        val vEnc = ScreenVideoEncoder(
            mediaProjection = projection,
            densityDpi = densityDpi,
            streamSettings = streamSettings,
            onVideoConfig = { _, _ -> },
            onVideoFrame = { _, _, _ -> framesSentInWindow.incrementAndGet() },
            onVideoFormatReady = { fmt -> recorder.setVideoFormat(fmt) },
            onRawVideoSample = { buf, info -> recorder.writeVideoSample(buf, info) }
        )
        vEnc.updateCameraConfig(cameraConfig)
        videoEncoder = vEnc
        vEnc.start(scope)

        val aEng = DualAudioCaptureEngine(
            mediaProjection = projection,
            initialSettings = audioSettings,
            audioBitrateKbps = streamSettings.audioBitrateKbps,
            onAudioConfig = { },
            onAudioFrame = { _, _ -> },
            onStatusUpdate = { micOk, intOk, intSupported ->
                _health.update {
                    it.copy(
                        micActive = micOk && audioSettings.micEnabled,
                        internalAudioActive = intOk && audioSettings.internalAudioEnabled,
                        internalAudioSupported = intSupported
                    )
                }
            },
            onAudioFormatReady = { fmt -> recorder.setAudioFormat(fmt) },
            onRawAudioSample = { buf, info -> recorder.writeAudioSample(buf, info) },
            onMicLevel = { level -> _micLevel.value = level }
        )
        audioEngine = aEng
        aEng.start(scope)

        _health.update { it.copy(isRecording = true, cameraActive = cameraConfig.enabled) }
        startTelemetryLoop(context)
        return file
    }

    fun toggleRecordingDuringStream(context: Context): File? {
        val recorder = mp4Recorder ?: LocalMp4Recorder(context.applicationContext).also { mp4Recorder = it }
        return if (recorder.isRecording) {
            val saved = recorder.stopRecording()
            _health.update { it.copy(isRecording = false, recordingDurationSeconds = 0L) }
            saved
        } else {
            val started = recorder.startRecording()
            _health.update { it.copy(isRecording = true, recordingDurationSeconds = 0L) }
            started
        }
    }

    fun updateCameraConfig(config: CameraOverlayConfig) {
        videoEncoder?.updateCameraConfig(config)
        _health.update { it.copy(cameraActive = config.enabled) }
    }

    fun setSceneScreenVisible(visible: Boolean) {
        videoEncoder?.setShowScreen(visible)
    }

    fun updateOverlayBitmap(bitmap: Bitmap?) {
        videoEncoder?.updateOverlayBitmap(bitmap)
    }

    private fun enqueuePacket(packet: MediaPacket) {
        val queue = packetQueue ?: return
        val result = queue.trySend(packet)
        if (result.isFailure) {
            val dropped = droppedFramesCounter.incrementAndGet()
            _health.update { it.copy(droppedFrames = dropped) }
        }
    }

    private fun startTransportLoop(queue: Channel<MediaPacket>) {
        senderJob = scope.launch {
            var attempt = 0
            val backoffDelaysMs = longArrayOf(1000L, 2000L, 4000L, 8000L, 15000L)

            while (isActive && !stopRequested) {
                _health.update {
                    it.copy(
                        state = if (attempt == 0) StreamState.CONNECTING else StreamState.RECONNECTING,
                        reconnectAttempts = attempt,
                        lastError = null
                    )
                }

                val connectedCount = multiRtmpManager.connectDestinations(
                    mode = activeMultistreamMode,
                    relayUrl = activeRelayUrl,
                    destinations = activeDestinations,
                    width = activeStreamSettings.resolution.width,
                    height = activeStreamSettings.resolution.height,
                    fps = activeStreamSettings.fps.value,
                    defaultBitrateKbps = activeStreamSettings.effectiveBitrateKbps,
                    videoSeqHeader = cachedVideoSeqHeader,
                    audioSeqHeader = cachedAudioSeqHeader
                )

                if (connectedCount > 0) {
                    attempt = 0
                    // Only report LIVE after RTMP handshake & publish confirmed!
                    _health.update {
                        it.copy(
                            state = StreamState.LIVE,
                            reconnectAttempts = 0,
                            lastError = null
                        )
                    }

                    for (packet in queue) {
                        if (stopRequested) break
                        if (_health.value.state == StreamState.PAUSED) continue
                        val activeOutputs = when (packet) {
                            is MediaPacket.Video -> {
                                val c = multiRtmpManager.sendVideoTag(packet.payload, packet.timestampMs)
                                bytesSentInWindow.addAndGet(packet.payload.size.toLong())
                                c
                            }
                            is MediaPacket.Audio -> {
                                val c = multiRtmpManager.sendAudioTag(packet.payload, packet.timestampMs)
                                bytesSentInWindow.addAndGet(packet.payload.size.toLong())
                                c
                            }
                        }
                        if (activeOutputs == 0) break
                    }
                }

                multiRtmpManager.disconnectAll()
                if (stopRequested) break

                if (!activeStreamSettings.autoReconnectEnabled) {
                    _health.update {
                        it.copy(
                            state = StreamState.ERROR,
                            lastError = "RTMP connection failed or disconnected"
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
                        lastError = "Connection lost. Retrying (#$attempt)..."
                    )
                }
                delay(waitMs)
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
                        networkQuality = netQuality,
                        isRecording = mp4Recorder?.isRecording == true,
                        recordingDurationSeconds = mp4Recorder?.currentDurationSeconds ?: 0L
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

    fun stopStreaming() {
        stopRequested = true
        telemetryJob?.cancel()
        telemetryJob = null
        senderJob?.cancel()
        senderJob = null
        packetQueue?.close()
        packetQueue = null

        mp4Recorder?.stopRecording()
        mp4Recorder = null

        videoEncoder?.stop()
        videoEncoder = null

        audioEngine?.stop()
        audioEngine = null

        multiRtmpManager.disconnectAll()

        try {
            mediaProjection?.stop()
        } catch (_: Exception) {
        } finally {
            mediaProjection = null
        }

        _micLevel.value = 0f
        _health.value = StreamHealthMetrics(state = StreamState.IDLE)
    }
}
