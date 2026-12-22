package com.inkfernstudio.babyphoneanimals.logic.clay

import com.inkfernstudio.babyphoneanimals.logic.Food
import kotlin.math.cos
import kotlin.math.sin

/** Everything that isn't an animal. Round things are about 200 units wide with 0,0 in the middle. */
object Toys {
    const val CORAL = 0xFFE9816A
    const val CREAM = 0xFFFBEFDC
    const val TEAL = 0xFF2F7274
    const val GRASS = 0xFF6BAA5B
    const val BERRY = 0xFFD9566A
    const val SUN = 0xFFF5C24F
    const val SKY = 0xFF7FB4D0
    const val PLUM = 0xFF8D78AD
    const val COCOA = 0xFF6E4B40

    fun clay(shape: Sdf, color: Long, puff: Float = 24f, press: Float = 0.5f, wear: Float = 0.6f) =
        Piece(shape, color.toInt(), puff, Stuff.CLAY, press, wear)

    fun felt(shape: Sdf, color: Long, press: Float = 0.6f) = Piece(shape, color.toInt(), 13f, Stuff.FELT, press)

    /** Felt with a row of stitches just inside its edge. */
    fun sewn(shape: Sdf, color: Long, thread: Long, inset: Float = 15f, press: Float = 0.6f, thick: Float = 2.4f, dash: Float = 15f): List<Piece> =
        listOf(felt(shape, color, press)) + Kiln.stitches(shape, inset, dash, dash * 0.8f, thick).map { clay(it, thread, thick, 0.12f, 0f) }

    fun star(cx: Float, cy: Float, r: Float, round: Float = r * 0.2f, inner: Float = 0.56f): Sdf {
        val p = FloatArray(20)
        for (i in 0 until 10) {
            val a = i * 0.62832f - 1.5708f
            val k = if (i % 2 == 0) r - round else (r - round) * inner
            p[i * 2] = cx + cos(a) * k
            p[i * 2 + 1] = cy + sin(a) * k
        }
        return poly(round, *p)
    }

    fun heart(cx: Float, cy: Float, r: Float): Sdf = join(
        r * 0.12f,
        roll(cx - r * 0.46f, cy - r * 0.30f, cx, cy + r * 0.62f, r * 0.50f, r * 0.16f),
        roll(cx + r * 0.46f, cy - r * 0.30f, cx, cy + r * 0.62f, r * 0.50f, r * 0.16f),
    )

    fun flower(cx: Float, cy: Float, r: Float, petal: Long, middle: Long): List<Piece> = (0 until 6).map { i ->
        val a = i * 1.0472f
        clay(ball(cx + cos(a) * r * 0.62f, cy + sin(a) * r * 0.62f, r * 0.40f), petal, r * 0.34f, 0.25f, 0.4f)
    } + clay(ball(cx, cy, r * 0.36f), middle, r * 0.3f, 0.35f, 0.4f)

    /** Where the dots of a key sit, like on a domino. */
    fun pips(count: Int): List<Pair<Float, Float>> = when (count) {
        1 -> listOf(0f to 0f)
        2 -> listOf(-1f to 0f, 1f to 0f)
        3 -> listOf(0f to -0.75f, -1f to 0.75f, 1f to 0.75f)
        4 -> listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)
        5 -> pips(4) + pips(1)
        6 -> listOf(-1f, 0f, 1f).flatMap { listOf(it to -0.8f, it to 0.8f) }
        7 -> listOf(-1f to -1f, 1f to -1f, -1f to 0f, 0f to 0f, 1f to 0f, -1f to 1f, 1f to 1f)
        8 -> listOf(-1f to -1f, 0f to -1f, 1f to -1f, -1f to 0f, 1f to 0f, -1f to 1f, 0f to 1f, 1f to 1f)
        9 -> listOf(-1f, 0f, 1f).flatMap { x -> listOf(-1f, 0f, 1f).map { x to it } }
        else -> emptyList()
    }

    /** A digit rolled from one long snake of clay, about 90 wide and 120 high. */
    fun numeral(n: Int): Sdf {
        val r = 13f
        return when (n) {
            0 -> snake(r, r, 0f, -46f, -30f, -30f, -34f, 6f, -26f, 38f, 0f, 48f, 27f, 38f, 34f, 4f, 28f, -30f, 2f, -46f)
            1 -> join(4f, snake(r, r, -20f, -26f, 4f, -46f), roll(4f, -46f, 4f, 48f, r))
            2 -> join(4f, snake(r, r, -30f, -26f, -14f, -45f, 14f, -44f, 28f, -22f, 14f, 6f, -28f, 46f), roll(-28f, 46f, 32f, 46f, r))
            3 -> join(4f, snake(r, r, -28f, -34f, -4f, -47f, 24f, -34f, 20f, -10f, -4f, -2f), snake(r, r, -4f, -2f, 26f, 8f, 28f, 34f, 2f, 48f, -30f, 36f))
            4 -> join(4f, snake(r, r, 0f, -46f, -20f, -8f, -36f, 18f), roll(-36f, 18f, 34f, 18f, r), roll(14f, -8f, 14f, 48f, r))
            5 -> join(4f, roll(28f, -45f, -22f, -45f, r), roll(-22f, -45f, -26f, -8f, r), snake(r, r, -26f, -8f, 4f, -14f, 30f, 6f, 26f, 36f, 0f, 48f, -28f, 38f))
            6 -> snake(r, r, 20f, -46f, -14f, -26f, -32f, 12f, -20f, 42f, 8f, 47f, 28f, 28f, 20f, 4f, -6f, 0f, -28f, 18f)
            7 -> join(4f, roll(-30f, -45f, 30f, -45f, r), snake(r, r, 30f, -45f, 8f, 0f, -8f, 48f))
            8 -> join(4f, snake(r, r, 0f, -2f, -25f, -16f, -20f, -40f, 0f, -47f, 21f, -40f, 25f, -16f, 0f, -2f), snake(r, r, 0f, -2f, -31f, 14f, -28f, 40f, 0f, 49f, 28f, 40f, 31f, 14f, 0f, -2f))
            else -> snake(r, r, 26f, -20f, 6f, 0f, -22f, -6f, -28f, -30f, -8f, -47f, 20f, -42f, 31f, -12f, 14f, 24f, -16f, 48f)
        }
    }

    /** A telephone handset lying at [turn] degrees. */
    fun handset(r: Float, dy: Float = 0f): Sdf = moved(
        join(
            12f,
            snake(17f, 17f, -62f, 8f, -34f, -22f, 0f, -31f, 34f, -22f, 62f, 8f),
            slab(-64f, 20f, 44f, 42f, 16f, 28f), slab(64f, 20f, 44f, 42f, 16f, -28f),
        ), 0f, dy * r / 100f, r / 100f,
    )

    /** The handset turned up on its end, as one picks it up. */
    fun handsetUp(r: Float): Sdf = moved(
        join(12f, snake(17f, 17f, -30f, -58f, -36f, -26f, -20f, 14f, 14f, 42f, 46f, 48f), slab(-14f, -62f, 46f, 40f, 15f, -30f), slab(56f, 32f, 46f, 40f, 15f, -60f)), 0f, 4f * r / 100f, r / 100f,
    )

    /** A plump crescent, rolled thin at both ends, open towards the upper right. */
    fun moon(r: Float): Sdf = crescent(r * 0.10f, -r * 0.05f, r * 0.74f, r * 0.31f, 152f)

    fun arrow(r: Float, right: Boolean): Sdf {
        val s = if (right) 1f else -1f
        return snake(r * 0.20f, r * 0.20f, -0.22f * r * s, -0.46f * r, 0.26f * r * s, 0f, 0.26f * r * s, 0f, -0.22f * r * s, 0.46f * r)
    }

    fun food(food: Food): List<Piece> = when (food) {
        Food.CLOVER -> listOf(clay(snake(8f, 11f, 4f, 20f, 14f, 60f, -6f, 100f), 0xFF4F8A45, 9f)) + listOf(-90f, 30f, 150f).map { d ->
            val a = Math.toRadians(d.toDouble()).toFloat()
            clay(join(10f, ball(cos(a - 0.42f) * 62f, -8f + sin(a - 0.42f) * 62f, 34f), ball(cos(a + 0.42f) * 62f, -8f + sin(a + 0.42f) * 62f, 34f), ball(cos(a) * 26f, -8f + sin(a) * 26f, 24f)), GRASS, 30f)
        }
        Food.APPLE -> listOf(
            clay(join(40f, ell(-32f, 14f, 58f, 70f, 6f), ell(32f, 14f, 58f, 70f, -6f)), BERRY, 62f, 0.8f),
            clay(snake(9f, 7f, 0f, -36f, 4f, -62f, 16f, -84f), COCOA, 8f), clay(ell(44f, -72f, 36f, 18f, -24f), GRASS, 16f),
        )
        Food.CARROT -> listOf(
            clay(snake(20f, 9f, -40f, -46f, -66f, -84f), GRASS, 15f), clay(snake(20f, 9f, -46f, -40f, -90f, -60f), 0xFF5B9A4D, 15f), clay(snake(18f, 8f, -36f, -50f, -38f, -96f), 0xFF5B9A4D, 14f),
            clay(roll(-26f, -30f, 74f, 78f, 40f, 11f), 0xFFEE8B42, 36f, 0.8f),
            clay(roll(-28f, 2f, -10f, -12f, 4f), 0xFFC96A2A, 4f, 0.1f), clay(roll(8f, 44f, 24f, 30f, 4f), 0xFFC96A2A, 4f, 0.1f),
        )
        Food.CORN -> listOf(clay(ell(0f, -8f, 46f, 86f), SUN, 44f, 0.8f)) + (-3..3).flatMap { y ->
            (-1..1).map { x -> clay(ball(x * 25f, -14f + y * 21f, 12.5f - kotlin.math.abs(y) * 0.8f), 0xFFFAD36A, 11f, 0.15f, 0.2f) }
        } + listOf(clay(ell(-34f, 46f, 24f, 62f, -24f), GRASS, 22f), clay(ell(34f, 46f, 24f, 62f, 24f), 0xFF5B9A4D, 22f))
        Food.BREAD -> listOf(clay(join(24f, ell(0f, -26f, 86f, 46f), slab(0f, 26f, 136f, 92f, 24f)), 0xFFC98A4E, 40f, 0.8f), clay(join(20f, ell(0f, -22f, 68f, 32f), slab(0f, 26f, 108f, 68f, 18f)), 0xFFF6DEB2, 13f, 0.1f, 1.2f))
        Food.BONE -> listOf(clay(join(16f, roll(-44f, 30f, 44f, -30f, 20f), ball(-66f, 22f, 26f), ball(-46f, 54f, 26f), ball(66f, -22f, 26f), ball(46f, -54f, 26f)), CREAM, 24f, 0.8f))
        Food.FISH -> listOf(
            clay(poly(12f, 44f, 0f, 84f, -38f, 84f, 38f), 0xFFDE7F4A, 20f), clay(ell(-14f, 0f, 76f, 46f), 0xFFEF9A5C, 44f, 0.8f),
            clay(ell(-4f, 8f, 20f, 13f, 20f), 0xFFDE7F4A, 11f, 0.3f), Piece(ball(-54f, -10f, 9f), 0xFF2B2024.toInt(), 9f, Stuff.GLASS, 0.2f),
        )
        Food.CHEESE -> listOf(
            clay(cut(cut(poly(14f, -78f, 46f, -78f, 0f, 60f, -58f, 78f, -30f, 78f, 46f), ball(-30f, 26f, 15f)), ball(34f, -4f, 18f)), 0xFFF6C95A, 24f, 0.8f),
            clay(roll(-70f, 0f, 74f, -40f, 3.5f), 0xFFD9A23B, 3f, 0.05f),
        )
        Food.BANANA -> listOf(clay(snake(24f, 24f, -72f, -30f, -44f, 24f, 8f, 46f, 66f, 22f), SUN, 24f, 0.8f), clay(roll(66f, 22f, 82f, 4f, 14f, 9f), COCOA, 10f), clay(ball(-74f, -36f, 15f), COCOA, 12f, 0.3f))
        Food.HONEY -> listOf(
            clay(join(20f, ell(0f, 22f, 76f, 64f), slab(0f, -34f, 110f, 34f, 14f)), 0xFFC4794A, 50f, 0.8f), clay(slab(0f, -56f, 126f, 30f, 14f), 0xFFD98F5A, 13f),
            clay(join(14f, ell(0f, -62f, 48f, 12f), roll(-22f, -58f, -24f, -14f, 13f), roll(12f, -58f, 12f, 10f, 14f)), SUN, 12f, 0.3f),
        )
    }

    /** The round pictures for the row at the bottom. */
    fun tile(color: Long) = listOf(clay(ball(0f, 0f, 96f), color, 30f, 0.7f, 1f))

    fun xylophoneIcon(): List<Piece> = listOf(BERRY, SUN, GRASS, SKY).mapIndexed { i, c -> clay(slab(-48f + i * 32f, 0f, 27f, 116f - i * 17f, 11f), c, 11f, 0.4f, 0.3f) } +
        listOf(clay(roll(-50f, 58f, 34f, -2f, 5f), COCOA, 5f, 0.4f, 0f), clay(ball(42f, -8f, 16f), CREAM, 15f, 0.5f))

    fun pocketIcon(): List<Piece> = listOf(
        clay(ell(-26f, -42f, 14f, 38f, -10f), CREAM, 13f), clay(ell(26f, -42f, 14f, 38f, 10f), CREAM, 13f),
        clay(ell(-26f, -40f, 6f, 24f, -10f), 0xFFEBA49C, 6f, 0.1f), clay(ell(26f, -40f, 6f, 24f, 10f), 0xFFEBA49C, 6f, 0.1f),
        clay(ell(0f, 4f, 48f, 42f), CREAM, 40f), Piece(ball(-17f, -8f, 8f), 0xFF2B2024.toInt(), 8f, Stuff.GLASS, 0.1f), Piece(ball(17f, -8f, 8f), 0xFF2B2024.toInt(), 8f, Stuff.GLASS, 0.1f),
    ) + sewn(join(10f, slab(0f, 36f, 128f, 66f, 26f)), 0xFF4E8C8C, CREAM, 10f, 0.5f, 2.2f, 9f)

    fun moonIcon(): List<Piece> = listOf(clay(moved(moon(62f), -6f, 6f), SUN, 30f, 0.6f), clay(star(38f, -32f, 21f), CREAM, 13f, 0.4f, 0.2f), clay(star(48f, 26f, 13f), CREAM, 9f, 0.4f, 0.2f))

    fun ladybird(): List<Piece> = listOf(
        clay(ball(0f, -40f, 26f), 0xFF3A2B2E, 24f), clay(ell(0f, 6f, 50f, 48f), BERRY, 46f, 0.7f, 0.4f), clay(roll(0f, -38f, 0f, 52f, 3f), 0xFF3A2B2E, 3f, 0.05f, 0f),
        clay(ball(-24f, -10f, 9f), 0xFF3A2B2E, 7f, 0.05f, 0f), clay(ball(24f, -10f, 9f), 0xFF3A2B2E, 7f, 0.05f, 0f), clay(ball(-22f, 24f, 9f), 0xFF3A2B2E, 7f, 0.05f, 0f), clay(ball(22f, 24f, 9f), 0xFF3A2B2E, 7f, 0.05f, 0f),
    )

    fun egg(color: Long, spots: Long): List<Piece> = listOf(clay(join(60f, ell(0f, 16f, 74f, 78f), ell(0f, -26f, 54f, 62f)), color, 70f, 0.8f)) +
        listOf(-30f to -30f, 22f to -8f, -14f to 34f, 36f to 42f, -48f to 16f).mapIndexed { i, (x, y) -> clay(ball(x, y, 9f + i % 3 * 3f), spots, 8f, 0.1f, 0.2f) }

    fun key(): List<Piece> = listOf(clay(cut(join(8f, ball(-38f, 0f, 38f), roll(0f, 0f, 74f, 0f, 11f), slab(50f, 18f, 15f, 30f, 5f), slab(74f, 16f, 15f, 26f, 5f)), ball(-40f, 0f, 16f)), 0xFFB99A6B, 11f, 0.4f, 0.2f))

    fun cloud(w: Float): Sdf = join(w * 0.06f, ball(-w * 0.26f, w * 0.05f, w * 0.15f), ball(-w * 0.04f, -w * 0.06f, w * 0.21f), ball(w * 0.20f, w * 0.02f, w * 0.17f), ball(w * 0.36f, w * 0.09f, w * 0.11f), slab(w * 0.03f, w * 0.12f, w * 0.80f, w * 0.16f, w * 0.08f))

    fun speaker(): List<Piece> = listOf(
        clay(join(8f, slab(-30f, 0f, 34f, 44f, 8f), poly(8f, -26f, -16f, 8f, -44f, 8f, 44f, -26f, 16f)), CREAM, 14f, 0.4f, 0.3f),
        clay(snake(7f, 7f, 34f, -26f, 46f, 0f, 34f, 26f), CREAM, 6f, 0.3f, 0f),
    )

    /** Two notes with a beam. */
    fun note(): List<Piece> = listOf(
        clay(join(5f, roll(-24f, -44f, -24f, 34f, 7f), roll(36f, -54f, 36f, 22f, 7f), roll(-24f, -40f, 36f, -50f, 13f), ell(-37f, 36f, 21f, 16f, -20f), ell(23f, 26f, 21f, 16f, -20f)), CREAM, 11f, 0.45f, 0.3f),
    )

    fun mallet(): List<Piece> = listOf(clay(roll(-46f, 52f, 26f, -22f, 9f), 0xFFC98A4E, 8f, 0.4f, 0.2f), clay(ball(32f, -30f, 28f), CREAM, 26f, 0.5f, 0.6f))

    fun boat(): List<Piece> = listOf(
        clay(roll(-4f, -58f, -4f, 20f, 5f), COCOA, 5f, 0.3f, 0f), clay(poly(8f, 8f, -46f, 8f, 6f, 46f, 6f), CREAM, 12f, 0.4f, 0.4f),
        clay(both(ell(0f, 6f, 70f, 56f), slab(0f, 48f, 160f, 60f, 10f)), CORAL, 20f, 0.6f, 0.5f),
    )

    fun sun(r: Float = 62f): List<Piece> = (0 until 10).map { i ->
        val a = i * 0.62832f
        clay(roll(cos(a) * r * 0.72f, sin(a) * r * 0.72f, cos(a) * r * 1.05f, sin(a) * r * 1.05f, r * 0.13f), 0xFFF0A23E, r * 0.12f, 0.3f, 0.2f)
    } + clay(ball(0f, 0f, r * 0.62f), SUN, r * 0.55f, 0.5f, 0.5f)

    fun bridge(): List<Piece> = listOf(
        clay(snake(7f, 7f, -66f, -10f, -44f, -40f, 0f, -4f, 44f, -40f, 66f, -10f), CREAM, 6f, 0.3f, 0f),
        clay(slab(-44f, 0f, 17f, 92f, 6f), BERRY, 8f, 0.4f, 0.3f), clay(slab(44f, 0f, 17f, 92f, 6f), BERRY, 8f, 0.4f, 0.3f), clay(slab(0f, 22f, 144f, 17f, 7f), CREAM, 8f, 0.5f, 0.3f),
    )
}
