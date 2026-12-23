package com.inkfernstudio.shiftcalendar.alarm

import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** The six alarm sounds, made here from sine waves. From gentle to loud. */
class Tone(private val which: Int) {
    private var track: AudioTrack? = null

    fun play(loop: Boolean) {
        val samples = make(which)
        track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(RingService.ALARM_SOUND)
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build().apply {
                    write(samples, 0, samples.size)
                    if (loop) { setLoopPoints(0, samples.size, -1); setVolume(0.12f) }
                    play()
                }
        }.getOrNull()
    }

    fun volume(value: Float) { track?.setVolume(value) }

    fun stop() {
        runCatching { track?.stop() }
        track?.release()
        track = null
    }

    private data class Hit(val at: Double, val note: Double, val length: Double, val loud: Double = 1.0)

    companion object {
        private const val RATE = 22_050
        const val COUNT = 6

        private fun make(which: Int): ShortArray {
            val (seconds, bright, hits) = when (which) {
                // Dawn: slow bells that climb.
                0 -> Triple(4.8, 0.25, listOf(0.0 to 392.0, 0.8 to 493.88, 1.6 to 587.33, 2.4 to 783.99).map { Hit(it.first, it.second, 2.2, 0.8) })
                // Harbour: two warm tones, back and forth.
                1 -> Triple(4.0, 0.35, listOf(Hit(0.0, 329.63, 1.6), Hit(1.0, 440.0, 1.6), Hit(2.0, 329.63, 1.6), Hit(3.0, 493.88, 1.0)))
                // Songbird: quick high notes.
                2 -> Triple(3.0, 0.15, listOf(0.0 to 1318.5, 0.14 to 1567.98, 0.28 to 1760.0, 0.9 to 1318.5, 1.04 to 1760.0, 1.7 to 1567.98).map { Hit(it.first, it.second, 0.35) })
                // Marimba: a short tune.
                3 -> Triple(2.4, 0.5, listOf(0.0 to 523.25, 0.3 to 659.25, 0.6 to 783.99, 0.9 to 659.25, 1.2 to 880.0, 1.5 to 783.99).map { Hit(it.first, it.second, 0.5) })
                // Classic: four beeps and a pause.
                4 -> Triple(1.6, 0.8, (0..3).map { Hit(it * 0.2, 1046.5, 0.13) })
                // Siren shift: hard to sleep through.
                else -> Triple(1.2, 1.0, (0..5).map { Hit(it * 0.2, if (it % 2 == 0) 1396.9 else 1046.5, 0.19) })
            }
            val out = DoubleArray((seconds * RATE).toInt())
            for (hit in hits) {
                val from = (hit.at * RATE).toInt()
                val count = min((hit.length * RATE).toInt(), out.size - from)
                for (i in 0 until count) {
                    val t = i / RATE.toDouble()
                    val attack = min(1.0, t / 0.008)
                    val release = min(1.0, (count - i) / (0.03 * RATE))
                    val fade = if (which >= 4) 1.0 else exp(-3.2 * t / hit.length)
                    val w = 2 * PI * hit.note * t
                    val wave = sin(w) + bright * (0.5 * sin(2 * w) + 0.3 * sin(3 * w) + 0.12 * sin(5 * w))
                    out[from + i] += wave * attack * release * fade * hit.loud
                }
            }
            val peak = out.maxOf { kotlin.math.abs(it) }.coerceAtLeast(0.001)
            return ShortArray(out.size) { (out[it] / peak * 0.92 * Short.MAX_VALUE).toInt().toShort() }
        }
    }
}
