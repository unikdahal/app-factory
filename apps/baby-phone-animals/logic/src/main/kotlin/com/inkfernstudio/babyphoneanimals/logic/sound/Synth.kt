package com.inkfernstudio.babyphoneanimals.logic.sound

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

const val RATE = 32_000

/** A value that changes over time: (second, value) pairs with straight lines between them. */
class Track(private vararg val points: Pair<Double, Double>) {
    fun at(t: Double): Double {
        if (t <= points.first().first) return points.first().second
        for (i in 1 until points.size) {
            val (t1, v1) = points[i]
            if (t <= t1) {
                val (t0, v0) = points[i - 1]
                return if (t1 == t0) v1 else v0 + (v1 - v0) * (t - t0) / (t1 - t0)
            }
        }
        return points.last().second
    }
}

fun track(vararg points: Pair<Double, Double>) = Track(*points)
fun flat(value: Double) = Track(0.0 to value)

/** One resonance of a throat: where it rings, how widely, how loudly. */
class Formant(val hz: Track, val width: Double, val gain: Double)

/**
 * One sound from one throat: a buzz and some breath, shaped by a few resonances.
 * [rough] is how uneven the buzz is, [flutter] and [flutterDepth] make it bleat, [pure] mixes in a plain whistle.
 */
class Call(
    val seconds: Double,
    val pitch: Track,
    val loud: Track,
    val throat: List<Formant>,
    val breath: Double = 0.03,
    val rough: Double = 0.01,
    val flutter: Double = 0.0,
    val flutterDepth: Double = 0.0,
    val pure: Double = 0.0,
    val bright: Double = 0.5,
)

object Synth {
    fun sing(call: Call, seed: Int): FloatArray {
        val n = (call.seconds * RATE).toInt()
        val out = FloatArray(n)
        val random = Random(seed)
        var phase = 0.0
        var wander = 0.0
        val y1 = DoubleArray(call.throat.size)
        val y2 = DoubleArray(call.throat.size)
        val a = DoubleArray(call.throat.size)
        val b = DoubleArray(call.throat.size)
        val g = DoubleArray(call.throat.size)
        var last = 0.0
        var tilt = 0.0
        for (i in 0 until n) {
            val t = i / RATE.toDouble()
            if (i % 24 == 0) {
                call.throat.forEachIndexed { k, f ->
                    val r = exp(-PI * f.width / RATE)
                    val w = 2 * PI * f.hz.at(t) / RATE
                    a[k] = 2 * r * cos(w)
                    b[k] = -r * r
                    g[k] = (1 - r) * sqrt(1 - 2 * r * cos(2 * w) + r * r) * f.gain
                }
                wander += (random.nextDouble() * 2 - 1) * call.rough - wander * 0.12
            }
            val beat = if (call.flutter > 0) sin(2 * PI * call.flutter * t) else 0.0
            val hz = call.pitch.at(t) * (1 + wander + beat * call.flutterDepth * 0.055)
            phase += hz / RATE
            if (phase >= 1) phase -= 1
            // A soft glottal pulse: opens slowly, closes fast.
            val open = 0.62
            val pulse = if (phase < open) {
                val p = phase / open
                p * p * (3 - 2 * p) * (1 - p) * 4.2
            } else {
                0.0
            }
            val noise = random.nextDouble() * 2 - 1
            val source = (pulse - last) * (1.6 + call.bright * 3) + pulse * 0.32 + noise * call.breath
            last = pulse
            var sum = 0.0
            for (k in a.indices) {
                val y = g[k] * source + a[k] * y1[k] + b[k] * y2[k]
                y2[k] = y1[k]
                y1[k] = y
                sum += y
            }
            if (call.pure > 0) sum = sum * (1 - call.pure) + (sin(2 * PI * phase) + 0.16 * sin(4 * PI * phase)) * 0.12 * call.pure
            tilt += (sum - tilt) * (0.45 + call.bright * 0.5)
            out[i] = (tilt * call.loud.at(t) * (1 - call.flutterDepth * 0.5 * (1 - beat))).toFloat()
        }
        return out
    }

    /** Sounds one after another, each with the silence that follows it. */
    fun chain(vararg parts: Pair<FloatArray, Double>): FloatArray {
        val out = FloatArray(parts.sumOf { it.first.size + (it.second * RATE).toInt() })
        var at = 0
        for ((part, gap) in parts) {
            part.copyInto(out, at)
            at += part.size + (gap * RATE).toInt()
        }
        return out
    }

    /** Bars, bells and drops: partials that fade at their own speed. Each is (ratio, loudness, fade per second). */
    fun strike(hz: Double, seconds: Double, vararg partials: Triple<Double, Double, Double>, thud: Double = 0.0, seed: Int = 1): FloatArray {
        val random = Random(seed)
        var low = 0.0
        return FloatArray((seconds * RATE).toInt()) { i ->
            val t = i / RATE.toDouble()
            var v = 0.0
            for ((ratio, loud, fade) in partials) if (hz * ratio < RATE * 0.45) v += sin(2 * PI * hz * ratio * t) * loud * exp(-fade * t)
            low += ((random.nextDouble() * 2 - 1) - low) * 0.16
            v += low * thud * exp(-90 * t)
            (v * min(1.0, t * 900)).toFloat()
        }
    }

    /** Soft noise between two pitches, for munching, rustling and snoring. */
    fun hush(seconds: Double, centre: Track, width: Double, loud: Track, seed: Int): FloatArray =
        sing(Call(seconds, flat(1.0), loud, listOf(Formant(centre, width, 1.0)), breath = 1.0, rough = 0.0, bright = 0.2), seed)

    fun slide(from: Double, to: Double, seconds: Double, fade: Double): FloatArray {
        var phase = 0.0
        return FloatArray((seconds * RATE).toInt()) { i ->
            val t = i / (seconds * RATE)
            phase += from * (to / from).pow(t) / RATE
            (sin(2 * PI * phase) * exp(-fade * t) * min(1.0, i / 60.0)).toFloat()
        }
    }

    fun mix(vararg parts: Pair<FloatArray, Double>): FloatArray {
        val out = FloatArray(parts.maxOf { it.first.size + (it.second * RATE).toInt() })
        for ((part, start) in parts) {
            val at = (start * RATE).toInt()
            for (i in part.indices) out[at + i] += part[i]
        }
        return out
    }

    /** Takes away what a phone's small speaker can't play, so that a deep voice is heard and not only felt. */
    fun forSpeaker(sound: FloatArray, below: Double = 210.0): FloatArray {
        var out = sound
        repeat(2) {
            val keep = 1 / (1 + 2 * PI * below / RATE)
            var x = 0.0
            var y = 0.0
            out = FloatArray(out.size) { i ->
                y = keep * (y + out[i] - x)
                x = out[i].toDouble()
                y.toFloat()
            }
        }
        return out
    }

    /** Evens out the loudness, rounds off peaks and closes both ends, so nothing clicks and nothing startles. */
    fun finish(sound: FloatArray, loud: Double = 0.17, peak: Double = 0.8): ShortArray {
        // Loudness of the loudest tenth of a second, which is what an ear notices.
        val window = RATE / 10
        var best = 1e-9
        var i = 0
        while (i < sound.size) {
            var sum = 0.0
            val end = min(sound.size, i + window)
            for (k in i until end) sum += sound[k].toDouble() * sound[k]
            best = max(best, sum / window)
            i += window / 2
        }
        val gain = loud / sqrt(best)
        val edge = RATE / 125
        return ShortArray(sound.size) { k ->
            val ends = min(1.0, min(k, sound.size - 1 - k) / edge.toDouble())
            (tanh(sound[k] * gain / peak) * peak * ends * 32767).toInt().toShort()
        }
    }

    /** How open a mouth is while this plays, from 0 to 1, [perSecond] values a second. */
    fun envelope(sound: ShortArray, perSecond: Int = 30): FloatArray {
        val step = RATE / perSecond
        val raw = FloatArray((sound.size + step - 1) / step) { f ->
            var sum = 0.0
            val end = min(sound.size, (f + 1) * step)
            for (k in f * step until end) sum += abs(sound[k].toInt())
            (sum / step).toFloat()
        }
        val top = max(raw.maxOrNull() ?: 0f, 1f)
        return FloatArray(raw.size) { sqrt(raw[it] / top) }
    }

    /** A standard mono WAV file. */
    fun wav(sound: ShortArray): ByteArray {
        val bytes = sound.size * 2
        val out = java.nio.ByteBuffer.allocate(44 + bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray()).putInt(36 + bytes).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
        out.putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16).put("data".toByteArray()).putInt(bytes)
        sound.forEach { out.putShort(it) }
        return out.array()
    }
}
