package com.gaminglivestudio.app.streaming.rtmp

import java.io.ByteArrayOutputStream

/**
 * Builds FLV video and audio tag payloads compatible with RTMP streaming servers
 * (YouTube Live, Twitch, Kick, Nginx-RTMP, SRS).
 */
object FlvMuxer {

    /**
     * Strips Annex-B start codes (0x000001 or 0x00000001) and splits into raw NAL units.
     */
    fun extractNalUnits(annexBData: ByteArray): List<ByteArray> {
        val nalus = mutableListOf<ByteArray>()
        var i = 0
        var naluStart = -1

        while (i < annexBData.size - 2) {
            val isThreeByte = annexBData[i] == 0.toByte() &&
                annexBData[i + 1] == 0.toByte() &&
                annexBData[i + 2] == 1.toByte()
            val isFourByte = i < annexBData.size - 3 &&
                annexBData[i] == 0.toByte() &&
                annexBData[i + 1] == 0.toByte() &&
                annexBData[i + 2] == 0.toByte() &&
                annexBData[i + 3] == 1.toByte()

            if (isFourByte || isThreeByte) {
                if (naluStart >= 0 && i > naluStart) {
                    nalus.add(annexBData.copyOfRange(naluStart, i))
                }
                val scLen = if (isFourByte) 4 else 3
                naluStart = i + scLen
                i += scLen
            } else {
                i++
            }
        }

        if (naluStart >= 0 && naluStart < annexBData.size) {
            nalus.add(annexBData.copyOfRange(naluStart, annexBData.size))
        } else if (nalus.isEmpty() && annexBData.isNotEmpty()) {
            nalus.add(annexBData)
        }
        return nalus
    }

    /**
     * Builds an FLV AVC Sequence Header (AVCDecoderConfigurationRecord) from SPS and PPS NALUs.
     */
    fun buildAvcSequenceHeader(spsRaw: ByteArray, ppsRaw: ByteArray): ByteArray {
        val sps = extractNalUnits(spsRaw).firstOrNull() ?: spsRaw
        val pps = extractNalUnits(ppsRaw).firstOrNull() ?: ppsRaw

        val out = ByteArrayOutputStream(16 + sps.size + pps.size)
        // FLV VideoTagHeader: FrameType=1 (keyframe), CodecID=7 (AVC) -> 0x17
        out.write(0x17)
        // AVCPacketType = 0 (AVC sequence header)
        out.write(0x00)
        // CompositionTime = 0 (3 bytes)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)

        // AVCDecoderConfigurationRecord
        out.write(0x01) // configurationVersion
        out.write(if (sps.size > 1) sps[1].toInt() and 0xFF else 0x42) // AVCProfileIndication
        out.write(if (sps.size > 2) sps[2].toInt() and 0xFF else 0x00) // profile_compatibility
        out.write(if (sps.size > 3) sps[3].toInt() and 0xFF else 0x1E) // AVCLevelIndication
        out.write(0xFF) // lengthSizeMinusOne = 3 (4-byte NALU lengths)
        out.write(0xE1) // numOfSequenceParameterSets = 1

        out.write((sps.size ushr 8) and 0xFF)
        out.write(sps.size and 0xFF)
        out.write(sps)

        out.write(0x01) // numOfPictureParameterSets = 1
        out.write((pps.size ushr 8) and 0xFF)
        out.write(pps.size and 0xFF)
        out.write(pps)

        return out.toByteArray()
    }

    /**
     * Builds an FLV AVC Video Frame from an Annex-B encoded H.264 buffer.
     */
    fun buildAvcVideoFrame(annexBFrame: ByteArray, isKeyFrame: Boolean): ByteArray {
        val nalus = extractNalUnits(annexBFrame)
        val out = ByteArrayOutputStream(annexBFrame.size + 16)

        // FrameType: 1 = keyframe (0x17), 2 = interframe (0x27)
        out.write(if (isKeyFrame) 0x17 else 0x27)
        // AVCPacketType = 1 (AVC NALU)
        out.write(0x01)
        // CompositionTime = 0
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)

        for (nalu in nalus) {
            val len = nalu.size
            out.write((len ushr 24) and 0xFF)
            out.write((len ushr 16) and 0xFF)
            out.write((len ushr 8) and 0xFF)
            out.write(len and 0xFF)
            out.write(nalu)
        }
        return out.toByteArray()
    }

    /**
     * Builds an FLV AAC Sequence Header from MediaCodec AudioSpecificConfig (csd-0).
     */
    fun buildAacSequenceHeader(audioSpecificConfig: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(2 + audioSpecificConfig.size)
        // SoundFormat=10 (AAC), SoundRate=3 (44kHz), SoundSize=1 (16-bit), SoundType=1 (Stereo) -> 0xAF
        out.write(0xAF)
        // AACPacketType = 0 (AAC sequence header)
        out.write(0x00)
        out.write(audioSpecificConfig)
        return out.toByteArray()
    }

    /**
     * Builds an FLV AAC Raw Audio Frame.
     */
    fun buildAacAudioFrame(aacPayload: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(2 + aacPayload.size)
        out.write(0xAF)
        // AACPacketType = 1 (AAC raw)
        out.write(0x01)
        out.write(aacPayload)
        return out.toByteArray()
    }
}
