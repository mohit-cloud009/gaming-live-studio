package com.gaminglivestudio.app.ui.components

import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gaminglivestudio.app.domain.model.CameraFacing
import com.gaminglivestudio.app.domain.model.CameraShape
import com.gaminglivestudio.app.domain.model.ChatMessage
import com.gaminglivestudio.app.domain.model.ChatOverlaySettings
import com.gaminglivestudio.app.domain.model.StreamHealthMetrics
import com.gaminglivestudio.app.domain.model.StreamState
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioLiveRed
import com.gaminglivestudio.app.ui.theme.StudioSuccessGreen
import com.gaminglivestudio.app.ui.theme.StudioSurface
import com.gaminglivestudio.app.ui.theme.StudioSurfaceBorder
import com.gaminglivestudio.app.ui.theme.StudioSurfaceElevated
import com.gaminglivestudio.app.ui.theme.StudioTextPrimary
import com.gaminglivestudio.app.ui.theme.StudioTextSecondary
import com.gaminglivestudio.app.ui.theme.StudioWarningAmber

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    borderColor: Color = StudioSurfaceBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}

@Composable
fun LiveBadge(state: StreamState, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulse"
    )
    val bgColor by animateColorAsState(
        targetValue = when (state) {
            StreamState.LIVE -> StudioLiveRed
            StreamState.PAUSED -> StudioWarningAmber
            StreamState.CONNECTING, StreamState.RECONNECTING, StreamState.PREPARING -> StudioAccent
            StreamState.ERROR -> StudioLiveRed
            StreamState.IDLE -> StudioSurfaceElevated
        },
        label = "badge_color"
    )
    val label = when (state) {
        StreamState.LIVE -> "LIVE"
        StreamState.PAUSED -> "PAUSED"
        StreamState.CONNECTING -> "CONNECTING"
        StreamState.RECONNECTING -> "RECONNECTING"
        StreamState.PREPARING -> "PREPARING"
        StreamState.ERROR -> "ERROR"
        StreamState.IDLE -> "OFFLINE"
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .alpha(if (state == StreamState.LIVE) pulseAlpha else 1f)
                .clip(CircleShape)
                .background(StudioTextPrimary)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = StudioTextPrimary,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
fun CameraXPreviewBox(
    facing: CameraFacing,
    shape: CameraShape,
    hasCameraPermission: Boolean,
    modifier: Modifier = Modifier,
    borderColorHex: Long = 0xFFFF642D,
    borderWidthDp: Float = 2.5f
) {
    val clipShape = when (shape) {
        CameraShape.CIRCLE -> CircleShape
        CameraShape.ROUNDED_RECTANGLE -> RoundedCornerShape(18.dp)
        CameraShape.RECTANGLE -> RoundedCornerShape(2.dp)
    }
    val borderColor = Color(borderColorHex)
    val borderWidth = borderWidthDp.coerceIn(0f, 8f).dp

    if (!hasCameraPermission) {
        Box(
            modifier = modifier
                .clip(clipShape)
                .background(StudioSurfaceElevated)
                .border(borderWidth, borderColor, clipShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Camera permission needed",
                tint = StudioTextSecondary
            )
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(facing, lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val selector = if (facing == CameraFacing.FRONT) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
            } catch (_: Exception) {
            }
        }
        cameraProviderFuture.addListener(listener, executor)
        onDispose {
            try {
                cameraProviderFuture.get().unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    Box(
        modifier = modifier
            .clip(clipShape)
            .border(borderWidth, borderColor, clipShape)
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun LiveChatOverlayBox(
    messages: List<ChatMessage>,
    settings: ChatOverlaySettings,
    modifier: Modifier = Modifier
) {
    if (!settings.enabled) return
    val visible = messages.takeLast(settings.maxVisibleMessages.coerceIn(1, 12))
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(StudioBackground.copy(alpha = settings.backgroundOpacity.coerceIn(0.1f, 0.95f)))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (visible.isEmpty()) {
            Text(
                text = "Live Chat • Waiting for messages...",
                fontSize = settings.fontSizeSp.sp,
                color = StudioTextSecondary
            )
        } else {
            visible.forEach { msg ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (settings.showPlatformBadge) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(msg.badgeColorHex))
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = "${msg.username}: ",
                        fontSize = settings.fontSizeSp.sp,
                        fontWeight = FontWeight.Bold,
                        color = StudioAccent,
                        maxLines = 1
                    )
                    Text(
                        text = msg.message,
                        fontSize = settings.fontSizeSp.sp,
                        color = StudioTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun StreamControlPanelCard(
    metrics: StreamHealthMetrics,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mm = metrics.durationSeconds / 60
    val ss = metrics.durationSeconds % 60
    val durationText = String.format("%02d:%02d", mm, ss)

    StudioCard(
        modifier = modifier,
        borderColor = if (metrics.state == StreamState.LIVE) StudioAccent else StudioSurfaceBorder
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiveBadge(state = metrics.state)
                Text(
                    text = durationText,
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioTextPrimary
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricItem("FPS", "${metrics.currentFps.toInt()}")
                MetricItem("Bitrate", "${metrics.currentBitrateKbps} Kbps")
                MetricItem("Network", metrics.networkQuality.label)
                MetricItem("Dropped", "${metrics.droppedFrames}")
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IoChip(
                    icon = if (metrics.micActive) Icons.Default.Mic else Icons.Default.MicOff,
                    label = "Mic",
                    active = metrics.micActive
                )
                IoChip(
                    icon = if (metrics.internalAudioActive) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    label = if (metrics.internalAudioSupported) "Internal" else "Int N/A",
                    active = metrics.internalAudioActive
                )
                IoChip(
                    icon = if (metrics.cameraActive) Icons.Default.Videocam else Icons.Default.VideocamOff,
                    label = "Cam",
                    active = metrics.cameraActive
                )
            }

            if (metrics.lastError != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = metrics.lastError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioWarningAmber
                )
            }

            if (metrics.state != StreamState.IDLE) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPauseResume,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (metrics.state == StreamState.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (metrics.state == StreamState.PAUSED) "Resume" else "Pause")
                    }
                    Button(
                        onClick = onStop,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioLiveRed),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Stop")
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall)
        Text(text = value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun IoChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) StudioSuccessGreen.copy(alpha = 0.16f) else StudioSurfaceElevated)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) StudioSuccessGreen else StudioTextSecondary,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (active) StudioSuccessGreen else StudioTextSecondary
            )
        )
    }
}
