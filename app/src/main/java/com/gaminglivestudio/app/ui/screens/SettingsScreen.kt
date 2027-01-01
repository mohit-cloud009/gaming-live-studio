package com.gaminglivestudio.app.ui.screens

import android.os.Build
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
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.BitratePreset
import com.gaminglivestudio.app.domain.model.ChatOverlaySettings
import com.gaminglivestudio.app.domain.model.PlatformCredential
import com.gaminglivestudio.app.domain.model.StreamFps
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.domain.model.VideoResolution
import com.gaminglivestudio.app.domain.recommender.RecommendationResult
import com.gaminglivestudio.app.ui.components.StudioCard
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioSuccessGreen
import com.gaminglivestudio.app.ui.theme.StudioSurfaceElevated
import com.gaminglivestudio.app.ui.theme.StudioTextPrimary
import com.gaminglivestudio.app.ui.theme.StudioTextSecondary
import com.gaminglivestudio.app.ui.theme.StudioWarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    selectedPlatform: StreamingPlatform,
    streamTitle: String,
    platformCredentials: List<PlatformCredential>,
    getStoredRtmpUrl: (StreamingPlatform) -> String,
    streamSettings: StreamSettings,
    audioSettings: AudioSettings,
    chatSettings: ChatOverlaySettings,
    hideSensitiveNotifications: Boolean,
    keepScreenOn: Boolean,
    recommendation: RecommendationResult?,
    hasCameraPermission: Boolean,
    hasMicPermission: Boolean,
    hasNotificationPermission: Boolean,
    hasOverlayPermission: Boolean,
    onSelectPlatform: (StreamingPlatform) -> Unit,
    onUpdateStreamTitle: (String) -> Unit,
    onSavePlatformConfig: (StreamingPlatform, String, String?, String?) -> Unit,
    onClearPlatformKey: (StreamingPlatform) -> Unit,
    onUpdateStreamSettings: (StreamSettings) -> Unit,
    onApplyRecommended: () -> Unit,
    onUpdateAudioSettings: (AudioSettings) -> Unit,
    onUpdateChatSettings: (ChatOverlaySettings) -> Unit,
    onUpdatePrivacy: (Boolean, Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit
) {
    var editingUrl by remember(selectedPlatform) { mutableStateOf(getStoredRtmpUrl(selectedPlatform)) }
    var newStreamKey by remember(selectedPlatform) { mutableStateOf("") }
    var youtubeApiKey by remember { mutableStateOf("") }
    var titleDraft by remember(streamTitle) { mutableStateOf(streamTitle) }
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
        item {
            Text("Settings", style = MaterialTheme.typography.headlineLarge)
        }

        // 1. Streaming Platform & Credentials
        item {
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Streaming Platform & RTMP", style = MaterialTheme.typography.titleLarge)

                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = {
                            titleDraft = it
                            onUpdateStreamTitle(it)
                        },
                        label = { Text("Stream Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StreamingPlatform.entries.forEach { platform ->
                            FilterChip(
                                selected = platform == selectedPlatform,
                                onClick = { onSelectPlatform(platform) },
                                label = { Text(platform.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StudioAccent,
                                    selectedLabelColor = StudioTextPrimary
                                )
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
                            label = { Text("Twitch Channel Name (for Live Chat)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (selectedPlatform == StreamingPlatform.YOUTUBE) {
                        OutlinedTextField(
                            value = chatSettings.youtubeLiveChatId,
                            onValueChange = { onUpdateChatSettings(chatSettings.copy(youtubeLiveChatId = it)) },
                            label = { Text("YouTube LiveChatId (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = youtubeApiKey,
                            onValueChange = { youtubeApiKey = it },
                            label = { Text("YouTube Data API v3 Key (optional)") },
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
                        ) {
                            Text("Save Securely")
                        }
                        if (activeCred?.hasStreamKey == true) {
                            OutlinedButton(
                                onClick = { onClearPlatformKey(selectedPlatform) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Clear Key")
                            }
                        }
                    }
                }
            }
        }

        // 2. Video & Bitrate Settings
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
                        Text("Video & Encoding", style = MaterialTheme.typography.titleLarge)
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

                    Text("Video Bitrate", style = MaterialTheme.typography.titleMedium)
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

                    SettingSwitchRow(
                        title = "Adaptive Bitrate",
                        subtitle = "Dynamically adjusts bitrate on network congestion",
                        checked = streamSettings.adaptiveBitrateEnabled,
                        onCheckedChange = {
                            onUpdateStreamSettings(streamSettings.copy(adaptiveBitrateEnabled = it))
                        }
                    )
                    SettingSwitchRow(
                        title = "Auto-Reconnect",
                        subtitle = "Exponential backoff retry if RTMP drops",
                        checked = streamSettings.autoReconnectEnabled,
                        onCheckedChange = {
                            onUpdateStreamSettings(streamSettings.copy(autoReconnectEnabled = it))
                        }
                    )
                }
            }
        }

        // 3. Audio Settings
        item {
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Audio Settings", style = MaterialTheme.typography.titleLarge)
                    SettingSwitchRow(
                        title = "Microphone Capture",
                        subtitle = "44.1 kHz stereo AAC encoding",
                        checked = audioSettings.micEnabled,
                        onCheckedChange = { onUpdateAudioSettings(audioSettings.copy(micEnabled = it)) }
                    )
                    SettingSwitchRow(
                        title = "Internal Game Audio",
                        subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                            "Uses AudioPlaybackCapture (Android 10+)"
                        else "Unavailable below Android 10 (API 29)",
                        checked = audioSettings.internalAudioEnabled,
                        onCheckedChange = { onUpdateAudioSettings(audioSettings.copy(internalAudioEnabled = it)) }
                    )
                }
            }
        }

        // 4. Overlay & Chat Settings
        item {
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Overlay & Chat Settings", style = MaterialTheme.typography.titleLarge)
                    SettingSwitchRow(
                        title = "Enable Chat Overlay",
                        subtitle = "Display live chat messages on stage",
                        checked = chatSettings.enabled,
                        onCheckedChange = { onUpdateChatSettings(chatSettings.copy(enabled = it)) }
                    )
                    Text("Max Visible Messages: ${chatSettings.maxVisibleMessages}", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = chatSettings.maxVisibleMessages.toFloat(),
                        onValueChange = { onUpdateChatSettings(chatSettings.copy(maxVisibleMessages = it.toInt())) },
                        valueRange = 2f..12f,
                        colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                    )
                    Text("Chat Background Opacity: ${(chatSettings.backgroundOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = chatSettings.backgroundOpacity,
                        onValueChange = { onUpdateChatSettings(chatSettings.copy(backgroundOpacity = it)) },
                        valueRange = 0.1f..0.95f,
                        colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                    )
                }
            }
        }

        // 5. Permissions & Floating Control Panel
        item {
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Permissions", style = MaterialTheme.typography.titleLarge)
                    PermissionStatusRow("Camera", hasCameraPermission)
                    PermissionStatusRow("Microphone", hasMicPermission)
                    PermissionStatusRow("Notifications (Android 13+)", hasNotificationPermission)
                    PermissionStatusRow("Floating Control Panel (Overlay)", hasOverlayPermission)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Grant Core Permissions")
                        }
                        if (!hasOverlayPermission) {
                            OutlinedButton(
                                onClick = onRequestOverlayPermission,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Enable Overlay")
                            }
                        }
                    }
                }
            }
        }

        // 6. Privacy, Theme & About
        item {
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Privacy & Theme", style = MaterialTheme.typography.titleLarge)
                    SettingSwitchRow(
                        title = "Mask Stream Keys",
                        subtitle = "Encrypted AES-256 storage; keys are never displayed in full",
                        checked = true,
                        onCheckedChange = {}
                    )
                    SettingSwitchRow(
                        title = "Hide Sensitive Notifications",
                        subtitle = "Keep private alerts off stream when possible",
                        checked = hideSensitiveNotifications,
                        onCheckedChange = { onUpdatePrivacy(it, keepScreenOn) }
                    )
                    SettingSwitchRow(
                        title = "Keep Screen On in Studio",
                        subtitle = "Prevents display sleep during live monitoring",
                        checked = keepScreenOn,
                        onCheckedChange = { onUpdatePrivacy(hideSensitiveNotifications, it) }
                    )

                    Spacer(Modifier.height(6.dp))
                    Text("Theme: Dark Gaming Studio (#101114 / #FF642D)", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Gaming Live Studio v${BuildConfig.VERSION_NAME} • Independent Jetpack Compose + MediaCodec + RTMP Engine",
                        style = MaterialTheme.typography.labelSmall,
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
