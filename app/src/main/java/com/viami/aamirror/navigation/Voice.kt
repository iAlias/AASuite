package com.viami.aamirror.navigation

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

/** Says the turns with the phone's own voice, lowering the music meanwhile. */
object Voice {
    private const val TAG = "Voice"

    private val sound = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(sound)
        .build()

    private var speech: TextToSpeech? = null
    private var ready = false
    private var waiting: String? = null

    fun say(context: Context, text: String) {
        val app = context.applicationContext
        val voice = speech ?: open(app).also { speech = it }
        if (!ready) {
            waiting = text
            return
        }
        app.getSystemService(AudioManager::class.java).requestAudioFocus(focus)
        voice.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
    }

    private fun open(app: Context): TextToSpeech {
        val audio = app.getSystemService(AudioManager::class.java)
        return TextToSpeech(app) { status ->
            val voice = speech
            if (status != TextToSpeech.SUCCESS || voice == null) {
                Log.w(TAG, "no voice on this phone: $status")
                return@TextToSpeech
            }
            voice.language = Locale.ITALY
            voice.setAudioAttributes(sound)
            voice.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String) = Unit
                override fun onDone(id: String) = quiet()
                override fun onStop(id: String, interrupted: Boolean) = Unit

                @Deprecated("Deprecated in Java")
                override fun onError(id: String) = quiet()

                private fun quiet() {
                    audio.abandonAudioFocusRequest(focus)
                }
            })
            ready = true
            waiting?.let { say(app, it) }
            waiting = null
        }
    }

    fun close(context: Context) {
        waiting = null
        ready = false
        speech?.shutdown()
        speech = null
        context.getSystemService(AudioManager::class.java).abandonAudioFocusRequest(focus)
    }
}
