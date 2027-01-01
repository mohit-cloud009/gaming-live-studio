package com.gaminglivestudio.app.streaming.recording

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import com.gaminglivestudio.app.domain.model.RecordingFileInfo
import java.io.File
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Real MP4 local recorder using Android MediaMuxer.
 * Records H.264 video + AAC audio simultaneously with live streaming or standalone.
 */
class LocalMp4Recorder(private val context: Context) {

    private var muxer: MediaMuxer? = null
    private var outputFile: File? = null
    private var videoTrackIndex = -1
    private var audioTrackIndex = -1
    private var videoFormat: MediaFormat? = null
    private var audioFormat: MediaFormat? = null

    private val muxerStarted = AtomicBoolean(false)
    private val recording = AtomicBoolean(false)
    private val lock = Any()
    private var startTimeMs = 0L

    val isRecording: Boolean
        get() = recording.get()

    val currentDurationSeconds: Long
        get() = if (recording.get() && startTimeMs > 0L) {
            (System.currentTimeMillis() - startTimeMs) / 1000L
        } else 0L

    fun startRecording(): File? {
        synchronized(lock) {
            if (recording.get()) return outputFile
            val dir = getRecordingsDir(context)
            if (!dir.exists()) dir.mkdirs()

            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(dir, "GLS_$stamp.mp4")
            muxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            outputFile = file
            videoTrackIndex = -1
            audioTrackIndex = -1
            muxerStarted.set(false)
            recording.set(true)
            startTimeMs = System.currentTimeMillis()

            // If formats already arrived before recording started, add tracks now
            videoFormat?.let { setVideoFormat(it) }
            audioFormat?.let { setAudioFormat(it) }
            return file
        }
    }

    fun setVideoFormat(format: MediaFormat) {
        synchronized(lock) {
            videoFormat = format
            val m = muxer ?: return
            if (recording.get() && videoTrackIndex < 0) {
                videoTrackIndex = m.addTrack(format)
                tryStartMuxer()
            }
        }
    }

    fun setAudioFormat(format: MediaFormat) {
        synchronized(lock) {
            audioFormat = format
            val m = muxer ?: return
            if (recording.get() && audioTrackIndex < 0) {
                audioTrackIndex = m.addTrack(format)
                tryStartMuxer()
            }
        }
    }

    private fun tryStartMuxer() {
        if (!muxerStarted.get() && videoTrackIndex >= 0 && audioTrackIndex >= 0) {
            muxer?.start()
            muxerStarted.set(true)
        }
    }

    fun writeVideoSample(buffer: ByteBuffer, info: MediaCodec.BufferInfo) {
        if (!recording.get() || !muxerStarted.get() || videoTrackIndex < 0) return
        if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) return
        synchronized(lock) {
            if (!muxerStarted.get()) return
            try {
                muxer?.writeSampleData(videoTrackIndex, buffer.duplicate(), info)
            } catch (_: Exception) {
            }
        }
    }

    fun writeAudioSample(buffer: ByteBuffer, info: MediaCodec.BufferInfo) {
        if (!recording.get() || !muxerStarted.get() || audioTrackIndex < 0) return
        if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) return
        synchronized(lock) {
            if (!muxerStarted.get()) return
            try {
                muxer?.writeSampleData(audioTrackIndex, buffer.duplicate(), info)
            } catch (_: Exception) {
            }
        }
    }

    fun stopRecording(): File? {
        synchronized(lock) {
            recording.set(false)
            val saved = outputFile
            try {
                if (muxerStarted.get()) {
                    muxer?.stop()
                }
                muxer?.release()
            } catch (_: Exception) {
            } finally {
                muxer = null
                muxerStarted.set(false)
                videoTrackIndex = -1
                audioTrackIndex = -1
                startTimeMs = 0L
            }
            if (saved != null && saved.exists() && saved.length() > 0) {
                publishToGallery(context, saved)
            }
            return saved
        }
    }

    companion object {
        fun getRecordingsDir(context: Context): File {
            val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
            return File(base, "GamingLiveStudio")
        }

        fun listSavedRecordings(context: Context): List<RecordingFileInfo> {
            val dir = getRecordingsDir(context)
            if (!dir.exists()) return emptyList()
            return dir.listFiles { f -> f.isFile && f.extension.equals("mp4", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?.map {
                    RecordingFileInfo(
                        name = it.name,
                        path = it.absolutePath,
                        sizeBytes = it.length(),
                        lastModifiedMillis = it.lastModified()
                    )
                } ?: emptyList()
        }

        fun getAvailableStorageMb(context: Context): Long {
            val dir = getRecordingsDir(context).apply { if (!exists()) mkdirs() }
            val stat = StatFs(dir.absolutePath)
            return (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)
        }

        private fun publishToGallery(context: Context, file: File) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/GamingLiveStudio")
                }
                val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { inp -> inp.copyTo(out) }
                    }
                }
            } catch (_: Exception) {
            }
        }
    }
}
