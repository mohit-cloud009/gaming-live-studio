package com.gaminglivestudio.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.filled.BroadcastOnPersonal
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.CameraOverlayConfig
import com.gaminglivestudio.app.domain.model.LiveMode
import com.gaminglivestudio.app.domain.model.PlatformCredential
import com.gaminglivestudio.app.domain.model.RecentStreamRecord
import com.gaminglivestudio.app.domain.model.StreamHealthMetrics
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamState
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import com.gaminglivestudio.app.domain.recommender.RecommendationResult
import com.gaminglivestudio.app.ui.components.LiveBadge
import com.gaminglivestudio.app.ui.components.StudioCard
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioLiveRed
import com.gaminglivestudio.app.ui.theme.StudioSuccessGreen
import com.gaminglivestudio.app.ui.theme.StudioSurfaceBorder
import com.gaminglivestudio.app.ui.theme.StudioSurfaceElevated
import com.gaminglivestudio.app.ui.theme.StudioTextPrimary
import com.gaminglivestudio.app.ui.theme.StudioTextSecondary
import com.gaminglivestudio.app.ui.theme.StudioWarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    streamTitle: String,
    selectedPlatform: StreamingPlatform,
    platformCredentials: List<PlatformCredential>,
    streamSettings: StreamSettings,
    audioSettings: AudioSettings,
    cameraConfig: CameraOverlayConfig,
    health: StreamHealthMetrics,
    recentStreams: List<RecentStreamRecord>,
    recommendation: RecommendationResult?,
    onGoLiveClick: () -> Unit,
    onStopStreamClick: () -> Unit,
    onSelectMode: (LiveMode) -> Unit,
    onOpenConnect: () -> Unit,
    onOpenVideoRecording: () -> Unit,
    onOpenPhoto: () -> Unit,
    onOpenMyStudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectPlatform: (StreamingPlatform) -> Unit,
    onToggleMic: (Boolean) -> Unit,
    onToggleCamera: (Boolean) -> Unit,
    onApplyRecommendation: () -> Unit,
    onNotificationClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. App Logo, Profile & Notifications
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(StudioAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BroadcastOnPersonal,
                            contentDescription = "Gaming Live Studio",
                            tint = StudioTextPrimary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "GAMING LIVE STUDIO",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Creator Studio • ${selectedPlatform.displayName}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiveBadge(state = health.state)
                    IconButton(onClick = onNotificationClick) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = StudioTextSecondary
                        )
                    }
                }
            }
        }

        // 2. Hero Broadcast Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(listOf(StudioSurfaceElevated, StudioBackground))
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Text(
                        text = streamTitle.ifBlank { "Ready to Broadcast" },
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.NetworkCheck,
                            contentDescription = null,
                            tint = StudioSuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${recommendation?.networkQuality?.label ?: health.networkQuality.label} • ${streamSettings.resolution.label} @ ${streamSettings.fps.label} • ${streamSettings.effectiveBitrateKbps} Kbps",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    val isLiveOrConnecting = health.state != StreamState.IDLE
                    Button(
                        onClick = if (isLiveOrConnecting) onStopStreamClick else onGoLiveClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLiveOrConnecting) StudioLiveRed else StudioAccent
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiveOrConnecting) Icons.Default.BroadcastOnPersonal else Icons.Default.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isLiveOrConnecting) "STOP LIVE STREAM" else "GO LIVE NOW",
                            style = MaterialTheme.typography.titleMedium.copy(color = StudioTextPrimary)
                        )
                    }
                }
            }
        }

        // 3. Main Action Buttons: CAMERA, SCREEN, VTUBER, CONNECT
        item {
            Text("Live Modes & Connect", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModeTile("CAMERA", Icons.Default.CameraAlt, Modifier.weight(1f)) {
                    onSelectMode(LiveMode.CAMERA)
                }
                ModeTile("SCREEN", Icons.AutoMirrored.Filled.ScreenShare, Modifier.weight(1f)) {
                    onSelectMode(LiveMode.SCREEN)
                }
                ModeTile("VTUBER", Icons.Default.Face, Modifier.weight(1f)) {
                    onSelectMode(LiveMode.VTUBER)
                }
                ModeTile("CONNECT", Icons.Default.Link, Modifier.weight(1f)) {
                    onOpenConnect()
                }
            }
        }

        // 4. Additional Actions: VIDEO RECORDING, PHOTO, MY STUDIO, SETTINGS
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SecondaryTile("RECORD", Icons.Default.FiberManualRecord, Modifier.weight(1f), onOpenVideoRecording)
                SecondaryTile("PHOTO", Icons.Default.PhotoCamera, Modifier.weight(1f), onOpenPhoto)
                SecondaryTile("MY STUDIO", Icons.Default.FolderSpecial, Modifier.weight(1f), onOpenMyStudio)
                SecondaryTile("SETTINGS", Icons.Default.Settings, Modifier.weight(1f), onOpenSettings)
            }
        }

        // 5. Connected Streaming Accounts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Connected Accounts", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Manage",
                    style = MaterialTheme.typography.labelLarge.copy(color = StudioAccent),
                    modifier = Modifier.clickable { onOpenConnect() }
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(platformCredentials) { cred ->
                    val isSelected = cred.platform == selectedPlatform
                    StudioCard(
                        modifier = Modifier
                            .width(190.dp)
                            .clickable { onSelectPlatform(cred.platform) },
                        borderColor = if (isSelected) StudioAccent else StudioSurfaceBorder
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(cred.platform.displayName, style = MaterialTheme.typography.titleMedium)
                                Icon(
                                    imageVector = if (cred.hasStreamKey) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (cred.hasStreamKey) StudioSuccessGreen else StudioWarningAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (cred.hasStreamKey) "Key: ${cred.maskedStreamKey}" else "Not connected",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        // 6. Stream Statistics
        item {
            Text("Stream Statistics", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            val totalStreams = recentStreams.size
            val totalMinutes = recentStreams.sumOf { it.durationSeconds } / 60
            val avgBitrate = if (recentStreams.isNotEmpty()) {
                recentStreams.map { it.averageBitrateKbps }.average().toInt()
            } else streamSettings.effectiveBitrateKbps

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeStatCard("Broadcasts", "$totalStreams", Modifier.weight(1f))
                HomeStatCard("Total Time", "${totalMinutes}m", Modifier.weight(1f))
                HomeStatCard("Avg Bitrate", "${avgBitrate}k", Modifier.weight(1f))
            }
        }

        // 7. Quick Settings
        item {
            Text("Quick Settings", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeQuickToggle(Icons.Default.Mic, "Microphone", if (audioSettings.micEnabled) "Active" else "Muted", audioSettings.micEnabled, onToggleMic)
                    HomeQuickToggle(Icons.Default.Videocam, "Facecam", "${cameraConfig.facing.name} • ${cameraConfig.shape.label}", cameraConfig.enabled, onToggleCamera)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioSurfaceElevated)
                            .clickable { onApplyRecommendation() }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Speed, contentDescription = null, tint = StudioAccent)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Recommend Quality", style = MaterialTheme.typography.titleMedium)
                            Text(recommendation?.reason ?: "Tap to analyze device", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // 8. Recent Broadcasts
        item {
            Text("Recent Broadcasts", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            if (recentStreams.isEmpty()) {
                StudioCard {
                    Text(
                        text = "No broadcasts yet. Tap CAMERA, SCREEN, or VTUBER above to start!",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(recentStreams) { stream ->
            val dateStr = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
                .format(Date(stream.startedAtMillis))
            StudioCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stream.title, style = MaterialTheme.typography.titleMedium)
                        Text("${stream.platformName} • $dateStr • ${stream.resolutionLabel}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${stream.durationSeconds / 60}m ${stream.durationSeconds % 60}s", style = MaterialTheme.typography.labelLarge.copy(color = StudioAccent))
                        Text("${stream.averageBitrateKbps} Kbps", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    StudioCard(
        modifier = modifier.clickable { onClick() },
        borderColor = StudioAccent.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = StudioAccent, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = StudioTextPrimary, fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun SecondaryTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    StudioCard(modifier = modifier.clickable { onClick() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = StudioTextSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun HomeStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    StudioCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun HomeQuickToggle(
    icon: ImageVector,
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(StudioSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = StudioAccent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = StudioTextPrimary, checkedTrackColor = StudioAccent)
        )
    }
}
