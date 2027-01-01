package com.gaminglivestudio.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.BitratePreset
import com.gaminglivestudio.app.domain.model.CameraEffect
import com.gaminglivestudio.app.domain.model.CameraFacing
import com.gaminglivestudio.app.domain.model.CameraOverlayConfig
import com.gaminglivestudio.app.domain.model.CameraShape
import com.gaminglivestudio.app.domain.model.ChatOverlaySettings
import com.gaminglivestudio.app.domain.model.LiveMode
import com.gaminglivestudio.app.domain.model.MultistreamMode
import com.gaminglivestudio.app.domain.model.StreamFps
import com.gaminglivestudio.app.domain.model.StreamOrientation
import com.gaminglivestudio.app.domain.model.StreamPrivacy
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamSetupMetadata
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.domain.model.VideoResolution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "studio_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LIVE_MODE = stringPreferencesKey("live_mode")
        val RESOLUTION = stringPreferencesKey("video_resolution")
        val FPS = intPreferencesKey("stream_fps")
        val BITRATE_PRESET = stringPreferencesKey("bitrate_preset")
        val CUSTOM_BITRATE_KBPS = intPreferencesKey("custom_bitrate_kbps")
        val AUDIO_BITRATE_KBPS = intPreferencesKey("audio_bitrate_kbps")
        val AUDIO_SAMPLE_RATE = intPreferencesKey("audio_sample_rate")
        val KEYFRAME_INTERVAL = intPreferencesKey("keyframe_interval")
        val ORIENTATION = stringPreferencesKey("stream_orientation")
        val ADAPTIVE_BITRATE = booleanPreferencesKey("adaptive_bitrate")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")

        val MIC_ENABLED = booleanPreferencesKey("mic_enabled")
        val INTERNAL_AUDIO_ENABLED = booleanPreferencesKey("internal_audio_enabled")
        val MIC_VOLUME = floatPreferencesKey("mic_volume")
        val INTERNAL_AUDIO_VOLUME = floatPreferencesKey("internal_audio_volume")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")

        val CAMERA_ENABLED = booleanPreferencesKey("camera_enabled")
        val CAMERA_FACING = stringPreferencesKey("camera_facing")
        val CAMERA_SHAPE = stringPreferencesKey("camera_shape")
        val CAMERA_X = floatPreferencesKey("camera_x")
        val CAMERA_Y = floatPreferencesKey("camera_y")
        val CAMERA_SIZE = floatPreferencesKey("camera_size")
        val CAMERA_BORDER_COLOR = longPreferencesKey("camera_border_color")
        val CAMERA_BORDER_WIDTH = floatPreferencesKey("camera_border_width")
        val CAMERA_EFFECT = stringPreferencesKey("camera_effect")

        val SELECTED_PLATFORM = stringPreferencesKey("selected_platform")
        val STREAM_TITLE = stringPreferencesKey("stream_title")
        val STREAM_DESCRIPTION = stringPreferencesKey("stream_description")
        val STREAM_CATEGORY = stringPreferencesKey("stream_category")
        val STREAM_PRIVACY = stringPreferencesKey("stream_privacy")
        val STREAM_THUMBNAIL = stringPreferencesKey("stream_thumbnail")

        val CHAT_ENABLED = booleanPreferencesKey("chat_enabled")
        val CHAT_MAX_MESSAGES = intPreferencesKey("chat_max_messages")
        val CHAT_FONT_SIZE = intPreferencesKey("chat_font_size")
        val CHAT_BG_OPACITY = floatPreferencesKey("chat_bg_opacity")
        val CHAT_DURATION_SEC = intPreferencesKey("chat_duration_sec")
        val CHAT_SHOW_BADGE = booleanPreferencesKey("chat_show_badge")
        val CHAT_TTS_ENABLED = booleanPreferencesKey("chat_tts_enabled")
        val TWITCH_CHANNEL = stringPreferencesKey("twitch_channel")
        val YOUTUBE_LIVE_CHAT_ID = stringPreferencesKey("youtube_live_chat_id")

        val MULTISTREAM_MODE = stringPreferencesKey("multistream_mode")
        val RELAY_SERVER_URL = stringPreferencesKey("relay_server_url")

        val HIDE_SENSITIVE_NOTIFICATIONS = booleanPreferencesKey("hide_sensitive_notifications")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    }

    val liveMode: Flow<LiveMode> = context.dataStore.data.map { prefs ->
        LiveMode.entries.firstOrNull { it.name == prefs[Keys.LIVE_MODE] } ?: LiveMode.SCREEN
    }

    val streamSettings: Flow<StreamSettings> = context.dataStore.data.map { prefs ->
        StreamSettings(
            resolution = VideoResolution.entries.firstOrNull {
                it.name == prefs[Keys.RESOLUTION]
            } ?: VideoResolution.RES_720P,
            fps = StreamFps.entries.firstOrNull {
                it.value == prefs[Keys.FPS]
            } ?: StreamFps.FPS_30,
            bitratePreset = BitratePreset.entries.firstOrNull {
                it.name == prefs[Keys.BITRATE_PRESET]
            } ?: BitratePreset.KBPS_2000,
            customBitrateKbps = prefs[Keys.CUSTOM_BITRATE_KBPS] ?: 2500,
            audioBitrateKbps = prefs[Keys.AUDIO_BITRATE_KBPS] ?: 128,
            audioSampleRateHz = prefs[Keys.AUDIO_SAMPLE_RATE] ?: 44100,
            keyframeIntervalSec = prefs[Keys.KEYFRAME_INTERVAL] ?: 2,
            orientation = StreamOrientation.entries.firstOrNull {
                it.name == prefs[Keys.ORIENTATION]
            } ?: StreamOrientation.LANDSCAPE,
            adaptiveBitrateEnabled = prefs[Keys.ADAPTIVE_BITRATE] ?: true,
            autoReconnectEnabled = prefs[Keys.AUTO_RECONNECT] ?: true
        )
    }

    val audioSettings: Flow<AudioSettings> = context.dataStore.data.map { prefs ->
        AudioSettings(
            micEnabled = prefs[Keys.MIC_ENABLED] ?: true,
            internalAudioEnabled = prefs[Keys.INTERNAL_AUDIO_ENABLED] ?: true,
            micVolume = prefs[Keys.MIC_VOLUME] ?: 1.0f,
            internalAudioVolume = prefs[Keys.INTERNAL_AUDIO_VOLUME] ?: 0.85f,
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.5f,
            sampleRateHz = prefs[Keys.AUDIO_SAMPLE_RATE] ?: 44100
        )
    }

    val cameraConfig: Flow<CameraOverlayConfig> = context.dataStore.data.map { prefs ->
        CameraOverlayConfig(
            enabled = prefs[Keys.CAMERA_ENABLED] ?: true,
            facing = CameraFacing.entries.firstOrNull {
                it.name == prefs[Keys.CAMERA_FACING]
            } ?: CameraFacing.FRONT,
            shape = CameraShape.entries.firstOrNull {
                it.name == prefs[Keys.CAMERA_SHAPE]
            } ?: CameraShape.CIRCLE,
            xFraction = prefs[Keys.CAMERA_X] ?: 0.76f,
            yFraction = prefs[Keys.CAMERA_Y] ?: 0.66f,
            sizeFraction = prefs[Keys.CAMERA_SIZE] ?: 0.24f,
            borderColorHex = prefs[Keys.CAMERA_BORDER_COLOR] ?: 0xFFFF642D,
            borderWidthDp = prefs[Keys.CAMERA_BORDER_WIDTH] ?: 2.5f,
            effect = CameraEffect.entries.firstOrNull {
                it.name == prefs[Keys.CAMERA_EFFECT]
            } ?: CameraEffect.NONE
        )
    }

    val selectedPlatform: Flow<StreamingPlatform> = context.dataStore.data.map { prefs ->
        StreamingPlatform.entries.firstOrNull {
            it.name == prefs[Keys.SELECTED_PLATFORM]
        } ?: StreamingPlatform.YOUTUBE
    }

    val streamSetupMetadata: Flow<StreamSetupMetadata> = context.dataStore.data.map { prefs ->
        StreamSetupMetadata(
            title = prefs[Keys.STREAM_TITLE] ?: "Mobile Gaming Live Stream",
            description = prefs[Keys.STREAM_DESCRIPTION] ?: "Streaming live from Gaming Live Studio",
            category = prefs[Keys.STREAM_CATEGORY] ?: "Gaming",
            privacy = StreamPrivacy.entries.firstOrNull {
                it.name == prefs[Keys.STREAM_PRIVACY]
            } ?: StreamPrivacy.PUBLIC,
            thumbnailUri = prefs[Keys.STREAM_THUMBNAIL] ?: ""
        )
    }

    val chatSettings: Flow<ChatOverlaySettings> = context.dataStore.data.map { prefs ->
        ChatOverlaySettings(
            enabled = prefs[Keys.CHAT_ENABLED] ?: true,
            maxVisibleMessages = prefs[Keys.CHAT_MAX_MESSAGES] ?: 6,
            fontSizeSp = prefs[Keys.CHAT_FONT_SIZE] ?: 12,
            backgroundOpacity = prefs[Keys.CHAT_BG_OPACITY] ?: 0.55f,
            messageDurationSec = prefs[Keys.CHAT_DURATION_SEC] ?: 0,
            showPlatformBadge = prefs[Keys.CHAT_SHOW_BADGE] ?: true,
            ttsEnabled = prefs[Keys.CHAT_TTS_ENABLED] ?: false,
            twitchChannel = prefs[Keys.TWITCH_CHANNEL] ?: "",
            youtubeLiveChatId = prefs[Keys.YOUTUBE_LIVE_CHAT_ID] ?: ""
        )
    }

    val multistreamMode: Flow<MultistreamMode> = context.dataStore.data.map { prefs ->
        MultistreamMode.entries.firstOrNull {
            it.name == prefs[Keys.MULTISTREAM_MODE]
        } ?: MultistreamMode.DIRECT_MULTI_OUTPUT
    }

    val relayServerUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.RELAY_SERVER_URL] ?: ""
    }

    val hideSensitiveNotifications: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.HIDE_SENSITIVE_NOTIFICATIONS] ?: true
    }

    val keepScreenOn: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEEP_SCREEN_ON] ?: true
    }

    suspend fun updateLiveMode(mode: LiveMode) {
        context.dataStore.edit { it[Keys.LIVE_MODE] = mode.name }
    }

    suspend fun updateStreamSettings(settings: StreamSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RESOLUTION] = settings.resolution.name
            prefs[Keys.FPS] = settings.fps.value
            prefs[Keys.BITRATE_PRESET] = settings.bitratePreset.name
            prefs[Keys.CUSTOM_BITRATE_KBPS] = settings.customBitrateKbps
            prefs[Keys.AUDIO_BITRATE_KBPS] = settings.audioBitrateKbps
            prefs[Keys.AUDIO_SAMPLE_RATE] = settings.audioSampleRateHz
            prefs[Keys.KEYFRAME_INTERVAL] = settings.keyframeIntervalSec
            prefs[Keys.ORIENTATION] = settings.orientation.name
            prefs[Keys.ADAPTIVE_BITRATE] = settings.adaptiveBitrateEnabled
            prefs[Keys.AUTO_RECONNECT] = settings.autoReconnectEnabled
        }
    }

    suspend fun updateAudioSettings(settings: AudioSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MIC_ENABLED] = settings.micEnabled
            prefs[Keys.INTERNAL_AUDIO_ENABLED] = settings.internalAudioEnabled
            prefs[Keys.MIC_VOLUME] = settings.micVolume
            prefs[Keys.INTERNAL_AUDIO_VOLUME] = settings.internalAudioVolume
            prefs[Keys.MUSIC_VOLUME] = settings.musicVolume
        }
    }

    suspend fun updateCameraConfig(config: CameraOverlayConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CAMERA_ENABLED] = config.enabled
            prefs[Keys.CAMERA_FACING] = config.facing.name
            prefs[Keys.CAMERA_SHAPE] = config.shape.name
            prefs[Keys.CAMERA_X] = config.xFraction
            prefs[Keys.CAMERA_Y] = config.yFraction
            prefs[Keys.CAMERA_SIZE] = config.sizeFraction
            prefs[Keys.CAMERA_BORDER_COLOR] = config.borderColorHex
            prefs[Keys.CAMERA_BORDER_WIDTH] = config.borderWidthDp
            prefs[Keys.CAMERA_EFFECT] = config.effect.name
        }
    }

    suspend fun updateSelectedPlatform(platform: StreamingPlatform) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_PLATFORM] = platform.name
        }
    }

    suspend fun updateStreamSetupMetadata(meta: StreamSetupMetadata) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STREAM_TITLE] = meta.title
            prefs[Keys.STREAM_DESCRIPTION] = meta.description
            prefs[Keys.STREAM_CATEGORY] = meta.category
            prefs[Keys.STREAM_PRIVACY] = meta.privacy.name
            prefs[Keys.STREAM_THUMBNAIL] = meta.thumbnailUri
        }
    }

    suspend fun updateChatSettings(settings: ChatOverlaySettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CHAT_ENABLED] = settings.enabled
            prefs[Keys.CHAT_MAX_MESSAGES] = settings.maxVisibleMessages
            prefs[Keys.CHAT_FONT_SIZE] = settings.fontSizeSp
            prefs[Keys.CHAT_BG_OPACITY] = settings.backgroundOpacity
            prefs[Keys.CHAT_DURATION_SEC] = settings.messageDurationSec
            prefs[Keys.CHAT_SHOW_BADGE] = settings.showPlatformBadge
            prefs[Keys.CHAT_TTS_ENABLED] = settings.ttsEnabled
            prefs[Keys.TWITCH_CHANNEL] = settings.twitchChannel
            prefs[Keys.YOUTUBE_LIVE_CHAT_ID] = settings.youtubeLiveChatId
        }
    }

    suspend fun updateMultistreamConfig(mode: MultistreamMode, relayUrl: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MULTISTREAM_MODE] = mode.name
            prefs[Keys.RELAY_SERVER_URL] = relayUrl.trim()
        }
    }

    suspend fun updatePrivacySettings(hideNotifications: Boolean, keepScreenOn: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HIDE_SENSITIVE_NOTIFICATIONS] = hideNotifications
            prefs[Keys.KEEP_SCREEN_ON] = keepScreenOn
        }
    }
}
