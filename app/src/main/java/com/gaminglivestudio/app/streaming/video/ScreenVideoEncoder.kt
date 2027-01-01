package com.gaminglivestudio.app.streaming.video

import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.projection.MediaProjection
import android.os.Bundle
import android.view.Surface
import com.gaminglivestudio.app.domain.model.StreamSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Hardware-accelerated H.264 screen video encoder backed by MediaProjection VirtualDisplay
 * and MediaCodec Surface input, with dynamic adaptive bitrate support.
 */
class ScreenVideoEncoder(
    private val mediaProjection: MediaProjection,
    private val densityDpi: Int,
    private val streamSettings: StreamSettings,
    private val onVideoConfig: (sps: ByteArray, pps: ByteArray) -> Unit,
    private val onVideoFrame: (data: ByteArray, isKeyFrame: Boolean, timestampMs: Long) -> Unit
) {
    private var mediaCodec: MediaCodec? = null
    private var inputSurface: Surface? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var drainJob: Job? = null
    @Volatile
    private var paused = false

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun updateBitrateKbps(newBitrateKbps: Int) {
        val codec = mediaCodec ?: return
        try {
            val params = Bundle().apply {
                putInt(MediaCodec.PARAMETER_KEY_VIDEO_BITRATE, newBitrateKbps * 1000)
            }
            codec.setParameters(params)
        } catch (_: Exception) {
        }
    }

    fun start(scope: CoroutineScope) {
        val width = streamSettings.resolution.width
        val height = streamSettings.resolution.height
        val fps = streamSettings.fps.value
        val bitrateBps = streamSettings.effectiveBitrateKbps * 1000

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(
                MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
            )
            setInteger(MediaFormat.KEY_BIT_RATE, bitrateBps)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            setInteger(
                MediaFormat.KEY_BITRATE_MODE,
                MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR
            )
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val surface = codec.createInputSurface()
        codec.start()

        mediaCodec = codec
        inputSurface = surface

        virtualDisplay = mediaProjection.createVirtualDisplay(
            "GamingLiveStudio_Screen",
            width,
            height,
            densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            surface,
            null,
            null
        )

        drainJob = scope.launch(Dispatchers.IO) {
            val bufferInfo = MediaCodec.BufferInfo()
            var configSent = false
            val startTimeUs = System.nanoTime() / 1000L

            while (isActive) {
                val activeCodec = mediaCodec ?: break
                val outIndex = try {
                    activeCodec.dequeueOutputBuffer(bufferInfo, 10_000)
                } catch (_: Exception) {
                    break
                }

                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFormat = activeCodec.outputFormat
                        val csd0 = outFormat.getByteBuffer("csd-0")
                        val csd1 = outFormat.getByteBuffer("csd-1")
                        if (csd0 != null && csd1 != null && !configSent) {
                            val sps = ByteArray(csd0.remaining()).also { csd0.get(it) }
                            val pps = ByteArray(csd1.remaining()).also { csd1.get(it) }
                            onVideoConfig(sps, pps)
                            configSent = true
                        }
                    }
                    outIndex >= 0 -> {
                        val encoded = activeCodec.getOutputBuffer(outIndex)
                        if (encoded != null && bufferInfo.size > 0) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            val data = ByteArray(bufferInfo.size)
                            encoded.get(data)

                            val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (!isConfig && !paused) {
                                val isKeyFrame = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME) != 0
                                val ptsMs = ((bufferInfo.presentationTimeUs - startTimeUs).coerceAtLeast(0L)) / 1000L
                                onVideoFrame(data, isKeyFrame, ptsMs)
                            }
                        }
                        activeCodec.releaseOutputBuffer(outIndex, false)
                    }
                }
            }
        }
    }

    fun stop() {
        drainJob?.cancel()
        drainJob = null
        try {
            virtualDisplay?.release()
        } catch (_: Exception) {
        } finally {
            virtualDisplay = null
        }
        try {
            mediaCodec?.stop()
            mediaCodec?.release()
        } catch (_: Exception) {
        } finally {
            mediaCodec = null
        }
        try {
            inputSurface?.release()
        } catch (_: Exception) {
        } finally {
            inputSurface = null
        }
    }
}
