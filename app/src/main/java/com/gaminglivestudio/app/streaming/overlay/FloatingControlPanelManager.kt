package com.gaminglivestudio.app.streaming.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.gaminglivestudio.app.domain.model.StreamHealthMetrics
import com.gaminglivestudio.app.domain.model.StreamState

/**
 * Clean floating stream control panel displayed over games when SYSTEM_ALERT_WINDOW is granted.
 * Shows live status, duration, FPS, bitrate, network, dropped frames, mic/audio/cam indicators,
 * and Pause/Resume & Stop controls.
 */
class FloatingControlPanelManager(
    private val context: Context,
    private val onPauseResume: () -> Unit,
    private val onStop: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var rootView: LinearLayout? = null
    private var statusText: TextView? = null
    private var metricsText: TextView? = null
    private var ioText: TextView? = null
    private var pauseBtn: Button? = null

    fun showIfPermitted() {
        if (!Settings.canDrawOverlays(context) || rootView != null) return

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 140
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 18, 24, 18)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E61B1D22"))
                cornerRadius = 24f
                setStroke(2, Color.parseColor("#FF642D"))
            }
        }

        val titleView = TextView(context).apply {
            text = "● LIVE  00:00"
            setTextColor(Color.parseColor("#FF642D"))
            textSize = 13f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        statusText = titleView

        val statsView = TextView(context).apply {
            text = "0 FPS • 0 Kbps • Drop: 0"
            setTextColor(Color.WHITE)
            textSize = 11f
        }
        metricsText = statsView

        val ioView = TextView(context).apply {
            text = "MIC: ON | INT: ON | CAM: ON"
            setTextColor(Color.parseColor("#A0A5B1"))
            textSize = 10f
        }
        ioText = ioView

        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 10, 0, 0)
        }

        val pBtn = Button(context).apply {
            text = "Pause"
            textSize = 11f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2E323D"))
            setOnClickListener { onPauseResume() }
        }
        pauseBtn = pBtn

        val sBtn = Button(context).apply {
            text = "Stop"
            textSize = 11f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#FF3B5C"))
            setOnClickListener { onStop() }
        }

        btnRow.addView(pBtn)
        btnRow.addView(sBtn)

        container.addView(titleView)
        container.addView(statsView)
        container.addView(ioView)
        container.addView(btnRow)

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        container.setOnTouchListener { _: View, event: MotionEvent ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    try {
                        if (container.isAttachedToWindow) {
                            windowManager.updateViewLayout(container, params)
                        }
                    } catch (_: Exception) {
                    }
                    true
                }
                else -> false
            }
        }

        rootView = container
        try {
            windowManager.addView(container, params)
        } catch (_: Exception) {
            rootView = null
        }
    }

    fun updateMetrics(metrics: StreamHealthMetrics) {
        if (rootView == null) return
        val mm = metrics.durationSeconds / 60
        val ss = metrics.durationSeconds % 60
        val time = String.format("%02d:%02d", mm, ss)
        statusText?.text = "● ${metrics.state.name}  $time"
        metricsText?.text = "${metrics.currentFps.toInt()} FPS • ${metrics.currentBitrateKbps} Kbps • ${metrics.networkQuality.label} • Drop: ${metrics.droppedFrames}"
        ioText?.text = "MIC:${if (metrics.micActive) "ON" else "OFF"} | INT:${if (metrics.internalAudioActive) "ON" else "OFF"} | CAM:${if (metrics.cameraActive) "ON" else "OFF"}"
        pauseBtn?.text = if (metrics.state == StreamState.PAUSED) "Resume" else "Pause"
    }

    fun hide() {
        val view = rootView ?: return
        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
        } finally {
            rootView = null
        }
    }
}
