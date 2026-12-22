package com.inkfernstudio.babyphoneanimals.logic.clay

import com.inkfernstudio.babyphoneanimals.logic.Animal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** x' = a x + c y + e, y' = b x + d y + f. */
class Affine(val a: Float, val b: Float, val c: Float, val d: Float, val e: Float, val f: Float) {
    fun x(px: Float, py: Float) = a * px + c * py + e
    fun y(px: Float, py: Float) = b * px + d * py + f

    /** First this, then [next]. */
    fun then(next: Affine) = Affine(
        next.a * a + next.c * b, next.b * a + next.d * b,
        next.a * c + next.c * d, next.b * c + next.d * d,
        next.a * e + next.c * f + next.e, next.b * e + next.d * f + next.f,
    )

    companion object {
        val STILL = Affine(1f, 0f, 0f, 1f, 0f, 0f)

        /** Turn and stretch around a point, then move. */
        fun around(px: Float, py: Float, degrees: Float, sx: Float = 1f, sy: Float = 1f, dx: Float = 0f, dy: Float = 0f): Affine {
            val r = degrees * PI.toFloat() / 180f
            val cs = cos(r)
            val sn = sin(r)
            val a = cs * sx
            val b = sn * sx
            val c = -sn * sy
            val d = cs * sy
            return Affine(a, b, c, d, px + dx - a * px - c * py, py + dy - b * px - d * py)
        }
    }
}

/** What a puppet is doing right now. Everything is from 0 to 1 unless it says otherwise. */
class Mood(
    val time: Float = 0f,
    /** How wide the mouth is. */
    val voice: Float = 0f,
    val sleep: Float = 0f,
    val wave: Float = 0f,
    val dance: Float = 0f,
    val listen: Float = 0f,
    val chew: Float = 0f,
    /** Where the eyes and head turn, -1 to 1. */
    val lookX: Float = 0f,
    val lookY: Float = 0f,
    /** Down is positive: how flat the body is pressed. Negative stretches it, in a jump. */
    val squash: Float = 0f,
    val lift: Float = 0f,
    /** 0 stops all idle movement. */
    val alive: Float = 1f,
    /** 1 for a baby: the same clay with a bigger head. */
    val baby: Float = 0f,
)

/** How much of a limb shows, and where it is. */
class Placed(val matrix: Affine, val alpha: Float = 1f)

object Motion {
    private const val NECK = 570f

    private fun wave(t: Float, hz: Float, shift: Float = 0f) = sin((t * hz + shift) * 2 * PI.toFloat())

    /** 1 for open eyes. A blink every few seconds, sometimes two, at its own moment for each animal. */
    fun blink(time: Float, animal: Animal): Float {
        val period = 3.4f + animal.ordinal % 5 * 0.45f
        val t = (time + animal.ordinal * 1.37f) % period
        val twice = ((time + animal.ordinal * 1.37f) / period).toInt() % 3 == 0
        fun shut(at: Float) = (1f - abs(t - at) / 0.085f).coerceIn(0f, 1f)
        return 1f - max(shut(0.4f), if (twice) shut(0.68f) else 0f)
    }

    fun place(animal: Animal, limb: Limb, m: Mood): Placed {
        val k = m.alive
        val t = m.time + animal.ordinal * 0.7f
        val slow = if (m.sleep > 0.5f) 0.22f else 0.38f
        val breath = wave(t, slow) * k * (1f + m.sleep * 0.9f)
        val beat = wave(m.time, 1.9f) * m.dance * k
        val step = abs(wave(m.time, 0.95f)) * m.dance * k
        // The whole body, standing on the ground.
        val body = Affine.around(
            0f, 1000f, beat * 4.5f + wave(t, 0.13f) * 0.5f * k,
            1f - breath * 0.006f + m.squash * 0.13f - step * 0.02f,
            1f + breath * 0.012f - m.squash * 0.17f + step * 0.035f,
            0f, -m.lift - step * 34f,
        )
        val nod = m.voice * -3.2f
        val head = Affine.around(
            0f, NECK, m.lookX * 5f + m.listen * 9f + beat * -5f + wave(t, 0.17f, 0.3f) * 1.0f * k + m.sleep * 6f, 1f + m.baby * 0.2f, 1f + m.baby * 0.2f,
            m.lookX * 14f, breath * -5f + m.lookY * 9f + nod * 2.4f + m.sleep * 26f + abs(wave(m.time, 2.2f)) * m.chew * 7f,
        )
        fun on(own: Affine, alpha: Float = 1f, withHead: Boolean = false) = Placed((if (withHead) own.then(head) else own).then(body), alpha)
        val px = limb.pivotX
        val py = limb.pivotY
        val still = Affine.STILL
        return when (limb.part) {
            Part.TAIL -> on(Affine.around(px, py, wave(t, 0.7f + m.dance) * (4f + m.dance * 9f + m.voice * 5f) * k * (1f - m.sleep)))
            Part.BACK -> on(still, withHead = true)
            Part.FOOT_LEFT -> on(Affine.around(px, py, 0f, 1f, 1f, 0f, -max(0f, beat) * 26f))
            Part.FOOT_RIGHT -> on(Affine.around(px, py, 0f, 1f, 1f, 0f, -max(0f, -beat) * 26f))
            Part.BODY -> on(still)
            Part.ARM_LEFT -> on(Affine.around(px, py, breath * 1.6f + beat * 16f + m.dance * 26f * k + m.voice * 7f))
            Part.ARM_RIGHT -> {
                val up = m.wave * (-98f + wave(m.time, 1.7f) * 17f * k)
                on(Affine.around(px, py, up - breath * 1.6f + beat * 16f - m.dance * 26f * k - m.voice * 7f * (1f - m.wave), 1f, 1f, m.wave * 34f, m.wave * 8f))
            }
            Part.EAR_LEFT -> on(Affine.around(px, py, ear(t, m, k)), withHead = true)
            Part.EAR_RIGHT -> on(Affine.around(px, py, -ear(t + 0.4f, m, k)), withHead = true)
            Part.HEAD, Part.TOP -> on(still, withHead = true)
            Part.SMILE -> on(still, if (m.voice > 0.10f) 0f else 1f, withHead = true)
            Part.MOUTH -> {
                val beaked = limb.pivotY < 450f
                val open = if (beaked) 0.12f + m.voice * 0.95f else 0.30f + m.voice * 0.70f
                val shown = beaked || m.voice > 0.10f
                on(Affine.around(px, py, 0f, 0.86f + open * 0.14f, max(0.06f, open)), if (shown) 1f else 0f, withHead = true)
            }
            Part.NOSE -> on(
                if (animal == Animal.ELEPHANT) {
                    Affine.around(px, py, wave(t, 0.31f) * 3.5f * k - m.voice * 20f + beat * 8f)
                } else {
                    Affine.around(px, py, 0f, 1f, 1f, m.lookX * 5f, m.lookY * 3f + abs(wave(m.time, 2.2f)) * m.chew * 4f)
                },
                withHead = true,
            )
            Part.EYES -> {
                val open = (blink(m.time, animal) * k + (1f - k)) * (1f - m.sleep)
                on(Affine.around(0f, py, 0f, 1f, 0.35f + open * 0.65f, m.lookX * 9f, m.lookY * 7f), if (open > 0.22f) 1f else 0f, withHead = true)
            }
            Part.LIDS -> {
                val open = (blink(m.time, animal) * k + (1f - k)) * (1f - m.sleep)
                on(still, if (open > 0.22f) 0f else 1f, withHead = true)
            }
        }
    }

    private fun ear(t: Float, m: Mood, k: Float) = (wave(t, 0.23f) * 2.2f + wave(m.time, 1.9f) * 9f * m.dance) * k + m.listen * 11f - m.sleep * 6f + m.voice * 4f

    /** Runs [Zoo] limbs back to front. */
    fun order(limbs: List<Limb>): List<Limb> = limbs.sortedBy { it.part.ordinal }
}

/**
 * A finger in soft clay: what is near it is drawn in towards it, and it comes back when the finger leaves.
 * Works on corner points in place, so a whole puppet can be bent without a new picture.
 */
object Dent {
    fun press(points: FloatArray, fingerX: Float, fingerY: Float, reach: Float, depth: Float) {
        if (depth == 0f || reach <= 0f) return
        var i = 0
        while (i < points.size - 1) {
            val dx = points[i] - fingerX
            val dy = points[i + 1] - fingerY
            val r = sqrt(dx * dx + dy * dy) / reach
            if (r < 1f) {
                val pull = (1f - r * r) * (1f - r * r) * depth * 0.42f
                points[i] -= dx * pull
                points[i + 1] -= dy * pull
            }
            i += 2
        }
    }
}
