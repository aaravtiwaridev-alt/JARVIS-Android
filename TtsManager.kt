package com.example.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class JarvisTtsManager(private val context: Context, private val onInitCompleted: (Boolean) -> Unit) {
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var onSpeechDoneListener: (() -> Unit)? = null

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
                onInitCompleted(true)
            } else {
                onInitCompleted(false)
            }
        }
    }

    fun configure(speed: Float, pitch: Float, languageCode: String) {
        if (!isInitialized) return
        tts?.apply {
            setSpeechRate(speed)
            setPitch(pitch)
            val locale = when (languageCode) {
                "hi" -> Locale("hi", "IN")
                else -> Locale.US
            }
            setLanguage(locale)
        }
    }

    fun speak(text: String, onDone: () -> Unit = {}) {
        if (!isInitialized) {
            onDone()
            return
        }
        this.onSpeechDoneListener = onDone
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {
                onSpeechDoneListener?.invoke()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onSpeechDoneListener?.invoke()
            }
        })

        val params = android.os.Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "JARVIS_SPEECH")
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "JARVIS_SPEECH")
    }

    fun stop() {
        if (isInitialized) {
            tts?.stop()
        }
    }

    fun destroy() {
        if (isInitialized) {
            tts?.stop()
            tts?.shutdown()
        }
    }
}
