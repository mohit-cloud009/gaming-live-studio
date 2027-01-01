package com.gaminglivestudio.app.domain.model

enum class LiveMode(val label: String) {
    CAMERA("CAMERA"),
    SCREEN("SCREEN"),
    VTUBER("VTUBER")
}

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

enum class StreamOrientation(val label: String) {
    LANDSCAPE("Landscape"),
    PORTRAIT("Portrait")
}

enum class CameraFacing {
    FRONT,
    REAR
}

enum class CameraShape(val label: String) {
    CIRCLE("Circle"),
    RECTANGLE("Rectangle"),
    ROUNDED_RECTANGLE("Rounded")
}

enum class CameraEffect(val label: String) {
    NONE("Natural"),
    VIVID("Vivid"),
    WARM("Warm"),
    COOL("Cool"),
    MONO("Mono")
}

enum class StreamingPlatform(
    val displayName: String,
    val defaultRtmpUrl: String,
    val chatApiNote: String
) {
    YOUTUBE(
        displayName = "YouTube",
        defaultRtmpUrl = "rtmp://a.rtmp.youtube.com/live2",
        chatApiNote = "YouTube Data API v3 liveChat/messages (requires API key & liveChatId)"
    ),
    TWITCH(
        displayName = "Twitch",
        defaultRtmpUrl = "rtmp://live.twitch.tv/app",
        chatApiNote = "Twitch IRC (irc.chat.twitch.tv:6667) with channel name"
    ),
    KICK(
        displayName = "Kick",
        defaultRtmpUrl = "rtmp://fa723fc1b171.global-contribute.live-video.net/app",
        chatApiNote = "Custom RTMP ingest from Kick Creator Dashboard"
    ),
    CUSTOM(
        displayName = "Custom RTMP",
        defaultRtmpUrl = "",
        chatApiNote = "Custom RTMP ingest server"
    )
}

enum class StreamPrivacy(val label: String) {
    PUBLIC("Public"),
    UNLISTED("Unlisted"),
    PRIVATE("Private")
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

enum class MultistreamMode(val label: String) {
    DIRECT_MULTI_OUTPUT("Direct Multi-Output"),
    SERVER_RELAY("Server-Side Relay")
}

data class MultistreamDestination(
    val platform: StreamingPlatform,
    val enabled: Boolean = false,
    val rtmpUrl: String = "",
    val hasStreamKey: Boolean = false,
    val customBitrateKbps: Int = 0, // 0 = inherit global
    val status: StreamState = StreamState.IDLE,
    val lastError: String? = null
)

data class StreamSetupMetadata(
    val title: String = "Mobile Gaming Live Stream",
    val description: String = "Streaming live from Gaming Live Studio",
    val category: String = "Gaming",
    val privacy: StreamPrivacy = StreamPrivacy.PUBLIC,
    val thumbnailUri: String = ""
)

data class StreamSettings(
    val resolution: VideoResolution = VideoResolution.RES_720P,
    val fps: StreamFps = StreamFps.FPS_30,
    val bitratePreset: BitratePreset = BitratePreset.KBPS_2000,
    val customBitrateKbps: Int = 2500,
    val audioBitrateKbps: Int = 128,
    val audioSampleRateHz: Int = 44100,
    val keyframeIntervalSec: Int = 2,
    val orientation: StreamOrientation = StreamOrientation.LANDSCAPE,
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
    val musicVolume: Float = 0.5f,
    val sampleRateHz: Int = 44100
)

data class CameraOverlayConfig(
    val enabled: Boolean = true,
    val facing: CameraFacing = CameraFacing.FRONT,
    val shape: CameraShape = CameraShape.CIRCLE,
    val xFraction: Float = 0.76f,
    val yFraction: Float = 0.66f,
    val sizeFraction: Float = 0.24f,
    val borderColorHex: Long = 0xFFFF642D,
    val borderWidthDp: Float = 2.5f,
    val torchEnabled: Boolean = false,
    val zoomRatio: Float = 0f,
    val exposureIndex: Int = 0,
    val effect: CameraEffect = CameraEffect.NONE
)

enum class OverlayType(val label: String) {
    CAMERA("Camera"),
    SCREEN("Screen"),
    IMAGE("Image"),
    VIDEO("Video"),
    GIF("GIF"),
    TEXT("Text"),
    CHAT("Chat"),
    WEB_PAGE("Web Page"),
    QR_CODE("QR Code"),
    PNG_AVATAR("PNG Avatar"),
    MUSIC("Music")
}

data class OverlayElement(
    val id: Long = 0L,
    val sceneId: Long,
    val name: String,
    val type: OverlayType,
    val content: String,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val opacity: Float = 1.0f,
    val zOrder: Int = 0,
    val locked: Boolean = false,
    val visible: Boolean = true,
    val textColorHex: Long = 0xFFFFFFFF,
    val backgroundColorHex: Long = 0x88101114,
    val fontSizeSp: Int = 14,
    val marqueeEnabled: Boolean = false
)

data class SceneConfig(
    val id: Long = 0L,
    val name: String,
    val isActive: Boolean = false,
    val sortOrder: Int = 0,
    val showScreenCapture: Boolean = true,
    val showCamera: Boolean = true,
    val showChatOverlay: Boolean = true,
    val backgroundColorHex: Long = 0xFF101114,
    val statusBannerText: String = ""
)

enum class VTuberExpression(val label: String) {
    NEUTRAL("Neutral"),
    HAPPY("Happy"),
    HYPE("Hype")
}

data class VTuberState(
    val phase: Int = 1,
    val expression: VTuberExpression = VTuberExpression.NEUTRAL,
    val mouthOpenLevel: Float = 0f, // 0f..1f driven by live mic amplitude
    val neutralAvatarUri: String = "",
    val happyAvatarUri: String = "",
    val hypeAvatarUri: String = "",
    val customBackgroundColorHex: Long = 0xFF151822,
    val customBackgroundUri: String = ""
)

enum class AlertType(val label: String) {
    NEW_FOLLOWER("New Follower"),
    NEW_SUBSCRIBER("New Subscriber"),
    DONATION("Donation"),
    MEMBERSHIP("Membership"),
    SUPER_CHAT("Super Chat")
}

data class AlertConfig(
    val type: AlertType,
    val enabled: Boolean = false,
    val templateText: String,
    val durationSeconds: Int = 5,
    val alertImageUri: String = "",
    val alertSoundUri: String = "",
    val browserAlertUrl: String = ""
)

data class ActiveAlertEvent(
    val type: AlertType,
    val username: String,
    val amountOrTier: String = "",
    val message: String = ""
)

data class ChatMessage(
    val id: String,
    val username: String,
    val message: String,
    val platform: StreamingPlatform,
    val timestampMillis: Long,
    val badgeColorHex: Long = 0xFFFF642D,
    val avatarUrl: String = "",
    val highlighted: Boolean = false
)

data class ChatOverlaySettings(
    val enabled: Boolean = true,
    val maxVisibleMessages: Int = 6,
    val fontSizeSp: Int = 12,
    val backgroundOpacity: Float = 0.55f,
    val messageDurationSec: Int = 0, // 0 = persistent
    val showPlatformBadge: Boolean = true,
    val ttsEnabled: Boolean = false,
    val twitchChannel: String = "",
    val youtubeLiveChatId: String = ""
)

enum class AssetCategory(val label: String) {
    MEDIA("Media"),
    MUSIC("Music"),
    TEXT("Text"),
    WIDGETS("Widgets"),
    WEB("Web"),
    PLAYLISTS("Playlists"),
    QR_CODES("QR Codes")
}

data class StudioAsset(
    val id: Long = 0L,
    val category: AssetCategory,
    val name: String,
    val uriOrContent: String,
    val mimeType: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class OverlayPreset(
    val id: Long = 0L,
    val name: String,
    val createdAtMillis: Long = System.currentTimeMillis()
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
    val viewerCount: Int? = null,
    val networkQuality: NetworkQuality = NetworkQuality.GOOD,
    val reconnectAttempts: Int = 0,
    val lastError: String? = null,
    val micActive: Boolean = false,
    val internalAudioActive: Boolean = false,
    val internalAudioSupported: Boolean = true,
    val cameraActive: Boolean = false,
    val isRecording: Boolean = false,
    val recordingDurationSeconds: Long = 0L
)

data class RecordingFileInfo(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long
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
