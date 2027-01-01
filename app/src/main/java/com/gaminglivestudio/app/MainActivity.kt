package com.gaminglivestudio.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.gaminglivestudio.app.domain.model.LiveMode
import com.gaminglivestudio.app.domain.model.StreamOrientation
import com.gaminglivestudio.app.ui.StudioViewModel
import com.gaminglivestudio.app.ui.screens.CameraLiveScreen
import com.gaminglivestudio.app.ui.screens.HomeScreen
import com.gaminglivestudio.app.ui.screens.MyStudioScreen
import com.gaminglivestudio.app.ui.screens.OverlaysScreen
import com.gaminglivestudio.app.ui.screens.SettingsScreen
import com.gaminglivestudio.app.ui.screens.StudioScreen
import com.gaminglivestudio.app.ui.screens.VTuberScreen
import com.gaminglivestudio.app.ui.theme.GamingLiveStudioTheme
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioSurface
import com.gaminglivestudio.app.ui.theme.StudioTextSecondary

private enum class AppRoute(val label: String, val icon: ImageVector?) {
    HOME("Home", Icons.Default.Home),
    STUDIO("Studio", Icons.Default.Videocam),
    OVERLAYS("Overlays", Icons.Default.Layers),
    SETTINGS("Settings", Icons.Default.Settings),
    CAMERA_LIVE("Camera Live", null),
    VTUBER_LIVE("VTuber Live", null),
    MY_STUDIO("My Studio", null)
}

class MainActivity : ComponentActivity() {

    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GamingLiveStudioTheme {
                GamingLiveStudioRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun GamingLiveStudioRoot(viewModel: StudioViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity

    val streamSettings by viewModel.streamSettings.collectAsState()
    val audioSettings by viewModel.audioSettings.collectAsState()
    val cameraConfig by viewModel.cameraConfig.collectAsState()
    val selectedPlatform by viewModel.selectedPlatform.collectAsState()
    val streamSetup by viewModel.streamSetupMetadata.collectAsState()
    val chatSettings by viewModel.chatSettings.collectAsState()
    val multistreamMode by viewModel.multistreamMode.collectAsState()
    val relayServerUrl by viewModel.relayServerUrl.collectAsState()
    val multistreamDestinations by viewModel.multistreamDestinations.collectAsState()
    val alertConfigs by viewModel.alertConfigs.collectAsState()
    val savedRecordings by viewModel.savedRecordings.collectAsState()
    val availableStorageMb by viewModel.availableStorageMb.collectAsState()
    val hideNotifications by viewModel.hideSensitiveNotifications.collectAsState()
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()
    val scenes by viewModel.scenes.collectAsState()
    val activeScene by viewModel.activeScene.collectAsState()
    val activeOverlays by viewModel.activeOverlays.collectAsState()
    val overlayPresets by viewModel.overlayPresets.collectAsState()
    val studioAssets by viewModel.studioAssets.collectAsState()
    val recentStreams by viewModel.recentStreams.collectAsState()
    val health by viewModel.streamHealth.collectAsState()
    val micLevel by viewModel.micLevel.collectAsState()
    val vtuberState by viewModel.vtuberState.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val chatStatus by viewModel.chatConnectionStatus.collectAsState()
    val musicIsPlaying by viewModel.musicIsPlaying.collectAsState()
    val currentTrackName by viewModel.currentTrackName.collectAsState()
    val platformCredentials by viewModel.platformCredentials.collectAsState()
    val recommendation by viewModel.recommendation.collectAsState()
    val uiMessage by viewModel.uiMessage.collectAsState()

    var currentRoute by remember { mutableStateOf(AppRoute.HOME) }
    var pendingRecordAlso by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(keepScreenOn, activity) {
        if (keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(uiMessage) {
        uiMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUiMessage()
        }
    }

    fun hasPerm(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    var hasCamera by remember { mutableStateOf(hasPerm(Manifest.permission.CAMERA)) }
    var hasMic by remember { mutableStateOf(hasPerm(Manifest.permission.RECORD_AUDIO)) }
    var hasNotifications by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                hasPerm(Manifest.permission.POST_NOTIFICATIONS)
            } else true
        )
    }
    var hasOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var pendingRecordOnly by remember { mutableStateOf(false) }

    fun refreshPermissions() {
        hasCamera = hasPerm(Manifest.permission.CAMERA)
        hasMic = hasPerm(Manifest.permission.RECORD_AUDIO)
        hasNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPerm(Manifest.permission.POST_NOTIFICATIONS)
        } else true
        hasOverlay = Settings.canDrawOverlays(context)
    }

    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        refreshPermissions()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshPermissions()
    }

    val projectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val dpi = context.resources.displayMetrics.densityDpi
            viewModel.startBroadcastWithProjection(
                resultCode = result.resultCode,
                resultData = result.data!!,
                densityDpi = dpi,
                alsoRecord = pendingRecordAlso,
                recordOnly = pendingRecordOnly
            )
            pendingRecordAlso = false
            pendingRecordOnly = false
            currentRoute = AppRoute.STUDIO
        }
    }

    fun requestCorePermissions() {
        val perms = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    fun launchGoLive(alsoRecord: Boolean = false, recordOnly: Boolean = false) {
        refreshPermissions()
        if (!hasMic || !hasCamera) {
            requestCorePermissions()
            return
        }
        if (!recordOnly && !viewModel.hasConfiguredBroadcastTarget()) {
            viewModel.showMessage("Configure ${selectedPlatform.displayName} RTMP URL & Stream Key in Settings first.")
            currentRoute = AppRoute.SETTINGS
            return
        }
        pendingRecordAlso = alsoRecord
        pendingRecordOnly = recordOnly
        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projectionLauncher.launch(mpm.createScreenCaptureIntent())
    }

    val bottomTabs = listOf(AppRoute.HOME, AppRoute.STUDIO, AppRoute.OVERLAYS, AppRoute.SETTINGS)

    Scaffold(
        containerColor = StudioBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = StudioSurface) {
                bottomTabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab,
                        onClick = { currentRoute = tab },
                        icon = { Icon(tab.icon!!, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StudioAccent,
                            selectedTextColor = StudioAccent,
                            unselectedIconColor = StudioTextSecondary,
                            unselectedTextColor = StudioTextSecondary,
                            indicatorColor = StudioAccent.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentRoute) {
                AppRoute.HOME -> HomeScreen(
                    streamTitle = streamSetup.title,
                    selectedPlatform = selectedPlatform,
                    platformCredentials = platformCredentials,
                    streamSettings = streamSettings,
                    audioSettings = audioSettings,
                    cameraConfig = cameraConfig,
                    health = health,
                    recentStreams = recentStreams,
                    recommendation = recommendation,
                    onGoLiveClick = { launchGoLive(alsoRecord = false) },
                    onStopStreamClick = { viewModel.stopBroadcast() },
                    onSelectMode = { mode ->
                        viewModel.setLiveMode(mode)
                        currentRoute = when (mode) {
                            LiveMode.CAMERA -> AppRoute.CAMERA_LIVE
                            LiveMode.SCREEN -> AppRoute.STUDIO
                            LiveMode.VTUBER -> AppRoute.VTUBER_LIVE
                        }
                    },
                    onOpenConnect = { currentRoute = AppRoute.SETTINGS },
                    onOpenVideoRecording = { launchGoLive(alsoRecord = false, recordOnly = true) },
                    onOpenPhoto = { currentRoute = AppRoute.CAMERA_LIVE },
                    onOpenMyStudio = { currentRoute = AppRoute.MY_STUDIO },
                    onOpenSettings = { currentRoute = AppRoute.SETTINGS },
                    onSelectPlatform = { viewModel.selectPlatform(it) },
                    onToggleMic = { viewModel.updateAudioSettings(audioSettings.copy(micEnabled = it)) },
                    onToggleCamera = { viewModel.updateCameraConfig(cameraConfig.copy(enabled = it)) },
                    onApplyRecommendation = { viewModel.applyRecommendedSettings() },
                    onNotificationClick = {
                        viewModel.showMessage(
                            "Network: ${recommendation?.networkQuality?.label ?: "Good"} • Storage free: $availableStorageMb MB"
                        )
                    }
                )

                AppRoute.STUDIO -> StudioScreen(
                    scenes = scenes,
                    activeScene = activeScene,
                    overlays = activeOverlays,
                    cameraConfig = cameraConfig,
                    audioSettings = audioSettings,
                    streamSettings = streamSettings,
                    chatSettings = chatSettings,
                    chatMessages = chatMessages,
                    chatStatus = chatStatus,
                    selectedPlatform = selectedPlatform,
                    health = health,
                    hasCameraPermission = hasCamera,
                    onBackClick = { currentRoute = AppRoute.HOME },
                    onOpenSettings = { currentRoute = AppRoute.SETTINGS },
                    onGoLiveClick = { launchGoLive(alsoRecord = false) },
                    onPauseResume = { viewModel.togglePauseResume() },
                    onStop = { viewModel.stopBroadcast() },
                    onToggleRecording = { viewModel.toggleRecordingDuringStream() },
                    onToggleOrientation = {
                        val nextOri = if (streamSettings.orientation == StreamOrientation.LANDSCAPE) {
                            StreamOrientation.PORTRAIT
                        } else StreamOrientation.LANDSCAPE
                        viewModel.updateStreamSettings(streamSettings.copy(orientation = nextOri))
                    },
                    onSwitchScene = { viewModel.switchScene(it) },
                    onAddScene = { n, scr, cam, chat, b -> viewModel.addScene(n, scr, cam, chat, b) },
                    onDuplicateScene = { viewModel.duplicateScene(it) },
                    onRenameScene = { id, n -> viewModel.renameScene(id, n) },
                    onDeleteScene = { viewModel.deleteScene(it) },
                    onAddSource = { n, t, c -> viewModel.addOverlay(n, t, c) },
                    onUpdateOverlay = { viewModel.updateOverlay(it) },
                    onRemoveOverlay = { viewModel.removeOverlay(it) },
                    onMoveOverlayLayer = { id, d -> viewModel.moveOverlayLayer(id, d) },
                    onUpdateCamera = { viewModel.updateCameraConfig(it) },
                    onUpdateAudio = { viewModel.updateAudioSettings(it) },
                    onUpdateChat = { viewModel.updateChatSettings(it) },
                    onConnectChat = { viewModel.connectLiveChat() },
                    onDisconnectChat = { viewModel.disconnectLiveChat() }
                )

                AppRoute.OVERLAYS -> OverlaysScreen(
                    activeScene = activeScene,
                    overlays = activeOverlays,
                    presets = overlayPresets,
                    onAddOverlay = { n, t, c -> viewModel.addOverlay(n, t, c) },
                    onUpdateOverlay = { viewModel.updateOverlay(it) },
                    onRemoveOverlay = { viewModel.removeOverlay(it) },
                    onSavePreset = { viewModel.saveOverlayPreset(it) },
                    onApplyPreset = { viewModel.applyOverlayPreset(it) }
                )

                AppRoute.SETTINGS -> SettingsScreen(
                    selectedPlatform = selectedPlatform,
                    streamSetup = streamSetup,
                    platformCredentials = platformCredentials,
                    getStoredRtmpUrl = { viewModel.getStoredRtmpUrl(it) },
                    streamSettings = streamSettings,
                    audioSettings = audioSettings,
                    cameraConfig = cameraConfig,
                    chatSettings = chatSettings,
                    multistreamMode = multistreamMode,
                    relayServerUrl = relayServerUrl,
                    multistreamDestinations = multistreamDestinations,
                    alertConfigs = alertConfigs,
                    savedRecordings = savedRecordings,
                    availableStorageMb = availableStorageMb,
                    hideSensitiveNotifications = hideNotifications,
                    keepScreenOn = keepScreenOn,
                    recommendation = recommendation,
                    hasCameraPermission = hasCamera,
                    hasMicPermission = hasMic,
                    hasNotificationPermission = hasNotifications,
                    hasOverlayPermission = hasOverlay,
                    onSelectPlatform = { viewModel.selectPlatform(it) },
                    onUpdateStreamSetup = { viewModel.updateStreamSetupMetadata(it) },
                    onSavePlatformConfig = { p, u, k, yt -> viewModel.savePlatformConfig(p, u, k, yt) },
                    onClearPlatformKey = { viewModel.clearPlatformKey(it) },
                    onUpdateStreamSettings = { viewModel.updateStreamSettings(it) },
                    onApplyRecommended = { viewModel.applyRecommendedSettings() },
                    onUpdateAudioSettings = { viewModel.updateAudioSettings(it) },
                    onUpdateCameraConfig = { viewModel.updateCameraConfig(it) },
                    onUpdateChatSettings = { viewModel.updateChatSettings(it) },
                    onUpdateMultistream = { m, r -> viewModel.updateMultistreamConfig(m, r) },
                    onToggleMultistreamDest = { p, e -> viewModel.toggleMultistreamDestination(p, e) },
                    onUpdateAlertConfig = { viewModel.updateAlertConfig(it) },
                    onRefreshStorage = { viewModel.refreshRecordings() },
                    onUpdatePrivacy = { h, k -> viewModel.updatePrivacySettings(h, k) },
                    onRequestPermissions = ::requestCorePermissions,
                    onRequestOverlayPermission = {
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                        )
                    }
                )

                AppRoute.CAMERA_LIVE -> CameraLiveScreen(
                    cameraConfig = cameraConfig,
                    audioSettings = audioSettings,
                    hasCameraPermission = hasCamera,
                    onUpdateCamera = { viewModel.updateCameraConfig(it) },
                    onUpdateAudio = { viewModel.updateAudioSettings(it) },
                    onGoLiveClick = { launchGoLive(alsoRecord = false) },
                    onPhotoSaved = { viewModel.showMessage(it) }
                )

                AppRoute.VTUBER_LIVE -> VTuberScreen(
                    vtuberState = vtuberState,
                    micLevel = micLevel,
                    onSelectExpression = { viewModel.setVtuberExpression(it) },
                    onUpdateAssets = { n, h, hy, bg -> viewModel.updateVtuberAssets(n, h, hy, bg) },
                    onGoLiveClick = { launchGoLive(alsoRecord = false) }
                )

                AppRoute.MY_STUDIO -> MyStudioScreen(
                    assets = studioAssets,
                    musicIsPlaying = musicIsPlaying,
                    currentTrackName = currentTrackName,
                    musicVolume = audioSettings.musicVolume,
                    onAddAsset = { cat, n, u, m -> viewModel.addStudioAsset(cat, n, u, m) },
                    onDeleteAsset = { viewModel.deleteStudioAsset(it) },
                    onAddToActiveScene = { n, t, c ->
                        viewModel.addOverlay(n, t, c)
                        currentRoute = AppRoute.STUDIO
                    },
                    onPlayMusic = { viewModel.playMusicAsset(it) },
                    onToggleMusicPlayPause = { viewModel.toggleMusicPlayPause() },
                    onSetMusicVolume = { viewModel.setMusicVolume(it) }
                )
            }
        }
    }
}
