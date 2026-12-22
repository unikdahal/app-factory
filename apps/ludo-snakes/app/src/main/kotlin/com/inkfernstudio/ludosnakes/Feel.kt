package com.inkfernstudio.ludosnakes

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

val LocalFeel = staticCompositionLocalOf<Feel> { error("no Feel") }

/** The sounds of a wooden table, worked out in code: no recordings, nothing downloaded. */
private enum class Tone { TAP, KNOCK, RATTLE, CATCH, PLUCK, SLIDE, BELL, WIN, NUDGE }

/** Sound and touch. Both can be turned off, and sound keeps quiet while the phone plays music. */
class Feel(private val view: View) {
    var sound = true
    var touch = true

    private val context: Context = view.context.applicationContext
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private val ids = IntArray(Tone.entries.size)

    init {
        scope.launch {
            for (tone in Tone.entries) {
                try {
                    val file = File(context.cacheDir, "tone-1-${tone.name.lowercase()}.wav")
                    if (!file.exists()) file.writeBytes(wav(Synth.make(tone.ordinal)))
                    ids[tone.ordinal] = pool.load(file.path, 1)
                } catch (_: IOException) {
                    // No room for the sound: the game goes on without it.
                }
            }
        }
    }

    private fun play(tone: Tone, loud: Float = 1f, rate: Float = 1f) {
        val id = ids[tone.ordinal]
        if (sound && id != 0 && !audio.isMusicActive) pool.play(id, loud, loud, 1, 0, rate.coerceIn(.5f, 2f))
    }

    private fun buzz(kind: Int) {
        if (touch) view.performHapticFeedback(kind)
    }

    fun tap() {
        play(Tone.TAP, .5f)
        buzz(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun rattle() = play(Tone.RATTLE, .8f)

    fun settle() {
        play(Tone.KNOCK, .9f, .8f)
        buzz(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    /** A piece touches a square. Each one sounds a little higher than the last. */
    fun hop(step: Int) {
        play(Tone.KNOCK, .5f, 1f + step * .06f)
        buzz(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun rung(step: Int) = play(Tone.PLUCK, .55f, 2f.pow((step % 10) * 2 / 12f) * .8f)
    fun slide() = play(Tone.SLIDE, .7f)

    fun caught() {
        play(Tone.CATCH, .85f)
        buzz(HapticFeedbackConstants.LONG_PRESS)
    }

    fun home() {
        play(Tone.BELL, .75f)
        buzz(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
    }

    fun nudge() = play(Tone.NUDGE, .5f)
    fun win() {
        play(Tone.WIN, .85f)
        buzz(HapticFeedbackConstants.LONG_PRESS)
    }

    fun close() {
        scope.cancel()
        pool.release()
    }
}

private const val RATE = 22_050

private object Synth {
    fun make(tone: Int): FloatArray = when (Tone.entries[tone]) {
        Tone.TAP -> wood(.05f, 620f, 90f)
        Tone.KNOCK -> wood(.13f, 410f, 42f)
        Tone.RATTLE -> {
            val out = FloatArray((RATE * .62f).toInt())
            val r = Random(7)
            var at = 0f
            while (at < .56f) {
                mix(out, wood(.06f, 900f + r.nextFloat() * 900f, 95f), at, .35f + r.nextFloat() * .4f)
                at += .03f + r.nextFloat() * .035f + at * .06f
            }
            out
        }
        Tone.CATCH -> FloatArray((RATE * .42f).toInt()).also { out ->
            for ((i, f) in listOf(660f, 495f, 392f, 294f).withIndex()) mix(out, pluck(.22f, f), i * .06f, .75f)
        }
        Tone.PLUCK -> pluck(.3f, 523f)
        Tone.SLIDE -> {
            var phase = 0.0
            FloatArray((RATE * .85f).toInt()) { i ->
                val t = i / (RATE * .85f)
                val f = 900f * (1f - t * .68f) + sin(t * 40f) * 22f
                phase += 2 * PI * f / RATE
                (sin(phase) * .5 + sin(phase * 2) * .12).toFloat() * sin(PI.toFloat() * t).pow(.6f) * .6f
            }
        }
        Tone.BELL -> FloatArray((RATE * 1.1f).toInt()) { i ->
            val t = i / RATE.toFloat()
            listOf(1f to 1f, 2.76f to .45f, 5.4f to .22f).sumOf { (k, a) -> (sin(2 * PI * 740 * k * t) * a * exp(-t * (3.2f + k))).toDouble() }.toFloat() * .55f
        }
        Tone.WIN -> FloatArray((RATE * 1.7f).toInt()).also { out ->
            for ((i, f) in listOf(392f, 440f, 523f, 587f, 784f, 659f, 784f).withIndex()) mix(out, pluck(.7f, f), i * .13f, .6f)
            mix(out, pluck(.9f, 1046f), .92f, .5f)
        }
        Tone.NUDGE -> FloatArray((RATE * .22f).toInt()).also { out ->
            mix(out, wood(.1f, 260f, 38f), 0f, .8f)
            mix(out, wood(.1f, 215f, 38f), .09f, .7f)
        }
    }

    /** A dry knock on wood: a low tone and a crack that die away at once. */
    private fun wood(seconds: Float, pitch: Float, fade: Float): FloatArray {
        val r = Random(pitch.toInt())
        return FloatArray((RATE * seconds).toInt()) { i ->
            val t = i / RATE.toFloat()
            val body = sin(2 * PI.toFloat() * pitch * t) + .5f * sin(2 * PI.toFloat() * pitch * 2.42f * t)
            (body * exp(-t * fade) + (r.nextFloat() * 2 - 1) * exp(-t * fade * 7) * .8f) * .5f
        }
    }

    /** A plucked string: a burst of noise that goes round and round and softens each time. */
    private fun pluck(seconds: Float, pitch: Float): FloatArray {
        val r = Random(pitch.toInt())
        val loop = FloatArray((RATE / pitch).toInt().coerceAtLeast(2)) { r.nextFloat() * 2 - 1 }
        var at = 0
        val total = (RATE * seconds).toInt()
        return FloatArray(total) { i ->
            val next = (at + 1) % loop.size
            val v = loop[at]
            loop[at] = (loop[at] + loop[next]) * .4975f
            at = next
            v * (1f - i.toFloat() / total).pow(.7f) * .7f
        }
    }

    private fun mix(out: FloatArray, add: FloatArray, at: Float, loud: Float) {
        val start = (at * RATE).toInt()
        for (i in add.indices) if (start + i < out.size) out[start + i] += add[i] * loud
    }
}

private fun wav(samples: FloatArray): ByteArray {
    val peak = samples.maxOf { kotlin.math.abs(it) }.coerceAtLeast(.01f)
    val bytes = ByteBuffer.allocate(44 + samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
    bytes.put("RIFF".toByteArray()).putInt(36 + samples.size * 2).put("WAVEfmt ".toByteArray())
    bytes.putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
    bytes.put("data".toByteArray()).putInt(samples.size * 2)
    for (s in samples) bytes.putShort((s / peak * .8f * Short.MAX_VALUE).toInt().toShort())
    return bytes.array()
}
