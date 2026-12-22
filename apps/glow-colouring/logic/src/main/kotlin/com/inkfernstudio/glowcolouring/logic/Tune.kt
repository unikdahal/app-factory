package com.inkfernstudio.glowcolouring.logic

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** When a mark starts in the replay, how long it takes, and the note it plays. */
data class Beat(val mark: Mark, val start: Int, val length: Int, val note: Int)

object Tune {
    private val five = intArrayOf(0, 2, 4, 7, 9)

    /** Five notes to an octave. Any two of them sound well together. */
    fun scale(step: Int): Int = five[step.mod(5)] + 12 * step.floorDiv(5)

    const val LONGEST = 14_000

    /**
     * The whole picture as a tune, in the order it was made. A short picture takes its time, a long one speeds up,
     * and none takes longer than [LONGEST].
     */
    fun of(picture: Picture): List<Beat> {
        val marks = picture.visible
        if (marks.isEmpty()) return emptyList()
        val wanted = marks.map { if (it.act == Act.FILL) 380f else (260 + it.length * .9f).coerceAtMost(1800f) }
        val squeeze = min(1f, LONGEST / wanted.sum())
        var at = 0f
        return marks.mapIndexed { i, mark ->
            val length = wanted[i] * squeeze
            Beat(mark, at.toInt(), length.toInt().coerceAtLeast(1), Light.entries[mark.light.coerceIn(0, 15)].note).also { at += length }
        }
    }

    fun length(beats: List<Beat>): Int = beats.lastOrNull()?.let { it.start + it.length } ?: 0
}

/** Sounds made from sine waves: soft, short and never louder than the phone's own. */
object Voice {
    const val RATE = 22_050

    enum class Kind {
        /** A thumb piano, for a fill. */
        PLUCK,

        /** A small glass bell, for stars and finished pictures. */
        BELL,

        /** Barely there, while a line is drawn. */
        HUSH,
    }

    fun hertz(note: Int): Double = 261.63 * 2.0.pow(note / 12.0)

    fun render(note: Int, kind: Kind): ShortArray {
        val seconds = when (kind) {
            Kind.PLUCK -> .9
            Kind.BELL -> 1.5
            Kind.HUSH -> .32
        }
        val count = (seconds * RATE).toInt()
        val f = hertz(note)
        val loud = when (kind) {
            Kind.PLUCK -> .34
            Kind.BELL -> .22
            Kind.HUSH -> .09
        }
        return ShortArray(count) { i ->
            val t = i / RATE.toDouble()
            val w = 2 * PI * f * t
            val tone = when (kind) {
                Kind.PLUCK -> sin(w) * exp(-t * 5) + .32 * sin(w * 2) * exp(-t * 9) + .12 * sin(w * 5.4) * exp(-t * 26)
                Kind.BELL -> sin(w) * exp(-t * 3) + .4 * sin(w * 2.76) * exp(-t * 5) + .18 * sin(w * 5.4) * exp(-t * 9)
                Kind.HUSH -> sin(w) * exp(-t * 12)
            }
            // A few milliseconds in and out, so that nothing clicks.
            val rise = min(1.0, t / .006)
            val fall = min(1.0, (count - 1 - i) / (RATE * .03))
            (tone * loud * rise * fall * Short.MAX_VALUE).toInt().coerceIn(-32_768, 32_767).toShort()
        }
    }
}
