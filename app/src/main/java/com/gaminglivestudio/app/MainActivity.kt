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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.gaminglivestudio.app.ui.StudioViewModel
import com.gaminglivestudio.app.ui.screens.HomeScreen
import com.gaminglivestudio.app.ui.screens.OverlaysScreen
import com.gaminglivestudio.app.ui.screens.SettingsScreen
import com.gaminglivestudio.app.ui.screens.StudioScreen
import com.gaminglivestudio.app.ui.theme.GamingLiveStudioTheme
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioSurface
import com.gaminglivestudio.app.ui.theme.StudioTextPrimary
import com.gaminglivestudio.app.ui.theme.StudioTextSecondary

private enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    STUDIO("Studio", Icons.Default.Videocam),
    OVERLAYS("Overlays", Icons.Default.Layers),
    SETTINGS("Settings", Icons.Default.Settings)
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
    val streamTitle by viewModel.streamTitle.collectAsState()
    val chatSettings by viewModel.chatSettings.collectAsState()
    val hideNotifications by viewModel.hideSensitiveNotifications.collectAsState()
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()
    val scenes by viewModel.scenes.collectAsState()
    val activeScene by viewModel.activeScene.collectAsState()
    val activeOverlays by viewModel.activeOverlays.collectAsState()
    val recentStreams by viewModel.recentStreams.collectAsState()
    val health by viewModel.streamHealth.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val chatStatus by viewModel.chatConnectionStatus.collectAsState()
    val platformCredentials by viewModel.platformCredentials.collectAsState()
    val recommendation by viewModel.recommendation.collectAsState()
    val uiMessage by viewModel.uiMessage.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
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

    val hasCamera = hasPerm(Manifest.permission.CAMERA)
    val hasMic = hasPerm(Manifest.permission.RECORD_AUDIO)
    val hasNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        hasPerm(Manifest.permission.POST_NOTIFICATIONS)
    } else true
    val hasOverlay = Settings.canDrawOverlays(context)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    val projectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val dpi = context.resources.displayMetrics.densityDpi
            viewModel.startBroadcastWithProjection(result.resultCode, result.data!!, dpi)
            selectedTab = NavTab.STUDIO.ordinal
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

    fun launchGoLive() {
        if (!hasMic || !hasCamera) {
            requestCorePermissions()
            return
        }
        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projectionLauncher.launch(mpm.createScreenCaptureIntent())
    }

    Scaffold(
        containerColor = StudioBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = StudioSurface) {
                NavTab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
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
            when (NavTab.entries[selectedTab]) {
                NavTab.HOME -> HomeScreen(
                    streamTitle = streamTitle,
                    selectedPlatform = selectedPlatform,
                    platformCredentials = platformCredentials,
                    streamSettings = streamSettings,
                    audioSettings = audioSettings,
                    cameraConfig = cameraConfig,
                    health = health,
                    recentStreams = recentStreams,
                    recommendation = recommendation,
                    onGoLiveClick = ::launchGoLive,
                    onStopStreamClick = { viewModel.stopBroadcast() },
                    onSelectPlatform = { viewModel.selectPlatform(it) },
                    onToggleMic = { viewModel.updateAudioSettings(audioSettings.copy(micEnabled = it)) },
                    onToggleCamera = { viewModel.updateCameraConfig(cameraConfig.copy(enabled = it)) },
                    onOpenSettings = { selectedTab = NavTab.SETTINGS.ordinal },
                    onApplyRecommendation = { viewModel.applyRecommendedSettings() }
                )

                NavTab.STUDIO -> StudioScreen(
                    scenes = scenes,
                    activeScene = activeScene,
                    overlays = activeOverlays,
                    cameraConfig = cameraConfig,
                    audioSettings = audioSettings,
                    chatSettings = chatSettings,
                    chatMessages = chatMessages,
                    chatStatus = chatStatus,
                    selectedPlatform = selectedPlatform,
                    health = health,
                    hasCameraPermission = hasCamera,
                    onGoLiveClick = ::launchGoLive,
                    onPauseResume = { viewModel.togglePauseResume() },
                    onStop = { viewModel.stopBroadcast() },
                    onSwitchScene = { viewModel.switchScene(it) },
                    onAddScene = { name, scr, cam, chat, banner ->
                        viewModel.addScene(name, scr, cam, chat, banner)
                    },
                    onRenameScene = { id, name -> viewModel.renameScene(id, name) },
                    onDeleteScene = { viewModel.deleteScene(it) },
                    onUpdateCamera = { viewModel.updateCameraConfig(it) },
                    onUpdateAudio = { viewModel.updateAudioSettings(it) },
                    onUpdateChat = { viewModel.updateChatSettings(it) },
                    onConnectChat = { viewModel.connectLiveChat() },
                    onDisconnectChat = { viewModel.disconnectLiveChat() }
                )

                NavTab.OVERLAYS -> OverlaysScreen(
                    activeScene = activeScene,
                    overlays = activeOverlays,
                    onAddOverlay = { name, type, content ->
                        viewModel.addOverlay(name, type, content)
                    },
                    onUpdateOverlay = { viewModel.updateOverlay(it) },
                    onRemoveOverlay = { viewModel.removeOverlay(it) }
                )

                NavTab.SETTINGS -> SettingsScreen(
                    selectedPlatform = selectedPlatform,
                    streamTitle = streamTitle,
                    platformCredentials = platformCredentials,
                    getStoredRtmpUrl = { viewModel.getStoredRtmpUrl(it) },
                    streamSettings = streamSettings,
                    audioSettings = audioSettings,
                    chatSettings = chatSettings,
                    hideSensitiveNotifications = hideNotifications,
                    keepScreenOn = keepScreenOn,
                    recommendation = recommendation,
                    hasCameraPermission = hasCamera,
                    hasMicPermission = hasMic,
                    hasNotificationPermission = hasNotifications,
                    hasOverlayPermission = hasOverlay,
                    onSelectPlatform = { viewModel.selectPlatform(it) },
                    onUpdateStreamTitle = { viewModel.updateStreamTitle(it) },
                    onSavePlatformConfig = { plat, url, key, ytKey ->
                        viewModel.savePlatformConfig(plat, url, key, ytKey)
                    },
                    onClearPlatformKey = { viewModel.clearPlatformKey(it) },
                    onUpdateStreamSettings = { viewModel.updateStreamSettings(it) },
                    onApplyRecommended = { viewModel.applyRecommendedSettings() },
                    onUpdateAudioSettings = { viewModel.updateAudioSettings(it) },
                    onUpdateChatSettings = { viewModel.updateChatSettings(it) },
                    onUpdatePrivacy = { hide, keep -> viewModel.updatePrivacySettings(hide, keep) },
                    onRequestPermissions = ::requestCorePermissions,
                    onRequestOverlayPermission = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    }
                )
            }
        }
    }
}
