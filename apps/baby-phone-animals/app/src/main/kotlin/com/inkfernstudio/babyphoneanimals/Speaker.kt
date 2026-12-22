package com.inkfernstudio.babyphoneanimals

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import android.util.Log
import com.inkfernstudio.babyphoneanimals.logic.Animal
import com.inkfernstudio.babyphoneanimals.logic.CallScript
import com.inkfernstudio.babyphoneanimals.logic.Keypad
import com.inkfernstudio.babyphoneanimals.logic.Turn
import com.inkfernstudio.babyphoneanimals.logic.Xylophone
import com.inkfernstudio.babyphoneanimals.logic.sound.Effect
import com.inkfernstudio.babyphoneanimals.logic.sound.Effects
import com.inkfernstudio.babyphoneanimals.logic.sound.Phrase
import com.inkfernstudio.babyphoneanimals.logic.sound.RATE
import com.inkfernstudio.babyphoneanimals.logic.sound.Singer
import com.inkfernstudio.babyphoneanimals.logic.sound.Synth
import com.inkfernstudio.babyphoneanimals.logic.sound.Voices
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch

/** A sound that is being said right now. A mouth can follow it, also when the sound is off. */
class Talk(private val envelope: FloatArray, private val rate: Float) {
    private val start = SystemClock.uptimeMillis()
    val millis: Long = (envelope.size * 1000L / PER_SECOND / rate).toLong()
    val over get() = SystemClock.uptimeMillis() - start > millis

    fun mouth(): Float {
        val at = (SystemClock.uptimeMillis() - start) / 1000f * PER_SECOND * rate
        val i = at.toInt()
        if (i < 0 || i >= envelope.size) return 0f
        val next = envelope.getOrElse(i + 1) { 0f }
        return envelope[i] + (next - envelope[i]) * (at - i)
    }

    companion object {
        const val PER_SECOND = 30
    }
}

/** Makes every sound once, keeps it as a file in the cache and plays up to a dozen at the same time. */
@OptIn(ExperimentalCoroutinesApi::class)
class Speaker(context: Context, private val scope: CoroutineScope) {
    private val folder = File(context.cacheDir, "sounds-$RECIPE")
    private val audio = context.getSystemService(AudioManager::class.java)
    private val workshop = Dispatchers.Default.limitedParallelism(2)
    private val ids = ConcurrentHashMap<String, Int>()
    private val ready = ConcurrentHashMap.newKeySet<Int>()
    private val mouths = ConcurrentHashMap<String, FloatArray>()
    private val pool = SoundPool.Builder().setMaxStreams(12).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build().apply { setOnLoadCompleteListener { _, id, status -> if (status == 0) ready += id } }

    /** False while the app is behind others. A lullaby or a snore must not go on from there. */
    @Volatile private var inFront = true

    /** Set by the grown-up's choice. */
    @Volatile var gain = 0.55f

    /** Someone else's music is on. Then the app stays quiet until it is asked to play. */
    fun othersPlaying() = audio.isMusicActive

    init {
        scope.launch(workshop) {
            folder.parentFile?.listFiles { f -> f.name.startsWith("sounds-") && f != folder }?.forEach { it.deleteRecursively() }
            // What the first screen needs comes first.
            listOf(Effect.TONE_LOW, Effect.TONE_HIGH, Effect.SQUISH, Effect.POP).forEach(::prepare)
            Animal.entries.forEach { prepare("voice-$it") { Voices.of(it) } }
            Effect.entries.forEach(::prepare)
            Singer.entries.forEach { prepare("singer-$it") { it.note() } }
        }
    }

    private fun prepare(effect: Effect) = prepare("effect-$effect") { Effects.of(effect) }

    private fun prepare(name: String, make: () -> ShortArray) {
        if (ids.containsKey(name)) return
        try {
            val file = File(folder, "$name.wav")
            val sound = if (file.exists()) read(file) else make().also { write(file, it) }
            mouths[name] = Synth.envelope(sound, Talk.PER_SECOND)
            ids[name] = pool.load(file.path, 1)
        } catch (e: IOException) {
            // A full phone: the picture still moves, only this sound is missing.
            Log.w("Speaker", "No room for $name: ${e.message}")
        }
    }

    private fun write(file: File, sound: ShortArray) {
        folder.mkdirs()
        val half = File(file.path + ".tmp")
        half.writeBytes(Synth.wav(sound))
        half.renameTo(file)
    }

    private fun read(file: File): ShortArray {
        val bytes = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        return ShortArray((bytes.capacity() - HEADER).coerceAtLeast(0) / 2) { bytes.getShort(HEADER + it * 2) }
    }

    private fun play(name: String, rate: Float = 1f, volume: Float = 1f): Int {
        val id = ids[name] ?: return 0
        if (!inFront || gain <= 0f || id !in ready) return 0
        return pool.play(id, gain * volume, gain * volume, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    fun effect(effect: Effect, rate: Float = 1f, volume: Float = 1f) {
        play("effect-$effect", rate, volume)
    }

    fun key(key: Int) {
        val pitch = Keypad.pitch(key).toFloat()
        if (pitch >= 2f) effect(Effect.TONE_HIGH, pitch / 2) else effect(Effect.TONE_LOW, pitch)
    }

    fun voice(animal: Animal, baby: Boolean = false): Talk {
        val rate = if (baby) 1.7f else 1f
        play("voice-$animal", rate, if (baby) 0.7f else 1f)
        return talk("voice-$animal", rate)
    }

    fun sing(singer: Singer, bar: Int): Talk {
        val rate = Xylophone.pitch(bar).toFloat()
        play("singer-$singer", rate)
        return talk("singer-$singer", rate)
    }

    private fun talk(name: String, rate: Float) = Talk(mouths[name] ?: FloatArray(18) { 0.6f }, rate)

    private fun phraseName(animal: Animal, phrase: Phrase, seed: Int) = "say-$animal-$phrase-$seed"

    /** Learns a whole call in advance, so that nobody waits on the line. */
    fun rehearse(script: CallScript) {
        scope.launch(workshop) {
            script.turns.filterIsInstance<Turn.Say>().forEach { prepare(phraseName(script.animal, it.phrase, it.seed)) { Voices.say(script.animal, it.phrase, it.seed) } }
            prepare(phraseName(script.animal, Phrase.LAUGH, 0)) { Voices.say(script.animal, Phrase.LAUGH, 0) }
        }
    }

    fun say(animal: Animal, phrase: Phrase, seed: Int): Talk {
        val name = phraseName(animal, phrase, seed)
        play(name)
        return talk(name, 1f)
    }

    /** Forgets the phrases of a call, so memory and storage don't grow. */
    fun forget(script: CallScript) {
        scope.launch(workshop) {
            ids.keys.filter { it.startsWith("say-${script.animal}-") }.forEach { name ->
                ids.remove(name)?.let {
                    ready -= it
                    pool.unload(it)
                }
                mouths -= name
                File(folder, "$name.wav").delete()
            }
        }
    }

    fun pause() {
        inFront = false
        pool.autoPause()
    }

    fun resume() {
        inFront = true
        pool.autoResume()
    }

    private companion object {
        /** Raise this when a sound changes, so that old files are thrown away. */
        const val RECIPE = "1-$RATE"
        const val HEADER = 44
    }
}
