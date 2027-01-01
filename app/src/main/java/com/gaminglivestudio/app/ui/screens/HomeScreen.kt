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
import androidx.compose.material.icons.filled.BroadcastOnPersonal
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.CameraOverlayConfig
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
    onSelectPlatform: (StreamingPlatform) -> Unit,
    onToggleMic: (Boolean) -> Unit,
    onToggleCamera: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onApplyRecommendation: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome & Go Live Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(StudioSurfaceElevated, StudioBackground)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GAMING LIVE STUDIO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = StudioAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = streamTitle.ifBlank { "Ready to Broadcast" },
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                        LiveBadge(state = health.state)
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NetworkCheck,
                            contentDescription = null,
                            tint = StudioSuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Network: ${recommendation?.networkQuality?.label ?: health.networkQuality.label} • ${streamSettings.resolution.label} @ ${streamSettings.fps.label} • ${streamSettings.effectiveBitrateKbps} Kbps",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    val isLiveOrConnecting = health.state != StreamState.IDLE
                    Button(
                        onClick = if (isLiveOrConnecting) onStopStreamClick else onGoLiveClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLiveOrConnecting) MaterialTheme.colorScheme.error else StudioAccent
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

        // Streaming Platform Status
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Streaming Platforms", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Configure",
                    style = MaterialTheme.typography.labelLarge.copy(color = StudioAccent),
                    modifier = Modifier.clickable { onOpenSettings() }
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(platformCredentials) { cred ->
                    val isSelected = cred.platform == selectedPlatform
                    StudioCard(
                        modifier = Modifier
                            .width(195.dp)
                            .clickable { onSelectPlatform(cred.platform) },
                        borderColor = if (isSelected) StudioAccent else StudioSurfaceBorder
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cred.platform.displayName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Icon(
                                    imageVector = if (cred.hasStreamKey) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (cred.hasStreamKey) StudioSuccessGreen else StudioWarningAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (cred.hasStreamKey) "Key: ${cred.maskedStreamKey}" else "Stream key missing",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isSelected) "Active Target" else "Tap to select",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isSelected) StudioAccent else StudioTextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Stream Statistics Summary
        item {
            Text("Stream Statistics", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            val totalStreams = recentStreams.size
            val totalMinutes = recentStreams.sumOf { it.durationSeconds } / 60
            val avgBitrate = if (recentStreams.isNotEmpty()) {
                recentStreams.map { it.averageBitrateKbps }.average().toInt()
            } else {
                streamSettings.effectiveBitrateKbps
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard("Total Streams", "$totalStreams", Modifier.weight(1f))
                StatCard("Streamed Time", "${totalMinutes}m", Modifier.weight(1f))
                StatCard("Avg Bitrate", "${avgBitrate}k", Modifier.weight(1f))
            }
        }

        // Quick Settings & Auto-Recommend
        item {
            Text("Quick Settings", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            StudioCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickToggleRow(
                        icon = Icons.Default.Mic,
                        title = "Microphone",
                        subtitle = if (audioSettings.micEnabled) "Capturing mic audio" else "Muted",
                        checked = audioSettings.micEnabled,
                        onCheckedChange = onToggleMic
                    )
                    QuickToggleRow(
                        icon = Icons.Default.Videocam,
                        title = "Facecam Overlay",
                        subtitle = "${cameraConfig.facing.name} • ${cameraConfig.shape.name}",
                        checked = cameraConfig.enabled,
                        onCheckedChange = onToggleCamera
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioSurfaceElevated)
                            .clickable { onApplyRecommendation() }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                tint = StudioAccent
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Auto-Optimize Stream Quality",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = recommendation?.reason ?: "Analyze device & network",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = StudioTextSecondary
                        )
                    }
                }
            }
        }

        // Recent Streams
        item {
            Text("Recent Streams", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            if (recentStreams.isEmpty()) {
                StudioCard {
                    Text(
                        text = "No broadcasts recorded yet. Configure a platform key and tap Go Live!",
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
                        Text(
                            text = "${stream.platformName} • $dateStr • ${stream.resolutionLabel}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${stream.durationSeconds / 60}m ${stream.durationSeconds % 60}s",
                            style = MaterialTheme.typography.labelLarge.copy(color = StudioAccent)
                        )
                        Text(
                            text = "${stream.averageBitrateKbps} Kbps • ${stream.droppedFrames} drop",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    StudioCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun QuickToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            colors = SwitchDefaults.colors(
                checkedThumbColor = StudioTextPrimary,
                checkedTrackColor = StudioAccent
            )
        )
    }
}
