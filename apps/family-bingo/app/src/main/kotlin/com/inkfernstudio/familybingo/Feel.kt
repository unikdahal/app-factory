package com.inkfernstudio.familybingo

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** One pluck or knock: pitch, when it starts, how loud, how fast it dies away, and how much of it is breath and paper. */
internal class Pluck(val pitch: Float, val at: Float, val loud: Float, val decay: Float, val rough: Float = 0f)

/** Things on a kitchen table: a thumb on paper, buttons in a bag, a finger piano for the good news. */
enum class Sound(internal val plucks: List<Pluck>, internal val firm: Boolean = false) {
    TAP(listOf(Pluck(310f, 0f, .22f, 70f, .3f))),
    DAB(listOf(Pluck(96f, 0f, .8f, 34f, .25f), Pluck(180f, .004f, .25f, 60f, .8f)), true),
    BUTTON(listOf(Pluck(940f, 0f, .16f, 60f, .15f), Pluck(1180f, .05f, .14f, 70f, .15f), Pluck(620f, .12f, .4f, 38f, .1f))),
    PAPER(listOf(Pluck(1500f, 0f, .16f, 16f, 1f), Pluck(900f, .07f, .12f, 22f, 1f))),
    OTHERS(listOf(Pluck(392f, 0f, .4f, 8f), Pluck(330f, .13f, .35f, 8f))),
    NOT_YET(listOf(Pluck(220f, 0f, .4f, 16f), Pluck(196f, .11f, .35f, 14f))),
    PRIZE(listOf(Pluck(523f, 0f, .4f, 6f), Pluck(659f, .09f, .4f, 6f), Pluck(784f, .18f, .42f, 5f), Pluck(1047f, .3f, .42f, 4f)), true),
    HOUSE(
        listOf(
            Pluck(392f, 0f, .36f, 5f), Pluck(523f, .11f, .36f, 5f), Pluck(659f, .22f, .36f, 5f), Pluck(784f, .33f, .4f, 4f),
            Pluck(659f, .5f, .3f, 5f), Pluck(784f, .61f, .34f, 4f), Pluck(1047f, .74f, .46f, 2.6f), Pluck(523f, .74f, .3f, 2.6f),
        ),
        true,
    ),
    THREAD(listOf(Pluck(1320f, 0f, .1f, 40f, .5f))),
}

val LocalFeel = staticCompositionLocalOf<Feel> { error("No feel") }

/** Sound and touch. Every sound is worked out here, so there is no audio file in the app. */
class Feel(private val view: View) {
    var sound = true
    var touch = true

    /** True while the person's own music is on and they haven't asked us to play over it. */
    var hush = false

    private val worker = Executors.newSingleThreadExecutor()
    private val tracks = HashMap<Sound, AudioTrack>()

    fun play(sound: Sound) {
        if (touch) view.performHapticFeedback(if (sound.firm) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY)
        if (!this.sound || hush || worker.isShutdown) return
        worker.execute {
            try {
                val track = tracks.getOrPut(sound) { build(sound) }
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
                track.reloadStaticData()
                track.play()
            } catch (e: IllegalStateException) {
                Log.d("Feel", "No sound: ${e.message}")
            } catch (e: UnsupportedOperationException) {
                Log.d("Feel", "No sound: ${e.message}")
            }
        }
    }

    fun close() {
        if (worker.isShutdown) return
        worker.execute { tracks.values.forEach { it.release() } }
        worker.shutdown()
    }

    private fun build(sound: Sound): AudioTrack {
        val samples = render(sound)
        val how = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        val format = AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
        return AudioTrack.Builder().setAudioAttributes(how).setAudioFormat(format).setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2).build().also { it.write(samples, 0, samples.size) }
    }

    private fun render(sound: Sound): ShortArray {
        val seconds = sound.plucks.maxOf { it.at + 5f / it.decay }
        val out = FloatArray((seconds * RATE).toInt() + 1)
        val random = Random(sound.ordinal)
        for (pluck in sound.plucks) {
            val from = (pluck.at * RATE).toInt()
            var soft = 0f
            for (i in from until out.size) {
                val t = (i - from).toFloat() / RATE
                val wave = 2 * PI.toFloat() * pluck.pitch * t
                // A finger piano: the tone, and a high overtone that is gone at once.
                val tone = sin(wave) + .28f * sin(wave * 2.98f) * exp(-t * pluck.decay * 3)
                soft += (random.nextFloat() * 2 - 1 - soft) * .45f
                out[i] += (tone * (1 - pluck.rough) + soft * pluck.rough) * pluck.loud * exp(-pluck.decay * t) * min(1f, t / .003f)
            }
        }
        return ShortArray(out.size) { (out[it].coerceIn(-1f, 1f) * .6f * Short.MAX_VALUE).toInt().toShort() }
    }

    private companion object {
        const val RATE = 22_050
    }
}
