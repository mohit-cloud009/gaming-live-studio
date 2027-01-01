package com.gaminglivestudio.app.streaming

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.gaminglivestudio.app.MainActivity
import com.gaminglivestudio.app.R
import com.gaminglivestudio.app.domain.model.AudioSettings
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.StreamState
import com.gaminglivestudio.app.streaming.overlay.FloatingControlPanelManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class StreamingForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var healthObserverJob: Job? = null
    private var floatingPanelManager: FloatingControlPanelManager? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        floatingPanelManager = FloatingControlPanelManager(
            context = this,
            onPauseResume = {
                val state = StreamingEngineController.health.value.state
                if (state == StreamState.PAUSED) {
                    StreamingEngineController.resumeStreaming()
                } else if (state == StreamState.LIVE) {
                    StreamingEngineController.pauseStreaming()
                }
            },
            onStop = {
                StreamingEngineController.stopStreaming()
                stopSelf()
            }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                @Suppress("DEPRECATION")
                val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }
                val rtmpUrl = intent.getStringExtra(EXTRA_RTMP_URL).orEmpty()
                val densityDpi = intent.getIntExtra(EXTRA_DENSITY_DPI, 320)
                val streamSettings = StreamSettings(
                    resolution = com.gaminglivestudio.app.domain.model.VideoResolution.entries
                        .firstOrNull { it.name == intent.getStringExtra(EXTRA_RESOLUTION) }
                        ?: com.gaminglivestudio.app.domain.model.VideoResolution.RES_720P,
                    fps = com.gaminglivestudio.app.domain.model.StreamFps.entries
                        .firstOrNull { it.value == intent.getIntExtra(EXTRA_FPS, 30) }
                        ?: com.gaminglivestudio.app.domain.model.StreamFps.FPS_30,
                    bitratePreset = com.gaminglivestudio.app.domain.model.BitratePreset.CUSTOM,
                    customBitrateKbps = intent.getIntExtra(EXTRA_BITRATE_KBPS, 2000),
                    adaptiveBitrateEnabled = intent.getBooleanExtra(EXTRA_ADAPTIVE_BITRATE, true),
                    autoReconnectEnabled = intent.getBooleanExtra(EXTRA_AUTO_RECONNECT, true)
                )
                val audioSettings = AudioSettings(
                    micEnabled = intent.getBooleanExtra(EXTRA_MIC_ENABLED, true),
                    internalAudioEnabled = intent.getBooleanExtra(EXTRA_INTERNAL_AUDIO_ENABLED, true),
                    micVolume = intent.getFloatExtra(EXTRA_MIC_VOL, 1.0f),
                    internalAudioVolume = intent.getFloatExtra(EXTRA_INTERNAL_VOL, 0.85f)
                )
                val cameraConfig = com.gaminglivestudio.app.domain.model.CameraOverlayConfig(
                    enabled = intent.getBooleanExtra(EXTRA_CAMERA_ACTIVE, true),
                    shape = com.gaminglivestudio.app.domain.model.CameraShape.entries
                        .firstOrNull { it.name == intent.getStringExtra(EXTRA_CAMERA_SHAPE) }
                        ?: com.gaminglivestudio.app.domain.model.CameraShape.CIRCLE,
                    xFraction = intent.getFloatExtra(EXTRA_CAMERA_X, 0.76f),
                    yFraction = intent.getFloatExtra(EXTRA_CAMERA_Y, 0.66f),
                    sizeFraction = intent.getFloatExtra(EXTRA_CAMERA_SIZE, 0.24f)
                )
                val alsoRecord = intent.getBooleanExtra(EXTRA_RECORD_LOCALLY, false)
                val recordOnly = intent.getBooleanExtra(EXTRA_RECORD_ONLY, false)

                startForegroundWithType(buildNotification(StreamState.CONNECTING, 0L, 0f, 0))

                if (resultCode == Activity.RESULT_OK && resultData != null && (recordOnly || rtmpUrl.isNotBlank())) {
                    val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                    val projection = mpm.getMediaProjection(resultCode, resultData)
                    if (projection != null) {
                        if (recordOnly) {
                            StreamingEngineController.startLocalRecordingOnly(
                                context = applicationContext,
                                projection = projection,
                                densityDpi = densityDpi,
                                streamSettings = streamSettings,
                                audioSettings = audioSettings,
                                cameraConfig = cameraConfig
                            )
                        } else {
                            StreamingEngineController.startStreaming(
                                context = applicationContext,
                                projection = projection,
                                densityDpi = densityDpi,
                                rtmpTargetUrl = rtmpUrl,
                                streamSettings = streamSettings,
                                audioSettings = audioSettings,
                                cameraConfig = cameraConfig,
                                alsoRecordLocally = alsoRecord
                            )
                        }
                        floatingPanelManager?.showIfPermitted()
                        observeHealthForNotification()
                    } else {
                        stopSelf()
                    }
                } else {
                    stopSelf()
                }
            }
            ACTION_PAUSE_RESUME -> {
                val state = StreamingEngineController.health.value.state
                if (state == StreamState.PAUSED) {
                    StreamingEngineController.resumeStreaming()
                } else if (state == StreamState.LIVE) {
                    StreamingEngineController.pauseStreaming()
                }
            }
            ACTION_STOP -> {
                StreamingEngineController.stopStreaming()
                floatingPanelManager?.hide()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithType(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val hasMic = androidx.core.content.ContextCompat.checkSelfPermission(
                    this, android.Manifest.permission.RECORD_AUDIO
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val hasCam = androidx.core.content.ContextCompat.checkSelfPermission(
                    this, android.Manifest.permission.CAMERA
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (hasMic) type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                if (hasCam) type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
            }
            startForeground(NOTIFICATION_ID, notification, type)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun observeHealthForNotification() {
        healthObserverJob?.cancel()
        healthObserverJob = serviceScope.launch {
            StreamingEngineController.health.collect { metrics ->
                floatingPanelManager?.updateMetrics(metrics)
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(
                    NOTIFICATION_ID,
                    buildNotification(
                        metrics.state,
                        metrics.durationSeconds,
                        metrics.currentFps,
                        metrics.currentBitrateKbps
                    )
                )
                if (metrics.state == StreamState.IDLE) {
                    floatingPanelManager?.hide()
                }
            }
        }
    }

    private fun buildNotification(
        state: StreamState,
        durationSeconds: Long,
        fps: Float,
        bitrateKbps: Int
    ): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, StreamingForegroundService::class.java).apply { action = ACTION_PAUSE_RESUME },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, StreamingForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val timeText = String.format("%02d:%02d", durationSeconds / 60, durationSeconds % 60)
        val statusText = when (state) {
            StreamState.LIVE -> "LIVE • $timeText • ${fps.toInt()} FPS • $bitrateKbps Kbps"
            StreamState.PAUSED -> "PAUSED • $timeText"
            StreamState.RECONNECTING -> "RECONNECTING..."
            StreamState.CONNECTING -> "CONNECTING TO RTMP..."
            StreamState.ERROR -> "STREAM ERROR"
            else -> "READY"
        }

        val pauseLabel = if (state == StreamState.PAUSED) "Resume" else "Pause"

        return NotificationCompat.Builder(this, getString(R.string.notification_channel_id))
            .setContentTitle("Gaming Live Studio")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, pauseLabel, pauseIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                getString(R.string.notification_channel_id),
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        healthObserverJob?.cancel()
        floatingPanelManager?.hide()
        StreamingEngineController.stopStreaming()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val NOTIFICATION_ID = 4001
        const val ACTION_START = "com.gaminglivestudio.app.action.START"
        const val ACTION_PAUSE_RESUME = "com.gaminglivestudio.app.action.PAUSE_RESUME"
        const val ACTION_STOP = "com.gaminglivestudio.app.action.STOP"

        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        const val EXTRA_RTMP_URL = "rtmp_url"
        const val EXTRA_DENSITY_DPI = "density_dpi"
        const val EXTRA_RESOLUTION = "resolution"
        const val EXTRA_FPS = "fps"
        const val EXTRA_BITRATE_KBPS = "bitrate_kbps"
        const val EXTRA_ADAPTIVE_BITRATE = "adaptive_bitrate"
        const val EXTRA_AUTO_RECONNECT = "auto_reconnect"
        const val EXTRA_MIC_ENABLED = "mic_enabled"
        const val EXTRA_INTERNAL_AUDIO_ENABLED = "internal_audio_enabled"
        const val EXTRA_MIC_VOL = "mic_vol"
        const val EXTRA_INTERNAL_VOL = "internal_vol"
        const val EXTRA_CAMERA_ACTIVE = "camera_active"
        const val EXTRA_CAMERA_SHAPE = "camera_shape"
        const val EXTRA_CAMERA_X = "camera_x"
        const val EXTRA_CAMERA_Y = "camera_y"
        const val EXTRA_CAMERA_SIZE = "camera_size"
        const val EXTRA_RECORD_LOCALLY = "record_locally"
        const val EXTRA_RECORD_ONLY = "record_only"
    }
}
