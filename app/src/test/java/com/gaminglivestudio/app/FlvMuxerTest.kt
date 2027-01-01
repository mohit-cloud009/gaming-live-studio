package com.gaminglivestudio.app

import com.gaminglivestudio.app.streaming.rtmp.FlvMuxer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlvMuxerTest {

    @Test
    fun extractNalUnits_splitsFourAndThreeByteStartCodes() {
        val data = byteArrayOf(
            0x00, 0x00, 0x00, 0x01, 0x67, 0x42, 0x00, 0x1E,
            0x00, 0x00, 0x01, 0x68, 0xCE.toByte(), 0x3C
        )
        val nalus = FlvMuxer.extractNalUnits(data)
        assertEquals(2, nalus.size)
        assertEquals(0x67.toByte(), nalus[0][0])
        assertEquals(4, nalus[0].size)
        assertEquals(0x68.toByte(), nalus[1][0])
        assertEquals(3, nalus[1].size)
    }

    @Test
    fun buildAvcSequenceHeader_formatsValidFlvHeader() {
        val sps = byteArrayOf(0x00, 0x00, 0x00, 0x01, 0x67, 0x42, 0x00, 0x1F)
        val pps = byteArrayOf(0x00, 0x00, 0x00, 0x01, 0x68, 0xCE.toByte(), 0x3C)

        val tag = FlvMuxer.buildAvcSequenceHeader(sps, pps)
        assertEquals(0x17.toByte(), tag[0]) // Keyframe + AVC
        assertEquals(0x00.toByte(), tag[1]) // Sequence header
        assertEquals(0x01.toByte(), tag[5]) // AVCDecoderConfigurationRecord version 1
        assertEquals(0x42.toByte(), tag[6]) // Profile
    }

    @Test
    fun buildAvcVideoFrame_marksKeyframeAndInterframe() {
        val idr = byteArrayOf(0x00, 0x00, 0x00, 0x01, 0x65, 0x88.toByte(), 0x84.toByte())
        val keyTag = FlvMuxer.buildAvcVideoFrame(idr, isKeyFrame = true)
        val interTag = FlvMuxer.buildAvcVideoFrame(idr, isKeyFrame = false)

        assertEquals(0x17.toByte(), keyTag[0])
        assertEquals(0x01.toByte(), keyTag[1])
        assertEquals(0x27.toByte(), interTag[0])
        // 4-byte length prefix = 3
        assertEquals(3, keyTag[8].toInt())
    }

    @Test
    fun buildAacTags_haveExpectedFlvHeaders() {
        val seq = FlvMuxer.buildAacSequenceHeader(byteArrayOf(0x12, 0x10))
        assertEquals(0xAF.toByte(), seq[0])
        assertEquals(0x00.toByte(), seq[1])
        assertTrue(seq.size == 4)

        val frame = FlvMuxer.buildAacAudioFrame(byteArrayOf(0x01, 0x02, 0x03))
        assertEquals(0xAF.toByte(), frame[0])
        assertEquals(0x01.toByte(), frame[1])
        assertEquals(5, frame.size)
    }
}
