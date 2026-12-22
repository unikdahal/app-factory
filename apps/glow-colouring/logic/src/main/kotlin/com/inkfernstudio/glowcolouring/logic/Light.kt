package com.inkfernstudio.glowcolouring.logic

import kotlinx.serialization.Serializable

/**
 * The lanterns a child paints with, in the order they hang. Each has its own note, five to an octave, so any
 * picture sounds like a tune, and its own lantern shape, so colour is never the only difference.
 */
enum class Light(val rgb: Int, val lantern: Lantern) {
    EMBER(0xFF4D4D, Lantern.ROUND),
    CORAL(0xFF7A59, Lantern.TALL),
    TANGERINE(0xFF9A2E, Lantern.DROP),
    HONEY(0xFFC93C, Lantern.STAR),
    LEMON(0xFFF06A, Lantern.ROUND),
    LIME(0xB6F24A, Lantern.TALL),
    LEAF(0x4FE07A, Lantern.DROP),
    MINT(0x3FE8C0, Lantern.GEM),
    LAGOON(0x35D6F5, Lantern.ROUND),
    SKY(0x4FA8FF, Lantern.TALL),
    BLUE(0x5B6CFF, Lantern.STAR),
    VIOLET(0x9B5CFF, Lantern.GEM),
    ORCHID(0xD95CFF, Lantern.ROUND),
    ROSE(0xFF5FB3, Lantern.DROP),
    PETAL(0xFFA8CF, Lantern.TALL),
    MOON(0xF4F1FF, Lantern.STAR),
    ;

    /** Half steps above middle C. */
    val note: Int get() = Tune.scale(ordinal)
}

enum class Lantern { ROUND, TALL, DROP, STAR, GEM }

/** What a filled shape is woven from. */
@Serializable
enum class Weave { PLAIN, RAINBOW, DOTS, STRIPES, STARS, WAVES }

@Serializable
enum class Brush { GLOW, RAINBOW, FAIRY, STARDUST, STARS, HEARTS, BUBBLES, DARK }

/** Three sizes of brush, in page units. */
@Serializable
enum class Nib(val width: Float) { SMALL(13f), MIDDLE(26f), LARGE(48f) }

/** One way a line is repeated: turned, and perhaps reflected first. */
data class Turn(val degrees: Float, val reflected: Boolean)

/** How many times a line appears around the middle of the page. */
@Serializable
enum class Mirror(val parts: Int) {
    ONE(1),
    TWO(2),
    FOUR(4),
    SIX(6),
    TWELVE(12),
    ;

    val turns: List<Turn>
        get() = if (parts == 1) {
            listOf(Turn(0f, false))
        } else {
            (0 until parts / 2).flatMap { i ->
                val degrees = i * 720f / parts
                listOf(Turn(degrees, false), Turn(degrees, true))
            }
        }

    /** Where a place on the page lands under one of [turns]. */
    fun place(spot: Spot, turn: Turn): Spot {
        val x = if (turn.reflected) 1000 - spot.x else spot.x
        val a = Math.toRadians(turn.degrees.toDouble())
        val c = Math.cos(a).toFloat()
        val s = Math.sin(a).toFloat()
        val dx = x - 500
        val dy = spot.y - 500
        return Spot(500 + dx * c - dy * s, 500 + dx * s + dy * c)
    }
}
