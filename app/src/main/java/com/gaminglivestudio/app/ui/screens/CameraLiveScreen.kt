package com.gaminglivestudio.app.ui.screens

import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.CameraEffect
import com.gaminglivestudio.app.domain.model.CameraFacing
import com.gaminglivestudio.app.domain.model.CameraOverlayConfig
import com.gaminglivestudio.app.ui.components.StudioCard
import com.gaminglivestudio.app.ui.theme.StudioAccent
import com.gaminglivestudio.app.ui.theme.StudioBackground
import com.gaminglivestudio.app.ui.theme.StudioSurfaceElevated
import com.gaminglivestudio.app.ui.theme.StudioTextPrimary

@Composable
fun CameraLiveScreen(
    cameraConfig: CameraOverlayConfig,
    audioSettings: AudioSettings,
    hasCameraPermission: Boolean,
    onUpdateCamera: (CameraOverlayConfig) -> Unit,
    onUpdateAudio: (AudioSettings) -> Unit,
    onGoLiveClick: () -> Unit,
    onPhotoSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    if (hasCameraPermission) {
        DisposableEffect(cameraConfig.facing, lifecycleOwner) {
            val providerFuture = ProcessCameraProvider.getInstance(context)
            val executor = ContextCompat.getMainExecutor(context)
            providerFuture.addListener({
                try {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val imgCap = ImageCapture.Builder().build()
                    imageCapture = imgCap

                    val selector = if (cameraConfig.facing == CameraFacing.FRONT) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    provider.unbindAll()
                    val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, imgCap)
                    boundCamera = cam
                    cam.cameraControl.enableTorch(cameraConfig.torchEnabled)
                    cam.cameraControl.setLinearZoom(cameraConfig.zoomRatio.coerceIn(0f, 1f))
                } catch (_: Exception) {
                }
            }, executor)
            onDispose {
                try {
                    providerFuture.get().unbindAll()
                } catch (_: Exception) {
                }
            }
        }
    }

    val effectTint = when (cameraConfig.effect) {
        CameraEffect.NONE -> Color.Transparent
        CameraEffect.VIVID -> Color(0x18FF642D)
        CameraEffect.WARM -> Color(0x22FF9E44)
        CameraEffect.COOL -> Color(0x223B82F6)
        CameraEffect.MONO -> Color(0x55101114)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Camera Live Mode", style = MaterialTheme.typography.headlineMedium)
                Row {
                    val hasFlash = boundCamera?.cameraInfo?.hasFlashUnit() == true
                    if (hasFlash) {
                        IconButton(onClick = {
                            val nextTorch = !cameraConfig.torchEnabled
                            boundCamera?.cameraControl?.enableTorch(nextTorch)
                            onUpdateCamera(cameraConfig.copy(torchEnabled = nextTorch))
                        }) {
                            Icon(
                                imageVector = if (cameraConfig.torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "Flash",
                                tint = if (cameraConfig.torchEnabled) StudioAccent else StudioTextPrimary
                            )
                        }
                    }
                    IconButton(onClick = {
                        val next = if (cameraConfig.facing == CameraFacing.FRONT) CameraFacing.REAR else CameraFacing.FRONT
                        onUpdateCamera(cameraConfig.copy(facing = next, torchEnabled = false))
                    }) {
                        Icon(Icons.Default.Cameraswitch, contentDescription = "Switch Camera", tint = StudioAccent)
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(9f / 12f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(StudioSurfaceElevated)
                    .pointerInput(boundCamera) {
                        detectTapGestures { offset ->
                            val cam = boundCamera ?: return@detectTapGestures
                            val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                            cam.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(point).build())
                        }
                    }
            ) {
                if (hasCameraPermission) {
                    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                    Box(modifier = Modifier.fillMaxSize().background(effectTint))
                } else {
                    Text(
                        text = "Grant Camera permission in Settings to preview",
                        modifier = Modifier.align(Alignment.Center),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            StudioCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Zoom: ${(cameraConfig.zoomRatio * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = cameraConfig.zoomRatio,
                        onValueChange = { z ->
                            boundCamera?.cameraControl?.setLinearZoom(z)
                            onUpdateCamera(cameraConfig.copy(zoomRatio = z))
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                    )

                    val exposureRange = boundCamera?.cameraInfo?.exposureState?.exposureCompensationRange
                    if (exposureRange != null && exposureRange.upper > exposureRange.lower) {
                        Text("Exposure: ${cameraConfig.exposureIndex}", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = cameraConfig.exposureIndex.toFloat(),
                            onValueChange = { idx ->
                                val intIdx = idx.toInt().coerceIn(exposureRange.lower, exposureRange.upper)
                                boundCamera?.cameraControl?.setExposureCompensationIndex(intIdx)
                                onUpdateCamera(cameraConfig.copy(exposureIndex = intIdx))
                            },
                            valueRange = exposureRange.lower.toFloat()..exposureRange.upper.toFloat(),
                            colors = SliderDefaults.colors(thumbColor = StudioAccent, activeTrackColor = StudioAccent)
                        )
                    }

                    Text("Camera Effects", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CameraEffect.entries.forEach { eff ->
                            FilterChip(
                                selected = cameraConfig.effect == eff,
                                onClick = { onUpdateCamera(cameraConfig.copy(effect = eff)) },
                                label = { Text(eff.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAccent)
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val cap = imageCapture ?: return@Button
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, "GLS_Photo_${System.currentTimeMillis()}.jpg")
                            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
                        }
                        val outOpts = ImageCapture.OutputFileOptions.Builder(
                            context.contentResolver,
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            values
                        ).build()
                        cap.takePicture(
                            outOpts,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                    onPhotoSaved("Photo saved to Pictures!")
                                }
                                override fun onError(exception: ImageCaptureException) {
                                    onPhotoSaved("Photo failed: ${exception.message}")
                                }
                            }
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Take Photo")
                }

                Button(
                    onClick = onGoLiveClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAccent),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Go Live")
                }
            }
        }
    }
}
