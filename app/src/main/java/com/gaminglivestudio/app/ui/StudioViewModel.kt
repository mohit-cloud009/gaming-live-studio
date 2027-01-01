package com.gaminglivestudio.app.ui

import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gaminglivestudio.app.GamingLiveStudioApp
import com.gaminglivestudio.app.data.db.OverlayEntity
import com.gaminglivestudio.app.data.db.RecentStreamEntity
import com.gaminglivestudio.app.data.db.SceneEntity
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.CameraOverlayConfig
import com.gaminglivestudio.app.domain.model.ChatMessage
import com.gaminglivestudio.app.domain.model.ChatOverlaySettings
import com.gaminglivestudio.app.domain.model.OverlayElement
import com.gaminglivestudio.app.domain.model.OverlayType
import com.gaminglivestudio.app.domain.model.PlatformCredential
import com.gaminglivestudio.app.domain.model.RecentStreamRecord
import com.gaminglivestudio.app.domain.model.SceneConfig
import com.gaminglivestudio.app.domain.model.StreamHealthMetrics
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamState
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.domain.recommender.RecommendationResult
import com.gaminglivestudio.app.domain.recommender.StreamSettingsRecommender
import com.gaminglivestudio.app.streaming.StreamingEngineController
import com.gaminglivestudio.app.streaming.StreamingForegroundService
import com.gaminglivestudio.app.streaming.chat.LiveChatConnector
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GamingLiveStudioApp
    private val db = app.database
    private val dataStore = app.settingsDataStore
    private val credStore = app.credentialStore
    private val chatConnector = LiveChatConnector()

    val streamSettings: StateFlow<StreamSettings> = dataStore.streamSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StreamSettings())

    val audioSettings: StateFlow<AudioSettings> = dataStore.audioSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AudioSettings())

    val cameraConfig: StateFlow<CameraOverlayConfig> = dataStore.cameraConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CameraOverlayConfig())

    val selectedPlatform: StateFlow<StreamingPlatform> = dataStore.selectedPlatform
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StreamingPlatform.YOUTUBE)

    val streamTitle: StateFlow<String> = dataStore.streamTitle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Mobile Gaming Live Stream")

    val chatSettings: StateFlow<ChatOverlaySettings> = dataStore.chatSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChatOverlaySettings())

    val hideSensitiveNotifications: StateFlow<Boolean> = dataStore.hideSensitiveNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val keepScreenOn: StateFlow<Boolean> = dataStore.keepScreenOn
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val scenes: StateFlow<List<SceneConfig>> = db.sceneDao().observeAllScenes()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeScene: StateFlow<SceneConfig?> = scenes
        .map { list -> list.firstOrNull { it.isActive } ?: list.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeOverlays: StateFlow<List<OverlayElement>> = activeScene
        .flatMapLatest { scene ->
            if (scene == null) flowOf(emptyList())
            else db.overlayDao().observeOverlaysForScene(scene.id).map { list -> list.map { it.toDomain() } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentStreams: StateFlow<List<RecentStreamRecord>> = db.recentStreamDao().observeRecentStreams()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val streamHealth: StateFlow<StreamHealthMetrics> = StreamingEngineController.health

    val chatMessages: StateFlow<List<ChatMessage>> = chatConnector.messages
    val chatConnectionStatus: StateFlow<String> = chatConnector.connectionStatus

    private val _platformCredentials = MutableStateFlow<List<PlatformCredential>>(emptyList())
    val platformCredentials: StateFlow<List<PlatformCredential>> = _platformCredentials.asStateFlow()

    private val _recommendation = MutableStateFlow<RecommendationResult?>(null)
    val recommendation: StateFlow<RecommendationResult?> = _recommendation.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private var currentStreamStartMillis: Long = 0L

    init {
        refreshPlatformCredentials()
        refreshRecommendation()
    }

    fun clearUiMessage() {
        _uiMessage.value = null
    }

    fun refreshPlatformCredentials() {
        _platformCredentials.value = StreamingPlatform.entries.map {
            credStore.getPlatformCredentialSummary(it)
        }
    }

    fun refreshRecommendation() {
        _recommendation.value = StreamSettingsRecommender.recommendForDevice(app)
    }

    fun applyRecommendedSettings() {
        val rec = StreamSettingsRecommender.recommendForDevice(app)
        _recommendation.value = rec
        viewModelScope.launch {
            dataStore.updateStreamSettings(rec.settings)
            _uiMessage.value = "Applied recommended settings: ${rec.settings.resolution.label} @ ${rec.settings.fps.label}"
        }
    }

    fun updateStreamSettings(settings: StreamSettings) {
        viewModelScope.launch {
            dataStore.updateStreamSettings(settings)
        }
    }

    fun updateAudioSettings(settings: AudioSettings) {
        viewModelScope.launch {
            dataStore.updateAudioSettings(settings)
            StreamingEngineController.updateAudioSettings(settings)
        }
    }

    fun updateCameraConfig(config: CameraOverlayConfig) {
        viewModelScope.launch {
            dataStore.updateCameraConfig(config)
            StreamingEngineController.updateCameraActive(config.enabled)
        }
    }

    fun selectPlatform(platform: StreamingPlatform) {
        viewModelScope.launch {
            dataStore.updateSelectedPlatform(platform)
        }
    }

    fun updateStreamTitle(title: String) {
        viewModelScope.launch {
            dataStore.updateStreamTitle(title)
        }
    }

    fun savePlatformConfig(
        platform: StreamingPlatform,
        rtmpUrl: String,
        streamKey: String?,
        youtubeApiKey: String? = null
    ) {
        credStore.savePlatformConfig(platform, rtmpUrl, streamKey)
        if (youtubeApiKey != null) {
            credStore.saveYouTubeApiKey(youtubeApiKey)
        }
        refreshPlatformCredentials()
        _uiMessage.value = "${platform.displayName} configuration saved securely"
    }

    fun clearPlatformKey(platform: StreamingPlatform) {
        credStore.clearStreamKey(platform)
        refreshPlatformCredentials()
        _uiMessage.value = "${platform.displayName} stream key cleared"
    }

    fun getStoredRtmpUrl(platform: StreamingPlatform): String = credStore.getRtmpUrl(platform)

    fun updateChatSettings(settings: ChatOverlaySettings) {
        viewModelScope.launch {
            dataStore.updateChatSettings(settings)
        }
    }

    fun connectLiveChat() {
        val platform = selectedPlatform.value
        val chat = chatSettings.value
        when (platform) {
            StreamingPlatform.TWITCH -> chatConnector.connectTwitchIrc(viewModelScope, chat.twitchChannel)
            StreamingPlatform.YOUTUBE -> chatConnector.connectYouTubeChat(
                viewModelScope,
                chat.youtubeLiveChatId,
                credStore.getYouTubeApiKey()
            )
            else -> {
                _uiMessage.value = "${platform.displayName} chat uses external dashboard or custom integration"
            }
        }
    }

    fun disconnectLiveChat() {
        chatConnector.disconnect()
    }

    fun updatePrivacySettings(hideNotifications: Boolean, keepScreenOn: Boolean) {
        viewModelScope.launch {
            dataStore.updatePrivacySettings(hideNotifications, keepScreenOn)
        }
    }

    // Scene Management
    fun switchScene(sceneId: Long) {
        viewModelScope.launch {
            db.sceneDao().setActiveScene(sceneId)
        }
    }

    fun addScene(name: String, showScreen: Boolean, showCam: Boolean, showChat: Boolean, banner: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = db.sceneDao().insertScene(
                SceneEntity(
                    name = name.trim(),
                    isActive = false,
                    showScreenCapture = showScreen,
                    showCamera = showCam,
                    showChatOverlay = showChat,
                    statusBannerText = banner.trim()
                )
            )
            db.sceneDao().setActiveScene(id)
        }
    }

    fun renameScene(sceneId: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            db.sceneDao().renameScene(sceneId, newName.trim())
        }
    }

    fun deleteScene(sceneId: Long) {
        viewModelScope.launch {
            val all = db.sceneDao().getAllScenesOnce()
            if (all.size <= 1) {
                _uiMessage.value = "At least one scene is required"
                return@launch
            }
            db.sceneDao().deleteSceneById(sceneId)
            val remaining = db.sceneDao().getAllScenesOnce()
            if (remaining.none { it.isActive } && remaining.isNotEmpty()) {
                db.sceneDao().setActiveScene(remaining.first().id)
            }
        }
    }

    // Overlay Management
    fun addOverlay(
        name: String,
        type: OverlayType,
        content: String,
        textColorHex: Long = 0xFFFFFFFF,
        bgColorHex: Long = 0xAA101114
    ) {
        val sceneId = activeScene.value?.id ?: return
        viewModelScope.launch {
            val nextZ = (activeOverlays.value.maxOfOrNull { it.zOrder } ?: 0) + 1
            db.overlayDao().insertOverlay(
                OverlayEntity(
                    sceneId = sceneId,
                    name = name.ifBlank { type.name },
                    type = type.name,
                    content = content,
                    xFraction = 0.5f,
                    yFraction = 0.5f,
                    scale = 1.0f,
                    rotationDegrees = 0f,
                    opacity = 1.0f,
                    zOrder = nextZ,
                    textColorHex = textColorHex,
                    backgroundColorHex = bgColorHex
                )
            )
        }
    }

    fun updateOverlay(element: OverlayElement) {
        viewModelScope.launch {
            db.overlayDao().updateOverlay(OverlayEntity.fromDomain(element))
        }
    }

    fun removeOverlay(overlayId: Long) {
        viewModelScope.launch {
            db.overlayDao().deleteOverlayById(overlayId)
        }
    }

    // Streaming Controls
    fun startBroadcastWithProjection(resultCode: Int, resultData: Intent, densityDpi: Int) {
        val platform = selectedPlatform.value
        val targetUrl = credStore.getFullRtmpTarget(platform)
        if (targetUrl.isNullOrBlank()) {
            _uiMessage.value = "Configure ${platform.displayName} RTMP URL and Stream Key in Settings before going live."
            return
        }

        val settings = streamSettings.value
        val audio = audioSettings.value
        val cam = cameraConfig.value
        currentStreamStartMillis = System.currentTimeMillis()

        val serviceIntent = Intent(app, StreamingForegroundService::class.java).apply {
            action = StreamingForegroundService.ACTION_START
            putExtra(StreamingForegroundService.EXTRA_RESULT_CODE, resultCode)
            putExtra(StreamingForegroundService.EXTRA_RESULT_DATA, resultData)
            putExtra(StreamingForegroundService.EXTRA_RTMP_URL, targetUrl)
            putExtra(StreamingForegroundService.EXTRA_DENSITY_DPI, densityDpi)
            putExtra(StreamingForegroundService.EXTRA_RESOLUTION, settings.resolution.name)
            putExtra(StreamingForegroundService.EXTRA_FPS, settings.fps.value)
            putExtra(StreamingForegroundService.EXTRA_BITRATE_KBPS, settings.effectiveBitrateKbps)
            putExtra(StreamingForegroundService.EXTRA_ADAPTIVE_BITRATE, settings.adaptiveBitrateEnabled)
            putExtra(StreamingForegroundService.EXTRA_AUTO_RECONNECT, settings.autoReconnectEnabled)
            putExtra(StreamingForegroundService.EXTRA_MIC_ENABLED, audio.micEnabled)
            putExtra(StreamingForegroundService.EXTRA_INTERNAL_AUDIO_ENABLED, audio.internalAudioEnabled)
            putExtra(StreamingForegroundService.EXTRA_MIC_VOL, audio.micVolume)
            putExtra(StreamingForegroundService.EXTRA_INTERNAL_VOL, audio.internalAudioVolume)
            putExtra(StreamingForegroundService.EXTRA_CAMERA_ACTIVE, cam.enabled)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            app.startForegroundService(serviceIntent)
        } else {
            app.startService(serviceIntent)
        }
    }

    fun togglePauseResume() {
        val state = streamHealth.value.state
        if (state == StreamState.PAUSED) {
            StreamingEngineController.resumeStreaming()
        } else if (state == StreamState.LIVE) {
            StreamingEngineController.pauseStreaming()
        }
    }

    fun stopBroadcast() {
        val healthSnapshot = streamHealth.value
        if (healthSnapshot.durationSeconds > 0L) {
            viewModelScope.launch {
                db.recentStreamDao().insertStream(
                    RecentStreamEntity(
                        title = streamTitle.value,
                        platformName = selectedPlatform.value.displayName,
                        startedAtMillis = if (currentStreamStartMillis > 0L) currentStreamStartMillis else System.currentTimeMillis(),
                        durationSeconds = healthSnapshot.durationSeconds,
                        resolutionLabel = streamSettings.value.resolution.label,
                        averageBitrateKbps = healthSnapshot.currentBitrateKbps,
                        droppedFrames = healthSnapshot.droppedFrames
                    )
                )
            }
        }
        val stopIntent = Intent(app, StreamingForegroundService::class.java).apply {
            action = StreamingForegroundService.ACTION_STOP
        }
        app.startService(stopIntent)
        StreamingEngineController.stopStreaming()
    }
}
