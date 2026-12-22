package com.inkfernstudio.glowcolouring.logic

/** A word bent from one glass tube, like a neon sign. Drawn for this app, small letters only. */
class Tube(val width: Float, val lines: List<Outline>)

object Tubes {
    const val TOP = -62f
    const val FOOT = 100f
    const val LOW = 155f
    private const val GAP = 27f
    private const val SPACE = 52f

    private class Letter(val width: Float, vararg val lines: Outline)

    private fun line(points: String) = curve(points)

    private val letters: Map<Char, Letter> by lazy {
        mapOf(
            'a' to Letter(82f, oval(42f, 50f, 40f, 48f), line("82,4c 82,100c")),
            'b' to Letter(84f, line("4,-60c 4,100c"), oval(44f, 50f, 40f, 48f)),
            'c' to Letter(76f, line("74,16 60,5 42,2 16,16 4,50 16,84 42,98 60,95 74,84")),
            'd' to Letter(82f, oval(42f, 50f, 40f, 48f), line("82,-60c 82,100c")),
            'e' to Letter(82f, line("6,52c 81,52c 74,20 44,2 15,17 4,50 15,83 44,98 62,95 76,84")),
            'f' to Letter(54f, line("58,-54 34,-56 24,-26 24,100c"), line("2,8c 52,8c")),
            'g' to Letter(82f, oval(42f, 50f, 40f, 48f), line("82,4c 82,106 74,138 48,152 24,150 8,138")),
            'h' to Letter(76f, line("4,-60c 4,100c"), line("4,46 18,12 42,2 66,14 76,46 76,100c")),
            'i' to Letter(8f, line("4,6c 4,100c"), oval(4f, -32f, 3f)),
            'j' to Letter(30f, line("30,6c 30,118 2,148"), oval(30f, -32f, 3f)),
            'k' to Letter(70f, line("4,-60c 4,100c"), line("66,6c 6,62c"), line("27,44c 70,100c")),
            'l' to Letter(28f, line("4,-60c 4,76 28,98")),
            'm' to Letter(126f, line("4,4c 4,100c"), line("4,42 36,2 65,40 65,100c"), line("65,42 97,2 126,40 126,100c")),
            'n' to Letter(76f, line("4,4c 4,100c"), line("4,46 18,12 42,2 66,14 76,46 76,100c")),
            'o' to Letter(88f, oval(44f, 50f, 42f, 48f)),
            'p' to Letter(84f, line("4,4c 4,155c"), oval(44f, 50f, 40f, 48f)),
            'q' to Letter(82f, oval(42f, 50f, 40f, 48f), line("82,4c 82,155c")),
            'r' to Letter(50f, line("4,4c 4,100c"), line("4,48 24,8 52,8")),
            's' to Letter(64f, line("61,17 48,4 30,1 12,9 8,26 18,41 48,56 63,72 58,90 38,99 18,95 4,82")),
            't' to Letter(52f, line("24,-40c 24,72 50,98"), line("2,8c 50,8c")),
            'u' to Letter(76f, line("4,4c 4,56 14,88 38,98 62,88 76,56"), line("76,4c 76,100c")),
            'v' to Letter(74f, line("2,4c 37,98c 72,4c")),
            'w' to Letter(116f, line("2,4c 30,98c 58,22c 86,98c 114,4c")),
            'x' to Letter(70f, line("4,4c 66,98c"), line("66,4c 4,98c")),
            'y' to Letter(74f, line("2,4c 38,94c"), line("74,4c 38,94c 14,152c")),
            'z' to Letter(68f, line("6,6c 64,6c 4,98c 66,98c")),
        )
    }

    fun covers(text: String) = text.isNotBlank() && text.all { it == ' ' || it in letters }

    fun write(text: String): Tube {
        val out = ArrayList<Outline>()
        var x = 0f
        for (char in text) {
            val letter = letters[char]
            if (letter == null) {
                x += SPACE
                continue
            }
            letter.lines.forEach { out += it.moved(x, 0f) }
            x += letter.width + GAP
        }
        return Tube((x - GAP).coerceAtLeast(0f), out)
    }
}
