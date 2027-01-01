package com.gaminglivestudio.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.gaminglivestudio.app.BuildConfig
import com.gaminglivestudio.app.domain.model.AlertConfig
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.BitratePreset
import com.gaminglivestudio.app.domain.model.CameraOverlayConfig
import com.gaminglivestudio.app.domain.model.CameraShape
import com.gaminglivestudio.app.domain.model.ChatOverlaySettings
import com.gaminglivestudio.app.domain.model.MultistreamDestination
import com.gaminglivestudio.app.domain.model.MultistreamMode
import com.gaminglivestudio.app.domain.model.PlatformCredential
import com.gaminglivestudio.app.domain.model.RecordingFileInfo
import com.gaminglivestudio.app.domain.model.StreamFps
import com.gaminglivestudio.app.domain.model.StreamOrientation
import com.gaminglivestudio.app.domain.model.StreamPrivacy
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamSetupMetadata
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.domain.model.VideoResolution
import com.gaminglivestudio.app.domain.recommender.RecommendationResult
import com.gaminglivestudio.app.ui.components.StudioCard
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioSuccessGreen
import com.gaminglivestudio.app.ui.theme.StudioTextPrimary
import com.gaminglivestudio.app.ui.theme.StudioTextSecondary
import com.gaminglivestudio.app.ui.theme.StudioWarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    selectedPlatform: StreamingPlatform,
    streamSetup: StreamSetupMetadata,
    platformCredentials: List<PlatformCredential>,
    getStoredRtmpUrl: (StreamingPlatform) -> String,
    streamSettings: StreamSettings,
    audioSettings: AudioSettings,
    cameraConfig: CameraOverlayConfig,
    chatSettings: ChatOverlaySettings,
    multistreamMode: MultistreamMode,
    relayServerUrl: String,
    multistreamDestinations: List<MultistreamDestination>,
    alertConfigs: List<AlertConfig>,
    savedRecordings: List<RecordingFileInfo>,
    availableStorageMb: Long,
    hideSensitiveNotifications: Boolean,
    keepScreenOn: Boolean,
    recommendation: RecommendationResult?,
    hasCameraPermission: Boolean,
    hasMicPermission: Boolean,
    hasNotificationPermission: Boolean,
    hasOverlayPermission: Boolean,
    onSelectPlatform: (StreamingPlatform) -> Unit,
    onUpdateStreamSetup: (StreamSetupMetadata) -> Unit,
    onSavePlatformConfig: (StreamingPlatform, String, String?, String?) -> Unit,
    onClearPlatformKey: (StreamingPlatform) -> Unit,
    onUpdateStreamSettings: (StreamSettings) -> Unit,
    onApplyRecommended: () -> Unit,
    onUpdateAudioSettings: (AudioSettings) -> Unit,
    onUpdateCameraConfig: (CameraOverlayConfig) -> Unit,
    onUpdateChatSettings: (ChatOverlaySettings) -> Unit,
    onUpdateMultistream: (MultistreamMode, String) -> Unit,
    onToggleMultistreamDest: (StreamingPlatform, Boolean) -> Unit,
    onUpdateAlertConfig: (AlertConfig) -> Unit,
    onRefreshStorage: () -> Unit,
    onUpdatePrivacy: (Boolean, Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit
) {
    var editingUrl by remember(selectedPlatform) { mutableStateOf(getStoredRtmpUrl(selectedPlatform)) }
    var newStreamKey by remember(selectedPlatform) { mutableStateOf("") }
    var youtubeApiKey by remember { mutableStateOf("") }
    var relayDraft by remember(relayServerUrl) { mutableStateOf(relayServerUrl) }
    var customBitrateDraft by remember(streamSettings.customBitrateKbps) {
        mutableStateOf(streamSettings.customBitrateKbps.toString())
    }
    val activeCred = platformCredentials.firstOrNull { it.platform == selectedPlatform }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Text("Settings", style = MaterialTheme.typography.headlineLarge) }

        // 1. GENERAL
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. General & Stream Setup", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = streamSetup.title,
                        onValueChange = { onUpdateStreamSetup(streamSetup.copy(title = it)) },
                        label = { Text("Stream Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = streamSetup.description,
                        onValueChange = { onUpdateStreamSetup(streamSetup.copy(description = it)) },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = streamSetup.category,
                        onValueChange = { onUpdateStreamSetup(streamSetup.copy(category = it)) },
                        label = { Text("Category (e.g. Gaming, FPS, Esports)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StreamPrivacy.entries.forEach { p ->
                            FilterChip(
                                selected = streamSetup.privacy == p,
                                onClick = { onUpdateStreamSetup(streamSetup.copy(privacy = p)) },
                                label = { Text(p.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAccent)
                            )
                        }
                    }
                }
            }
        }

        // 2. STREAMING & MULTISTREAM (Part 17)
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Streaming & Multistream", style = MaterialTheme.typography.titleLarge)
                    Text("Mode", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MultistreamMode.entries.forEach { m ->
                            FilterChip(
                                selected = multistreamMode == m,
                                onClick = { onUpdateMultistream(m, relayDraft) },
                                label = { Text(m.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAccent)
                            )
                        }
                    }
                    if (multistreamMode == MultistreamMode.SERVER_RELAY) {
                        OutlinedTextField(
                            value = relayDraft,
                            onValueChange = {
                                relayDraft = it
                                onUpdateMultistream(multistreamMode, it)
                            },
                            label = { Text("Relay Server RTMP URL (SRS / Nginx-RTMP / Restream)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text("Direct Multi-Output Destinations:", style = MaterialTheme.typography.bodyMedium)
                        multistreamDestinations.forEach { dest ->
                            SettingSwitchRow(
                                title = dest.platform.displayName,
                                subtitle = if (dest.hasStreamKey) "Ready (${dest.rtmpUrl})" else "Configure key in Accounts below",
                                checked = dest.enabled,
                                onCheckedChange = { onToggleMultistreamDest(dest.platform, it) }
                            )
                        }
                    }
                    SettingSwitchRow(
                        title = "Adaptive Bitrate",
                        subtitle = "Reduces bitrate on network congestion",
                        checked = streamSettings.adaptiveBitrateEnabled,
                        onCheckedChange = { onUpdateStreamSettings(streamSettings.copy(adaptiveBitrateEnabled = it)) }
                    )
                    SettingSwitchRow(
                        title = "Auto-Reconnect",
                        subtitle = "Exponential backoff retry on RTMP drop",
                        checked = streamSettings.autoReconnectEnabled,
                        onCheckedChange = { onUpdateStreamSettings(streamSettings.copy(autoReconnectEnabled = it)) }
                    )
                }
            }
        }

        // 3. VIDEO
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("3. Video & Encoding", style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(onClick = onApplyRecommended, shape = RoundedCornerShape(10.dp)) {
                            Text("Auto-Recommend")
                        }
                    }
                    if (recommendation != null) {
                        Text(recommendation.reason, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("Resolution", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoResolution.entries.forEach { res ->
                            FilterChip(
                                selected = streamSettings.resolution == res,
                                onClick = { onUpdateStreamSettings(streamSettings.copy(resolution = res)) },
                                label = { Text(res.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAccent)
                            )
                        }
                    }
                    Text("Frame Rate", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StreamFps.entries.forEach { fps ->
                            FilterChip(
                                selected = streamSettings.fps == fps,
                                onClick = { onUpdateStreamSettings(streamSettings.copy(fps = fps)) },
                                label = { Text(fps.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAccent)
                            )
                        }
                    }
                    Text("Orientation", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StreamOrientation.entries.forEach { ori ->
                            FilterChip(
                                selected = streamSettings.orientation == ori,
                                onClick = { onUpdateStreamSettings(streamSettings.copy(orientation = ori)) },
                                label = { Text(ori.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAccent)
                            )
                        }
                    }
                    Text("Bitrate", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BitratePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = streamSettings.bitratePreset == preset,
                                onClick = { onUpdateStreamSettings(streamSettings.copy(bitratePreset = preset)) },
                                label = { Text(preset.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAccent)
                            )
                        }
                    }
                    if (streamSettings.bitratePreset == BitratePreset.CUSTOM) {
                        OutlinedTextField(
                            value = customBitrateDraft,
                            onValueChange = { raw ->
                                customBitrateDraft = raw
                                raw.toIntOrNull()?.let { kbps ->
                                    onUpdateStreamSettings(streamSettings.copy(customBitrateKbps = kbps.coerceIn(300, 12000)))
                                }
                            },
                            label = { Text("Custom Bitrate (Kbps, 300-12000)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 4. AUDIO
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("4. Audio", style = MaterialTheme.typography.titleLarge)
                    SettingSwitchRow("Microphone Capture", "44.1 kHz AAC-LC (${streamSettings.audioBitrateKbps} Kbps)", audioSettings.micEnabled) {
                        onUpdateAudioSettings(audioSettings.copy(micEnabled = it))
                    }
                    SettingSwitchRow("Internal Game Audio", "Uses AudioPlaybackCapture (Android 10+)", audioSettings.internalAudioEnabled) {
                        onUpdateAudioSettings(audioSettings.copy(internalAudioEnabled = it))
                    }
                }
            }
        }

        // 5. CAMERA
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("5. Camera & Facecam", style = MaterialTheme.typography.titleLarge)
                    SettingSwitchRow("Enable Facecam", "Composited into outgoing RTMP video via OpenGL ES", cameraConfig.enabled) {
                        onUpdateCameraConfig(cameraConfig.copy(enabled = it))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CameraShape.entries.forEach { shp ->
                            FilterChip(
                                selected = cameraConfig.shape == shp,
                                onClick = { onUpdateCameraConfig(cameraConfig.copy(shape = shp)) },
                                label = { Text(shp.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAccent)
                            )
                        }
                    }
                }
            }
        }

        // 6. OVERLAYS & ALERTS (Part 9 & 10)
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("6. Overlays, Chat & Alerts", style = MaterialTheme.typography.titleLarge)
                    SettingSwitchRow("Chat Overlay", "Show incoming chat on stage", chatSettings.enabled) {
                        onUpdateChatSettings(chatSettings.copy(enabled = it))
                    }
                    SettingSwitchRow("Chat Text-to-Speech", "Speak incoming messages via Android TTS", chatSettings.ttsEnabled) {
                        onUpdateChatSettings(chatSettings.copy(ttsEnabled = it))
                    }
                    Text("Chat Opacity: ${(chatSettings.backgroundOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = chatSettings.backgroundOpacity,
                        onValueChange = { onUpdateChatSettings(chatSettings.copy(backgroundOpacity = it)) },
                        valueRange = 0.1f..0.95f,
                        colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                    )
                    Text("Alerts (Requires Connected Platform/Webhook)", style = MaterialTheme.typography.titleMedium)
                    alertConfigs.forEach { alert ->
                        SettingSwitchRow(alert.type.label, alert.templateText, alert.enabled) {
                            onUpdateAlertConfig(alert.copy(enabled = it))
                        }
                    }
                }
            }
        }

        // 7. NOTIFICATIONS & PERMISSIONS
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("7. Notifications & Permissions", style = MaterialTheme.typography.titleLarge)
                    PermissionStatusRow("Camera", hasCameraPermission)
                    PermissionStatusRow("Microphone", hasMicPermission)
                    PermissionStatusRow("Notifications", hasNotificationPermission)
                    PermissionStatusRow("Floating Controller (Overlay)", hasOverlayPermission)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Grant Permissions") }
                        if (!hasOverlayPermission) {
                            OutlinedButton(onClick = onRequestOverlayPermission, shape = RoundedCornerShape(12.dp)) {
                                Text("Enable Overlay")
                            }
                        }
                    }
                }
            }
        }

        // 8. ACCOUNTS (YouTube, Twitch, Kick, Custom RTMP)
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("8. Accounts & RTMP Credentials", style = MaterialTheme.typography.titleLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StreamingPlatform.entries.forEach { platform ->
                            FilterChip(
                                selected = platform == selectedPlatform,
                                onClick = { onSelectPlatform(platform) },
                                label = { Text(platform.displayName) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAccent)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = editingUrl,
                        onValueChange = { editingUrl = it },
                        label = { Text("RTMP Server URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newStreamKey,
                        onValueChange = { newStreamKey = it },
                        label = {
                            Text(
                                if (activeCred?.hasStreamKey == true)
                                    "Stream Key (Stored: ${activeCred.maskedStreamKey})"
                                else "Enter Stream Key"
                            )
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (selectedPlatform == StreamingPlatform.TWITCH) {
                        OutlinedTextField(
                            value = chatSettings.twitchChannel,
                            onValueChange = { onUpdateChatSettings(chatSettings.copy(twitchChannel = it)) },
                            label = { Text("Twitch Channel Name (for IRC Chat)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (selectedPlatform == StreamingPlatform.YOUTUBE) {
                        OutlinedTextField(
                            value = chatSettings.youtubeLiveChatId,
                            onValueChange = { onUpdateChatSettings(chatSettings.copy(youtubeLiveChatId = it)) },
                            label = { Text("YouTube LiveChatId") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = youtubeApiKey,
                            onValueChange = { youtubeApiKey = it },
                            label = { Text("YouTube Data API v3 Key") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                onSavePlatformConfig(
                                    selectedPlatform,
                                    editingUrl,
                                    newStreamKey.takeIf { it.isNotBlank() },
                                    youtubeApiKey.takeIf { it.isNotBlank() }
                                )
                                newStreamKey = ""
                                youtubeApiKey = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Save Securely") }
                        if (activeCred?.hasStreamKey == true) {
                            OutlinedButton(onClick = { onClearPlatformKey(selectedPlatform) }) {
                                Text("Disconnect")
                            }
                        }
                    }
                }
            }
        }

        // 9. STORAGE & RECORDINGS
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("9. Storage & Recordings", style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(onClick = onRefreshStorage) { Text("Refresh") }
                    }
                    Text("Available Storage: $availableStorageMb MB", style = MaterialTheme.typography.bodyMedium)
                    Text("Saved MP4 Recordings: ${savedRecordings.size}", style = MaterialTheme.typography.bodyMedium)
                    savedRecordings.take(5).forEach { rec ->
                        Text(
                            text = "• ${rec.name} (${rec.sizeBytes / 1024} KB)",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // 10. PRIVACY
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("10. Privacy", style = MaterialTheme.typography.titleLarge)
                    SettingSwitchRow("Hide Sensitive Notifications", "Protects private alerts during screen capture", hideSensitiveNotifications) {
                        onUpdatePrivacy(it, keepScreenOn)
                    }
                    SettingSwitchRow("Keep Screen On", "Prevents display sleep while monitoring stream", keepScreenOn) {
                        onUpdatePrivacy(hideSensitiveNotifications, it)
                    }
                }
            }
        }

        // 11. ABOUT
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("11. About", style = MaterialTheme.typography.titleLarge)
                    Text("Gaming Live Studio v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Independent Android Live Streaming Studio built with Jetpack Compose, CameraX, MediaProjection, OpenGL ES 2.0, MediaCodec, MediaMuxer, Room, DataStore, and RTMP/RTMPS.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = StudioAccent)
        )
    }
}

@Composable
private fun PermissionStatusRow(name: String, granted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = if (granted) "Granted" else "Required",
            style = MaterialTheme.typography.labelLarge.copy(
                color = if (granted) StudioSuccessGreen else StudioWarningAmber
            )
        )
    }
}
