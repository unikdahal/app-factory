package com.inkfernstudio.babyphoneanimals.logic.clay

import com.inkfernstudio.babyphoneanimals.logic.Animal

/** What moves on its own. The order is the order of drawing, back to front. */
enum class Part { TAIL, BACK, FOOT_LEFT, FOOT_RIGHT, BODY, ARM_LEFT, ARM_RIGHT, EAR_LEFT, EAR_RIGHT, HEAD, SMILE, MOUTH, NOSE, EYES, LIDS, TOP }

/** Pieces that move together around ([pivotX], [pivotY]). */
class Limb(val part: Part, val pivotX: Float, val pivotY: Float, val pieces: List<Piece>)

/**
 * A puppet, about 1000 units high, standing on y = 1000 with x = 0 in the middle.
 * [faceY] and [faceSize] frame the head for small pictures, [mouthY] is where food goes.
 */
class Puppet(val limbs: List<Limb>, val faceY: Float, val faceSize: Float, val mouthY: Float)

private const val INK = 0xFF2B2024.toInt()
private const val TONGUE = 0xFFE27D78.toInt()
private const val CAVE = 0xFF6B2C33.toInt()
private const val CREAM = 0xFFF6EAD8.toInt()
private const val PINK = 0xFFEBA49C.toInt()

/** Every animal is squeezed from the same dumpling, then given what makes it itself. */
object Zoo {
    fun puppet(animal: Animal): Puppet = when (animal) {
        Animal.COW -> cow()
        Animal.PIG -> pig()
        Animal.SHEEP -> sheep()
        Animal.HORSE -> horse()
        Animal.ROOSTER -> rooster()
        Animal.DUCK -> duck()
        Animal.DOG -> dog()
        Animal.CAT -> cat()
        Animal.MOUSE -> mouse()
        Animal.FROG -> frog()
        Animal.OWL -> owl()
        Animal.MONKEY -> monkey()
        Animal.LION -> lion()
        Animal.ELEPHANT -> elephant()
        Animal.BEAR -> bear()
    }

    // --- shared lumps -------------------------------------------------------------------------------------------

    private fun clay(shape: Sdf, color: Long, puff: Float = 60f, press: Float = 1f, wear: Float = 1f) =
        Piece(shape, color.toInt(), puff, Stuff.CLAY, press, wear)

    private fun felt(shape: Sdf, color: Long) = Piece(shape, color.toInt(), 12f, Stuff.FELT, 0.18f)

    private fun bead(x: Float, y: Float, rx: Float, ry: Float = rx * 1.12f, color: Int = INK) =
        Piece(ell(x, y, rx, ry), color, minOf(rx, ry), Stuff.GLASS, 0.35f)

    private fun pair(shape: Sdf, make: (Sdf) -> Piece) = listOf(make(shape), make(mirror(shape)))

    /** A thin roll that hangs like a smile. */
    private fun arc(x: Float, y: Float, w: Float, drop: Float, r: Float) =
        snake(r, r, x - w, y, x - w * 0.62f, y + drop * 0.66f, x, y + drop, x + w * 0.62f, y + drop * 0.66f, x + w, y)

    /** A bead with a window in it: the little light is what makes it look alive. */
    private fun eye(x: Float, y: Float, r: Float) = listOf(
        bead(x, y, r),
        Piece(ell(x - r * 0.30f, y - r * 0.42f, r * 0.30f, r * 0.34f, -20f), 0xFFFFFFFF.toInt(), 6f, Stuff.CLAY, 0f, 0f),
        Piece(ball(x + r * 0.34f, y + r * 0.46f, r * 0.13f), 0xFFD9CBC6.toInt(), 4f, Stuff.CLAY, 0f, 0f),
    )

    /** Two bead eyes that can blink, and the closed lids that take their place. */
    private fun eyes(x: Float, y: Float, r: Float, lid: Long): List<Limb> = listOf(
        Limb(Part.EYES, 0f, y, eye(-x, y, r) + eye(x, y, r)),
        lids(x, y, r, lid),
    )

    private fun lids(x: Float, y: Float, r: Float, lid: Long): Limb {
        val line = arc(x, y - r * 0.10f, r * 1.25f, r * 0.62f, 6.5f)
        return Limb(Part.LIDS, 0f, y, pair(line) { clay(it, lid, 6f, 0.3f, 0f) })
    }

    private fun smile(y: Float, w: Float, drop: Float, color: Long, x: Float = 0f): Limb =
        Limb(Part.SMILE, x, y, listOf(clay(arc(x, y, w, drop, 7f), color, 7f, 0.25f, 0f)))

    /** The open mouth hangs from its upper edge, so it can grow with the voice. */
    private fun mouth(y: Float, w: Float, h: Float, x: Float = 0f): Limb {
        val hole = join(26f, ell(x, y + h * 0.42f, w, h * 0.62f), slab(x, y + h * 0.18f, w * 1.75f, h * 0.36f, h * 0.16f))
        return Limb(
            Part.MOUTH, x, y,
            listOf(
                Piece(hole, CAVE, 9f, Stuff.CLAY, 0.22f, 0f),
                Piece(both(ell(x, y + h * 0.90f, w * 0.72f, h * 0.42f), hole), TONGUE, 26f, Stuff.CLAY, 0.2f, 0.4f),
            ),
        )
    }

    private fun dumpling(color: Long, belly: Long?, rx: Float = 292f, ry: Float = 262f, more: List<Piece> = emptyList()): Limb {
        val pieces = mutableListOf(clay(join(120f, ell(0f, 742f, rx, ry), ell(0f, 610f, rx * 0.74f, 190f)), color, 200f, 1f, 1.2f))
        if (belly != null) pieces += felt(ell(0f, 772f, rx * 0.64f, ry * 0.68f), belly)
        return Limb(Part.BODY, 0f, 1000f, pieces + more)
    }

    private fun feet(color: Long, toe: Long? = null, x: Float = 150f): List<Limb> = listOf(-1f, 1f).map { side ->
        val pieces = mutableListOf(clay(ell(x * side, 952f, 104f, 62f), color, 62f))
        if (toe != null) pieces += clay(ell(x * side, 962f, 62f, 38f), toe, 26f, 0.3f)
        Limb(if (side < 0) Part.FOOT_LEFT else Part.FOOT_RIGHT, x * side, 990f, pieces)
    }

    private fun arms(color: Long, tip: Long? = null, r: Float = 54f): List<Limb> = listOf(-1f, 1f).map { side ->
        val pieces = mutableListOf(clay(snake(r * 0.92f, r * 1.12f, 214f * side, 636f, 284f * side, 700f, 288f * side, 796f), color, r))
        if (tip != null) pieces += clay(ell(286f * side, 820f, r * 0.98f, r * 0.74f, -6f * side), tip, r * 0.6f, 0.3f)
        Limb(if (side < 0) Part.ARM_LEFT else Part.ARM_RIGHT, 222f * side, 640f, pieces)
    }

    private fun ears(shape: Sdf, inner: Sdf?, color: Long, inside: Long, pivotX: Float, pivotY: Float, puff: Float = 50f): List<Limb> =
        listOf(false, true).map { right ->
            fun side(s: Sdf) = if (right) mirror(s) else s
            val pieces = mutableListOf(clay(side(shape), color, puff))
            if (inner != null) pieces += clay(side(inner), inside, 30f, 0.3f)
            Limb(if (right) Part.EAR_RIGHT else Part.EAR_LEFT, if (right) -pivotX else pivotX, pivotY, pieces)
        }

    private fun cheeks(x: Float, y: Float, color: Long, r: Float = 44f) =
        pair(ell(-x, y, r, r * 0.74f)) { clay(it, color, 18f, 0.12f, 0.4f) }

    private fun head(color: Long, rx: Float, ry: Float, y: Float, vararg more: Piece, puff: Float = 215f) =
        Limb(Part.HEAD, 0f, y + ry * 0.7f, listOf(clay(ell(0f, y, rx, ry), color, puff, 1f, 1.2f)) + more)

    // --- the fifteen --------------------------------------------------------------------------------------------

    private fun cow(): Puppet {
        val white = 0xFFF7EBDB
        val patch = 0xFF6E4B40
        val face = ell(0f, 365f, 288f, 262f)
        return Puppet(
            listOf(
                Limb(Part.TAIL, 250f, 820f, listOf(clay(snake(17f, 13f, 240f, 830f, 350f, 800f, 372f, 690f, 420f, 640f), white, 17f), clay(ell(430f, 618f, 34f, 50f, 25f), patch, 34f))),
            ) + feet(white, patch) + dumpling(
                white, PINK.toLong(),
                more = listOf(clay(both(ell(-262f, 640f, 118f, 96f, 24f), ell(0f, 735f, 284f, 255f)), patch, 26f, 0.2f)),
            ) + arms(white, patch) + ears(
                ell(-338f, 258f, 116f, 62f, 18f), ell(-342f, 264f, 76f, 34f, 18f), patch, PINK.toLong(), -238f, 262f,
            ) + head(
                white, 288f, 262f, 365f,
                clay(both(ell(152f, 262f, 176f, 178f, -20f), face), patch, 30f, 0.2f),
                clay(ell(0f, 492f, 236f, 146f), 0xFFF0B3A7, 120f, 0.8f),
            ) + Limb(
                Part.NOSE, 0f, 455f,
                pair(ell(-92f, 446f, 25f, 33f, 14f)) { clay(it, 0xFFB86F6B, 14f, 0.1f, 0f) },
            ) + smile(536f, 74f, 40f, 0xFF9C5753) + mouth(524f, 88f, 92f) + eyes(128f, 306f, 46f, 0xFF4A3029) + Limb(
                Part.TOP, 0f, 150f,
                pair(roll(-138f, 146f, -178f, 62f, 42f, 23f)) { clay(it, 0xFFE9C583, 40f) } +
                    clay(join(34f, ell(-48f, 134f, 60f, 46f, 20f), ell(40f, 128f, 66f, 50f, -16f), ell(0f, 166f, 62f, 48f)), patch, 46f),
            ),
            300f, 690f, 540f,
        )
    }

    private fun pig(): Puppet {
        val skin = 0xFFF2AFA8
        val deep = 0xFFE18D8B
        return Puppet(
            listOf(
                Limb(Part.TAIL, 250f, 800f, listOf(clay(snake(18f, 12f, 256f, 812f, 330f, 800f, 372f, 742f, 330f, 706f, 300f, 752f, 360f, 786f, 424f, 742f), deep, 16f))),
            ) + feet(skin, deep) + dumpling(skin, 0xFFF8CDC4) + arms(skin, deep) + ears(
                poly(34f, -262f, 224f, -236f, 70f, -92f, 158f), poly(16f, -238f, 196f, -222f, 104f, -132f, 160f), skin, deep, -170f, 190f, 44f,
            ) + head(skin, 296f, 262f, 372f, *cheeks(206f, 440f, 0xFFEE938F).toTypedArray()) + Limb(
                Part.NOSE, 0f, 430f,
                listOf(clay(ell(0f, 422f, 124f, 92f), deep, 40f, 0.9f)) + pair(ell(-42f, 420f, 21f, 32f)) { clay(it, 0xFFA7575B, 12f, 0.1f, 0f) },
            ) + smile(540f, 62f, 32f, 0xFFA9595C) + mouth(526f, 78f, 84f) + eyes(142f, 312f, 43f, 0xFF7C4146),
            338f, 690f, 540f,
        )
    }

    private fun sheep(): Puppet {
        val wool = 0xFFF8EFDF
        val face = 0xFF8D6C60
        val curls = ArrayList<Sdf>()
        val ring = 13
        for (i in 0 until ring) {
            val a = i * 6.2832f / ring - 1.571f
            curls += ball(kotlin.math.cos(a) * 252f, 350f + kotlin.math.sin(a) * 226f, 82f)
        }
        val fluff = ArrayList<Sdf>()
        for (i in 0 until 12) {
            val a = i * 6.2832f / 12
            fluff += ball(kotlin.math.cos(a) * 226f, 738f + kotlin.math.sin(a) * 190f, 88f)
        }
        val body = fluff.map { clay(it, wool, 78f, 0.35f) }
        return Puppet(
            feet(face) + Limb(Part.BODY, 0f, 1000f, body + clay(ell(0f, 740f, 224f, 196f), wool, 150f, 0.3f)) +
                arms(face, null, 46f) + Limb(Part.BACK, 0f, 540f, curls.map { clay(it, wool, 74f, 0.4f) }).let { back ->
                    listOf(Limb(Part.EAR_LEFT, 0f, 540f, back.pieces))
                } + ears(
                    ell(-300f, 352f, 104f, 54f, -24f), ell(-304f, 358f, 66f, 28f, -24f), face, PINK.toLong(), -214f, 320f,
                ).map { Limb(if (it.part == Part.EAR_LEFT) Part.EAR_LEFT else Part.EAR_RIGHT, it.pivotX, it.pivotY, it.pieces) } + Limb(
                    Part.HEAD, 0f, 540f,
                    listOf(clay(join(60f, ell(0f, 356f, 208f, 196f), ell(0f, 452f, 150f, 130f)), face, 170f, 1f, 1.1f)) + cheeks(138f, 440f, 0xFFB57F70, 36f),
                ) + Limb(
                    Part.NOSE, 0f, 450f,
                    listOf(clay(join(16f, ell(-22f, 446f, 30f, 20f, 18f), ell(22f, 446f, 30f, 20f, -18f), ell(0f, 460f, 18f, 18f)), 0xFF4C3631, 18f, 0.3f, 0.2f)),
                ) + smile(502f, 52f, 28f, 0xFF4C3631) + mouth(494f, 62f, 74f) + lightEyes(96f, 344f, 34f) + Limb(
                    Part.TOP, 0f, 200f,
                    listOf(ball(-112f, 196f, 66f), ball(112f, 196f, 66f), ball(0f, 158f, 80f), ball(-52f, 210f, 60f), ball(54f, 212f, 60f)).map { clay(it, wool, 62f, 0.5f) },
                ),
            352f, 720f, 510f,
        )
    }

    /** Eyes on a dark face need white around them. */
    private fun lightEyes(x: Float, y: Float, r: Float, lid: Long = 0xFF3B2925, white: Long = 0xFFFBF3E6): List<Limb> = listOf(
        Limb(
            Part.EYES, 0f, y,
            pair(ell(-x, y, r * 1.55f, r * 1.66f)) { clay(it, white, 30f, 0.3f, 0.1f) } + eye(-x * 0.93f, y + 3f, r) + eye(x * 0.93f, y + 3f, r),
        ),
        lids(x, y, r, lid),
    )

    private fun horse(): Puppet {
        val coat = 0xFFC98350
        val mane = 0xFF5E3A30
        val muzzle = 0xFFEBC6A0
        return Puppet(
            listOf(
                Limb(Part.TAIL, 240f, 780f, listOf(clay(join(20f, snake(46f, 24f, 246f, 790f, 350f, 760f, 392f, 850f, 372f, 950f), snake(36f, 18f, 246f, 780f, 380f, 730f, 440f, 810f, 446f, 900f)), mane, 40f))),
            ) + feet(coat, mane) + dumpling(coat, 0xFFDDA273) + arms(coat, mane) + Limb(
                Part.BACK, 0f, 420f,
                listOf(clay(join(26f, ball(-196f, 200f, 78f), ball(-250f, 300f, 78f), ball(-262f, 412f, 76f), ball(-240f, 516f, 66f)), mane, 70f), clay(join(26f, ball(196f, 200f, 78f), ball(250f, 300f, 78f), ball(262f, 412f, 76f), ball(240f, 516f, 66f)), mane, 70f)),
            ) + ears(
                poly(26f, -190f, 190f, -190f, 44f, -96f, 142f), poly(12f, -170f, 162f, -174f, 82f, -122f, 142f), coat, 0xFF8D5638, -140f, 180f, 40f,
            ) + Limb(
                Part.HEAD, 0f, 540f,
                listOf(
                    clay(join(120f, ell(0f, 318f, 222f, 210f), ell(0f, 476f, 184f, 156f)), coat, 180f, 1f, 1.2f),
                    clay(join(30f, ell(0f, 262f, 34f, 74f), ell(0f, 350f, 24f, 60f)), CREAM.toLong(), 22f, 0.2f, 0.6f),
                    clay(ell(0f, 508f, 196f, 132f), muzzle, 116f, 0.8f),
                ),
            ) + Limb(Part.NOSE, 0f, 470f, pair(ell(-82f, 462f, 22f, 29f, 20f)) { clay(it, 0xFF9A6A4E, 13f, 0.1f, 0f) }) +
                smile(548f, 68f, 36f, 0xFF8A5A42) + mouth(536f, 82f, 92f) + eyes(126f, 316f, 45f, 0xFF4A2B22) + Limb(
                    Part.TOP, 0f, 140f,
                    listOf(clay(join(24f, snake(50f, 24f, 0f, 118f, -40f, 170f, -84f, 214f), snake(52f, 26f, 6f, 108f, 24f, 176f, 14f, 238f), snake(46f, 22f, 20f, 118f, 76f, 158f, 92f, 206f)), mane, 44f, 0.8f)),
                ),
            336f, 720f, 552f,
        )
    }

    private fun rooster(): Puppet {
        val white = 0xFFF9EBD2
        val red = 0xFFDB5546
        val beak = 0xFFF0AE3E
        val teal = 0xFF2F6A68
        return Puppet(
            listOf(
                Limb(
                    Part.TAIL, 200f, 800f,
                    listOf(
                        clay(snake(46f, 34f, 200f, 800f, 380f, 740f, 440f, 600f, 420f, 520f), teal, 44f),
                        clay(snake(44f, 30f, 200f, 820f, 380f, 810f, 480f, 700f, 500f, 620f), red, 42f),
                        clay(snake(42f, 28f, 200f, 850f, 370f, 870f, 470f, 810f, 520f, 740f), beak, 40f),
                    ),
                ),
            ) + listOf(-1f, 1f).map { s ->
                Limb(if (s < 0) Part.FOOT_LEFT else Part.FOOT_RIGHT, 110f * s, 960f, listOf(clay(join(16f, roll(110f * s, 940f, 110f * s, 980f, 22f), roll(110f * s, 976f, 48f * s, 990f, 20f), roll(110f * s, 976f, 114f * s, 996f, 20f), roll(110f * s, 976f, 176f * s, 990f, 20f)), beak, 20f)))
            } + Limb(
                Part.BODY, 0f, 1000f,
                listOf(clay(join(170f, ell(0f, 730f, 284f, 236f), ell(0f, 520f, 190f, 190f)), white, 200f, 1f, 1.2f), felt(ell(0f, 786f, 170f, 146f), 0xFFFFF9EC)),
            ) + wings(teal, 0f) + head(white, 226f, 214f, 356f, *cheeks(150f, 420f, 0xFFF1B49A, 38f).toTypedArray(), puff = 180f) + Limb(
                Part.NOSE, 0f, 470f,
                pair(ell(-26f, 512f, 30f, 52f, 8f)) { clay(it, red, 28f, 0.5f) },
            ) + Limb(Part.MOUTH, 0f, 420f, listOf(clay(ell(0f, 452f, 50f, 38f), 0xFFC87A2C, 30f, 0.4f, 0.4f))) +
                Limb(Part.SMILE, 0f, 420f, emptyList()) + eyes(102f, 338f, 42f, 0xFF5C4036) + Limb(
                    Part.TOP, 0f, 200f,
                    listOf(
                        clay(join(18f, ball(-72f, 146f, 52f), ball(4f, 104f, 64f), ball(80f, 146f, 50f), ell(0f, 186f, 92f, 40f)), red, 54f, 0.7f),
                        clay(poly(20f, -52f, 398f, 52f, 398f, 0f, 442f), beak, 44f, 0.8f, 0.5f),
                    ),
                ),
            330f, 640f, 440f,
        )
    }

    private fun wings(color: Long, y: Float): List<Limb> = listOf(-1f, 1f).map { s ->
        Limb(
            if (s < 0) Part.ARM_LEFT else Part.ARM_RIGHT, 226f * s, 640f + y,
            listOf(clay(join(20f, ell(268f * s, 740f + y, 72f, 132f, 16f * -s), ball(312f * s, 838f + y, 40f), ball(262f * s, 860f + y, 40f)), color, 62f)),
        )
    }

    private fun duck(): Puppet {
        val down = 0xFFF7CC55
        val bill = 0xFFEE8D3F
        return Puppet(
            listOf(Limb(Part.TAIL, 230f, 830f, listOf(clay(snake(54f, 20f, 236f, 830f, 330f, 790f, 384f, 700f), down, 48f)))) + listOf(-1f, 1f).map { s ->
                Limb(if (s < 0) Part.FOOT_LEFT else Part.FOOT_RIGHT, 132f * s, 960f, listOf(clay(join(26f, ball(76f * s, 974f, 28f), ball(134f * s, 980f, 32f), ball(194f * s, 974f, 28f), ell(134f * s, 956f, 70f, 34f)), bill, 32f)))
            } + dumpling(down, 0xFFFDE49A, 300f, 250f) + wings(0xFFECB437, 0f) +
                head(down, 262f, 240f, 356f, *cheeks(188f, 420f, 0xFFF3A54E, 42f).toTypedArray()) +
                Limb(Part.MOUTH, 0f, 448f, listOf(Piece(ell(0f, 474f, 104f, 50f), CAVE, 12f, Stuff.CLAY, 0.4f, 0f), clay(ell(0f, 494f, 98f, 40f), 0xFFD97428, 30f, 0.2f, 0.5f))) +
                Limb(Part.SMILE, 0f, 448f, emptyList()) + Limb(
                    Part.NOSE, 0f, 430f,
                    listOf(clay(join(50f, ell(0f, 418f, 88f, 54f), ell(0f, 448f, 140f, 36f)), bill, 44f, 1f, 0.7f)) + pair(ell(-30f, 402f, 9f, 13f)) { clay(it, 0xFFA85A22, 8f, 0f, 0f) },
                ) + eyes(122f, 312f, 46f, 0xFF7A5320) + Limb(
                    Part.TOP, 0f, 130f, listOf(clay(join(16f, snake(26f, 14f, 0f, 140f, -8f, 90f, -48f, 62f), snake(28f, 14f, 6f, 140f, 14f, 76f, 58f, 50f)), down, 24f, 0.5f)),
                ),
            330f, 650f, 480f,
        )
    }

    private fun dog(): Puppet {
        val coat = 0xFFE3AE73
        val ear = 0xFF8C5A41
        return Puppet(
            listOf(Limb(Part.TAIL, 240f, 820f, listOf(clay(snake(42f, 28f, 236f, 830f, 340f, 800f, 392f, 700f, 372f, 620f), coat, 38f)))) +
                feet(coat, CREAM.toLong()) + dumpling(coat, CREAM.toLong()) + arms(coat, CREAM.toLong()) +
                head(
                    coat, 280f, 252f, 360f,
                    clay(both(ell(-136f, 286f, 126f, 140f, 14f), ell(0f, 360f, 276f, 248f)), ear, 30f, 0.2f),
                    clay(join(50f, ell(-62f, 474f, 104f, 86f), ell(62f, 474f, 104f, 86f), ell(0f, 420f, 70f, 76f)), CREAM.toLong(), 84f, 0.7f),
                ) + ears(
                    join(40f, ell(-262f, 262f, 74f, 96f, 26f), ell(-318f, 402f, 78f, 142f, 10f)), null, ear, ear, -224f, 210f, 66f,
                ).map { Limb(it.part, it.pivotX, it.pivotY, it.pieces) } + Limb(
                    Part.NOSE, 0f, 420f, listOf(Piece(join(24f, ell(0f, 408f, 62f, 40f), ell(0f, 428f, 38f, 34f)), INK, 38f, Stuff.GLASS, 0.6f)),
                ) + Limb(
                    Part.SMILE, 0f, 470f,
                    listOf(clay(join(4f, snake(7f, 7f, 0f, 462f, 0f, 494f, -34f, 520f, -78f, 500f), snake(7f, 7f, 0f, 462f, 0f, 494f, 34f, 520f, 78f, 500f)), 0xFF6B4436, 7f, 0.25f, 0f)),
                ) + mouth(506f, 74f, 92f) + eyes(134f, 318f, 45f, 0xFF573628),
            350f, 740f, 520f,
        )
    }

    private fun cat(): Puppet {
        val fur = 0xFF8F9DB4
        val dark = 0xFF66738C
        val whisk = 0xFFF5EDE0
        return Puppet(
            listOf(Limb(Part.TAIL, 230f, 860f, listOf(clay(snake(42f, 34f, 220f, 880f, 372f, 890f, 430f, 770f, 372f, 660f, 430f, 570f), fur, 38f), clay(snake(37f, 33f, 392f, 640f, 398f, 600f, 432f, 566f), whisk, 34f, 0.2f)))) +
                feet(fur, whisk) + dumpling(fur, whisk) + arms(fur, whisk) + ears(
                    poly(30f, -240f, 260f, -232f, 66f, -80f, 160f), poly(12f, -214f, 218f, -212f, 108f, -124f, 162f), fur, PINK.toLong(), -160f, 210f, 44f,
                ) + head(
                    fur, 290f, 246f, 370f,
                    clay(roll(0f, 164f, 0f, 236f, 20f, 13f), dark, 18f, 0.15f, 0.4f),
                    clay(roll(-62f, 172f, -50f, 226f, 17f, 11f), dark, 15f, 0.15f, 0.4f),
                    clay(roll(62f, 172f, 50f, 226f, 17f, 11f), dark, 15f, 0.15f, 0.4f),
                    clay(join(30f, ell(-56f, 474f, 88f, 68f), ell(56f, 474f, 88f, 68f)), whisk, 64f, 0.6f),
                    *pair(snake(6f, 3.5f, -150f, 462f, -236f, 446f, -318f, 452f)) { clay(it, whisk, 5f, 0.3f, 0f) }.toTypedArray(),
                    *pair(snake(6f, 3.5f, -148f, 494f, -232f, 502f, -306f, 528f)) { clay(it, whisk, 5f, 0.3f, 0f) }.toTypedArray(),
                ) + Limb(Part.NOSE, 0f, 430f, listOf(clay(join(14f, ell(-15f, 424f, 22f, 16f, 14f), ell(15f, 424f, 22f, 16f, -14f), ell(0f, 436f, 14f, 14f)), 0xFFE08F8C, 16f, 0.4f, 0.2f))) +
                Limb(
                    Part.SMILE, 0f, 470f,
                    listOf(clay(join(4f, snake(6.5f, 6.5f, 0f, 452f, -4f, 480f, -34f, 496f, -64f, 480f), snake(6.5f, 6.5f, 0f, 452f, 4f, 480f, 34f, 496f, 64f, 480f)), 0xFF5A5F72, 6.5f, 0.25f, 0f)),
                ) + mouth(484f, 58f, 78f) + eyes(142f, 340f, 47f, 0xFF444D63),
            330f, 710f, 500f,
        )
    }

    private fun mouse(): Puppet {
        val fur = 0xFFB9A9C6
        val pink = 0xFFF0B8B4
        return Puppet(
            listOf(Limb(Part.TAIL, 220f, 890f, listOf(clay(snake(17f, 9f, 210f, 910f, 340f, 930f, 420f, 850f, 380f, 760f, 450f, 690f), pink, 15f)))) +
                feet(pink) + dumpling(fur, 0xFFF1E6EC, 270f, 246f) + arms(fur, pink, 46f) + ears(
                    ball(-248f, 176f, 148f), ball(-250f, 184f, 102f), fur, pink, -180f, 270f, 62f,
                ) + Limb(
                    Part.HEAD, 0f, 540f,
                    listOf(clay(join(110f, ell(0f, 372f, 256f, 218f), ell(0f, 476f, 120f, 92f)), fur, 180f, 1f, 1.2f)) + cheeks(172f, 440f, 0xFFE5A3AE, 40f) +
                        pair(snake(5f, 3f, -92f, 480f, -180f, 474f, -262f, 490f)) { clay(it, 0xFF786987, 4f, 0.2f, 0f) } +
                        pair(snake(5f, 3f, -90f, 502f, -172f, 516f, -240f, 548f)) { clay(it, 0xFF786987, 4f, 0.2f, 0f) },
                ) + Limb(Part.NOSE, 0f, 450f, listOf(clay(ell(0f, 448f, 42f, 34f), 0xFFE0777F, 32f, 0.6f, 0.2f))) +
                smile(508f, 40f, 24f, 0xFF76607F) + mouth(500f, 46f, 62f) + eyes(112f, 348f, 47f, 0xFF5B4A68),
            318f, 760f, 505f,
        )
    }

    private fun frog(): Puppet {
        val skin = 0xFF86B95F
        val belly = 0xFFE4E8AE
        val deep = 0xFF5F9148
        return Puppet(
            feet(deep, null, 190f) + dumpling(skin, belly, 306f, 236f) + arms(skin, deep, 46f) + Limb(
                Part.HEAD, 0f, 560f,
                listOf(clay(join(70f, ell(0f, 426f, 318f, 206f), ball(-168f, 246f, 104f), ball(168f, 246f, 104f)), skin, 170f, 1f, 1.2f)) + cheeks(234f, 462f, 0xFFEFA184, 42f) + listOf(
                    clay(ell(-20f, 300f, 20f, 15f), deep, 12f, 0.1f, 0.2f), clay(ell(34f, 276f, 15f, 12f), deep, 10f, 0.1f, 0.2f),
                ),
            ) + Limb(Part.NOSE, 0f, 400f, pair(ell(-30f, 392f, 9f, 11f)) { clay(it, 0xFF4D7A3B, 8f, 0f, 0f) }) +
                Limb(Part.SMILE, 0f, 470f, listOf(clay(snake(8f, 8f, -176f, 446f, -100f, 496f, 0f, 512f, 100f, 496f, 176f, 446f), 0xFF44702F, 8f, 0.25f, 0f))) +
                mouth(462f, 142f, 116f) + lightEyes(168f, 238f, 42f, 0xFF3F682C, 0xFFFFFBEA),
            352f, 720f, 490f,
        )
    }

    private fun owl(): Puppet {
        val plum = 0xFF7F6C9C
        val deep = 0xFF5F4E7C
        val cream = 0xFFF4E4CB
        val chest = listOf(-78f to 712f, 0f to 706f, 78f to 712f, -40f to 772f, 40f to 772f, 0f to 832f)
            .map { (x, y) -> clay(ell(x, y, 30f, 23f), 0xFFDDBF9E, 16f, 0.2f, 0.5f) }
        return Puppet(
            listOf(-1f, 1f).map { s ->
                Limb(if (s < 0) Part.FOOT_LEFT else Part.FOOT_RIGHT, 100f * s, 960f, listOf(clay(join(14f, ell(62f * s, 976f, 26f, 32f), ell(106f * s, 980f, 26f, 34f), ell(150f * s, 976f, 26f, 32f)), 0xFFEBA545, 26f)))
            } + Limb(Part.BODY, 0f, 1000f, listOf(clay(join(140f, ell(0f, 716f, 300f, 258f), ell(0f, 560f, 250f, 190f)), plum, 200f, 1f, 1.2f), felt(ell(0f, 768f, 190f, 176f), cream)) + chest) +
                wings(deep, -10f) + ears(poly(28f, -258f, 270f, -262f, 92f, -120f, 180f), null, deep, deep, -190f, 220f, 44f) +
                head(
                    plum, 288f, 246f, 368f,
                    *pair(ball(-122f, 366f, 132f)) { clay(it, cream, 40f, 0.5f) }.toTypedArray(),
                    clay(poly(20f, -52f, 176f, 52f, 176f, 0f, 262f), deep, 34f, 0.5f),
                ) + Limb(Part.MOUTH, 0f, 432f, listOf(clay(ell(0f, 470f, 30f, 34f), 0xFFC07A2A, 24f, 0.4f, 0.3f))) + Limb(Part.SMILE, 0f, 440f, emptyList()) +
                Limb(Part.EYES, 0f, 360f, listOf(clay(ball(-116f, 362f, 76f), 0xFFF2B94B, 30f, 0.35f, 0.2f), clay(ball(116f, 362f, 76f), 0xFFF2B94B, 30f, 0.35f, 0.2f)) + eye(-110f, 364f, 50f) + eye(110f, 364f, 50f)) +
                lids(116f, 362f, 50f, 0xFF5F4E7C) + Limb(Part.TOP, 0f, 430f, listOf(clay(poly(18f, -32f, 414f, 32f, 414f, 0f, 474f), 0xFFEDA440, 34f, 0.8f, 0.4f))),
            345f, 690f, 470f,
        )
    }

    private fun monkey(): Puppet {
        val fur = 0xFF93604A
        val face = 0xFFF1C9A2
        return Puppet(
            listOf(Limb(Part.TAIL, 220f, 880f, listOf(clay(snake(26f, 20f, 210f, 890f, 360f, 900f, 440f, 790f, 420f, 660f, 340f, 640f, 330f, 710f, 384f, 722f), fur, 24f)))) +
                feet(fur, face) + dumpling(fur, face, 270f, 250f) + arms(fur, face, 48f) + ears(
                    ball(-288f, 350f, 96f), ball(-290f, 352f, 60f), fur, face, -220f, 360f, 58f,
                ) + head(
                    fur, 270f, 254f, 356f,
                    clay(join(46f, ball(-82f, 324f, 100f), ball(82f, 324f, 100f), ell(0f, 460f, 184f, 116f)), face, 80f, 0.5f),
                    *cheeks(140f, 452f, 0xFFEBA084, 38f).toTypedArray(),
                ) + Limb(Part.NOSE, 0f, 420f, pair(ell(-17f, 418f, 11f, 14f, 18f)) { clay(it, 0xFF9A664C, 9f, 0f, 0f) }) +
                smile(486f, 88f, 42f, 0xFF8A553F) + mouth(474f, 96f, 98f) + eyes(84f, 332f, 45f, 0xFF5B392B) + Limb(
                    Part.TOP, 0f, 130f, listOf(clay(join(18f, snake(30f, 13f, -8f, 132f, -30f, 80f, -74f, 62f), snake(32f, 14f, 4f, 130f, 16f, 70f, 62f, 40f)), fur, 28f, 0.5f)),
                ),
            338f, 720f, 498f,
        )
    }

    private fun lion(): Puppet {
        val coat = 0xFFF1B95B
        val mane = 0xFFBE6237
        val petals = (0 until 14).map { i ->
            val a = i * 6.2832f / 14
            val c = kotlin.math.cos(a)
            val s = kotlin.math.sin(a)
            clay(roll(c * 190f, 362f + s * 176f, c * 306f, 362f + s * 276f, 64f, 60f), if (i % 2 == 0) mane else 0xFFA9502C, 58f, 0.5f)
        }
        return Puppet(
            listOf(Limb(Part.TAIL, 230f, 850f, listOf(clay(snake(22f, 18f, 220f, 870f, 360f, 880f, 430f, 780f, 410f, 690f), coat, 20f), clay(join(20f, ball(410f, 650f, 46f), ball(420f, 604f, 30f)), mane, 42f)))) +
                feet(coat, CREAM.toLong()) + dumpling(coat, 0xFFFBE3AE) + arms(coat, CREAM.toLong()) +
                Limb(Part.EAR_LEFT, 0f, 560f, petals) + Limb(
                    Part.EAR_RIGHT, 0f, 560f,
                    pair(ball(-190f, 172f, 66f)) { clay(it, coat, 50f, 0.8f) } + pair(ball(-190f, 178f, 36f)) { clay(it, 0xFFCB7A45, 20f, 0.3f) },
                ) + head(
                    coat, 246f, 226f, 372f,
                    clay(join(36f, ell(-58f, 462f, 92f, 74f), ell(58f, 462f, 92f, 74f)), CREAM.toLong(), 70f, 0.6f),
                    *cheeks(180f, 426f, 0xFFE99A5A, 34f).toTypedArray(),
                ) + Limb(Part.NOSE, 0f, 410f, listOf(clay(join(18f, ell(-20f, 408f, 36f, 24f, 12f), ell(20f, 408f, 36f, 24f, -12f), ell(0f, 424f, 22f, 22f)), 0xFF7A3F34, 24f, 0.5f, 0.2f))) + Limb(
                    Part.SMILE, 0f, 460f,
                    listOf(clay(join(4f, snake(7f, 7f, 0f, 442f, -4f, 472f, -36f, 492f, -72f, 474f), snake(7f, 7f, 0f, 442f, 4f, 472f, 36f, 492f, 72f, 474f)), 0xFF7A3F34, 7f, 0.25f, 0f)),
                ) + mouth(476f, 76f, 96f) + eyes(112f, 334f, 42f, 0xFF7A4A24),
            366f, 800f, 495f,
        )
    }

    private fun elephant(): Puppet {
        val skin = 0xFF93AABF
        val inner = 0xFFE9B7B3
        val deep = 0xFF6F88A0
        return Puppet(
            listOf(Limb(Part.TAIL, 240f, 820f, listOf(clay(snake(14f, 10f, 240f, 830f, 340f, 810f, 380f, 890f), skin, 12f), clay(ell(386f, 906f, 20f, 32f), deep, 18f)))) +
                feet(skin, 0xFFF3E9DA) + dumpling(skin, 0xFFB4C6D4) + arms(skin, null, 58f) + ears(
                    join(60f, ell(-338f, 300f, 158f, 196f, 8f), ell(-300f, 420f, 110f, 110f)), join(50f, ell(-344f, 308f, 104f, 136f, 8f), ell(-312f, 410f, 66f, 66f)), skin, inner, -210f, 310f, 60f,
                ) + head(skin, 256f, 250f, 344f, *cheeks(170f, 424f, inner, 40f).toTypedArray()) + mouth(486f, 74f, 84f) + Limb(Part.SMILE, 0f, 490f, emptyList()) +
                Limb(
                    Part.NOSE, 0f, 400f,
                    listOf(
                        clay(roll(-92f, 476f, -122f, 540f, 25f, 14f), 0xFFFBF2E2, 22f, 0.5f), clay(roll(92f, 476f, 122f, 540f, 25f, 14f), 0xFFFBF2E2, 22f, 0.5f),
                        clay(join(30f, snake(82f, 46f, 0f, 400f, 0f, 500f, 6f, 600f, 56f, 672f, 138f, 662f), ball(152f, 640f, 40f)), skin, 74f, 1f),
                    ) + listOf(500f, 548f, 596f).mapIndexed { i, y -> clay(snake(5f, 5f, -46f + i * 5, y - 6, 2f + i * 2, y + 10, 50f - i * 4, y - 6), deep, 5f, 0f, 0f) },
                ) + eyes(136f, 332f, 41f, 0xFF465C73) + Limb(
                    Part.TOP, 0f, 100f, listOf(clay(join(10f, snake(15f, 7f, -4f, 104f, -18f, 66f, -46f, 48f), snake(15f, 7f, 6f, 102f, 14f, 58f, 38f, 34f)), deep, 13f, 0.3f)),
                ),
            352f, 860f, 520f,
        )
    }

    private fun bear(): Puppet {
        val fur = 0xFF7B5347
        val pale = 0xFFE3BF98
        return Puppet(
            feet(fur, pale) + dumpling(fur, 0xFF9C7160) + arms(fur, null, 60f) + ears(
                ball(-196f, 168f, 90f), ball(-196f, 176f, 52f), fur, pale, -160f, 230f, 58f,
            ) + head(
                fur, 292f, 256f, 366f, clay(ell(0f, 468f, 138f, 104f), pale, 90f, 0.7f), *cheeks(202f, 432f, 0xFFB5705E, 40f).toTypedArray(),
            ) + Limb(Part.NOSE, 0f, 420f, listOf(Piece(join(20f, ell(0f, 420f, 54f, 34f), ell(0f, 436f, 30f, 28f)), INK, 32f, Stuff.GLASS, 0.5f))) + Limb(
                Part.SMILE, 0f, 480f,
                listOf(clay(join(4f, snake(7f, 7f, 0f, 462f, -3f, 488f, -30f, 506f, -62f, 490f), snake(7f, 7f, 0f, 462f, 3f, 488f, 30f, 506f, 62f, 490f)), 0xFF553329, 7f, 0.25f, 0f)),
            ) + mouth(490f, 66f, 84f) + eyes(130f, 330f, 43f, 0xFF3E2620),
            334f, 700f, 510f,
        )
    }
}
