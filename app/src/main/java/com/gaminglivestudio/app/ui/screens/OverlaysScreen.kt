package com.gaminglivestudio.app.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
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
import com.gaminglivestudio.app.domain.model.OverlayElement
import com.gaminglivestudio.app.domain.model.OverlayPreset
import com.gaminglivestudio.app.domain.model.OverlayType
import com.gaminglivestudio.app.domain.model.SceneConfig
import com.gaminglivestudio.app.streaming.qr.QrCodeGenerator
import com.gaminglivestudio.app.ui.components.StudioCard
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioLiveRed
import com.gaminglivestudio.app.ui.theme.StudioSurfaceBorder
import com.gaminglivestudio.app.ui.theme.StudioSurfaceElevated
import com.gaminglivestudio.app.ui.theme.StudioTextSecondary
import com.gaminglivestudio.app.ui.theme.StudioWarningAmber
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun OverlaysScreen(
    activeScene: SceneConfig?,
    overlays: List<OverlayElement>,
    presets: List<OverlayPreset>,
    onAddOverlay: (name: String, type: OverlayType, content: String) -> Unit,
    onUpdateOverlay: (OverlayElement) -> Unit,
    onRemoveOverlay: (Long) -> Unit,
    onSavePreset: (String) -> Unit,
    onApplyPreset: (Long) -> Unit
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

    var selectedOverlayId by remember(overlays) {
        mutableStateOf(overlays.lastOrNull()?.id)
    }
    val selectedOverlay = overlays.firstOrNull { it.id == selectedOverlayId }

    var showTextDialog by remember { mutableStateOf(false) }
    var showPresetDialog by remember { mutableStateOf(false) }
    var pendingMediaType by remember { mutableStateOf(OverlayType.IMAGE) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onAddOverlay(pendingMediaType.label, pendingMediaType, uri.toString())
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Overlay Editor • ${activeScene?.name ?: "Scene"}",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Drag with center snap guides, lock layers, or save presets.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                OutlinedButton(onClick = { showPresetDialog = true }, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save Preset")
                }
            }
        }

        // Interactive Canvas with Center Alignment Guides
        item {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(activeScene?.backgroundColorHex ?: 0xFF15171E))
                    .border(1.5.dp, StudioSurfaceBorder, RoundedCornerShape(18.dp))
            ) {
                val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                // Alignment Guides when selected element is near center
                val showCenterV = selectedOverlay != null && abs(selectedOverlay.xFraction - 0.5f) < 0.03f
                val showCenterH = selectedOverlay != null && abs(selectedOverlay.yFraction - 0.5f) < 0.03f
                if (showCenterV || showCenterH) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                        if (showCenterV) {
                            drawLine(
                                color = StudioAccent,
                                start = Offset(size.width / 2f, 0f),
                                end = Offset(size.width / 2f, size.height),
                                strokeWidth = 2f,
                                pathEffect = dash
                            )
                        }
                        if (showCenterH) {
                            drawLine(
                                color = StudioAccent,
                                start = Offset(0f, size.height / 2f),
                                end = Offset(size.width, size.height / 2f),
                                strokeWidth = 2f,
                                pathEffect = dash
                            )
                        }
                    }
                }

                overlays.filter { it.visible }.forEach { element ->
                    val isSelected = element.id == selectedOverlay?.id
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (element.xFraction * canvasW - 50).roundToInt().coerceIn(0, (canvasW - 40).toInt().coerceAtLeast(0)),
                                    (element.yFraction * canvasH - 20).roundToInt().coerceIn(0, (canvasH - 30).toInt().coerceAtLeast(0))
                                )
                            }
                            .rotate(element.rotationDegrees)
                            .alpha(element.opacity)
                            .border(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = if (isSelected) StudioAccent else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .pointerInput(element.id, element.locked, canvasW, canvasH) {
                                detectDragGestures(
                                    onDragStart = { selectedOverlayId = element.id },
                                    onDrag = { change, dragAmount ->
                                        if (element.locked) return@detectDragGestures
                                        change.consume()
                                        var nextX = (element.xFraction + dragAmount.x / canvasW).coerceIn(0.05f, 0.95f)
                                        var nextY = (element.yFraction + dragAmount.y / canvasH).coerceIn(0.05f, 0.95f)
                                        if (abs(nextX - 0.5f) < 0.02f) nextX = 0.5f
                                        if (abs(nextY - 0.5f) < 0.02f) nextY = 0.5f
                                        onUpdateOverlay(element.copy(xFraction = nextX, yFraction = nextY))
                                    }
                                )
                            }
                            .clickable { selectedOverlayId = element.id }
                    ) {
                        when (element.type) {
                            OverlayType.TEXT, OverlayType.WEB_PAGE, OverlayType.MUSIC -> {
                                Text(
                                    text = element.content.ifBlank { element.name },
                                    color = Color(element.textColorHex),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(element.backgroundColorHex))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            OverlayType.QR_CODE -> {
                                val qrBmp = remember(element.content) { QrCodeGenerator.generateBitmap(element.content, 160) }
                                if (qrBmp != null) {
                                    Image(
                                        bitmap = qrBmp.asImageBitmap(),
                                        contentDescription = element.name,
                                        modifier = Modifier.size((76 * element.scale).dp)
                                    )
                                }
                            }
                            else -> {
                                AsyncImage(
                                    model = element.content,
                                    imageLoader = gifImageLoader,
                                    contentDescription = element.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size((80 * element.scale).dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Saved Overlay Presets
        if (presets.isNotEmpty()) {
            item {
                Text("Saved Presets", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets, key = { it.id }) { preset ->
                        FilterChip(
                            selected = false,
                            onClick = { onApplyPreset(preset.id) },
                            label = { Text("Apply: ${preset.name}") }
                        )
                    }
                }
            }
        }

        // Add Element Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showTextDialog = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Text")
                }
                Button(
                    onClick = {
                        pendingMediaType = OverlayType.IMAGE
                        mediaPicker.launch("image/*")
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Image")
                }
                Button(
                    onClick = {
                        pendingMediaType = OverlayType.PNG_AVATAR
                        mediaPicker.launch("image/*")
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Logo")
                }
                Button(
                    onClick = {
                        pendingMediaType = OverlayType.GIF
                        mediaPicker.launch("image/gif")
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Gif, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("GIF")
                }
            }
        }

        // Selected Element Inspector
        if (selectedOverlay != null) {
            item {
                StudioCard(borderColor = StudioAccent) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Edit: ${selectedOverlay.name}", style = MaterialTheme.typography.titleMedium)
                            Row {
                                IconButton(onClick = {
                                    onUpdateOverlay(selectedOverlay.copy(locked = !selectedOverlay.locked))
                                }) {
                                    Icon(
                                        imageVector = if (selectedOverlay.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                        contentDescription = "Lock",
                                        tint = if (selectedOverlay.locked) StudioWarningAmber else StudioTextSecondary
                                    )
                                }
                                IconButton(onClick = { onRemoveOverlay(selectedOverlay.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = StudioLiveRed)
                                }
                            }
                        }

                        Text("Scale: ${"%.2f".format(selectedOverlay.scale)}x", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = selectedOverlay.scale,
                            onValueChange = { onUpdateOverlay(selectedOverlay.copy(scale = it)) },
                            valueRange = 0.4f..2.5f,
                            colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                        )

                        Text("Rotation: ${selectedOverlay.rotationDegrees.toInt()}°", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = selectedOverlay.rotationDegrees,
                            onValueChange = { onUpdateOverlay(selectedOverlay.copy(rotationDegrees = it)) },
                            valueRange = -180f..180f,
                            colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                        )

                        Text("Opacity: ${(selectedOverlay.opacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = selectedOverlay.opacity,
                            onValueChange = { onUpdateOverlay(selectedOverlay.copy(opacity = it)) },
                            valueRange = 0.1f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                        )
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Layers, contentDescription = null, tint = StudioAccent)
                Spacer(Modifier.width(8.dp))
                Text("Overlay Layers (${overlays.size})", style = MaterialTheme.typography.titleLarge)
            }
        }

        items(overlays, key = { it.id }) { layer ->
            val isSelected = layer.id == selectedOverlay?.id
            StudioCard(
                modifier = Modifier.clickable { selectedOverlayId = layer.id },
                borderColor = if (isSelected) StudioAccent else StudioSurfaceBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(layer.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${layer.type.label} • Opacity ${(layer.opacity * 100).toInt()}% • ${if (layer.locked) "Locked" else "Unlocked"}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    IconButton(onClick = { onRemoveOverlay(layer.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = StudioTextSecondary)
                    }
                }
            }
        }
    }

    if (showTextDialog) {
        var labelName by remember { mutableStateOf("Banner") }
        var textValue by remember { mutableStateOf("FOLLOW FOR MORE") }
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text("Add Text Overlay") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = labelName, onValueChange = { labelName = it }, label = { Text("Layer Name") }, singleLine = true)
                    OutlinedTextField(value = textValue, onValueChange = { textValue = it }, label = { Text("Overlay Text") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (textValue.isNotBlank()) onAddOverlay(labelName, OverlayType.TEXT, textValue)
                    showTextDialog = false
                }) { Text("Add", color = StudioAccent) }
            },
            dismissButton = { TextButton(onClick = { showTextDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPresetDialog) {
        var presetName by remember { mutableStateOf("Gaming HUD") }
        AlertDialog(
            onDismissRequest = { showPresetDialog = false },
            title = { Text("Save Overlay Preset") },
            text = { OutlinedTextField(value = presetName, onValueChange = { presetName = it }, label = { Text("Preset Name") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    onSavePreset(presetName)
                    showPresetDialog = false
                }) { Text("Save", color = StudioAccent) }
            },
            dismissButton = { TextButton(onClick = { showPresetDialog = false }) { Text("Cancel") } }
        )
    }
}
