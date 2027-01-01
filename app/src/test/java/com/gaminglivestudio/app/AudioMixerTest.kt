package com.gaminglivestudio.app

import com.gaminglivestudio.app.streaming.audio.AudioMixer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioMixerTest {

    @Test
    fun mixPcm16_combinesMicAndInternalWithGains() {
        val mic = shortArrayOf(1000, -2000, 500)
        val internal = shortArrayOf(2000, -1000, 500)

        val mixed = AudioMixer.mixPcm16(
            micSamples = mic,
            micEnabled = true,
            micVolume = 1.0f,
            internalSamples = internal,
            internalEnabled = true,
            internalVolume = 0.5f,
            sampleCount = 3
        )

        assertArrayEquals(shortArrayOf(2000, -2500, 750), mixed)
    }

    @Test
    fun mixPcm16_clampsSaturationWithoutOverflow() {
        val mic = shortArrayOf(30000, -30000)
        val internal = shortArrayOf(30000, -30000)

        val mixed = AudioMixer.mixPcm16(
            micSamples = mic,
            micEnabled = true,
            micVolume = 1.0f,
            internalSamples = internal,
            internalEnabled = true,
            internalVolume = 1.0f,
            sampleCount = 2
        )

        assertEquals(Short.MAX_VALUE, mixed[0])
        assertEquals(Short.MIN_VALUE, mixed[1])
    }

    @Test
    fun mixPcm16_mutesDisabledChannels() {
        val mic = shortArrayOf(4000, 4000)
        val internal = shortArrayOf(1000, 1000)

        val mixed = AudioMixer.mixPcm16(
            micSamples = mic,
            micEnabled = false,
            micVolume = 1.0f,
            internalSamples = internal,
            internalEnabled = true,
            internalVolume = 1.0f,
            sampleCount = 2
        )

        assertArrayEquals(shortArrayOf(1000, 1000), mixed)
    }

    @Test
    fun shortsAndLittleEndianBytes_roundTrip() {
        val original = shortArrayOf(0, 1234, -5678, Short.MAX_VALUE, Short.MIN_VALUE)
        val bytes = AudioMixer.shortsToLittleEndianBytes(original)
        val decoded = AudioMixer.littleEndianBytesToShorts(bytes)
        assertArrayEquals(original, decoded)
    }
}
