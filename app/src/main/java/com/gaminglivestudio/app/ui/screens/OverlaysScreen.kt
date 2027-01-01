package com.gaminglivestudio.app.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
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
import com.gaminglivestudio.app.domain.model.OverlayType
import com.gaminglivestudio.app.domain.model.SceneConfig
import com.gaminglivestudio.app.ui.components.StudioCard
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioLiveRed
import com.gaminglivestudio.app.ui.theme.StudioSurfaceBorder
import com.gaminglivestudio.app.ui.theme.StudioSurfaceElevated
import com.gaminglivestudio.app.ui.theme.StudioTextPrimary
import com.gaminglivestudio.app.ui.theme.StudioTextSecondary
import kotlin.math.roundToInt

@Composable
fun OverlaysScreen(
    activeScene: SceneConfig?,
    overlays: List<OverlayElement>,
    onAddOverlay: (name: String, type: OverlayType, content: String) -> Unit,
    onUpdateOverlay: (OverlayElement) -> Unit,
    onRemoveOverlay: (Long) -> Unit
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
    var pendingMediaType by remember { mutableStateOf(OverlayType.IMAGE) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onAddOverlay(pendingMediaType.name, pendingMediaType, uri.toString())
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
            Text(
                text = "Overlay Editor • ${activeScene?.name ?: "Scene"}",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Drag elements directly on the canvas or fine-tune scale, rotation, and opacity below.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // Interactive Canvas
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

                overlays.forEach { element ->
                    val isSelected = element.id == selectedOverlay?.id
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (element.xFraction * canvasW - 50).roundToInt().coerceIn(0, (canvasW - 40).toInt()),
                                    (element.yFraction * canvasH - 20).roundToInt().coerceIn(0, (canvasH - 30).toInt())
                                )
                            }
                            .rotate(element.rotationDegrees)
                            .alpha(element.opacity)
                            .border(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = if (isSelected) StudioAccent else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .pointerInput(element.id, canvasW, canvasH) {
                                detectDragGestures(
                                    onDragStart = { selectedOverlayId = element.id },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val nextX = (element.xFraction + dragAmount.x / canvasW).coerceIn(0.05f, 0.95f)
                                        val nextY = (element.yFraction + dragAmount.y / canvasH).coerceIn(0.05f, 0.95f)
                                        onUpdateOverlay(element.copy(xFraction = nextX, yFraction = nextY))
                                    }
                                )
                            }
                            .clickable { selectedOverlayId = element.id }
                    ) {
                        when (element.type) {
                            OverlayType.TEXT -> {
                                Text(
                                    text = element.content,
                                    color = Color(element.textColorHex),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(element.backgroundColorHex))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            OverlayType.IMAGE, OverlayType.LOGO, OverlayType.GIF -> {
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
                        pendingMediaType = OverlayType.LOGO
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
                            IconButton(onClick = { onRemoveOverlay(selectedOverlay.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove overlay", tint = StudioLiveRed)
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

        // Layer Stack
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(layer.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${layer.type.name} • Opacity ${(layer.opacity * 100).toInt()}% • ${layer.rotationDegrees.toInt()}°",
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
                    OutlinedTextField(
                        value = labelName,
                        onValueChange = { labelName = it },
                        label = { Text("Layer Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = textValue,
                        onValueChange = { textValue = it },
                        label = { Text("Overlay Text") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (textValue.isNotBlank()) {
                            onAddOverlay(labelName, OverlayType.TEXT, textValue)
                        }
                        showTextDialog = false
                    }
                ) {
                    Text("Add", color = StudioAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTextDialog = false }) { Text("Cancel") }
            }
        )
    }
}
