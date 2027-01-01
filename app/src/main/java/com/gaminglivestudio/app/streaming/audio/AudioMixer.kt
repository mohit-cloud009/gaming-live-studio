package com.gaminglivestudio.app.streaming.audio

import kotlin.math.roundToInt

/**
 * Pure PCM 16-bit audio mixer for combining microphone and internal playback audio
 * with independent volume scaling and saturation clamping.
 */
object AudioMixer {

    fun mixPcm16(
        micSamples: ShortArray?,
        micEnabled: Boolean,
        micVolume: Float,
        internalSamples: ShortArray?,
        internalEnabled: Boolean,
        internalVolume: Float,
        sampleCount: Int
    ): ShortArray {
        val output = ShortArray(sampleCount)
        val micGain = if (micEnabled) micVolume.coerceIn(0f, 2.0f) else 0f
        val intGain = if (internalEnabled) internalVolume.coerceIn(0f, 2.0f) else 0f

        for (i in 0 until sampleCount) {
            val micVal = if (micSamples != null && i < micSamples.size) {
                (micSamples[i] * micGain).roundToInt()
            } else {
                0
            }
            val intVal = if (internalSamples != null && i < internalSamples.size) {
                (internalSamples[i] * intGain).roundToInt()
            } else {
                0
            }
            val summed = micVal + intVal
            output[i] = summed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return output
    }

    fun shortsToLittleEndianBytes(samples: ShortArray, count: Int = samples.size): ByteArray {
        val bytes = ByteArray(count * 2)
        for (i in 0 until count) {
            val s = samples[i].toInt()
            bytes[i * 2] = (s and 0xFF).toByte()
            bytes[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
        }
        return bytes
    }

    fun littleEndianBytesToShorts(bytes: ByteArray, byteCount: Int = bytes.size): ShortArray {
        val sampleCount = byteCount / 2
        val shorts = ShortArray(sampleCount)
        for (i in 0 until sampleCount) {
            val lo = bytes[i * 2].toInt() and 0xFF
            val hi = bytes[i * 2 + 1].toInt() shl 8
            shorts[i] = (lo or hi).toShort()
        }
        return shorts
    }
}
