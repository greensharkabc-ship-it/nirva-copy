package com.nirva.app.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * The phone's built-in voice. Backup only, for when there is no internet: it sounds robotic.
 * Nirva's real voice is [Voice] (Sarvam).
 */
class Speaker(context: Context) {
    private var ready = false
    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        ready = status == TextToSpeech.SUCCESS
    }

    fun say(text: String, languageTag: String, rate: Float) {
        if (!ready) return
        tts.language = Locale.forLanguageTag(languageTag)
        tts.setSpeechRate(rate)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nirva-${text.hashCode()}")
    }

    fun stop() { if (ready) tts.stop() }

    fun shutdown() = tts.shutdown()
}
