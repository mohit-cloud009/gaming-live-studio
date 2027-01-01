package com.gaminglivestudio.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.BitratePreset
import com.gaminglivestudio.app.domain.model.CameraFacing
import com.gaminglivestudio.app.domain.model.CameraOverlayConfig
import com.gaminglivestudio.app.domain.model.CameraShape
import com.gaminglivestudio.app.domain.model.ChatOverlaySettings
import com.gaminglivestudio.app.domain.model.StreamFps
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.domain.model.VideoResolution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "studio_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val RESOLUTION = stringPreferencesKey("video_resolution")
        val FPS = intPreferencesKey("stream_fps")
        val BITRATE_PRESET = stringPreferencesKey("bitrate_preset")
        val CUSTOM_BITRATE_KBPS = intPreferencesKey("custom_bitrate_kbps")
        val ADAPTIVE_BITRATE = booleanPreferencesKey("adaptive_bitrate")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")

        val MIC_ENABLED = booleanPreferencesKey("mic_enabled")
        val INTERNAL_AUDIO_ENABLED = booleanPreferencesKey("internal_audio_enabled")
        val MIC_VOLUME = floatPreferencesKey("mic_volume")
        val INTERNAL_AUDIO_VOLUME = floatPreferencesKey("internal_audio_volume")

        val CAMERA_ENABLED = booleanPreferencesKey("camera_enabled")
        val CAMERA_FACING = stringPreferencesKey("camera_facing")
        val CAMERA_SHAPE = stringPreferencesKey("camera_shape")
        val CAMERA_X = floatPreferencesKey("camera_x")
        val CAMERA_Y = floatPreferencesKey("camera_y")
        val CAMERA_SIZE = floatPreferencesKey("camera_size")

        val SELECTED_PLATFORM = stringPreferencesKey("selected_platform")
        val STREAM_TITLE = stringPreferencesKey("stream_title")

        val CHAT_ENABLED = booleanPreferencesKey("chat_enabled")
        val CHAT_MAX_MESSAGES = intPreferencesKey("chat_max_messages")
        val CHAT_FONT_SIZE = intPreferencesKey("chat_font_size")
        val CHAT_BG_OPACITY = floatPreferencesKey("chat_bg_opacity")
        val CHAT_SHOW_BADGE = booleanPreferencesKey("chat_show_badge")
        val TWITCH_CHANNEL = stringPreferencesKey("twitch_channel")
        val YOUTUBE_LIVE_CHAT_ID = stringPreferencesKey("youtube_live_chat_id")

        val HIDE_SENSITIVE_NOTIFICATIONS = booleanPreferencesKey("hide_sensitive_notifications")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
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
            adaptiveBitrateEnabled = prefs[Keys.ADAPTIVE_BITRATE] ?: true,
            autoReconnectEnabled = prefs[Keys.AUTO_RECONNECT] ?: true
        )
    }

    val audioSettings: Flow<AudioSettings> = context.dataStore.data.map { prefs ->
        AudioSettings(
            micEnabled = prefs[Keys.MIC_ENABLED] ?: true,
            internalAudioEnabled = prefs[Keys.INTERNAL_AUDIO_ENABLED] ?: true,
            micVolume = prefs[Keys.MIC_VOLUME] ?: 1.0f,
            internalAudioVolume = prefs[Keys.INTERNAL_AUDIO_VOLUME] ?: 0.85f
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
            yFraction = prefs[Keys.CAMERA_Y] ?: 0.68f,
            sizeFraction = prefs[Keys.CAMERA_SIZE] ?: 0.24f
        )
    }

    val selectedPlatform: Flow<StreamingPlatform> = context.dataStore.data.map { prefs ->
        StreamingPlatform.entries.firstOrNull {
            it.name == prefs[Keys.SELECTED_PLATFORM]
        } ?: StreamingPlatform.YOUTUBE
    }

    val streamTitle: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.STREAM_TITLE] ?: "Mobile Gaming Live Stream"
    }

    val chatSettings: Flow<ChatOverlaySettings> = context.dataStore.data.map { prefs ->
        ChatOverlaySettings(
            enabled = prefs[Keys.CHAT_ENABLED] ?: true,
            maxVisibleMessages = prefs[Keys.CHAT_MAX_MESSAGES] ?: 6,
            fontSizeSp = prefs[Keys.CHAT_FONT_SIZE] ?: 12,
            backgroundOpacity = prefs[Keys.CHAT_BG_OPACITY] ?: 0.55f,
            showPlatformBadge = prefs[Keys.CHAT_SHOW_BADGE] ?: true,
            twitchChannel = prefs[Keys.TWITCH_CHANNEL] ?: "",
            youtubeLiveChatId = prefs[Keys.YOUTUBE_LIVE_CHAT_ID] ?: ""
        )
    }

    val hideSensitiveNotifications: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.HIDE_SENSITIVE_NOTIFICATIONS] ?: true
    }

    val keepScreenOn: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEEP_SCREEN_ON] ?: true
    }

    suspend fun updateStreamSettings(settings: StreamSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RESOLUTION] = settings.resolution.name
            prefs[Keys.FPS] = settings.fps.value
            prefs[Keys.BITRATE_PRESET] = settings.bitratePreset.name
            prefs[Keys.CUSTOM_BITRATE_KBPS] = settings.customBitrateKbps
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
        }
    }

    suspend fun updateSelectedPlatform(platform: StreamingPlatform) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_PLATFORM] = platform.name
        }
    }

    suspend fun updateStreamTitle(title: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STREAM_TITLE] = title
        }
    }

    suspend fun updateChatSettings(settings: ChatOverlaySettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CHAT_ENABLED] = settings.enabled
            prefs[Keys.CHAT_MAX_MESSAGES] = settings.maxVisibleMessages
            prefs[Keys.CHAT_FONT_SIZE] = settings.fontSizeSp
            prefs[Keys.CHAT_BG_OPACITY] = settings.backgroundOpacity
            prefs[Keys.CHAT_SHOW_BADGE] = settings.showPlatformBadge
            prefs[Keys.TWITCH_CHANNEL] = settings.twitchChannel
            prefs[Keys.YOUTUBE_LIVE_CHAT_ID] = settings.youtubeLiveChatId
        }
    }

    suspend fun updatePrivacySettings(hideNotifications: Boolean, keepScreenOn: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HIDE_SENSITIVE_NOTIFICATIONS] = hideNotifications
            prefs[Keys.KEEP_SCREEN_ON] = keepScreenOn
        }
    }
}
