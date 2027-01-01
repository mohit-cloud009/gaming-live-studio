package com.gaminglivestudio.app.streaming.chat

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class ChatTtsEngine(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    @Volatile
    private var ready = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            ready = true
        }
    }

    fun speak(username: String, message: String) {
        if (!ready) return
        tts?.speak("$username says $message", TextToSpeech.QUEUE_ADD, null, "chat_${System.nanoTime()}")
    }

    fun shutdown() {
        ready = false
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
