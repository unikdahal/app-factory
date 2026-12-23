package com.inkfernstudio.balloonbubblepop

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Bundle
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import com.inkfernstudio.balloonbubblepop.logic.Loudness
import com.inkfernstudio.balloonbubblepop.logic.Settings
import com.inkfernstudio.balloonbubblepop.logic.Synth
import com.inkfernstudio.balloonbubblepop.logic.Tone
import com.inkfernstudio.balloonbubblepop.logic.Tunes
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/** Sound, voice and touch. The sounds are worked out on the phone. The voice is the phone's own, and only one that works offline. */
class Feel(context: Context, private val view: View) {
    var settings = Settings()
    private val app = context.applicationContext
    private val audio = app.getSystemService(AudioManager::class.java)
    private val worker = Executors.newSingleThreadExecutor()
    private val ids = HashMap<Int, Tone>()
    private val loaded = ConcurrentHashMap<Tone, Int>()
    private val pool = SoundPool.Builder().setMaxStreams(12).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private var speaker: TextToSpeech? = null
    @Volatile private var canSpeak = false
    private var musicChecked = -10_000L
    private var otherMusic = false

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) synchronized(ids) { ids[id] }?.let { loaded[it] = id } }
        worker.execute {
            for (tone in Tone.entries) try {
                val file = File(app.cacheDir, "tone-$VERSION-$tone.wav")
                if (!file.exists()) {
                    val part = File(file.path + ".part")
                    part.writeBytes(Synth.wav(Synth.render(tone)))
                    part.renameTo(file)
                }
                load(file, tone)
            } catch (e: IOException) {
                Log.d(TAG, "No $tone: ${e.message}")
            }
        }
    }

    private val quiet: Boolean
        get() {
            if (settings.sound == Loudness.OFF) return true
            if (settings.overMusic) return false
            val now = SystemClock.elapsedRealtime()
            if (now - musicChecked > 2000) {
                musicChecked = now
                // Our own sounds count as music for a moment, so only a player that was there first matters.
                if (now - lastPlayed > 3000) otherMusic = audio?.isMusicActive == true
            }
            return otherMusic
        }
    private var lastPlayed = -10_000L

    fun play(tone: Tone, semitones: Int = 0, loud: Float = 1f) {
        if (quiet) return
        val id = loaded[tone] ?: return
        lastPlayed = SystemClock.elapsedRealtime()
        val gain = settings.sound.gain * loud
        pool.play(id, gain, gain, 1, 0, Tunes.rate(semitones))
    }

    fun buzz(firm: Boolean = false) {
        if (settings.buzz) view.performHapticFeedback(if (firm) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY)
    }

    /** Gets the voice ready, so that the first word doesn't come late. */
    fun warmVoice() {
        if (speaker != null || !settings.voice) return
        speaker = TextToSpeech(app) { status ->
            val s = speaker
            if (status != TextToSpeech.SUCCESS || s == null) return@TextToSpeech
            worker.execute {
                try {
                    val voices = s.voices.orEmpty().filter { it.locale.language == "en" && !it.isNetworkConnectionRequired && "notInstalled" !in it.features }
                    val here = Locale.getDefault().country
                    val voice = voices.sortedWith(compareByDescending<android.speech.tts.Voice> { it.locale.country == here }.thenByDescending { it.quality }).firstOrNull()
                    if (voice != null) {
                        s.voice = voice
                        s.setSpeechRate(0.88f)
                        s.setPitch(1.12f)
                        canSpeak = true
                    }
                } catch (e: RuntimeException) {
                    // Some phones' speech engines answer badly. The game is whole without a voice.
                    Log.d(TAG, "No voice: ${e.message}")
                }
            }
        }
    }

    fun say(words: String) {
        if (!settings.voice || !canSpeak || quiet) return
        val how = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, if (settings.sound == Loudness.FULL) 1f else 0.7f) }
        speaker?.speak(words, TextToSpeech.QUEUE_FLUSH, how, "word")
    }

    fun hush() {
        speaker?.stop()
    }

    fun close() {
        worker.shutdown()
        speaker?.shutdown()
        speaker = null
        pool.release()
    }

    private fun load(file: File, tone: Tone) {
        // The id is noted before the player can answer.
        synchronized(ids) { ids[pool.load(file.path, 1)] = tone }
    }

    private companion object {
        const val TAG = "Feel"
        const val VERSION = 1
    }
}
