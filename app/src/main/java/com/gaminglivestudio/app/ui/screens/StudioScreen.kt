package com.gaminglivestudio.app.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.CameraFacing
import com.gaminglivestudio.app.domain.model.CameraOverlayConfig
import com.gaminglivestudio.app.domain.model.CameraShape
import com.gaminglivestudio.app.domain.model.ChatMessage
import com.gaminglivestudio.app.domain.model.ChatOverlaySettings
import com.gaminglivestudio.app.domain.model.OverlayElement
import com.gaminglivestudio.app.domain.model.OverlayType
import com.gaminglivestudio.app.domain.model.SceneConfig
import com.gaminglivestudio.app.domain.model.StreamHealthMetrics
import com.gaminglivestudio.app.domain.model.StreamState
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.ui.components.CameraXPreviewBox
import com.gaminglivestudio.app.ui.components.LiveChatOverlayBox
import com.gaminglivestudio.app.ui.components.StreamControlPanelCard
import com.gaminglivestudio.app.ui.components.StudioCard
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioSurfaceBorder
import com.gaminglivestudio.app.ui.theme.StudioSurfaceElevated
import com.gaminglivestudio.app.ui.theme.StudioTextPrimary
import com.gaminglivestudio.app.ui.theme.StudioTextSecondary
import com.gaminglivestudio.app.ui.theme.StudioWarningAmber
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
    scenes: List<SceneConfig>,
    activeScene: SceneConfig?,
    overlays: List<OverlayElement>,
    cameraConfig: CameraOverlayConfig,
    audioSettings: AudioSettings,
    chatSettings: ChatOverlaySettings,
    chatMessages: List<ChatMessage>,
    chatStatus: String,
    selectedPlatform: StreamingPlatform,
    health: StreamHealthMetrics,
    hasCameraPermission: Boolean,
    onGoLiveClick: () -> Unit,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    onSwitchScene: (Long) -> Unit,
    onAddScene: (String, Boolean, Boolean, Boolean, String) -> Unit,
    onRenameScene: (Long, String) -> Unit,
    onDeleteScene: (Long) -> Unit,
    onUpdateCamera: (CameraOverlayConfig) -> Unit,
    onUpdateAudio: (AudioSettings) -> Unit,
    onUpdateChat: (ChatOverlaySettings) -> Unit,
    onConnectChat: () -> Unit,
    onDisconnectChat: () -> Unit
) {
    val context = LocalContext.current
    val gifImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) add(ImageDecoderDecoder.Factory())
                else add(GifDecoder.Factory())
            }
            .build()
    }

    var showAddSceneDialog by remember { mutableStateOf(false) }
    var sceneToRename by remember { mutableStateOf<SceneConfig?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Live Stage Preview
        item {
            Text("Live Stage Preview", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(activeScene?.backgroundColorHex ?: 0xFF101114))
                    .border(1.5.dp, StudioSurfaceBorder, RoundedCornerShape(18.dp))
            ) {
                val stageW = constraints.maxWidth.toFloat()
                val stageH = constraints.maxHeight.toFloat()

                // Screen Capture / Scene Status Background
                if (activeScene?.showScreenCapture == true) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ScreenShare,
                            contentDescription = null,
                            tint = StudioTextSecondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (health.state == StreamState.LIVE) "Screen Capture Active" else "Gameplay Screen Source",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else if (!activeScene?.statusBannerText.isNullOrBlank()) {
                    Text(
                        text = activeScene!!.statusBannerText,
                        style = MaterialTheme.typography.headlineMedium.copy(color = StudioAccent),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Multi-layer Overlays
                overlays.forEach { el ->
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (el.xFraction * stageW - 60).roundToInt().coerceIn(0, (stageW - 40).toInt()),
                                    (el.yFraction * stageH - 20).roundToInt().coerceIn(0, (stageH - 30).toInt())
                                )
                            }
                            .rotate(el.rotationDegrees)
                            .alpha(el.opacity)
                    ) {
                        when (el.type) {
                            OverlayType.TEXT -> {
                                Text(
                                    text = el.content,
                                    color = Color(el.textColorHex),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(el.backgroundColorHex))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            OverlayType.IMAGE, OverlayType.LOGO, OverlayType.GIF -> {
                                AsyncImage(
                                    model = el.content,
                                    imageLoader = gifImageLoader,
                                    contentDescription = el.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size((72 * el.scale).dp)
                                )
                            }
                        }
                    }
                }

                // CameraX Facecam Overlay
                if (cameraConfig.enabled && activeScene?.showCamera != false) {
                    val camSizeDp = (maxWidth * cameraConfig.sizeFraction.coerceIn(0.14f, 0.45f))
                    CameraXPreviewBox(
                        facing = cameraConfig.facing,
                        shape = cameraConfig.shape,
                        hasCameraPermission = hasCameraPermission,
                        modifier = Modifier
                            .size(camSizeDp)
                            .offset {
                                IntOffset(
                                    (cameraConfig.xFraction * stageW - 40).roundToInt()
                                        .coerceIn(0, (stageW - 60).toInt().coerceAtLeast(0)),
                                    (cameraConfig.yFraction * stageH - 40).roundToInt()
                                        .coerceIn(0, (stageH - 60).toInt().coerceAtLeast(0))
                                )
                            }
                    )
                }

                // Live Chat Overlay
                if (chatSettings.enabled && activeScene?.showChatOverlay != false) {
                    LiveChatOverlayBox(
                        messages = chatMessages,
                        settings = chatSettings,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .fillMaxWidth(0.58f)
                    )
                }
            }
        }

        // 2. Scene Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Scenes", style = MaterialTheme.typography.titleLarge)
                Row {
                    if (activeScene != null) {
                        IconButton(onClick = { sceneToRename = activeScene }) {
                            Icon(Icons.Default.Edit, contentDescription = "Rename scene", tint = StudioTextSecondary)
                        }
                        IconButton(onClick = { onDeleteScene(activeScene.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete scene", tint = StudioTextSecondary)
                        }
                    }
                    IconButton(onClick = { showAddSceneDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add scene", tint = StudioAccent)
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(scenes, key = { it.id }) { scene ->
                    FilterChip(
                        selected = scene.id == activeScene?.id,
                        onClick = { onSwitchScene(scene.id) },
                        label = { Text(scene.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioAccent,
                            selectedLabelColor = StudioTextPrimary,
                            containerColor = StudioSurfaceElevated,
                            labelColor = StudioTextSecondary
                        )
                    )
                }
            }
        }

        // 3. Stream Control Panel
        item {
            StreamControlPanelCard(
                metrics = health,
                onPauseResume = onPauseResume,
                onStop = onStop
            )
            if (health.state == StreamState.IDLE) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onGoLiveClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Start Live Broadcast", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // 4. Audio Mixer
        item {
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Audio Mixer", style = MaterialTheme.typography.titleLarge)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Microphone", style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = audioSettings.micEnabled,
                            onCheckedChange = { onUpdateAudio(audioSettings.copy(micEnabled = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = StudioAccent)
                        )
                    }
                    Slider(
                        value = audioSettings.micVolume,
                        onValueChange = { onUpdateAudio(audioSettings.copy(micVolume = it)) },
                        valueRange = 0f..1.5f,
                        colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Internal Game Audio", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    "Supported on Android 10+ (apps may opt out via manifest)"
                                } else {
                                    "Requires Android 10+ (API 29). Device uses Mic only."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) StudioTextSecondary else StudioWarningAmber
                            )
                        }
                        Switch(
                            checked = audioSettings.internalAudioEnabled,
                            onCheckedChange = { onUpdateAudio(audioSettings.copy(internalAudioEnabled = it)) },
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
                            colors = SwitchDefaults.colors(checkedTrackColor = StudioAccent)
                        )
                    }
                    Slider(
                        value = audioSettings.internalAudioVolume,
                        onValueChange = { onUpdateAudio(audioSettings.copy(internalAudioVolume = it)) },
                        valueRange = 0f..1.5f,
                        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
                        colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                    )
                }
            }
        }

        // 5. Camera & Facecam Controls
        item {
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Camera & Facecam", style = MaterialTheme.typography.titleLarge)
                        Switch(
                            checked = cameraConfig.enabled,
                            onCheckedChange = { onUpdateCamera(cameraConfig.copy(enabled = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = StudioAccent)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = cameraConfig.facing == CameraFacing.FRONT,
                            onClick = {
                                onUpdateCamera(
                                    cameraConfig.copy(
                                        facing = if (cameraConfig.facing == CameraFacing.FRONT) CameraFacing.REAR else CameraFacing.FRONT
                                    )
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Cameraswitch, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (cameraConfig.facing == CameraFacing.FRONT) "Front Cam" else "Rear Cam") }
                        )
                        FilterChip(
                            selected = cameraConfig.shape == CameraShape.CIRCLE,
                            onClick = {
                                onUpdateCamera(
                                    cameraConfig.copy(
                                        shape = if (cameraConfig.shape == CameraShape.CIRCLE) CameraShape.RECTANGLE else CameraShape.CIRCLE
                                    )
                                )
                            },
                            label = { Text(if (cameraConfig.shape == CameraShape.CIRCLE) "Circle" else "Rectangle") }
                        )
                    }

                    Text("Size: ${(cameraConfig.sizeFraction * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = cameraConfig.sizeFraction,
                        onValueChange = { onUpdateCamera(cameraConfig.copy(sizeFraction = it)) },
                        valueRange = 0.14f..0.45f,
                        colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                    )

                    Text("Horizontal Position", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = cameraConfig.xFraction,
                        onValueChange = { onUpdateCamera(cameraConfig.copy(xFraction = it)) },
                        valueRange = 0.05f..0.85f,
                        colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                    )

                    Text("Vertical Position", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = cameraConfig.yFraction,
                        onValueChange = { onUpdateCamera(cameraConfig.copy(yFraction = it)) },
                        valueRange = 0.05f..0.85f,
                        colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                    )
                }
            }
        }

        // 6. Live Chat Connector
        item {
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = StudioAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("Live Chat (${selectedPlatform.displayName})", style = MaterialTheme.typography.titleLarge)
                        }
                        Switch(
                            checked = chatSettings.enabled,
                            onCheckedChange = { onUpdateChat(chatSettings.copy(enabled = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = StudioAccent)
                        )
                    }
                    Text("Status: $chatStatus", style = MaterialTheme.typography.bodyMedium)
                    Text(selectedPlatform.chatApiNote, style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onConnectChat,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Connect Chat")
                        }
                        Button(
                            onClick = onDisconnectChat,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Disconnect")
                        }
                    }
                }
            }
        }
    }

    if (showAddSceneDialog) {
        AddSceneDialog(
            onDismiss = { showAddSceneDialog = false },
            onConfirm = { name, screen, cam, chat, banner ->
                onAddScene(name, screen, cam, chat, banner)
                showAddSceneDialog = false
            }
        )
    }

    sceneToRename?.let { target ->
        RenameSceneDialog(
            currentName = target.name,
            onDismiss = { sceneToRename = null },
            onConfirm = { newName ->
                onRenameScene(target.id, newName)
                sceneToRename = null
            }
        )
    }
}

@Composable
private fun AddSceneDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean, Boolean, Boolean, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var banner by remember { mutableStateOf("") }
    var showScreen by remember { mutableStateOf(true) }
    var showCam by remember { mutableStateOf(true) }
    var showChat by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Scene") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Scene Name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = banner,
                    onValueChange = { banner = it },
                    label = { Text("Status Banner (optional)") },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = showScreen, onCheckedChange = { showScreen = it })
                    Text("Screen Capture")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = showCam, onCheckedChange = { showCam = it })
                    Text("Facecam")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = showChat, onCheckedChange = { showChat = it })
                    Text("Live Chat Overlay")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, showScreen, showCam, showChat, banner) }) {
                Text("Create", color = StudioAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RenameSceneDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Scene") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Scene Name") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }) {
                Text("Save", color = StudioAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
