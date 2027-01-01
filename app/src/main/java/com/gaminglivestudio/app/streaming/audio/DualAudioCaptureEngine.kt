package com.gaminglivestudio.app.streaming.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.os.Build
import com.gaminglivestudio.app.domain.model.AudioSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicReference

/**
 * Captures microphone audio via AudioRecord and internal device playback audio
 * via AudioPlaybackCapture (Android 10+ / API 29+), mixes them in real time,
 * and encodes into AAC-LC frames for RTMP/FLV streaming.
 */
class DualAudioCaptureEngine(
    private val mediaProjection: MediaProjection?,
    private val initialSettings: AudioSettings,
    private val audioBitrateKbps: Int = 128,
    private val onAudioConfig: (ByteArray) -> Unit,
    private val onAudioFrame: (ByteArray, Long) -> Unit,
    private val onStatusUpdate: (micActive: Boolean, internalActive: Boolean, internalSupported: Boolean) -> Unit,
    private val onAudioFormatReady: (MediaFormat) -> Unit = {},
    private val onRawAudioSample: (ByteBuffer, MediaCodec.BufferInfo) -> Unit = { _, _ -> },
    private val onMicLevel: (Float) -> Unit = {}
) {
    private val settingsRef = AtomicReference(initialSettings)
    private var micRecord: AudioRecord? = null
    private var internalRecord: AudioRecord? = null
    private var aacEncoder: MediaCodec? = null
    private var captureJob: Job? = null
    private var encodeJob: Job? = null
    @Volatile
    private var paused = false

    val isInternalAudioSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && mediaProjection != null

    fun updateSettings(settings: AudioSettings) {
        settingsRef.set(settings)
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    @SuppressLint("MissingPermission")
    fun start(scope: CoroutineScope) {
        val sampleRate = settingsRef.get().sampleRateHz
        val channelConfig = AudioFormat.CHANNEL_IN_STEREO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
            .coerceAtLeast(4096)
        val frameSamples = 1024 * 2 // 1024 stereo frames = 2048 shorts

        // 1. Setup Microphone AudioRecord
        var micOk = false
        try {
            val mic = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                encoding,
                minBuf * 2
            )
            if (mic.state == AudioRecord.STATE_INITIALIZED) {
                mic.startRecording()
                micRecord = mic
                micOk = true
            } else {
                mic.release()
            }
        } catch (_: Exception) {
            micOk = false
        }

        // 2. Setup Internal AudioPlaybackCapture (API 29+)
        var internalOk = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && mediaProjection != null) {
            try {
                val captureConfig = AudioPlaybackCaptureConfiguration.Builder(mediaProjection)
                    .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                    .addMatchingUsage(AudioAttributes.USAGE_GAME)
                    .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                    .build()

                val format = AudioFormat.Builder()
                    .setEncoding(encoding)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                    .build()

                val internal = AudioRecord.Builder()
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(minBuf * 2)
                    .setAudioPlaybackCaptureConfig(captureConfig)
                    .build()

                if (internal.state == AudioRecord.STATE_INITIALIZED) {
                    internal.startRecording()
                    internalRecord = internal
                    internalOk = true
                } else {
                    internal.release()
                }
            } catch (_: Exception) {
                internalOk = false
            }
        }

        onStatusUpdate(micOk, internalOk, isInternalAudioSupported)

        // 3. Setup AAC MediaCodec Encoder
        val mediaFormat = MediaFormat.createAudioFormat(
            MediaFormat.MIMETYPE_AUDIO_AAC,
            sampleRate,
            2
        ).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, audioBitrateKbps * 1000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, frameSamples * 2 * 2)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        encoder.configure(mediaFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()
        aacEncoder = encoder

        // 4. Drain AAC output
        encodeJob = scope.launch(Dispatchers.IO) {
            val bufferInfo = MediaCodec.BufferInfo()
            var configSent = false
            val startTimeUs = System.nanoTime() / 1000L

            while (isActive) {
                val enc = aacEncoder ?: break
                val outIndex = try {
                    enc.dequeueOutputBuffer(bufferInfo, 10_000)
                } catch (_: Exception) {
                    break
                }
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        onAudioFormatReady(enc.outputFormat)
                        val csd0 = enc.outputFormat.getByteBuffer("csd-0")
                        if (csd0 != null && !configSent) {
                            val bytes = ByteArray(csd0.remaining())
                            csd0.get(bytes)
                            onAudioConfig(bytes)
                            configSent = true
                        }
                    }
                    outIndex >= 0 -> {
                        val outBuf = enc.getOutputBuffer(outIndex)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            if (!paused) {
                                onRawAudioSample(outBuf, bufferInfo)
                            }
                            val data = ByteArray(bufferInfo.size)
                            outBuf.get(data)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                if (!configSent) {
                                    onAudioConfig(data)
                                    configSent = true
                                }
                            } else if (!paused) {
                                val ptsMs = ((bufferInfo.presentationTimeUs - startTimeUs).coerceAtLeast(0L)) / 1000L
                                onAudioFrame(data, ptsMs)
                            }
                        }
                        enc.releaseOutputBuffer(outIndex, false)
                    }
                }
            }
        }

        // 5. Capture & Mix PCM loop
        captureJob = scope.launch(Dispatchers.IO) {
            val micShorts = ShortArray(frameSamples)
            val internalShorts = ShortArray(frameSamples)
            val silentBytes = ByteArray(frameSamples * 2)

            while (isActive) {
                val currentSettings = settingsRef.get()
                val micRead = if (micRecord != null && currentSettings.micEnabled && !paused) {
                    micRecord!!.read(micShorts, 0, frameSamples).coerceAtLeast(0)
                } else {
                    0
                }
                if (micRead > 0) {
                    var sumSq = 0.0
                    for (i in 0 until micRead) {
                        val s = micShorts[i].toDouble()
                        sumSq += s * s
                    }
                    val rms = kotlin.math.sqrt(sumSq / micRead)
                    onMicLevel((rms / 4500.0).toFloat().coerceIn(0f, 1f))
                } else {
                    onMicLevel(0f)
                }
                val intRead = if (internalRecord != null && currentSettings.internalAudioEnabled && !paused) {
                    internalRecord!!.read(internalShorts, 0, frameSamples).coerceAtLeast(0)
                } else {
                    0
                }

                val activeCount = maxOf(micRead, intRead, frameSamples)
                val mixedBytes = if (paused || (micRead == 0 && intRead == 0)) {
                    silentBytes
                } else {
                    val mixed = AudioMixer.mixPcm16(
                        micSamples = if (micRead > 0) micShorts else null,
                        micEnabled = currentSettings.micEnabled,
                        micVolume = currentSettings.micVolume,
                        internalSamples = if (intRead > 0) internalShorts else null,
                        internalEnabled = currentSettings.internalAudioEnabled,
                        internalVolume = currentSettings.internalAudioVolume,
                        sampleCount = activeCount
                    )
                    AudioMixer.shortsToLittleEndianBytes(mixed, activeCount)
                }

                val enc = aacEncoder ?: break
                val inIndex = try {
                    enc.dequeueInputBuffer(10_000)
                } catch (_: Exception) {
                    break
                }
                if (inIndex >= 0) {
                    val inBuf: ByteBuffer? = enc.getInputBuffer(inIndex)
                    if (inBuf != null) {
                        inBuf.clear()
                        val toCopy = minOf(mixedBytes.size, inBuf.remaining())
                        inBuf.put(mixedBytes, 0, toCopy)
                        val ptsUs = System.nanoTime() / 1000L
                        enc.queueInputBuffer(inIndex, 0, toCopy, ptsUs, 0)
                    }
                }
            }
        }
    }

    fun stop() {
        captureJob?.cancel()
        encodeJob?.cancel()
        captureJob = null
        encodeJob = null

        try {
            micRecord?.stop()
            micRecord?.release()
        } catch (_: Exception) {
        } finally {
            micRecord = null
        }

        try {
            internalRecord?.stop()
            internalRecord?.release()
        } catch (_: Exception) {
        } finally {
            internalRecord = null
        }

        try {
            aacEncoder?.stop()
            aacEncoder?.release()
        } catch (_: Exception) {
        } finally {
            aacEncoder = null
        }
    }
}
