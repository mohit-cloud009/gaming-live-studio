package com.gaminglivestudio.app.domain.model

enum class VideoResolution(val label: String, val width: Int, val height: Int) {
    RES_480P("480p", 854, 480),
    RES_720P("720p", 1280, 720),
    RES_1080P("1080p", 1920, 1080)
}

enum class StreamFps(val value: Int, val label: String) {
    FPS_24(24, "24 FPS"),
    FPS_30(30, "30 FPS"),
    FPS_60(60, "60 FPS")
}

enum class BitratePreset(val kbps: Int, val label: String) {
    KBPS_500(500, "500 Kbps"),
    KBPS_1000(1000, "1000 Kbps"),
    KBPS_2000(2000, "2000 Kbps"),
    KBPS_3000(3000, "3000 Kbps"),
    KBPS_4000(4000, "4000 Kbps"),
    CUSTOM(-1, "Custom")
}

enum class CameraFacing {
    FRONT,
    REAR
}

enum class CameraShape {
    RECTANGLE,
    CIRCLE
}

enum class StreamingPlatform(
    val displayName: String,
    val defaultRtmpUrl: String,
    val chatApiNote: String
) {
    YOUTUBE(
        displayName = "YouTube Live",
        defaultRtmpUrl = "rtmp://a.rtmp.youtube.com/live2",
        chatApiNote = "Requires YouTube Data API v3 OAuth/API key & LiveChatId"
    ),
    TWITCH(
        displayName = "Twitch",
        defaultRtmpUrl = "rtmp://live.twitch.tv/app",
        chatApiNote = "Connects via Twitch IRC (irc.chat.twitch.tv:6697) with channel name"
    ),
    KICK(
        displayName = "Kick",
        defaultRtmpUrl = "rtmp://fa723fc1b171.global-contribute.live-video.net/app",
        chatApiNote = "RTMP ingest configured via Kick Creator Dashboard stream URL & key"
    ),
    CUSTOM(
        displayName = "Custom RTMP",
        defaultRtmpUrl = "",
        chatApiNote = "Custom RTMP ingest server"
    )
}

enum class StreamState {
    IDLE,
    PREPARING,
    CONNECTING,
    LIVE,
    PAUSED,
    RECONNECTING,
    ERROR
}

enum class NetworkQuality(val label: String) {
    EXCELLENT("Excellent"),
    GOOD("Good"),
    FAIR("Fair"),
    POOR("Poor"),
    OFFLINE("Offline")
}

data class StreamSettings(
    val resolution: VideoResolution = VideoResolution.RES_720P,
    val fps: StreamFps = StreamFps.FPS_30,
    val bitratePreset: BitratePreset = BitratePreset.KBPS_2000,
    val customBitrateKbps: Int = 2500,
    val adaptiveBitrateEnabled: Boolean = true,
    val autoReconnectEnabled: Boolean = true
) {
    val effectiveBitrateKbps: Int
        get() = if (bitratePreset == BitratePreset.CUSTOM) {
            customBitrateKbps.coerceIn(300, 12000)
        } else {
            bitratePreset.kbps
        }
}

data class AudioSettings(
    val micEnabled: Boolean = true,
    val internalAudioEnabled: Boolean = true,
    val micVolume: Float = 1.0f,
    val internalAudioVolume: Float = 0.85f,
    val sampleRateHz: Int = 44100
)

data class CameraOverlayConfig(
    val enabled: Boolean = true,
    val facing: CameraFacing = CameraFacing.FRONT,
    val shape: CameraShape = CameraShape.CIRCLE,
    val xFraction: Float = 0.76f,
    val yFraction: Float = 0.68f,
    val sizeFraction: Float = 0.24f
)

enum class OverlayType {
    TEXT,
    IMAGE,
    LOGO,
    GIF
}

data class OverlayElement(
    val id: Long = 0L,
    val sceneId: Long,
    val name: String,
    val type: OverlayType,
    val content: String, // text content or URI string for image/logo/gif
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val opacity: Float = 1.0f,
    val zOrder: Int = 0,
    val textColorHex: Long = 0xFFFFFFFF,
    val backgroundColorHex: Long = 0x88101114
)

data class SceneConfig(
    val id: Long = 0L,
    val name: String,
    val isActive: Boolean = false,
    val showScreenCapture: Boolean = true,
    val showCamera: Boolean = true,
    val showChatOverlay: Boolean = true,
    val backgroundColorHex: Long = 0xFF101114,
    val statusBannerText: String = ""
)

data class ChatMessage(
    val id: String,
    val username: String,
    val message: String,
    val platform: StreamingPlatform,
    val timestampMillis: Long,
    val badgeColorHex: Long = 0xFFFF642D
)

data class ChatOverlaySettings(
    val enabled: Boolean = true,
    val maxVisibleMessages: Int = 6,
    val fontSizeSp: Int = 12,
    val backgroundOpacity: Float = 0.55f,
    val showPlatformBadge: Boolean = true,
    val twitchChannel: String = "",
    val youtubeLiveChatId: String = ""
)

data class PlatformCredential(
    val platform: StreamingPlatform,
    val rtmpUrl: String,
    val maskedStreamKey: String,
    val hasStreamKey: Boolean
)

data class StreamHealthMetrics(
    val state: StreamState = StreamState.IDLE,
    val durationSeconds: Long = 0L,
    val currentFps: Float = 0f,
    val currentBitrateKbps: Int = 0,
    val droppedFrames: Int = 0,
    val networkQuality: NetworkQuality = NetworkQuality.GOOD,
    val reconnectAttempts: Int = 0,
    val lastError: String? = null,
    val micActive: Boolean = false,
    val internalAudioActive: Boolean = false,
    val internalAudioSupported: Boolean = true,
    val cameraActive: Boolean = false
)

data class RecentStreamRecord(
    val id: Long = 0L,
    val title: String,
    val platformName: String,
    val startedAtMillis: Long,
    val durationSeconds: Long,
    val resolutionLabel: String,
    val averageBitrateKbps: Int,
    val droppedFrames: Int
)
