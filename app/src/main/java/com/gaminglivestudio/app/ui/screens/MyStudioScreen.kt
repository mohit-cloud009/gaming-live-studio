package com.gaminglivestudio.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.gaminglivestudio.app.domain.model.AssetCategory
import com.gaminglivestudio.app.domain.model.OverlayType
import com.gaminglivestudio.app.domain.model.StudioAsset
import com.gaminglivestudio.app.streaming.qr.QrCodeGenerator
import com.gaminglivestudio.app.ui.components.StudioCard
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioLiveRed
import com.gaminglivestudio.app.ui.theme.StudioSurfaceElevated
import com.gaminglivestudio.app.ui.theme.StudioTextPrimary

@Composable
fun MyStudioScreen(
    assets: List<StudioAsset>,
    musicIsPlaying: Boolean,
    currentTrackName: String?,
    musicVolume: Float,
    onAddAsset: (AssetCategory, String, String, String) -> Unit,
    onDeleteAsset: (Long) -> Unit,
    onAddToActiveScene: (String, OverlayType, String) -> Unit,
    onPlayMusic: (StudioAsset) -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onSetMusicVolume: (Float) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(AssetCategory.MEDIA) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val name = uri.lastPathSegment ?: selectedCategory.label
            onAddAsset(selectedCategory, name, uri.toString(), "")
        }
    }

    val filtered = assets.filter { it.category == selectedCategory }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("My Studio", style = MaterialTheme.typography.headlineLarge)
            Text("Manage reusable Media, Music, Text templates, Widgets, Web overlays, Playlists & QR Codes.", style = MaterialTheme.typography.bodyMedium)
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AssetCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioAccent,
                            selectedLabelColor = StudioTextPrimary,
                            containerColor = StudioSurfaceElevated
                        )
                    )
                }
            }
        }

        if (selectedCategory == AssetCategory.MUSIC || selectedCategory == AssetCategory.PLAYLISTS) {
            item {
                StudioCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentTrackName ?: "No track playing",
                                style = MaterialTheme.typography.titleMedium
                            )
                            IconButton(onClick = onToggleMusicPlayPause) {
                                Icon(
                                    imageVector = if (musicIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = StudioAccent
                                )
                            }
                        }
                        Text("Music Volume: ${(musicVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = musicVolume,
                            onValueChange = onSetMusicVolume,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    when (selectedCategory) {
                        AssetCategory.MEDIA -> mediaPicker.launch("*/*")
                        AssetCategory.MUSIC, AssetCategory.PLAYLISTS -> mediaPicker.launch("audio/*")
                        else -> showCreateDialog = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add ${selectedCategory.label}")
            }
        }

        if (filtered.isEmpty()) {
            item {
                StudioCard {
                    Text(
                        text = "No ${selectedCategory.label} assets yet. Tap Add above to import or create one.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { asset ->
            StudioCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (asset.category == AssetCategory.QR_CODES) {
                        val qrBmp = remember(asset.uriOrContent) {
                            QrCodeGenerator.generateBitmap(asset.uriOrContent, 128)
                        }
                        if (qrBmp != null) {
                            Image(
                                bitmap = qrBmp.asImageBitmap(),
                                contentDescription = asset.name,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(asset.name, style = MaterialTheme.typography.titleMedium)
                        Text(asset.uriOrContent, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    }

                    Row {
                        if (asset.category == AssetCategory.MUSIC || asset.category == AssetCategory.PLAYLISTS) {
                            IconButton(onClick = { onPlayMusic(asset) }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = StudioAccent)
                            }
                        } else {
                            TextButton(onClick = {
                                val type = when (asset.category) {
                                    AssetCategory.MEDIA -> OverlayType.IMAGE
                                    AssetCategory.TEXT -> OverlayType.TEXT
                                    AssetCategory.WEB, AssetCategory.WIDGETS -> OverlayType.WEB_PAGE
                                    AssetCategory.QR_CODES -> OverlayType.QR_CODE
                                    else -> OverlayType.TEXT
                                }
                                onAddToActiveScene(asset.name, type, asset.uriOrContent)
                            }) {
                                Text("Use", color = StudioAccent)
                            }
                        }
                        IconButton(onClick = { onDeleteAsset(asset.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StudioLiveRed)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var assetName by remember { mutableStateOf("") }
        var assetValue by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New ${selectedCategory.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = assetName,
                        onValueChange = { assetName = it },
                        label = { Text("Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = assetValue,
                        onValueChange = { assetValue = it },
                        label = {
                            Text(
                                when (selectedCategory) {
                                    AssetCategory.WEB, AssetCategory.WIDGETS -> "URL (https://...)"
                                    AssetCategory.QR_CODES -> "QR Link / Text"
                                    else -> "Text Content"
                                }
                            )
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (assetValue.isNotBlank()) {
                        onAddAsset(selectedCategory, assetName.ifBlank { selectedCategory.label }, assetValue, "")
                    }
                    showCreateDialog = false
                }) { Text("Save", color = StudioAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
