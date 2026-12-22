package com.inkfernstudio.twoplayerpack

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** Every sound is a few soft bell tones: pitch in hertz, start in milliseconds, loudness. */
enum class Note(internal val tones: List<Triple<Float, Int, Float>>, internal val decay: Float, internal val firm: Boolean = false) {
    TAP(listOf(Triple(520f, 0, 0.25f)), 38f),
    EMBER(listOf(Triple(392f, 0, 0.6f), Triple(784f, 0, 0.18f)), 14f),
    INDIGO(listOf(Triple(330f, 0, 0.6f), Triple(660f, 0, 0.18f)), 14f),
    BOX(listOf(Triple(523f, 0, 0.5f), Triple(784f, 70, 0.5f)), 11f),
    BAT(listOf(Triple(294f, 0, 0.6f), Triple(588f, 0, 0.15f)), 26f),
    WALL(listOf(Triple(196f, 0, 0.4f)), 32f),
    PIN(listOf(Triple(880f, 0, 0.35f)), 22f),
    POINT(listOf(Triple(440f, 0, 0.5f), Triple(330f, 110, 0.5f)), 9f, true),
    WIN(listOf(Triple(392f, 0, 0.45f), Triple(494f, 110, 0.45f), Triple(587f, 220, 0.45f), Triple(784f, 340, 0.55f)), 5f, true),
    DRAW(listOf(Triple(392f, 0, 0.45f), Triple(440f, 160, 0.45f)), 6f, true),
    LOSE(listOf(Triple(330f, 0, 0.4f), Triple(277f, 170, 0.4f)), 6f, true),
}

/** Sound and touch. The tones are worked out here, so there is no audio file. They mix with whatever is playing. */
class Feel(private val view: View) {
    var sound = true
    var touch = true
    private val worker = Executors.newSingleThreadExecutor()
    private val tracks = HashMap<Note, AudioTrack>()

    fun play(note: Note) {
        if (touch) view.performHapticFeedback(if (note.firm) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY)
        if (!sound) return
        if (worker.isShutdown) return
        worker.execute {
            try {
                val track = tracks.getOrPut(note) { build(note) }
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

    private fun build(note: Note): AudioTrack {
        val samples = render(note)
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
            )
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
            .also { it.write(samples, 0, samples.size) }
    }

    private fun render(note: Note): ShortArray {
        val tail = 5f / note.decay
        val seconds = note.tones.maxOf { it.second } / 1000f + tail
        val out = FloatArray((seconds * RATE).toInt())
        for ((pitch, start, loud) in note.tones) {
            val from = start * RATE / 1000
            for (i in from until out.size) {
                val t = (i - from).toFloat() / RATE
                val attack = min(1f, t / 0.004f)
                out[i] += sin(2 * PI.toFloat() * pitch * t) * exp(-note.decay * t) * loud * attack
            }
        }
        return ShortArray(out.size) { (out[it].coerceIn(-1f, 1f) * 0.6f * Short.MAX_VALUE).toInt().toShort() }
    }

    private companion object {
        const val RATE = 22_050
    }
}
