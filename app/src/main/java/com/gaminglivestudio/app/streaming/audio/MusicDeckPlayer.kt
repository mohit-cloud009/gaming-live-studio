package com.gaminglivestudio.app.streaming.audio

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MusicDeckPlayer(private val context: Context) {

    private var player: MediaPlayer? = null
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentTrackName = MutableStateFlow<String?>(null)
    val currentTrackName: StateFlow<String?> = _currentTrackName.asStateFlow()

    private var currentVolume = 0.5f

    fun playUri(uriString: String, trackName: String) {
        stop()
        try {
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriString))
                isLooping = true
                setVolume(currentVolume, currentVolume)
                prepare()
                start()
            }
            player = mp
            _currentTrackName.value = trackName
            _isPlaying.value = true
        } catch (_: Exception) {
            _isPlaying.value = false
        }
    }

    fun togglePlayPause() {
        val mp = player ?: return
        if (mp.isPlaying) {
            mp.pause()
            _isPlaying.value = false
        } else {
            mp.start()
            _isPlaying.value = true
        }
    }

    fun setVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
        player?.setVolume(currentVolume, currentVolume)
    }

    fun stop() {
        try {
            player?.stop()
            player?.release()
        } catch (_: Exception) {
        } finally {
            player = null
            _isPlaying.value = false
            _currentTrackName.value = null
        }
    }
}
