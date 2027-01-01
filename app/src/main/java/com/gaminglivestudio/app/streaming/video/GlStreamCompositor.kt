package com.gaminglivestudio.app.streaming.video

import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import com.gaminglivestudio.app.domain.model.CameraOverlayConfig
import com.gaminglivestudio.app.domain.model.CameraShape
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * OpenGL ES 2.0 offscreen video compositor.
 * Composites:
 *  1) Base screen capture SurfaceTexture (OES)
 *  2) Optional Facecam SurfaceTexture (OES) with Circle / Rectangle / Rounded Rectangle mask
 *  3) Optional Overlay Bitmap texture (RGBA) for text, logos, QR codes, VTuber avatar, and alerts
 * directly onto the MediaCodec H.264 encoder input Surface.
 */
class GlStreamCompositor(
    private val encoderInputSurface: Surface,
    private val width: Int,
    private val height: Int,
    private val fps: Int
) {
    private var glThread: HandlerThread? = null
    private var glHandler: Handler? = null

    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

    private var screenTexId = 0
    private var cameraTexId = 0
    private var overlayTexId = 0

    private var screenSurfaceTexture: SurfaceTexture? = null
    private var cameraSurfaceTexture: SurfaceTexture? = null
    var screenInputSurface: Surface? = null
        private set
    var cameraInputSurface: Surface? = null
        private set

    private var oesProgram = 0
    private var rgbaProgram = 0
    private val running = AtomicBoolean(false)
    private val cameraConfigRef = AtomicReference(CameraOverlayConfig())
    private val showScreenRef = AtomicBoolean(true)
    private val overlayBitmapRef = AtomicReference<Bitmap?>(null)
    private val overlayDirty = AtomicBoolean(false)

    private val fullQuadCoords = floatArrayOf(
        -1f, -1f, 0f, 0f,
         1f, -1f, 1f, 0f,
        -1f,  1f, 0f, 1f,
         1f,  1f, 1f, 1f
    )
    private val quadBuffer: FloatBuffer = ByteBuffer.allocateDirect(fullQuadCoords.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .put(fullQuadCoords)
        .apply { position(0) }

    fun updateCameraConfig(config: CameraOverlayConfig) {
        cameraConfigRef.set(config)
    }

    fun setShowScreen(show: Boolean) {
        showScreenRef.set(show)
    }

    fun updateOverlayBitmap(bitmap: Bitmap?) {
        overlayBitmapRef.set(bitmap)
        overlayDirty.set(true)
    }

    fun start(onReady: (screenSurface: Surface?, cameraSurface: Surface?) -> Unit) {
        val thread = HandlerThread("GLStreamCompositor").also { it.start() }
        glThread = thread
        val handler = Handler(thread.looper)
        glHandler = handler

        handler.post {
            try {
                initEgl()
                initShadersAndTextures()
                running.set(true)
                onReady(screenInputSurface, cameraInputSurface)
                scheduleNextFrame()
            } catch (_: Exception) {
                onReady(null, null)
            }
        }
    }

    private fun scheduleNextFrame() {
        if (!running.get()) return
        val intervalMs = (1000L / fps.coerceIn(15, 60)).coerceAtLeast(16L)
        glHandler?.postDelayed({
            if (running.get()) {
                drawFrame()
                scheduleNextFrame()
            }
        }, intervalMs)
    }

    private fun initEgl() {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        EGL14.eglInitialize(eglDisplay, version, 0, version, 1)

        val attribList = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, 1, numConfigs, 0)

        val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
        eglContext = EGL14.eglCreateContext(eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
        val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
        eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, configs[0], encoderInputSurface, surfaceAttribs, 0)
        EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
    }

    private fun initShadersAndTextures() {
        val textures = IntArray(3)
        GLES20.glGenTextures(3, textures, 0)
        screenTexId = textures[0]
        cameraTexId = textures[1]
        overlayTexId = textures[2]

        setupOesTexture(screenTexId)
        setupOesTexture(cameraTexId)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)

        screenSurfaceTexture = SurfaceTexture(screenTexId).apply {
            setDefaultBufferSize(width, height)
        }
        screenInputSurface = Surface(screenSurfaceTexture)

        cameraSurfaceTexture = SurfaceTexture(cameraTexId).apply {
            setDefaultBufferSize(640, 480)
        }
        cameraInputSurface = Surface(cameraSurfaceTexture)

        oesProgram = buildProgram(VERTEX_SHADER, OES_FRAGMENT_SHADER)
        rgbaProgram = buildProgram(VERTEX_SHADER, RGBA_FRAGMENT_SHADER)
    }

    private fun setupOesTexture(texId: Int) {
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, texId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    }

    private fun drawFrame() {
        try {
            screenSurfaceTexture?.updateTexImage()
            cameraSurfaceTexture?.updateTexImage()
        } catch (_: Exception) {
        }

        GLES20.glViewport(0, 0, width, height)
        GLES20.glClearColor(0.063f, 0.067f, 0.078f, 1f) // #101114
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        // 1. Base Screen Capture
        if (showScreenRef.get()) {
            drawOesQuad(screenTexId, shapeMode = 0, fullQuadCoords)
        }

        // 2. Facecam PiP
        val cam = cameraConfigRef.get()
        if (cam.enabled) {
            val pipW = cam.sizeFraction.coerceIn(0.14f, 0.45f) * 2f
            val pipH = pipW * (width.toFloat() / height.toFloat())
            val left = (cam.xFraction * 2f - 1f).coerceIn(-1f, 1f - pipW)
            val bottom = (1f - cam.yFraction * 2f - pipH).coerceIn(-1f, 1f - pipH)
            val camCoords = floatArrayOf(
                left, bottom, 0f, 0f,
                left + pipW, bottom, 1f, 0f,
                left, bottom + pipH, 0f, 1f,
                left + pipW, bottom + pipH, 1f, 1f
            )
            val shapeMode = when (cam.shape) {
                CameraShape.CIRCLE -> 1
                CameraShape.ROUNDED_RECTANGLE -> 2
                CameraShape.RECTANGLE -> 0
            }
            drawOesQuad(cameraTexId, shapeMode, camCoords)
        }

        // 3. Overlay Bitmap (text, logos, QR, VTuber, alerts)
        val bmp = overlayBitmapRef.get()
        if (bmp != null && !bmp.isRecycled) {
            if (overlayDirty.getAndSet(false)) {
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            }
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            drawRgbaQuad(overlayTexId)
            GLES20.glDisable(GLES20.GL_BLEND)
        }

        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
    }

    private fun drawOesQuad(texId: Int, shapeMode: Int, coords: FloatArray) {
        quadBuffer.clear()
        quadBuffer.put(coords)
        quadBuffer.position(0)

        GLES20.glUseProgram(oesProgram)
        val posHandle = GLES20.glGetAttribLocation(oesProgram, "aPosition")
        val texHandle = GLES20.glGetAttribLocation(oesProgram, "aTexCoord")
        val shapeHandle = GLES20.glGetUniformLocation(oesProgram, "uShapeMode")

        GLES20.glUniform1i(shapeHandle, shapeMode)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, texId)

        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 2, GLES20.GL_FLOAT, false, 16, quadBuffer)
        quadBuffer.position(2)
        GLES20.glEnableVertexAttribArray(texHandle)
        GLES20.glVertexAttribPointer(texHandle, 2, GLES20.GL_FLOAT, false, 16, quadBuffer)

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisable(GLES20.GL_BLEND)

        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisableVertexAttribArray(texHandle)
    }

    private fun drawRgbaQuad(texId: Int) {
        quadBuffer.clear()
        quadBuffer.put(fullQuadCoords)
        quadBuffer.position(0)

        GLES20.glUseProgram(rgbaProgram)
        val posHandle = GLES20.glGetAttribLocation(rgbaProgram, "aPosition")
        val texHandle = GLES20.glGetAttribLocation(rgbaProgram, "aTexCoord")

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)

        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 2, GLES20.GL_FLOAT, false, 16, quadBuffer)
        quadBuffer.position(2)
        GLES20.glEnableVertexAttribArray(texHandle)
        GLES20.glVertexAttribPointer(texHandle, 2, GLES20.GL_FLOAT, false, 16, quadBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisableVertexAttribArray(texHandle)
    }

    fun stop() {
        running.set(false)
        val latch = java.util.concurrent.CountDownLatch(1)
        val posted = glHandler?.post {
            try {
                screenInputSurface?.release()
                cameraInputSurface?.release()
                screenSurfaceTexture?.release()
                cameraSurfaceTexture?.release()
                if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                    EGL14.eglDestroySurface(eglDisplay, eglSurface)
                    EGL14.eglDestroyContext(eglDisplay, eglContext)
                    EGL14.eglTerminate(eglDisplay)
                    eglDisplay = EGL14.EGL_NO_DISPLAY
                }
            } catch (_: Exception) {
            } finally {
                glThread?.quitSafely()
                latch.countDown()
            }
        } ?: false
        if (posted) {
            try {
                latch.await(500, java.util.concurrent.TimeUnit.MILLISECONDS)
            } catch (_: InterruptedException) {
            }
        }
    }

    private fun buildProgram(vs: String, fs: String): Int {
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        return GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vShader)
            GLES20.glAttachShader(prog, fShader)
            GLES20.glLinkProgram(prog)
        }
    }

    private fun compileShader(type: Int, src: String): Int {
        return GLES20.glCreateShader(type).also { shader ->
            GLES20.glShaderSource(shader, src)
            GLES20.glCompileShader(shader)
        }
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                gl_Position = aPosition;
                vTexCoord = aTexCoord;
            }
        """

        private const val OES_FRAGMENT_SHADER = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            varying vec2 vTexCoord;
            uniform samplerExternalOES sTexture;
            uniform int uShapeMode;
            void main() {
                vec2 uv = vec2(vTexCoord.x, 1.0 - vTexCoord.y);
                if (uShapeMode == 1) {
                    float dist = distance(uv, vec2(0.5, 0.5));
                    if (dist > 0.5) discard;
                } else if (uShapeMode == 2) {
                    vec2 q = abs(uv - 0.5) - vec2(0.38, 0.38);
                    float d = length(max(q, 0.0)) - 0.12;
                    if (d > 0.0) discard;
                }
                gl_FragColor = texture2D(sTexture, uv);
            }
        """

        private const val RGBA_FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vTexCoord;
            uniform sampler2D sTexture;
            void main() {
                gl_FragColor = texture2D(sTexture, vec2(vTexCoord.x, 1.0 - vTexCoord.y));
            }
        """
    }
}
