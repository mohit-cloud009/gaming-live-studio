package com.gaminglivestudio.app

import com.gaminglivestudio.app.data.security.SecureCredentialStore
import com.gaminglivestudio.app.domain.model.BitratePreset
import com.gaminglivestudio.app.domain.model.NetworkQuality
import com.gaminglivestudio.app.domain.model.StreamFps
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.domain.model.VideoResolution
import com.gaminglivestudio.app.domain.recommender.StreamSettingsRecommender
import com.gaminglivestudio.app.streaming.chat.LiveChatConnector
import com.gaminglivestudio.app.streaming.rtmp.RtmpEndpoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformAndRecommenderTest {

    @Test
    fun rtmpEndpointParse_handlesRtmpAndRtmps() {
        val yt = RtmpEndpoint.parse("rtmp://a.rtmp.youtube.com/live2/abcd-1234")
        assertEquals("a.rtmp.youtube.com", yt.host)
        assertEquals(1935, yt.port)
        assertEquals("live2", yt.app)
        assertEquals("abcd-1234", yt.streamKey)
        assertEquals(false, yt.useTls)

        val tls = RtmpEndpoint.parse("rtmps://live.example.com:8443/app/stream1")
        assertEquals(8443, tls.port)
        assertTrue(tls.useTls)
    }

    @Test
    fun maskKey_neverExposesFullKey() {
        val masked = SecureCredentialStore.maskKey("live_987654321_secret")
        assertTrue(masked.endsWith("cret"))
        assertTrue(!masked.contains("987654321"))
        assertEquals("Not configured", SecureCredentialStore.maskKey(""))
    }

    @Test
    fun recommender_selectsHighSettingsForStrongDeviceAndNetwork() {
        val res = StreamSettingsRecommender.computeRecommendation(
            totalRamGb = 8.0,
            cpuCores = 8,
            estimatedUploadKbps = 6500,
            networkQuality = NetworkQuality.EXCELLENT
        )
        assertEquals(VideoResolution.RES_1080P, res.settings.resolution)
        assertEquals(StreamFps.FPS_60, res.settings.fps)
        assertEquals(BitratePreset.KBPS_4000, res.settings.bitratePreset)
    }

    @Test
    fun recommender_scalesDownForConstrainedNetwork() {
        val res = StreamSettingsRecommender.computeRecommendation(
            totalRamGb = 4.0,
            cpuCores = 6,
            estimatedUploadKbps = 900,
            networkQuality = NetworkQuality.POOR
        )
        assertEquals(VideoResolution.RES_480P, res.settings.resolution)
        assertEquals(StreamFps.FPS_24, res.settings.fps)
        assertEquals(BitratePreset.KBPS_500, res.settings.bitratePreset)
    }

    @Test
    fun streamSettings_clampsCustomBitrate() {
        val low = StreamSettings(bitratePreset = BitratePreset.CUSTOM, customBitrateKbps = 50)
        assertEquals(300, low.effectiveBitrateKbps)
        val high = StreamSettings(bitratePreset = BitratePreset.CUSTOM, customBitrateKbps = 50000)
        assertEquals(12000, high.effectiveBitrateKbps)
    }

    @Test
    fun twitchIrcParser_extractsUsernameAndMessage() {
        val msg = LiveChatConnector.parseTwitchPrivMsg(
            ":progamer99!progamer99@progamer99.tmi.twitch.tv PRIVMSG #channel :GGWP nice clutch!"
        )
        assertNotNull(msg)
        assertEquals("progamer99", msg!!.username)
        assertEquals("GGWP nice clutch!", msg.message)
        assertEquals(StreamingPlatform.TWITCH, msg.platform)
    }
}
