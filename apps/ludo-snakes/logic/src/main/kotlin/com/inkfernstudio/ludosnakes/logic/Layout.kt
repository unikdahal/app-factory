package com.inkfernstudio.ludosnakes.logic

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

/** A place on a board, in squares from its top left corner. */
data class Point(val x: Float, val y: Float)

/** Where everything stands on the ludo board: 15 squares wide and high. Colour 0 sits at the bottom left. */
object LudoLayout {
    const val SIZE = 15

    private val quarter = listOf(
        6 to 13, 6 to 12, 6 to 11, 6 to 10, 6 to 9, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8, 0 to 7, 0 to 6,
    )

    private fun turn(cell: Pair<Int, Int>, times: Int): Pair<Int, Int> =
        (0 until times).fold(cell) { (x, y), _ -> 14 - y to x }

    /** Column and row of each of the 52 road squares, clockwise from the start of colour 0. */
    val road: List<Pair<Int, Int>> = (0..3).flatMap { side -> quarter.map { turn(it, side) } }

    /** The five squares of a colour's own way home, from the edge inwards. */
    fun lane(colour: Int): List<Pair<Int, Int>> = (13 downTo 9).map { turn(7 to it, colour) }

    /** The middle of the four places in a courtyard. */
    fun yard(colour: Int, piece: Int): Point {
        val x = if (colour == 0 || colour == 1) 3f else 12f
        val y = if (colour == 0 || colour == 3) 12f else 3f
        return Point(x + if (piece % 2 == 0) -1f else 1f, y + if (piece < 2) -1f else 1f)
    }

    fun home(colour: Int, piece: Int): Point {
        val spread = listOf(-0.75f, 0.75f, -0.25f, 0.25f)[piece]
        val (x, y) = (0 until colour).fold(spread to 1.02f) { (a, b), _ -> -b to a }
        return Point(7.5f + x, 7.5f + y)
    }

    /** The middle of the square where a piece stands. */
    fun place(colour: Int, piece: Int, step: Int): Point {
        val cell = when {
            step == Spot.YARD -> return yard(colour, piece)
            step == Spot.HOME -> return home(colour, piece)
            step in 51..55 -> lane(colour)[step - 51]
            else -> road[checkNotNull(Spot.square(colour, step))]
        }
        return Point(cell.first + .5f, cell.second + .5f)
    }
}

/** Shapes on a snakes and ladders board. */
object HillLayout {
    fun middle(hill: Hill, square: Int): Point {
        if (square <= 0) return Point(-.1f, hill.side - .5f)
        val (column, row) = hill.cell(square)
        return Point(column + .5f, hill.side - row - .5f)
    }

    /**
     * The line down a snake's back from its head to its tail. It swings from side to side, more often when it is long,
     * and never leaves the board. [t] runs from 0 to 1.
     */
    fun snake(hill: Hill, head: Int, tail: Int, t: Float): Point {
        val a = middle(hill, head)
        val b = middle(hill, tail)
        val dx = b.x - a.x
        val dy = b.y - a.y
        val length = sqrt(dx * dx + dy * dy)
        val swings = maxOf(1, Math.round(length / 2.3f))
        val way = if ((head + tail) % 2 == 0) 1f else -1f
        val sway = sin(t * PI.toFloat() * swings) * way * minOf(.62f, .22f + length * .07f)
        val x = a.x + dx * t - dy / length * sway
        val y = a.y + dy * t + dx / length * sway
        return Point(x.coerceIn(.3f, hill.side - .3f), y.coerceIn(.3f, hill.side - .3f))
    }
}
