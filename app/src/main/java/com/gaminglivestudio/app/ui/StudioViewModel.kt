package com.gaminglivestudio.app.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gaminglivestudio.app.GamingLiveStudioApp
import com.gaminglivestudio.app.data.db.OverlayEntity
import com.gaminglivestudio.app.data.db.OverlayPresetEntity
import com.gaminglivestudio.app.data.db.RecentStreamEntity
import com.gaminglivestudio.app.data.db.SceneEntity
import com.gaminglivestudio.app.data.db.StudioAssetEntity
import com.gaminglivestudio.app.domain.model.AlertConfig
import com.gaminglivestudio.app.domain.model.AlertType
import com.gaminglivestudio.app.domain.model.AssetCategory
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.CameraOverlayConfig
import com.gaminglivestudio.app.domain.model.ChatMessage
import com.gaminglivestudio.app.domain.model.ChatOverlaySettings
import com.gaminglivestudio.app.domain.model.LiveMode
import com.gaminglivestudio.app.domain.model.MultistreamDestination
import com.gaminglivestudio.app.domain.model.MultistreamMode
import com.gaminglivestudio.app.domain.model.OverlayElement
import com.gaminglivestudio.app.domain.model.OverlayPreset
import com.gaminglivestudio.app.domain.model.OverlayType
import com.gaminglivestudio.app.domain.model.PlatformCredential
import com.gaminglivestudio.app.domain.model.RecentStreamRecord
import com.gaminglivestudio.app.domain.model.RecordingFileInfo
import com.gaminglivestudio.app.domain.model.SceneConfig
import com.gaminglivestudio.app.domain.model.StreamHealthMetrics
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamSetupMetadata
import com.gaminglivestudio.app.domain.model.StreamState
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.domain.model.StudioAsset
import com.gaminglivestudio.app.domain.model.VTuberExpression
import com.gaminglivestudio.app.domain.model.VTuberState
import com.gaminglivestudio.app.domain.recommender.RecommendationResult
import com.gaminglivestudio.app.domain.recommender.StreamSettingsRecommender
import com.gaminglivestudio.app.streaming.StreamingEngineController
import com.gaminglivestudio.app.streaming.StreamingForegroundService
import com.gaminglivestudio.app.streaming.audio.MusicDeckPlayer
import com.gaminglivestudio.app.streaming.chat.ChatTtsEngine
import com.gaminglivestudio.app.streaming.chat.LiveChatConnector
import com.gaminglivestudio.app.streaming.recording.LocalMp4Recorder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GamingLiveStudioApp
    private val db = app.database
    private val dataStore = app.settingsDataStore
    private val credStore = app.credentialStore
    private val chatConnector = LiveChatConnector()
    private val chatTts = ChatTtsEngine(app)
    private val musicPlayer = MusicDeckPlayer(app)

    val liveMode: StateFlow<LiveMode> = dataStore.liveMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LiveMode.SCREEN)

    val streamSettings: StateFlow<StreamSettings> = dataStore.streamSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StreamSettings())

    val audioSettings: StateFlow<AudioSettings> = dataStore.audioSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AudioSettings())

    val cameraConfig: StateFlow<CameraOverlayConfig> = dataStore.cameraConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CameraOverlayConfig())

    val selectedPlatform: StateFlow<StreamingPlatform> = dataStore.selectedPlatform
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StreamingPlatform.YOUTUBE)

    val streamSetupMetadata: StateFlow<StreamSetupMetadata> = dataStore.streamSetupMetadata
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StreamSetupMetadata())

    val chatSettings: StateFlow<ChatOverlaySettings> = dataStore.chatSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChatOverlaySettings())

    val multistreamMode: StateFlow<MultistreamMode> = dataStore.multistreamMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MultistreamMode.DIRECT_MULTI_OUTPUT)

    val relayServerUrl: StateFlow<String> = dataStore.relayServerUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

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

    val studioAssets: StateFlow<List<StudioAsset>> = db.studioAssetDao().observeAllAssets()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val overlayPresets: StateFlow<List<OverlayPreset>> = db.overlayPresetDao().observeAllPresets()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentStreams: StateFlow<List<RecentStreamRecord>> = db.recentStreamDao().observeRecentStreams()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val streamHealth: StateFlow<StreamHealthMetrics> = StreamingEngineController.health
    val micLevel: StateFlow<Float> = StreamingEngineController.micLevel
    val destinationStates = StreamingEngineController.destinationStates

    val chatMessages: StateFlow<List<ChatMessage>> = chatConnector.messages
    val chatConnectionStatus: StateFlow<String> = chatConnector.connectionStatus

    val musicIsPlaying: StateFlow<Boolean> = musicPlayer.isPlaying
    val currentTrackName: StateFlow<String?> = musicPlayer.currentTrackName

    private val _platformCredentials = MutableStateFlow<List<PlatformCredential>>(emptyList())
    val platformCredentials: StateFlow<List<PlatformCredential>> = _platformCredentials.asStateFlow()

    private val _multistreamDestinations = MutableStateFlow<List<MultistreamDestination>>(emptyList())
    val multistreamDestinations: StateFlow<List<MultistreamDestination>> = _multistreamDestinations.asStateFlow()

    private val _vtuberState = MutableStateFlow(VTuberState())
    val vtuberState: StateFlow<VTuberState> = _vtuberState.asStateFlow()

    private val _alertConfigs = MutableStateFlow(
        listOf(
            AlertConfig(AlertType.NEW_FOLLOWER, false, "{user} just followed!"),
            AlertConfig(AlertType.NEW_SUBSCRIBER, false, "{user} subscribed!"),
            AlertConfig(AlertType.DONATION, false, "{user} donated {amount}!"),
            AlertConfig(AlertType.MEMBERSHIP, false, "{user} became a member!"),
            AlertConfig(AlertType.SUPER_CHAT, false, "{user} sent a Super Chat!")
        )
    )
    val alertConfigs: StateFlow<List<AlertConfig>> = _alertConfigs.asStateFlow()

    private val _savedRecordings = MutableStateFlow<List<RecordingFileInfo>>(emptyList())
    val savedRecordings: StateFlow<List<RecordingFileInfo>> = _savedRecordings.asStateFlow()

    private val _availableStorageMb = MutableStateFlow(0L)
    val availableStorageMb: StateFlow<Long> = _availableStorageMb.asStateFlow()

    private val _recommendation = MutableStateFlow<RecommendationResult?>(null)
    val recommendation: StateFlow<RecommendationResult?> = _recommendation.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private var currentStreamStartMillis: Long = 0L
    private var lastSpokenMessageId: String? = null

    init {
        refreshPlatformCredentials()
        refreshRecommendation()
        refreshRecordings()
        viewModelScope.launch {
            chatConnector.messages.collect { msgs ->
                val latest = msgs.lastOrNull() ?: return@collect
                if (chatSettings.value.ttsEnabled && latest.id != lastSpokenMessageId) {
                    lastSpokenMessageId = latest.id
                    chatTts.speak(latest.username, latest.message)
                }
            }
        }
    }

    fun clearUiMessage() {
        _uiMessage.value = null
    }

    fun showMessage(msg: String) {
        _uiMessage.value = msg
    }

    fun setLiveMode(mode: LiveMode) {
        viewModelScope.launch { dataStore.updateLiveMode(mode) }
    }

    fun refreshPlatformCredentials() {
        val creds = StreamingPlatform.entries.map { credStore.getPlatformCredentialSummary(it) }
        _platformCredentials.value = creds
        val existingMap = _multistreamDestinations.value.associateBy { it.platform }
        _multistreamDestinations.value = creds.map { cred ->
            val prev = existingMap[cred.platform]
            MultistreamDestination(
                platform = cred.platform,
                enabled = prev?.enabled ?: (cred.platform == selectedPlatform.value && cred.hasStreamKey),
                rtmpUrl = cred.rtmpUrl,
                hasStreamKey = cred.hasStreamKey,
                customBitrateKbps = prev?.customBitrateKbps ?: 0
            )
        }
    }

    fun toggleMultistreamDestination(platform: StreamingPlatform, enabled: Boolean) {
        _multistreamDestinations.update { list ->
            list.map { if (it.platform == platform) it.copy(enabled = enabled) else it }
        }
    }

    fun updateMultistreamConfig(mode: MultistreamMode, relayUrl: String) {
        viewModelScope.launch { dataStore.updateMultistreamConfig(mode, relayUrl) }
    }

    fun refreshRecommendation() {
        _recommendation.value = StreamSettingsRecommender.recommendForDevice(app)
    }

    fun applyRecommendedSettings() {
        val rec = StreamSettingsRecommender.recommendForDevice(app)
        _recommendation.value = rec
        viewModelScope.launch {
            dataStore.updateStreamSettings(rec.settings)
            _uiMessage.value = "Applied recommended: ${rec.settings.resolution.label} @ ${rec.settings.fps.label}"
        }
    }

    fun updateStreamSettings(settings: StreamSettings) {
        viewModelScope.launch { dataStore.updateStreamSettings(settings) }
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
            StreamingEngineController.updateCameraConfig(config)
        }
    }

    fun selectPlatform(platform: StreamingPlatform) {
        viewModelScope.launch { dataStore.updateSelectedPlatform(platform) }
    }

    fun updateStreamSetupMetadata(meta: StreamSetupMetadata) {
        viewModelScope.launch { dataStore.updateStreamSetupMetadata(meta) }
    }

    fun savePlatformConfig(
        platform: StreamingPlatform,
        rtmpUrl: String,
        streamKey: String?,
        youtubeApiKey: String? = null
    ) {
        credStore.savePlatformConfig(platform, rtmpUrl, streamKey)
        if (youtubeApiKey != null) credStore.saveYouTubeApiKey(youtubeApiKey)
        refreshPlatformCredentials()
        _uiMessage.value = "${platform.displayName} saved securely"
    }

    fun clearPlatformKey(platform: StreamingPlatform) {
        credStore.clearStreamKey(platform)
        refreshPlatformCredentials()
        _uiMessage.value = "${platform.displayName} key cleared"
    }

    fun getStoredRtmpUrl(platform: StreamingPlatform): String = credStore.getRtmpUrl(platform)

    fun updateChatSettings(settings: ChatOverlaySettings) {
        viewModelScope.launch { dataStore.updateChatSettings(settings) }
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
            else -> _uiMessage.value = "${platform.displayName} chat uses external creator dashboard"
        }
    }

    fun disconnectLiveChat() = chatConnector.disconnect()

    fun updatePrivacySettings(hideNotifications: Boolean, keepScreenOn: Boolean) {
        viewModelScope.launch { dataStore.updatePrivacySettings(hideNotifications, keepScreenOn) }
    }

    // VTuber Phase 1
    fun setVtuberExpression(expression: VTuberExpression) {
        _vtuberState.update { it.copy(expression = expression) }
    }

    fun updateVtuberAssets(
        neutralUri: String? = null,
        happyUri: String? = null,
        hypeUri: String? = null,
        bgColorHex: Long? = null
    ) {
        _vtuberState.update { prev ->
            prev.copy(
                neutralAvatarUri = neutralUri ?: prev.neutralAvatarUri,
                happyAvatarUri = happyUri ?: prev.happyAvatarUri,
                hypeAvatarUri = hypeUri ?: prev.hypeAvatarUri,
                customBackgroundColorHex = bgColorHex ?: prev.customBackgroundColorHex
            )
        }
    }

    // Alerts
    fun updateAlertConfig(config: AlertConfig) {
        _alertConfigs.update { list -> list.map { if (it.type == config.type) config else it } }
    }

    // Scene Management (non-interrupting live switch!)
    fun switchScene(sceneId: Long) {
        viewModelScope.launch {
            db.sceneDao().setActiveScene(sceneId)
            val target = db.sceneDao().getSceneById(sceneId)
            if (target != null) {
                StreamingEngineController.setSceneScreenVisible(target.showScreenCapture)
            }
        }
    }

    fun addScene(name: String, showScreen: Boolean, showCam: Boolean, showChat: Boolean, banner: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val nextOrder = (scenes.value.maxOfOrNull { it.sortOrder } ?: 0) + 1
            val id = db.sceneDao().insertScene(
                SceneEntity(
                    name = name.trim(),
                    isActive = false,
                    sortOrder = nextOrder,
                    showScreenCapture = showScreen,
                    showCamera = showCam,
                    showChatOverlay = showChat,
                    statusBannerText = banner.trim()
                )
            )
            db.sceneDao().setActiveScene(id)
        }
    }

    fun duplicateScene(scene: SceneConfig) {
        viewModelScope.launch {
            val nextOrder = (scenes.value.maxOfOrNull { it.sortOrder } ?: 0) + 1
            val newId = db.sceneDao().insertScene(
                SceneEntity(
                    name = "${scene.name} Copy",
                    isActive = false,
                    sortOrder = nextOrder,
                    showScreenCapture = scene.showScreenCapture,
                    showCamera = scene.showCamera,
                    showChatOverlay = scene.showChatOverlay,
                    backgroundColorHex = scene.backgroundColorHex,
                    statusBannerText = scene.statusBannerText
                )
            )
            val overlays = db.overlayDao().getOverlaysForSceneOnce(scene.id)
            overlays.forEach { ov ->
                db.overlayDao().insertOverlay(ov.copy(id = 0L, sceneId = newId))
            }
            db.sceneDao().setActiveScene(newId)
        }
    }

    fun renameScene(sceneId: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { db.sceneDao().renameScene(sceneId, newName.trim()) }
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

    fun moveSceneOrder(sceneId: Long, delta: Int) {
        viewModelScope.launch {
            val list = db.sceneDao().getAllScenesOnce().toMutableList()
            val idx = list.indexOfFirst { it.id == sceneId }
            val targetIdx = (idx + delta).coerceIn(0, list.lastIndex)
            if (idx < 0 || idx == targetIdx) return@launch
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            list.forEachIndexed { index, entity ->
                db.sceneDao().updateSceneOrder(entity.id, index)
            }
        }
    }

    // Overlays & Source Management
    fun addOverlay(name: String, type: OverlayType, content: String) {
        val sceneId = activeScene.value?.id ?: return
        viewModelScope.launch {
            val nextZ = (activeOverlays.value.maxOfOrNull { it.zOrder } ?: 0) + 1
            db.overlayDao().insertOverlay(
                OverlayEntity(
                    sceneId = sceneId,
                    name = name.ifBlank { type.label },
                    type = type.name,
                    content = content,
                    zOrder = nextZ
                )
            )
        }
    }

    fun updateOverlay(element: OverlayElement) {
        viewModelScope.launch { db.overlayDao().updateOverlay(OverlayEntity.fromDomain(element)) }
    }

    fun removeOverlay(overlayId: Long) {
        viewModelScope.launch { db.overlayDao().deleteOverlayById(overlayId) }
    }

    fun moveOverlayLayer(overlayId: Long, delta: Int) {
        viewModelScope.launch {
            val sceneId = activeScene.value?.id ?: return@launch
            val list = db.overlayDao().getOverlaysForSceneOnce(sceneId).toMutableList()
            val idx = list.indexOfFirst { it.id == overlayId }
            val targetIdx = (idx + delta).coerceIn(0, list.lastIndex)
            if (idx < 0 || idx == targetIdx) return@launch
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            list.forEachIndexed { index, entity ->
                db.overlayDao().updateOverlay(entity.copy(zOrder = index))
            }
        }
    }

    fun saveOverlayPreset(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val arr = JSONArray()
            activeOverlays.value.forEach { el ->
                arr.put(JSONObject().apply {
                    put("name", el.name)
                    put("type", el.type.name)
                    put("content", el.content)
                    put("x", el.xFraction.toDouble())
                    put("y", el.yFraction.toDouble())
                    put("scale", el.scale.toDouble())
                    put("rot", el.rotationDegrees.toDouble())
                    put("opacity", el.opacity.toDouble())
                })
            }
            db.overlayPresetDao().insertPreset(
                OverlayPresetEntity(name = name.trim(), snapshotJson = arr.toString())
            )
            _uiMessage.value = "Overlay preset '$name' saved"
        }
    }

    fun applyOverlayPreset(presetId: Long) {
        val sceneId = activeScene.value?.id ?: return
        viewModelScope.launch {
            val preset = db.overlayPresetDao().getPresetById(presetId) ?: return@launch
            val arr = JSONArray(preset.snapshotJson)
            db.overlayDao().deleteOverlaysForScene(sceneId)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                db.overlayDao().insertOverlay(
                    OverlayEntity(
                        sceneId = sceneId,
                        name = obj.optString("name", "Layer"),
                        type = obj.optString("type", "TEXT"),
                        content = obj.optString("content", ""),
                        xFraction = obj.optDouble("x", 0.5).toFloat(),
                        yFraction = obj.optDouble("y", 0.5).toFloat(),
                        scale = obj.optDouble("scale", 1.0).toFloat(),
                        rotationDegrees = obj.optDouble("rot", 0.0).toFloat(),
                        opacity = obj.optDouble("opacity", 1.0).toFloat(),
                        zOrder = i
                    )
                )
            }
            _uiMessage.value = "Applied preset '${preset.name}'"
        }
    }

    // My Studio Assets & Music
    fun addStudioAsset(category: AssetCategory, name: String, uriOrContent: String, mimeType: String = "") {
        viewModelScope.launch {
            db.studioAssetDao().insertAsset(
                StudioAssetEntity(
                    category = category.name,
                    name = name.ifBlank { category.label },
                    uriOrContent = uriOrContent,
                    mimeType = mimeType
                )
            )
            _uiMessage.value = "Saved '${name}' to My Studio"
        }
    }

    fun deleteStudioAsset(assetId: Long) {
        viewModelScope.launch { db.studioAssetDao().deleteAssetById(assetId) }
    }

    fun playMusicAsset(asset: StudioAsset) {
        musicPlayer.setVolume(audioSettings.value.musicVolume)
        musicPlayer.playUri(asset.uriOrContent, asset.name)
    }

    fun toggleMusicPlayPause() = musicPlayer.togglePlayPause()

    fun setMusicVolume(vol: Float) {
        musicPlayer.setVolume(vol)
        updateAudioSettings(audioSettings.value.copy(musicVolume = vol))
    }

    // Recording & Broadcast
    fun refreshRecordings() {
        _savedRecordings.value = LocalMp4Recorder.listSavedRecordings(app)
        _availableStorageMb.value = LocalMp4Recorder.getAvailableStorageMb(app)
    }

    fun toggleRecordingDuringStream() {
        val file = StreamingEngineController.toggleRecordingDuringStream(app)
        if (file != null && !StreamingEngineController.health.value.isRecording) {
            _uiMessage.value = "Saved recording: ${file.name}"
        }
        refreshRecordings()
    }

    fun hasConfiguredBroadcastTarget(): Boolean {
        val platform = selectedPlatform.value
        return !credStore.getFullRtmpTarget(platform).isNullOrBlank()
    }

    fun startBroadcastWithProjection(
        resultCode: Int,
        resultData: Intent,
        densityDpi: Int,
        alsoRecord: Boolean = false,
        recordOnly: Boolean = false
    ) {
        val platform = selectedPlatform.value
        val targetUrl = credStore.getFullRtmpTarget(platform).orEmpty()
        if (!recordOnly && targetUrl.isBlank()) {
            _uiMessage.value = "Configure ${platform.displayName} RTMP URL & Stream Key before going live."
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
            putExtra(StreamingForegroundService.EXTRA_CAMERA_SHAPE, cam.shape.name)
            putExtra(StreamingForegroundService.EXTRA_CAMERA_X, cam.xFraction)
            putExtra(StreamingForegroundService.EXTRA_CAMERA_Y, cam.yFraction)
            putExtra(StreamingForegroundService.EXTRA_CAMERA_SIZE, cam.sizeFraction)
            putExtra(StreamingForegroundService.EXTRA_RECORD_LOCALLY, alsoRecord)
            putExtra(StreamingForegroundService.EXTRA_RECORD_ONLY, recordOnly)
        }
        app.startForegroundService(serviceIntent)
    }

    fun togglePauseResume() {
        val state = streamHealth.value.state
        if (state == StreamState.PAUSED) StreamingEngineController.resumeStreaming()
        else if (state == StreamState.LIVE) StreamingEngineController.pauseStreaming()
    }

    fun stopBroadcast() {
        val healthSnapshot = streamHealth.value
        if (healthSnapshot.durationSeconds > 0L) {
            viewModelScope.launch {
                db.recentStreamDao().insertStream(
                    RecentStreamEntity(
                        title = streamSetupMetadata.value.title,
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
        refreshRecordings()
    }

    override fun onCleared() {
        super.onCleared()
        chatTts.shutdown()
        musicPlayer.stop()
    }
}
