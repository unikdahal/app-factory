package com.inkfernstudio.familybingo

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.inkfernstudio.familybingo.logic.Kind
import java.util.Locale

val LocalVoice = staticCompositionLocalOf<Voice> { error("No voice") }

/** The phone's own speech engine. It is started the first time it is needed, and works without a network. */
class Voice(private val context: Context) {
    enum class State { ASLEEP, WAKING, READY, NONE }

    var state by mutableStateOf(State.ASLEEP)
        private set

    /** Languages this phone can speak, from the ones families here are likely to want. */
    var languages by mutableStateOf<List<Locale>>(emptyList())
        private set

    private var engine: TextToSpeech? = null
    private var waiting: Pair<String, String>? = null

    fun wake() {
        if (state != State.ASLEEP) return
        state = State.WAKING
        engine = TextToSpeech(context.applicationContext) { result ->
            val speech = engine
            if (result != TextToSpeech.SUCCESS || speech == null) {
                state = State.NONE
                return@TextToSpeech
            }
            speech.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
            )
            speech.setSpeechRate(.92f)
            languages = TAGS.map(Locale::forLanguageTag).filter { speech.isLanguageAvailable(it) >= TextToSpeech.LANG_AVAILABLE }
            state = State.READY
            waiting?.let { (text, tag) -> say(text, tag) }
            waiting = null
        }
    }

    fun say(text: String, tag: String) {
        when (state) {
            State.READY -> {
                val speech = engine ?: return
                val locale = if (tag.isEmpty()) Locale.getDefault() else Locale.forLanguageTag(tag)
                if (speech.setLanguage(locale) < TextToSpeech.LANG_AVAILABLE) speech.setLanguage(Locale.ENGLISH)
                speech.speak(text, TextToSpeech.QUEUE_FLUSH, null, "call")
            }
            State.NONE -> Unit
            else -> {
                waiting = text to tag
                wake()
            }
        }
    }

    fun hush() {
        waiting = null
        engine?.stop()
    }

    fun close() {
        engine?.shutdown()
        engine = null
        state = State.ASLEEP
    }

    companion object {
        private val TAGS = listOf("en", "hi", "ne", "bn", "mr", "gu", "pa", "ta", "te", "kn", "ml", "ur", "es", "fr", "de", "it", "pt")

        /** Verses and "four and two" are in English. Every other voice just says the number in its own words. */
        fun english(tag: String): Boolean = (tag.ifEmpty { Locale.getDefault().language }).startsWith("en")

        val LETTERS = listOf("B", "I", "N", "G", "O")

        fun letter(kind: Kind, number: Int): String? = if (kind == Kind.SEVENTY_FIVE) LETTERS[kind.columnOf(number)] else null
    }
}
