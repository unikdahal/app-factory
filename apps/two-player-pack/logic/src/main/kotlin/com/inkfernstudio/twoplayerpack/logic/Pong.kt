package com.inkfernstudio.twoplayerpack.logic

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.serialization.Serializable

/**
 * Table pong. The table is 1 wide and [LENGTH] long. Ember's bat is at the near end (large y), Indigo's at the far end.
 * It never changes: [step] returns the next moment, and the same inputs give the same rally.
 */
@Serializable
data class Pong(
    val target: Int,
    val arena: Int = 0,
    val seed: Long = 0,
    val x: Float = 0.5f,
    val y: Float = LENGTH / 2,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val ember: Float = 0.5f,
    val indigo: Float = 0.5f,
    val emberScore: Int = 0,
    val indigoScore: Int = 0,
    val serveTo: Side = Side.EMBER,
    val wait: Float = SERVE_WAIT,
    val rally: Int = 0,
    val longest: Int = 0,
    val event: Event? = null,
) {
    enum class Event { SERVE, BAT, WALL, PIN, POINT }

    data class Pin(val x: Float, val y: Float, val radius: Float)

    val over: Boolean get() = emberScore >= target || indigoScore >= target
    val winner: Side? get() = if (emberScore >= target) Side.EMBER else if (indigoScore >= target) Side.INDIGO else null
    val pins: List<Pin> get() = ARENAS[arena]

    fun score(side: Side): Int = if (side == Side.EMBER) emberScore else indigoScore

    /** Moves on by [seconds], at most a thirtieth. The goals are where each bat should be, from 0 to 1. */
    fun step(seconds: Float, emberGoal: Float, indigoGoal: Float): Pong {
        if (over) return copy(event = null)
        var now = copy(event = null)
        var left = seconds.coerceIn(0f, 1 / 30f)
        var heard: Event? = null
        while (left > 0f && !now.over) {
            val slice = minOf(left, SLICE)
            now = now.slice(slice, emberGoal, indigoGoal)
            heard = now.event ?: heard
            if (now.event == Event.POINT) break
            left -= slice
        }
        return now.copy(event = heard)
    }

    private fun slice(dt: Float, emberGoal: Float, indigoGoal: Float): Pong {
        val moved = copy(ember = bat(ember, emberGoal, dt), indigo = bat(indigo, indigoGoal, dt), event = null)
        if (wait > 0f) {
            if (wait > dt) return moved.copy(wait = wait - dt)
            val angle = (Random(seed * 131 + emberScore * 17 + indigoScore).nextFloat() - 0.5f) * 0.9f
            val away = if (serveTo == Side.EMBER) 1 else -1
            return moved.copy(wait = 0f, vx = SPEED * sin(angle), vy = SPEED * cos(angle) * away, event = Event.SERVE)
        }
        return moved.fly(dt)
    }

    private fun fly(dt: Float): Pong {
        var nx = x + vx * dt
        val ny = y + vy * dt
        var nvx = vx
        var happened: Event? = null
        if (nx < BALL || nx > 1 - BALL) {
            nx = if (nx < BALL) 2 * BALL - nx else 2 * (1 - BALL) - nx
            nvx = -nvx
            happened = Event.WALL
        }
        val near = LENGTH - EDGE
        if (vy > 0 && y + BALL <= near && ny + BALL > near && abs(nx - ember) < BAT + BALL) {
            return bounce(nx, near - BALL, (nx - ember) / (BAT + BALL), -1)
        }
        if (vy < 0 && y - BALL >= EDGE && ny - BALL < EDGE && abs(nx - indigo) < BAT + BALL) {
            return bounce(nx, EDGE + BALL, (nx - indigo) / (BAT + BALL), 1)
        }
        if (ny > LENGTH + BALL) return point(Side.INDIGO)
        if (ny < -BALL) return point(Side.EMBER)
        for (pin in pins) {
            val dx = nx - pin.x
            val dy = ny - pin.y
            val gap = hypot(dx, dy)
            val into = nvx * dx + vy * dy
            if (gap < pin.radius + BALL && gap > 0f && into < 0f) {
                val speed = hypot(nvx, vy)
                val outX = nvx - 2 * into * dx / (gap * gap)
                val outY = vy - 2 * into * dy / (gap * gap)
                // Never let the ball run almost level, or a rally would stall between the walls.
                val steepY = if (abs(outY) < speed * 0.35f) speed * 0.35f * (if (outY < 0) -1 else 1) else outY
                val fitX = kotlin.math.sqrt((speed * speed - steepY * steepY).coerceAtLeast(0f)) * (if (outX < 0) -1 else 1)
                return copy(x = nx, y = ny, vx = fitX, vy = steepY, event = Event.PIN)
            }
        }
        return copy(x = nx, y = ny, vx = nvx, event = happened)
    }

    private fun bounce(atX: Float, atY: Float, offset: Float, direction: Int): Pong {
        val hits = rally + 1
        val speed = minOf(SPEED + hits * 0.045f, TOP_SPEED)
        val angle = offset.coerceIn(-1f, 1f) * (PI.toFloat() / 3.2f)
        return copy(
            x = atX, y = atY, vx = speed * sin(angle), vy = speed * cos(angle) * direction,
            rally = hits, longest = maxOf(longest, hits), event = Event.BAT,
        )
    }

    private fun point(to: Side) = copy(
        x = 0.5f, y = LENGTH / 2, vx = 0f, vy = 0f, rally = 0, wait = SERVE_WAIT, serveTo = to.other,
        emberScore = emberScore + if (to == Side.EMBER) 1 else 0,
        indigoScore = indigoScore + if (to == Side.INDIGO) 1 else 0,
        event = Event.POINT,
    )

    /** Where the phone wants Indigo's bat. It moves no faster than its level allows, and misjudges fast balls. */
    fun rivalGoal(level: Int, seconds: Float): Float {
        val reach = REACH[level] * seconds
        val wish = if (vy < 0) {
            val miss = (Random(seed + rally * 7919L + emberScore * 31 + indigoScore).nextFloat() - 0.5f) * 2 * MISJUDGE[level]
            landing() + miss * (hypot(vx, vy) / SPEED)
        } else {
            0.5f
        }
        return (indigo + (wish - indigo).coerceIn(-reach, reach)).coerceIn(BAT, 1 - BAT)
    }

    /** Where the ball reaches the far end, counting the walls but not the pins. */
    internal fun landing(): Float {
        if (vy >= 0) return x
        val span = 1 - 2 * BALL
        val far = x - BALL + vx * ((y - EDGE - BALL) / -vy)
        val folded = ((far % (2 * span)) + 2 * span) % (2 * span)
        return BALL + if (folded > span) 2 * span - folded else folded
    }

    private fun bat(at: Float, goal: Float, dt: Float): Float {
        val limit = HAND_SPEED * dt
        return (at + (goal - at).coerceIn(-limit, limit)).coerceIn(BAT, 1 - BAT)
    }

    companion object {
        const val LENGTH = 1.6f
        const val BALL = 0.028f

        /** Half the width of a bat. */
        const val BAT = 0.125f

        /** From the end of the table to the face of the bat. */
        const val EDGE = 0.11f
        const val SERVE_WAIT = 0.9f
        const val SPEED = 0.95f
        const val TOP_SPEED = 2.3f
        private const val HAND_SPEED = 9f
        private const val SLICE = 1 / 240f
        private val REACH = floatArrayOf(0.5f, 0.85f, 1.5f)
        private val MISJUDGE = floatArrayOf(0.15f, 0.1f, 0.075f)
        val ARENAS: List<List<Pin>> = listOf(
            emptyList(),
            listOf(Pin(0.27f, 0.8f, 0.055f), Pin(0.73f, 0.8f, 0.055f)),
            listOf(Pin(0.5f, 0.62f, 0.045f), Pin(0.2f, 0.8f, 0.045f), Pin(0.8f, 0.8f, 0.045f), Pin(0.5f, 0.98f, 0.045f)),
        )
    }
}
