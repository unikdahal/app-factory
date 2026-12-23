package com.inkfernstudio.balloonbubblepop.logic

import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Every pop plays the next note of a tune, so a child who keeps popping plays a song.
 * The tunes are traditional or more than a century old. Numbers are semitones above the bell's own note, a C.
 */
object Tunes {
    private val alphabet = notes("0 0 7 7 9 9 7 5 5 4 4 2 2 0 7 7 5 5 4 4 2 7 7 5 5 4 4 2 0 0 7 7 9 9 7 5 5 4 4 2 2 0")
    private val brother = notes("0 2 4 0 0 2 4 0 4 5 7 4 5 7 7 9 7 5 4 0 7 9 7 5 4 0 0 -5 0 0 -5 0")
    private val boat = notes("0 0 0 2 4 4 2 4 5 7 12 12 12 7 7 7 4 4 4 0 0 0 7 5 4 2 0")
    private val lamb = notes("4 2 0 2 4 4 4 2 2 2 4 7 7 4 2 0 2 4 4 4 4 2 2 4 2 0")
    private val joy = notes("4 4 5 7 7 5 4 2 0 0 2 4 4 2 2 4 4 5 7 7 5 4 2 0 0 2 4 2 0 0")
    private val cradle = notes("4 4 7 4 4 7 4 7 12 11 9 9 7 2 4 5 2 2 4 5 2 5 11 9 7 11 12 0 0 12 9 5 7 4 0 5 7 9 7 0 0 12 9 5 7 4 0 5 4 2 0")
    private val wander = notes("0 4 7 9 12 9 7 4 2 4 7 12 9 4 2 7")

    fun of(place: Place): List<Int> = when (place) {
        Place.BALLOONS -> brother
        Place.BUBBLES -> boat
        Place.WAND -> wander
        Place.LETTERS -> alphabet
        Place.NUMBERS -> lamb
        Place.SHAPES -> joy
        Place.NIGHT -> cradle
    }

    fun note(place: Place, index: Int): Int = of(place).let { it[index.mod(it.size)] }

    /** How fast to play a sample to raise it by some semitones. */
    fun rate(semitones: Int): Float = 2f.pow(semitones / 12f)

    private fun notes(text: String) = text.split(' ').map { it.toInt() }
}

enum class Tone { POP, BUBBLE, BELL, CHIME, MISS, GIFT, STICK, DAWN, HOLD }

/** The sounds, worked out sample by sample. Nothing is recorded. */
object Synth {
    const val RATE = 32_000

    fun render(tone: Tone): ShortArray {
        val out = when (tone) {
            // A soft balloon pop: a falling thump and a puff of air.
            Tone.POP -> make(0.16f) { t -> sweep(t, 420f, 150f, 0.05f) * exp(-30f * t) * 0.75f + noise(t) * exp(-85f * t) * 0.35f * min(1f, t / 0.002f) }
            // A soap bubble: a short rising blip.
            Tone.BUBBLE -> make(0.13f) { t -> sweep(t, 520f, 1250f, 0.055f) * exp(-32f * t) * 0.55f }
            // A small thumb piano.
            Tone.BELL -> make(1.1f) { t -> pluck(t, C5, 5.2f) }
            // Softer and longer, for the night.
            Tone.CHIME -> make(2f) { t -> (wave(t, C5) * exp(-2.6f * t) * 0.42f + wave(t, C5 * 2) * exp(-3.6f * t) * 0.12f) * min(1f, t / 0.012f) }
            Tone.MISS -> make(0.18f) { t -> sweep(t, 340f, 410f, 0.08f) * exp(-24f * t) * 0.22f }
            Tone.GIFT -> make(2.2f) { t -> run(t, 0.11f, 0, 4, 7, 12, 16) { at, hz -> pluck(at, C5 * hz, 3.4f) * 0.62f } }
            Tone.STICK -> make(0.22f) { t -> sweep(t, 260f, 190f, 0.04f) * exp(-26f * t) * 0.5f + pluck(t, 784f, 22f) * 0.3f }
            Tone.DAWN -> make(3.4f) { t -> run(t, 0.32f, 0, 7, 12, 16) { at, hz -> wave(at, C5 / 2 * hz) * min(1f, at / 0.12f) * exp(-1.5f * at) * 0.24f } }
            Tone.HOLD -> make(1.1f) { t -> sweep(t, C5 / 2, C5, 1f) * min(1f, t / 0.1f) * min(1f, (1.1f - t) / 0.1f) * 0.16f }
        }
        val fade = RATE / 100
        return ShortArray(out.size) { i ->
            val end = min(1f, (out.size - 1 - i).toFloat() / fade)
            (out[i].coerceIn(-1f, 1f) * end * 0.86f * Short.MAX_VALUE).toInt().toShort()
        }
    }

    /** A sound file, because the phone's quick player reads files. */
    fun wav(samples: ShortArray): ByteArray {
        val bytes = ByteArrayOutputStream(44 + samples.size * 2)
        fun put(v: Int, size: Int) = repeat(size) { bytes.write(v shr (8 * it) and 0xff) }
        fun put(s: String) = s.forEach { bytes.write(it.code) }
        put("RIFF"); put(36 + samples.size * 2, 4); put("WAVEfmt "); put(16, 4); put(1, 2); put(1, 2)
        put(RATE, 4); put(RATE * 2, 4); put(2, 2); put(16, 2); put("data"); put(samples.size * 2, 4)
        samples.forEach { put(it.toInt(), 2) }
        return bytes.toByteArray()
    }

    private const val C5 = 523.25f

    private inline fun make(seconds: Float, at: (Float) -> Float) = FloatArray((seconds * RATE).toInt()) { at(it.toFloat() / RATE) }

    /** Notes that start one after the other and ring together. */
    private inline fun run(t: Float, step: Float, vararg notes: Int, voice: (Float, Float) -> Float): Float {
        var sum = 0f
        for (i in notes.indices) if (t > i * step) sum += voice(t - i * step, Tunes.rate(notes[i]))
        return sum
    }

    private fun wave(t: Float, hz: Float) = sin(2.0 * PI * hz * t).toFloat()

    private fun pluck(t: Float, hz: Float, decay: Float) = min(1f, t / 0.004f) *
        (wave(t, hz) * exp(-decay * t) * 0.5f + wave(t, hz * 2f) * exp(-decay * 1.7f * t) * 0.13f + wave(t, hz * 5.4f) * exp(-decay * 7f * t) * 0.09f)

    /** A pitch that slides from one place to another, with its phase kept whole. */
    private fun sweep(t: Float, from: Float, to: Float, over: Float): Float =
        sin(2.0 * PI * (to * t + (from - to) * over * (1f - exp(-t / over)))).toFloat() * min(1f, t / 0.003f)

    private fun noise(t: Float): Float {
        var n = (t * RATE).toInt() * 1_103_515_245 + 12_345
        n = n xor (n ushr 13)
        return ((n * 1_274_126_177) ushr 16 and 0xffff) / 32_768f - 1f
    }
}
