package com.gaminglivestudio.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gaminglivestudio.app.domain.model.VTuberExpression
import com.gaminglivestudio.app.domain.model.VTuberState
import com.gaminglivestudio.app.ui.components.StudioCard
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioSurfaceBorder
import com.gaminglivestudio.app.ui.theme.StudioSurfaceElevated
import com.gaminglivestudio.app.ui.theme.StudioTextPrimary
import com.gaminglivestudio.app.ui.theme.StudioTextSecondary

@Composable
fun VTuberScreen(
    vtuberState: VTuberState,
    micLevel: Float,
    onSelectExpression: (VTuberExpression) -> Unit,
    onUpdateAssets: (neutralUri: String?, happyUri: String?, hypeUri: String?, bgColorHex: Long?) -> Unit,
    onGoLiveClick: () -> Unit
) {
    var pickingFor by remember { mutableStateOf(VTuberExpression.NEUTRAL) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            when (pickingFor) {
                VTuberExpression.NEUTRAL -> onUpdateAssets(uri.toString(), null, null, null)
                VTuberExpression.HAPPY -> onUpdateAssets(null, uri.toString(), null, null)
                VTuberExpression.HYPE -> onUpdateAssets(null, null, uri.toString(), null)
            }
        }
    }

    val activeUri = when (vtuberState.expression) {
        VTuberExpression.NEUTRAL -> vtuberState.neutralAvatarUri
        VTuberExpression.HAPPY -> vtuberState.happyAvatarUri.ifBlank { vtuberState.neutralAvatarUri }
        VTuberExpression.HYPE -> vtuberState.hypeAvatarUri.ifBlank { vtuberState.neutralAvatarUri }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("VTuber Live (Phase 1)", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "PNG avatar with multi-expression switching and real-time voice-responsive mouth animation.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // Stage Preview
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(vtuberState.customBackgroundColorHex))
                    .border(1.5.dp, StudioSurfaceBorder, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (activeUri.isNotBlank()) {
                    AsyncImage(
                        model = activeUri,
                        contentDescription = "VTuber Avatar",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(0.85f)
                    )
                } else {
                    // Built-in vector-like canvas avatar with live voice-driven mouth
                    Canvas(modifier = Modifier.size(160.dp)) {
                        drawCircle(color = StudioSurfaceElevated, radius = size.minDimension / 2f)
                        drawCircle(color = StudioAccent, radius = size.minDimension / 2f, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f))
                        // Eyes
                        val eyeY = size.height * 0.42f
                        drawCircle(color = Color.White, radius = 12f, center = Offset(size.width * 0.35f, eyeY))
                        drawCircle(color = Color.White, radius = 12f, center = Offset(size.width * 0.65f, eyeY))
                        // Voice-responsive mouth
                        val mouthHeight = (8f + micLevel * 38f).coerceIn(6f, 46f)
                        drawOval(
                            color = StudioAccent,
                            topLeft = Offset(size.width * 0.38f, size.height * 0.64f - mouthHeight / 2f),
                            size = Size(size.width * 0.24f, mouthHeight)
                        )
                    }
                }

                Text(
                    text = "Expression: ${vtuberState.expression.label}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioBackground.copy(alpha = 0.7f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Voice Reactivity Meter & Expressions
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Voice Mouth Activity", style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(
                        progress = { micLevel.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = StudioAccent,
                        trackColor = StudioSurfaceElevated
                    )

                    Text("Avatar Expressions", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VTuberExpression.entries.forEach { exp ->
                            FilterChip(
                                selected = vtuberState.expression == exp,
                                onClick = { onSelectExpression(exp) },
                                label = { Text(exp.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAccent)
                            )
                        }
                    }

                    Text("Import Custom PNGs", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VTuberExpression.entries.forEach { exp ->
                            OutlinedButton(
                                onClick = {
                                    pickingFor = exp
                                    imagePicker.launch("image/png")
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(exp.label)
                            }
                        }
                    }

                    Text("Custom Background", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(0xFF151822L, 0xFF0E2A24L, 0xFF2B1226L, 0xFF101114L).forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        2.dp,
                                        if (vtuberState.customBackgroundColorHex == hex) StudioAccent else StudioSurfaceBorder,
                                        CircleShape
                                    )
                                    .clickable { onUpdateAssets(null, null, null, hex) }
                            )
                        }
                    }
                }
            }
        }

        // Phase 2 Staged Roadmap Notice
        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Face, contentDescription = null, tint = StudioAccent)
                        Spacer(Modifier.width(8.dp))
                        Text("Phase 2 — 3D VRM & Facial Tracking (Staged)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Phase 2 integrates Filament/SceneView VRM 3D model loading and ML Kit Face Mesh blendshape tracking. This device currently runs Phase 1 (2D PNG multi-expression + live mic lip-sync) without simulating fake 3D.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            Button(
                onClick = onGoLiveClick,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Go Live with VTuber", style = MaterialTheme.typography.titleMedium.copy(color = StudioTextPrimary))
            }
        }
    }
}
