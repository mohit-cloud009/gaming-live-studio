package com.gaminglivestudio.app.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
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
import com.gaminglivestudio.app.domain.model.StreamOrientation
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamState
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.streaming.qr.QrCodeGenerator
import com.gaminglivestudio.app.ui.components.CameraXPreviewBox
import com.gaminglivestudio.app.ui.components.LiveBadge
import com.gaminglivestudio.app.ui.components.LiveChatOverlayBox
import com.gaminglivestudio.app.ui.components.StreamControlPanelCard
import com.gaminglivestudio.app.ui.components.StudioCard
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioLiveRed
import com.gaminglivestudio.app.ui.theme.StudioSurfaceBorder
import com.gaminglivestudio.app.ui.theme.StudioSurfaceElevated
import com.gaminglivestudio.app.ui.theme.StudioTextPrimary
import com.gaminglivestudio.app.ui.theme.StudioTextSecondary
import com.gaminglivestudio.app.ui.theme.StudioWarningAmber
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    scenes: List<SceneConfig>,
    activeScene: SceneConfig?,
    overlays: List<OverlayElement>,
    cameraConfig: CameraOverlayConfig,
    audioSettings: AudioSettings,
    streamSettings: StreamSettings,
    chatSettings: ChatOverlaySettings,
    chatMessages: List<ChatMessage>,
    chatStatus: String,
    selectedPlatform: StreamingPlatform,
    health: StreamHealthMetrics,
    hasCameraPermission: Boolean,
    onBackClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onGoLiveClick: () -> Unit,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    onToggleRecording: () -> Unit,
    onToggleOrientation: () -> Unit,
    onSwitchScene: (Long) -> Unit,
    onAddScene: (String, Boolean, Boolean, Boolean, String) -> Unit,
    onDuplicateScene: (SceneConfig) -> Unit,
    onRenameScene: (Long, String) -> Unit,
    onDeleteScene: (Long) -> Unit,
    onAddSource: (String, OverlayType, String) -> Unit,
    onUpdateOverlay: (OverlayElement) -> Unit,
    onRemoveOverlay: (Long) -> Unit,
    onMoveOverlayLayer: (Long, Int) -> Unit,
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
    var showAddSourceSheet by remember { mutableStateOf(false) }
    var showStopConfirmDialog by remember { mutableStateOf(false) }
    var pendingSourceType by remember { mutableStateOf<OverlayType?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val t = pendingSourceType
        if (uri != null && t != null) {
            onAddSource(t.label, t, uri.toString())
        }
        pendingSourceType = null
    }

    val isPortraitPreview = streamSettings.orientation == StreamOrientation.PORTRAIT

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // TOP BAR: Back, Stream Status, Preview Orientation, Settings
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = StudioTextPrimary)
                    }
                    LiveBadge(state = health.state)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleOrientation) {
                        Icon(Icons.Default.ScreenRotation, contentDescription = "Toggle Orientation", tint = StudioAccent)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = StudioTextSecondary)
                    }
                }
            }
        }

        // CENTER: Live Preview Canvas (Portrait or Landscape) with Drag & Pinch Resize Facecam
        item {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth(if (isPortraitPreview) 0.68f else 1f)
                    .aspectRatio(if (isPortraitPreview) 9f / 16f else 16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(activeScene?.backgroundColorHex ?: 0xFF101114))
                    .border(1.5.dp, StudioSurfaceBorder, RoundedCornerShape(18.dp))
            ) {
                val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                if (activeScene?.showScreenCapture == true) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ScreenShare,
                            contentDescription = null,
                            tint = StudioTextSecondary,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (health.state == StreamState.LIVE) "Screen Capture Live" else "Screen Source (${streamSettings.orientation.label})",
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

                // Visible Sources in Z-order
                overlays.filter { it.visible }.forEach { el ->
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (el.xFraction * stageW - 50).roundToInt().coerceIn(0, (stageW - 40).toInt().coerceAtLeast(0)),
                                    (el.yFraction * stageH - 20).roundToInt().coerceIn(0, (stageH - 30).toInt().coerceAtLeast(0))
                                )
                            }
                            .rotate(el.rotationDegrees)
                            .alpha(el.opacity)
                    ) {
                        when (el.type) {
                            OverlayType.TEXT, OverlayType.WEB_PAGE, OverlayType.MUSIC -> {
                                Text(
                                    text = el.content.ifBlank { el.name },
                                    color = Color(el.textColorHex),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(el.backgroundColorHex))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            OverlayType.QR_CODE -> {
                                val qrBmp = remember(el.content) { QrCodeGenerator.generateBitmap(el.content, 160) }
                                if (qrBmp != null) {
                                    Image(
                                        bitmap = qrBmp.asImageBitmap(),
                                        contentDescription = el.name,
                                        modifier = Modifier.size((68 * el.scale).dp)
                                    )
                                }
                            }
                            else -> {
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

                // Facecam PiP (Drag + Pinch Resize)
                if (cameraConfig.enabled && activeScene?.showCamera != false) {
                    val camSizeDp = (maxWidth * cameraConfig.sizeFraction.coerceIn(0.14f, 0.45f))
                    CameraXPreviewBox(
                        facing = cameraConfig.facing,
                        shape = cameraConfig.shape,
                        hasCameraPermission = hasCameraPermission,
                        borderColorHex = cameraConfig.borderColorHex,
                        borderWidthDp = cameraConfig.borderWidthDp,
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
                            .pointerInput(stageW, stageH) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextX = (cameraConfig.xFraction + pan.x / stageW).coerceIn(0.05f, 0.85f)
                                    val nextY = (cameraConfig.yFraction + pan.y / stageH).coerceIn(0.05f, 0.85f)
                                    val nextSize = (cameraConfig.sizeFraction * zoom).coerceIn(0.14f, 0.45f)
                                    onUpdateCamera(cameraConfig.copy(xFraction = nextX, yFraction = nextY, sizeFraction = nextSize))
                                }
                            }
                    )
                }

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

        // BOTTOM: Scene Selector & Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Scenes", style = MaterialTheme.typography.titleLarge)
                Row {
                    if (activeScene != null) {
                        IconButton(onClick = { onDuplicateScene(activeScene) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate scene", tint = StudioTextSecondary)
                        }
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

        // Add Source & Layer Management
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Scene Sources (${overlays.size})", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { showAddSourceSheet = true },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Source")
                }
            }
        }

        items(overlays, key = { it.id }) { layer ->
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(layer.name, style = MaterialTheme.typography.titleMedium)
                        Text("${layer.type.label} • Z:${layer.zOrder}", style = MaterialTheme.typography.labelSmall)
                    }
                    Row {
                        IconButton(onClick = { onMoveOverlayLayer(layer.id, -1) }) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", tint = StudioTextSecondary)
                        }
                        IconButton(onClick = { onMoveOverlayLayer(layer.id, 1) }) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", tint = StudioTextSecondary)
                        }
                        IconButton(onClick = { onUpdateOverlay(layer.copy(visible = !layer.visible)) }) {
                            Icon(
                                imageVector = if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle Visibility",
                                tint = if (layer.visible) StudioAccent else StudioTextSecondary
                            )
                        }
                        IconButton(onClick = { onUpdateOverlay(layer.copy(locked = !layer.locked)) }) {
                            Icon(
                                imageVector = if (layer.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = "Lock/Unlock",
                                tint = if (layer.locked) StudioWarningAmber else StudioTextSecondary
                            )
                        }
                        IconButton(onClick = { onRemoveOverlay(layer.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StudioLiveRed)
                        }
                    }
                }
            }
        }

        // Live Dashboard & Recording Controls
        item {
            StreamControlPanelCard(
                metrics = health,
                onPauseResume = onPauseResume,
                onStop = { showStopConfirmDialog = true }
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (health.state == StreamState.IDLE) {
                    Button(
                        onClick = onGoLiveClick,
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Go Live")
                    }
                } else {
                    OutlinedButton(
                        onClick = onToggleRecording,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = null,
                            tint = if (health.isRecording) StudioLiveRed else StudioTextSecondary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (health.isRecording) "Stop Rec (${health.recordingDurationSeconds}s)" else "Rec MP4")
                    }
                }
            }
        }

        // Audio Mixer
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        Text("Internal Game Audio (Android 10+)", style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = audioSettings.internalAudioEnabled,
                            onCheckedChange = { onUpdateAudio(audioSettings.copy(internalAudioEnabled = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = StudioAccent)
                        )
                    }
                    Slider(
                        value = audioSettings.internalAudioVolume,
                        onValueChange = { onUpdateAudio(audioSettings.copy(internalAudioVolume = it)) },
                        valueRange = 0f..1.5f,
                        colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                    )
                }
            }
        }

        // Facecam Shape & Border
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Facecam Overlay", style = MaterialTheme.typography.titleLarge)
                        Switch(
                            checked = cameraConfig.enabled,
                            onCheckedChange = { onUpdateCamera(cameraConfig.copy(enabled = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = StudioAccent)
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            label = { Text(if (cameraConfig.facing == CameraFacing.FRONT) "Front" else "Rear") }
                        )
                        CameraShape.entries.forEach { shp ->
                            FilterChip(
                                selected = cameraConfig.shape == shp,
                                onClick = { onUpdateCamera(cameraConfig.copy(shape = shp)) },
                                label = { Text(shp.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAccent)
                            )
                        }
                    }
                }
            }
        }

        // Live Chat & TTS
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Text-to-Speech (TTS)", style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = chatSettings.ttsEnabled,
                            onCheckedChange = { onUpdateChat(chatSettings.copy(ttsEnabled = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = StudioAccent)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onConnectChat, colors = ButtonDefaults.buttonColors(containerColor = StudioAccent)) {
                            Text("Connect Chat")
                        }
                        OutlinedButton(onClick = onDisconnectChat) {
                            Text("Disconnect")
                        }
                    }
                }
            }
        }
    }

    // Stop Broadcast Confirmation Dialog (Part 14)
    if (showStopConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showStopConfirmDialog = false },
            title = { Text("End Live Broadcast?") },
            text = { Text("Are you sure you want to stop streaming to ${selectedPlatform.displayName}?") },
            confirmButton = {
                TextButton(onClick = {
                    showStopConfirmDialog = false
                    onStop()
                }) { Text("Stop Stream", color = StudioLiveRed) }
            },
            dismissButton = {
                TextButton(onClick = { showStopConfirmDialog = false }) { Text("Continue Live") }
            }
        )
    }

    // 11-Source Add Menu Dialog (Part 4)
    if (showAddSourceSheet) {
        var textPromptType by remember { mutableStateOf<OverlayType?>(null) }
        var sourceInput by remember { mutableStateOf("") }

        if (textPromptType == null) {
            AlertDialog(
                onDismissRequest = { showAddSourceSheet = false },
                title = { Text("Add Source to Scene") },
                text = {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OverlayType.entries.forEach { srcType ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    when (srcType) {
                                        OverlayType.CAMERA -> {
                                            onUpdateCamera(cameraConfig.copy(enabled = true))
                                            showAddSourceSheet = false
                                        }
                                        OverlayType.SCREEN -> {
                                            onAddSource("Screen", OverlayType.SCREEN, "Screen Capture")
                                            showAddSourceSheet = false
                                        }
                                        OverlayType.CHAT -> {
                                            onUpdateChat(chatSettings.copy(enabled = true))
                                            showAddSourceSheet = false
                                        }
                                        OverlayType.IMAGE, OverlayType.PNG_AVATAR -> {
                                            pendingSourceType = srcType
                                            showAddSourceSheet = false
                                            mediaPicker.launch("image/*")
                                        }
                                        OverlayType.GIF -> {
                                            pendingSourceType = OverlayType.GIF
                                            showAddSourceSheet = false
                                            mediaPicker.launch("image/gif")
                                        }
                                        OverlayType.VIDEO -> {
                                            pendingSourceType = OverlayType.VIDEO
                                            showAddSourceSheet = false
                                            mediaPicker.launch("video/*")
                                        }
                                        OverlayType.MUSIC -> {
                                            pendingSourceType = OverlayType.MUSIC
                                            showAddSourceSheet = false
                                            mediaPicker.launch("audio/*")
                                        }
                                        else -> textPromptType = srcType
                                    }
                                },
                                label = { Text(srcType.label) }
                            )
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showAddSourceSheet = false }) { Text("Close") }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { textPromptType = null },
                title = { Text("Configure ${textPromptType!!.label}") },
                text = {
                    OutlinedTextField(
                        value = sourceInput,
                        onValueChange = { sourceInput = it },
                        label = { Text("Text or URL") }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (sourceInput.isNotBlank()) {
                            onAddSource(textPromptType!!.label, textPromptType!!, sourceInput)
                        }
                        textPromptType = null
                        showAddSourceSheet = false
                    }) { Text("Add", color = StudioAccent) }
                },
                dismissButton = {
                    TextButton(onClick = { textPromptType = null }) { Text("Back") }
                }
            )
        }
    }

    if (showAddSceneDialog) {
        var name by remember { mutableStateOf("") }
        var banner by remember { mutableStateOf("") }
        var showScreen by remember { mutableStateOf(true) }
        var showCam by remember { mutableStateOf(true) }
        var showChat by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAddSceneDialog = false },
            title = { Text("Create New Scene") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Scene Name") }, singleLine = true)
                    OutlinedTextField(value = banner, onValueChange = { banner = it }, label = { Text("Banner (optional)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(showScreen, { showScreen = it }); Text("Screen Capture") }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(showCam, { showCam = it }); Text("Facecam") }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(showChat, { showChat = it }); Text("Live Chat") }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddScene(name, showScreen, showCam, showChat, banner)
                    showAddSceneDialog = false
                }) { Text("Create", color = StudioAccent) }
            },
            dismissButton = { TextButton(onClick = { showAddSceneDialog = false }) { Text("Cancel") } }
        )
    }

    sceneToRename?.let { target ->
        var name by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { sceneToRename = null },
            title = { Text("Rename Scene") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    onRenameScene(target.id, name)
                    sceneToRename = null
                }) { Text("Save", color = StudioAccent) }
            },
            dismissButton = { TextButton(onClick = { sceneToRename = null }) { Text("Cancel") } }
        )
    }
}
