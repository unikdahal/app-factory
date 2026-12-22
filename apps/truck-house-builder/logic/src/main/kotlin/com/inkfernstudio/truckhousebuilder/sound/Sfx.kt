package com.inkfernstudio.truckhousebuilder.sound

import com.inkfernstudio.truckhousebuilder.logic.Truck
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class Sfx { TAP, PICK, SNAP, BACK, RUSTLE, TAPE, TADA, DIG, GRAVEL, POUR, LIFT, SPRAY, HOOK, ROLL, KNOCK, SPLASH, SQUEAK, SHOWER, SPARKLE, STRING, SWITCH, SHUTTER, FIND, HOP, LIDS, HELLO }

/** All sound is worked out here. There are no recordings. 16 bit, one channel. */
object Synth {
    const val RATE = 22_050

    private class Tape(seconds: Float) {
        val out = FloatArray((seconds * RATE).toInt())

        /** A plucked or struck tone with a few overtones. */
        fun note(at: Float, hz: Float, loud: Float, decay: Float, slide: Float = 1f, warm: Float = 0.3f) {
            var phase = 0f
            for (i in (at * RATE).toInt() until out.size) {
                val t = (i - at * RATE) / RATE
                val e = exp(-decay * t)
                if (e < 0.002f) break
                phase += hz * slide.pow(t * 8) / RATE
                val p = phase * 2 * PI.toFloat()
                out[i] += (sin(p) + warm * sin(2 * p) * exp(-decay * t) + warm * 0.4f * sin(3 * p) * e * e) * e * loud * min(1f, t / 0.004f)
            }
        }

        /** Paper, gravel and water are all noise, only softer or sharper. [soft] near 1 is dull. */
        fun hiss(at: Float, long: Float, loud: Float, soft: Float, seed: Int, crackle: Float = 0f, swell: Boolean = false) {
            val r = Random(seed)
            var low = 0f
            var high = 0f
            for (i in 0 until (long * RATE).toInt()) {
                val k = (at * RATE).toInt() + i
                if (k >= out.size) break
                val t = i / (long * RATE)
                var n = r.nextFloat() * 2 - 1
                if (crackle > 0 && r.nextFloat() < crackle) n = 0f
                low += (n - low) * (1 - soft)
                high += (low - high) * 0.04f
                val e = if (swell) sin(PI.toFloat() * t) else min(1f, i / 60f) * (1 - t) * (1 - t)
                out[k] += (low - high) * loud * e * (1 + soft * 2)
            }
        }

        fun thock(at: Float, hz: Float, loud: Float) {
            note(at, hz, loud, 34f, 0.86f, 0.5f)
            hiss(at, 0.035f, loud * 0.5f, 0.6f, hz.toInt())
        }

        fun done(level: Float = 0.8f) = ShortArray(out.size) { (tanh(out[it] * 1.1f) * level * 30000 * min(1f, (out.size - 1 - it) / (RATE * 0.06f))).toInt().toShort() }
    }

    fun make(s: Sfx): ShortArray = when (s) {
        Sfx.TAP -> Tape(0.16f).apply { thock(0f, 310f, 0.55f) }
        Sfx.PICK -> Tape(0.2f).apply { hiss(0f, 0.13f, 0.4f, 0.45f, 3); note(0.01f, 420f, 0.2f, 24f, 1.25f) }
        Sfx.SNAP -> Tape(0.5f).apply { thock(0f, 190f, 0.9f); hiss(0f, 0.05f, 0.5f, 0.3f, 5); note(0.07f, 659f, 0.3f, 11f); note(0.07f, 988f, 0.16f, 12f) }
        Sfx.BACK -> Tape(0.3f).apply { note(0f, 360f, 0.25f, 14f, 0.8f); hiss(0f, 0.2f, 0.2f, 0.6f, 8, swell = true) }
        Sfx.RUSTLE -> Tape(0.4f).apply { hiss(0f, 0.36f, 0.6f, 0.3f, 11, 0.55f, true) }
        Sfx.TAPE -> Tape(0.4f).apply { hiss(0f, 0.32f, 0.5f, 0.12f, 13, 0.3f, true) }
        Sfx.TADA -> Tape(1.7f).apply { listOf(523f, 659f, 784f, 1047f).forEachIndexed { i, hz -> note(i * 0.11f, hz, 0.4f, 4.4f); note(i * 0.11f, hz / 2, 0.2f, 5f) }; for (i in 0..5) note(0.5f + i * 0.07f, 1319f * (1 + i % 3 * 0.25f), 0.09f, 9f); hiss(0.4f, 0.5f, 0.12f, 0.1f, 17, 0.8f) }
        Sfx.DIG -> Tape(0.7f).apply { hiss(0f, 0.55f, 1f, 0.75f, 19, 0.35f, true); thock(0.42f, 110f, 0.7f) }
        Sfx.GRAVEL -> Tape(1.1f).apply { hiss(0f, 1f, 1f, 0.55f, 23, 0.82f, true); for (i in 0..14) thock(0.1f + i * 0.055f, 170f + i * 31 % 140, 0.16f) }
        Sfx.POUR -> Tape(1.1f).apply { hiss(0f, 1.05f, 0.7f, 0.86f, 29, 0f, true); for (i in 0..9) note(0.06f + i * 0.1f, 190f + (i * 67) % 130, 0.16f, 20f, 1.4f) }
        Sfx.LIFT -> Tape(1f).apply { for (i in 0..11) { thock(i * 0.075f, 430f + i * 14, 0.17f) }; note(0f, 130f, 0.2f, 2.6f, 1.06f, 0.7f) }
        Sfx.SPRAY -> Tape(1.2f).apply { hiss(0f, 1.15f, 0.8f, 0.25f, 31, 0f, true) }
        Sfx.HOOK -> Tape(0.6f).apply { note(0f, 1180f, 0.3f, 15f, 1f, 0.6f); note(0.09f, 880f, 0.3f, 13f, 1f, 0.6f); thock(0.09f, 240f, 0.5f) }
        Sfx.ROLL -> Tape(1.2f).apply { note(0f, 74f, 0.6f, 1.6f, 1f, 0.9f); for (i in 0..13) thock(i * 0.08f, 120f, 0.24f) }
        Sfx.KNOCK -> Tape(0.7f).apply { thock(0f, 230f, 0.8f); thock(0.16f, 250f, 0.8f); note(0.36f, 784f, 0.3f, 7f); note(0.46f, 1047f, 0.3f, 7f) }
        Sfx.SPLASH -> Tape(0.8f).apply { hiss(0f, 0.6f, 1f, 0.5f, 37); for (i in 0..5) note(0.08f + i * 0.07f, 300f + i * 90, 0.16f, 18f, 1.7f) }
        Sfx.SQUEAK -> Tape(0.24f).apply { note(0f, 700f, 0.18f, 14f, 1.5f); hiss(0f, 0.2f, 0.3f, 0.2f, 41, 0f, true) }
        Sfx.SHOWER -> Tape(2f).apply { hiss(0f, 1.95f, 0.7f, 0.2f, 43, 0.2f, true) }
        Sfx.SPARKLE -> Tape(0.9f).apply { for (i in 0..5) note(i * 0.06f, 1047f * 2f.pow((i * 5 % 12) / 12f), 0.17f, 8f) }
        Sfx.STRING -> Tape(0.7f).apply { hiss(0f, 0.12f, 0.3f, 0.4f, 47); note(0.1f, 392f, 0.36f, 7f, 0.97f); note(0.22f, 294f, 0.36f, 6f, 0.97f) }
        Sfx.SWITCH -> Tape(0.4f).apply { thock(0f, 520f, 0.4f); note(0.03f, 880f, 0.22f, 9f) }
        Sfx.SHUTTER -> Tape(0.4f).apply { hiss(0f, 0.05f, 0.8f, 0.2f, 53); hiss(0.1f, 0.07f, 0.8f, 0.3f, 59); thock(0.1f, 320f, 0.4f) }
        Sfx.FIND -> Tape(1f).apply { for ((i, hz) in listOf(784f, 988f, 1175f, 1568f).withIndex()) note(i * 0.075f, hz, 0.28f, 6.5f) }
        Sfx.HOP -> Tape(0.4f).apply { note(0f, 230f, 0.45f, 9f, 1.75f, 0.5f) }
        Sfx.LIDS -> Tape(0.5f).apply { hiss(0f, 0.3f, 0.6f, 0.6f, 61, 0.2f, true); thock(0.27f, 125f, 0.7f) }
        Sfx.HELLO -> Tape(0.6f).apply { note(0f, 520f, 0.3f, 9f, 1.25f, 0.6f); note(0.18f, 660f, 0.3f, 8f, 1.12f, 0.6f) }
    }.done()

    /** Every truck has its own horn. */
    fun horn(t: Truck): ShortArray {
        val chord = when (t) {
            Truck.DIGGER -> listOf(233f to 0f, 294f to 0f)
            Truck.TIPPER -> listOf(147f to 0f, 185f to 0f)
            Truck.MIXER -> listOf(262f to 0f, 330f to 0.2f)
            Truck.CRANE -> listOf(196f to 0f, 247f to 0f, 294f to 0f)
            Truck.FIRE -> listOf(440f to 0f, 587f to 0.28f, 440f to 0.56f, 587f to 0.84f)
            Truck.TOW -> listOf(330f to 0f, 330f to 0.18f)
            Truck.ROLLER -> listOf(98f to 0f, 123f to 0f)
            Truck.VAN -> listOf(523f to 0f, 659f to 0.14f, 784f to 0.28f, 659f to 0.42f)
        }
        val together = chord.all { it.second == 0f }
        val hold = if (together) 0.5f else if (t == Truck.FIRE) 0.27f else 0.15f
        val out = FloatArray(((chord.last().second + hold + 0.12f) * RATE).toInt())
        for ((hz, start) in chord) {
            var phase = 0f
            for (i in 0 until ((hold + 0.1f) * RATE).toInt()) {
                val k = (start * RATE).toInt() + i
                if (k >= out.size) break
                val s = i / RATE.toFloat()
                phase = (phase + hz / RATE) % 1f
                val e = min(1f, s / 0.015f) * if (s > hold) (1 - (s - hold) / 0.1f).coerceAtLeast(0f) else 1f
                var v = 0f
                for (n in 1..5) v += sin(2 * PI.toFloat() * phase * n) / n
                out[k] += v * e * 0.24f
            }
        }
        return ShortArray(out.size) { (tanh(out[it]) * 21000).toInt().toShort() }
    }

    /** One second of motor that joins up with itself. Played faster and slower with the speed. */
    fun motor(): ShortArray {
        val out = FloatArray(RATE)
        val r = Random(5)
        val bump = FloatArray(28) { 0.8f + r.nextFloat() * 0.4f }
        for (i in out.indices) {
            val t = i / RATE.toFloat()
            val beat = t * 28
            val k = floor(beat).toInt() % 28
            val f = beat - floor(beat)
            out[i] = (sin(2 * PI.toFloat() * 56 * t) * 0.5f + sin(2 * PI.toFloat() * 112 * t) * 0.24f) * 0.7f + exp(-f * 7) * sin(2 * PI.toFloat() * f * 2) * 0.5f * bump[k]
        }
        return ShortArray(RATE) { (tanh(out[it]) * 15000).toInt().toShort() }
    }

    /** A slow tune on a paper music box. It joins up with itself. */
    fun music(): ShortArray {
        val beat = 0.46f
        val bars = listOf(
            intArrayOf(0, 4, 7, 12), intArrayOf(9, 12, 16, 12), intArrayOf(5, 9, 12, 17), intArrayOf(7, 11, 14, 19),
            intArrayOf(0, 7, 12, 16), intArrayOf(9, 16, 21, 16), intArrayOf(5, 12, 9, 14), intArrayOf(7, 14, 11, 7),
        )
        val tune = listOf(16, -1, 19, 16, 12, -1, 14, 16, 17, -1, 21, 17, 14, -1, -1, 11, 12, 16, 19, -1, 21, 19, 16, -1, 14, -1, 17, 14, 12, -1, -1, -1)
        val long = (bars.size * 4 * beat * RATE).toInt()
        val out = FloatArray(long)
        fun ring(at: Float, semi: Int, loud: Float, decay: Float) {
            val hz = 261.63f * 2f.pow(semi / 12f)
            for (i in 0 until (RATE * 2.2f).toInt()) {
                val t = i / RATE.toFloat()
                val v = (sin(2 * PI.toFloat() * hz * t) + 0.22f * sin(2 * PI.toFloat() * hz * 3.01f * t) * exp(-t * 14)) * exp(-decay * t) * min(1f, t / 0.006f) * min(1f, (2.2f - t) * 5)
                // Notes at the end ring on into the beginning.
                out[((at * RATE).toInt() + i) % long] += v * loud
            }
        }
        for ((b, bar) in bars.withIndex()) {
            for ((i, n) in bar.withIndex()) ring((b * 4 + i) * beat, n - 12, 0.12f, 2.4f)
            ring(b * 4 * beat, bar[0] - 24, 0.2f, 1.4f)
        }
        for ((i, n) in tune.withIndex()) if (n >= 0) ring(i * beat, n, 0.15f, 2.8f)
        return ShortArray(long) { (tanh(out[it]) * 17000).toInt().toShort() }
    }
}
