package com.inkfernstudio.balloonbubblepop.logic

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** One written letter: lines to follow with a round brush. Capitals stand from 1 to 11, small letters start at 5. */
class Glyph(val width: Float, val lines: List<FloatArray>)

/**
 * The app's own handwriting, in the plain letter shapes that children learn at school.
 * M moves, L draws a line, C a curve, O a round of centre and radii.
 */
object Brush {
    private const val P = "M0,11 L0,1 L3.5,1 C7.8,1 7.8,6.6 3.5,6.6 L0,6.6"
    private const val ROUND = "O2.8,8,2.8,3"
    private val table: Map<Char, Pair<Float, String>> = mapOf(
        'A' to (8f to "M0,11 L4,1 L8,11 M1.5,7.4 L6.5,7.4"),
        'B' to (6.8f to "M0,1 L0,11 M0,1 L3.4,1 C7,1 7,5.7 3.4,5.7 L0,5.7 M3.4,5.7 C8,5.7 8,11 3.4,11 L0,11"),
        'C' to (7.8f to "M7.8,3 C6.3,.2 0,0 0,6 C0,12 6.3,11.8 7.8,9"),
        'D' to (7.7f to "M0,1 L0,11 M0,1 L2.4,1 C9.5,1 9.5,11 2.4,11 L0,11"),
        'E' to (6f to "M6,1 L0,1 L0,11 L6,11 M0,5.9 L5,5.9"),
        'F' to (6f to "M6,1 L0,1 L0,11 M0,5.9 L5,5.9"),
        'G' to (8f to "M7.8,3 C6.3,.2 0,0 0,6 C0,12.2 8,12.4 8,6.8 L5,6.8"),
        'H' to (7f to "M0,1 L0,11 M7,1 L7,11 M0,6 L7,6"),
        'I' to (4.4f to "M0,1 L4.4,1 M2.2,1 L2.2,11 M0,11 L4.4,11"),
        'J' to (5f to "M5,1 L5,8 C5,12 0,12 0,8.6"),
        'K' to (7f to "M0,1 L0,11 M6.5,1 L0,6.8 M2.2,4.9 L7,11"),
        'L' to (5.6f to "M0,1 L0,11 L5.6,11"),
        'M' to (9f to "M0,11 L.8,1 L4.5,8.4 L8.2,1 L9,11"),
        'N' to (7f to "M0,11 L0,1 L7,11 L7,1"),
        'O' to (9f to "O4.5,6,4.5,5"),
        'P' to (6.8f to P),
        'Q' to (9f to "O4.5,6,4.5,5 M5.6,8 L9,11.7"),
        'R' to (7f to "$P M3.4,6.6 L7,11"),
        'S' to (6.9f to "M6.5,2.8 C5.5,.3 .3,.4 .4,3.5 C.6,6.6 6.9,5.2 6.9,8.4 C6.9,11.8 1,11.8 0,9"),
        'T' to (8f to "M0,1 L8,1 M4,1 L4,11"),
        'U' to (7f to "M0,1 L0,7 C0,12.3 7,12.3 7,7 L7,1"),
        'V' to (8f to "M0,1 L4,11 L8,1"),
        'W' to (11f to "M0,1 L2.7,11 L5.5,3.2 L8.3,11 L11,1"),
        'X' to (7f to "M0,1 L7,11 M7,1 L0,11"),
        'Y' to (7.6f to "M0,1 L3.8,6 L7.6,1 M3.8,6 L3.8,11"),
        'Z' to (7f to "M0,1 L7,1 L0,11 L7,11"),
        'a' to (5.6f to "$ROUND M5.6,5 L5.6,11"),
        'b' to (5.6f to "M0,1 L0,11 $ROUND"),
        'c' to (5.2f to "M5.2,6.2 C4,4.2 0,4.4 0,8 C0,11.6 4,11.8 5.2,9.8"),
        'd' to (5.6f to "$ROUND M5.6,1 L5.6,11"),
        'e' to (5.6f to "M0,8 L5.6,8 C5.6,4 0,4 0,8 C0,11.9 4.2,11.9 5.3,9.8"),
        'f' to (4.2f to "M4.2,1.6 C2.6,.6 1.6,1.6 1.6,3.2 L1.6,11 M0,5 L3.8,5"),
        'g' to (5.6f to "$ROUND M5.6,5 L5.6,12 C5.6,15 1.4,15 .4,13.2"),
        'h' to (5.2f to "M0,1 L0,11 M0,7.6 C.8,4.2 5.2,4.2 5.2,7.6 L5.2,11"),
        'i' to (0f to "M0,5 L0,11 M0,2 L0,2.05"),
        'j' to (2.4f to "M2.4,5 L2.4,12 C2.4,14.6 .8,14.6 0,13.9 M2.4,2 L2.4,2.05"),
        'k' to (5f to "M0,1 L0,11 M4.6,5 L0,8.6 M1.6,7.4 L5,11"),
        'l' to (0f to "M0,1 L0,11"),
        'm' to (8f to "M0,5 L0,11 M0,7.4 C.6,4.3 4,4.3 4,7.4 L4,11 M4,7.4 C4.6,4.3 8,4.3 8,7.4 L8,11"),
        'n' to (5.2f to "M0,5 L0,11 M0,7.6 C.8,4.2 5.2,4.2 5.2,7.6 L5.2,11"),
        'o' to (6f to "O3,8,3,3"),
        'p' to (5.6f to "M0,5 L0,14.5 $ROUND"),
        'q' to (5.6f to "$ROUND M5.6,5 L5.6,14.5"),
        'r' to (3.6f to "M0,5 L0,11 M0,7.8 C.5,5.2 2,4.6 3.6,5.2"),
        's' to (4.8f to "M4.6,6 C3.8,4.4 .4,4.6 .4,6.4 C.5,8.4 4.8,7.5 4.8,9.5 C4.8,11.5 1,11.4 0,9.9"),
        't' to (4.2f to "M1.8,2 L1.8,9 C1.8,11.2 3.2,11.3 4.2,10.7 M0,5 L4,5"),
        'u' to (5.2f to "M0,5 L0,8.6 C0,11.9 5.2,11.9 5.2,8.4 M5.2,5 L5.2,11"),
        'v' to (5.6f to "M0,5 L2.8,11 L5.6,5"),
        'w' to (8f to "M0,5 L2,11 L4,6.2 L6,11 L8,5"),
        'x' to (5.4f to "M0,5 L5.4,11 M5.4,5 L0,11"),
        'y' to (5.8f to "M0,5 L2.9,11 M5.8,5 L1.6,14.5"),
        'z' to (5f to "M0,5 L5,5 L0,11 L5,11"),
        '0' to (7f to "O3.5,6,3.5,5"),
        '1' to (2.8f to "M0,3.2 L2.8,1 L2.8,11"),
        '2' to (6.8f to "M.4,3.6 C.6,0 6.6,.2 6.4,3.8 C6.2,6.4 2,8.6 0,11 L6.8,11"),
        '3' to (6.8f to "M.5,2.4 C2,.2 6.4,.6 6.2,3.4 C6,5.4 4,5.7 2.6,5.7 C5,5.7 6.8,6.6 6.8,8.4 C6.8,11.8 1.4,11.9 0,9.4"),
        '4' to (7.2f to "M5.2,11 L5.2,1 L0,8 L7.2,8"),
        '5' to (6.8f to "M6,1 L1.2,1 L.7,5.4 C2.6,4 6.8,4.4 6.8,7.8 C6.8,11.6 1.6,12 0,9.6"),
        '6' to (6.6f to "M5.8,1 C2.4,2.4 .2,5.2 .2,8 C.2,12 6.6,12 6.6,8 C6.6,4.4 1.2,4.2 .3,7.4"),
        '7' to (6.6f to "M0,1 L6.6,1 L2.2,11"),
        '8' to (6.6f to "O3.3,3.4,2.7,2.4 O3.3,8.4,3.3,2.6"),
        '9' to (6.4f to "O3.2,4,3.2,3 M6.4,4 C6.4,7 4.2,9.6 .9,11"),
        '-' to (3.4f to "M0,7.4 L3.4,7.4"),
        ' ' to (3f to ""),
    )
    private val made = java.util.concurrent.ConcurrentHashMap<Char, Glyph>()

    fun knows(c: Char) = c in table

    fun of(c: Char): Glyph = made.getOrPut(c) {
        val (width, path) = requireNotNull(table[c]) { "no brush letter for '$c'" }
        Glyph(width, follow(path))
    }

    /** The space between two letters that stand beside each other. */
    const val GAP = 2.7f

    fun widthOf(text: String): Float = text.fold(0f) { sum, c -> sum + of(c).width } + GAP * (text.length - 1).coerceAtLeast(0)

    private fun follow(path: String): List<FloatArray> {
        val lines = ArrayList<FloatArray>()
        var line = ArrayList<Float>()
        val curve = ArrayList<Float>()
        var verb = 'M'
        fun end() {
            if (line.isNotEmpty()) lines += line.toFloatArray()
            line = ArrayList()
        }
        for (word in path.split(' ').filter { it.isNotEmpty() }) {
            if (word[0] in "MLCO") verb = word[0]
            val n = word.trimStart('M', 'L', 'C', 'O').split(',').map { it.toFloat() }
            when (verb) {
                'M' -> { end(); line.addAll(n) }
                'L' -> line.addAll(n)
                'O' -> {
                    end()
                    for (i in 0..36) {
                        val a = 2 * PI * i / 36
                        line.add((n[0] + n[2] * cos(a)).toFloat())
                        line.add((n[1] + n[3] * sin(a)).toFloat())
                    }
                    end()
                }
                else -> {
                    curve.addAll(n)
                    if (curve.size == 6) {
                        val start = line.takeLast(2)
                        for (i in 1..14) {
                            val t = i / 14f
                            val u = 1 - t
                            for (k in 0..1) line.add(u * u * u * start[k] + 3 * u * u * t * curve[k] + 3 * u * t * t * curve[2 + k] + t * t * t * curve[4 + k])
                        }
                        curve.clear()
                    }
                }
            }
        }
        end()
        return lines
    }
}
