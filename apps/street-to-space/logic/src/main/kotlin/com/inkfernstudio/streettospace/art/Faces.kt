package com.inkfernstudio.streettospace.art

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class Hair { SHORT, BUN, LONG, BALD, CURLS, SIDE, SPIKES, BOB, FLAME }
class Head(val skin: Long, val hair: Long, val cut: Hair, val shirt: Long, val back: Long, val glasses: Boolean = false, val beard: Boolean = false, val stache: Boolean = false, val hat: Int = 0, val wide: Float = 1f, val old: Boolean = false)

/** Portraits, drawn from a few soft shapes. Mood goes from -1, cross, to 1, glad. */
object Faces {
    /** In the order of PEOPLE. */
    val cast = listOf(
        Head(0xC98B5E, 0x2A2040, Hair.BOB, 0xFFC233, 0x1FA8A0, glasses = true), // Nila
        Head(0xF6CDB0, 0xD9D6E8, Hair.BUN, 0x7B4BC4, 0xFFB7C9, old = true, wide = 1.05f), // Mrs Plum
        Head(0xF2B48A, 0x8E4A2C, Hair.BALD, 0x3566D6, 0xFFD98A, stache = true, wide = 1.12f), // Mayor Pike
        Head(0xF8DCC8, 0x3A3560, Hair.LONG, 0xD4315C, 0xB9A6FF, hat = 1), // Dame Odette
        Head(0x8A5A3C, 0x3A3044, Hair.SHORT, 0x2F6B4F, 0xE6D27A, hat = 2, wide = 1.06f), // Governor Brock
        Head(0xF0D2BA, 0xE9E7F4, Hair.SIDE, 0x2B2A5C, 0x8FA3C7, stache = true, old = true), // Sterling Crane
        Head(0xE8B08A, 0xF08A3C, Hair.CURLS, 0xF8F6FF, 0x34347A, glasses = true), // Dr Io Marsh
        Head(0xFFD66B, 0xFF9A2E, Hair.FLAME, 0xFFF3C9, 0x5A2A7A), // The Keeper
        Head(0xF2B48A, 0x5A3A28, Hair.SHORT, 0x45B36B, 0xBFE6F7, beard = true), // Tomas
        Head(0x9C6B43, 0x2A2040, Hair.CURLS, 0xFF7F66, 0xFFE2A8), // Bea
        Head(0xE8BC9C, 0xE9E7F4, Hair.BALD, 0x7A6A5A, 0xB8D8A8, beard = true, old = true, hat = 3), // Old Finn
        Head(0xB87A4E, 0x241A30, Hair.LONG, 0x1FA8A0, 0xFFD0B8), // Priya
        Head(0xF6C9A2, 0xC9703A, Hair.BUN, 0x3566D6, 0xCFD3E6, hat = 4), // Officer Dunn
        Head(0x7A4C32, 0x241A30, Hair.SPIKES, 0xF0553F, 0x9FE0D0), // Zuri
        Head(0xF0D2BA, 0x4A4460, Hair.SIDE, 0x4A4460, 0xD5C8E8, glasses = true, wide = .94f), // Mr Lomax
        Head(0xF6C9A2, 0xF0A23C, Hair.SPIKES, 0x4AA8F0, 0xFFF0B8, wide = .96f), // Kit
    )
    private val skins = listOf<Long>(0xF6CDB0, 0xF2B48A, 0xC98B5E, 0x9C6B43, 0x7A4C32, 0xE8B08A)
    private val hairs = listOf<Long>(0x2A2040, 0x5A3A28, 0xC9703A, 0xF0A23C, 0x241A30, 0x8E4A2C, 0x4A4460)
    private val shirts = listOf<Long>(0xF0553F, 0x1FA8A0, 0xFFC233, 0x3566D6, 0x45B36B, 0xFF8FB4)
    private val backs = listOf<Long>(0xBFE6F7, 0xFFE2A8, 0xFFD0D8, 0xC8F0D0, 0xD9CCF8)

    /** Heirs and managers: anybody else, always the same face for the same number. */
    fun anyone(n: Int): Head { val m = n + 3; val cut = listOf(Hair.SHORT, Hair.BOB, Hair.CURLS, Hair.SIDE, Hair.LONG, Hair.SPIKES, Hair.BUN)[m * 5 % 7]; return Head(skins[m * 7 % 6], hairs[m * 3 % 7], cut, shirts[m * 5 % 6], backs[m % 5], glasses = m % 5 == 1, beard = m % 7 == 2 && cut != Hair.LONG && cut != Hair.BUN) }

    fun draw(p: Pen, h: Head, cx: Float, cy: Float, r: Float, mood: Float = .5f, blink: Boolean = false, back: Boolean = true) {
        val skin = rgb(h.skin); val hair = rgb(h.hair); val shirt = rgb(h.shirt); val w = h.wide; val ink = rgb(0x2E2850)
        fun x(v: Float) = cx + v * r
        fun y(v: Float) = cy + v * r
        fun o(c: Int, a: Float, b: Float, q: Float, s: Float) = p.oval(c, x(a), y(b), q * r, s * r)
        fun soft(c: Int, vararg v: Float) = p.blob(c, *FloatArray(v.size) { if (it % 2 == 0) x(v[it]) else y(v[it]) })
        if (back) { o(rgb(h.back), 0f, 0f, 1f, 1f); if (h.cut == Hair.FLAME) p.glow(rgb(0xFFC233).alpha(.7f), cx, cy, r) }
        // Hair behind
        when (h.cut) {
            Hair.LONG -> soft(hair, -.52f * w, -.35f, 0f, -.72f, .52f * w, -.35f, .60f * w, .3f, .5f * w, .72f, -.5f * w, .72f, -.60f * w, .3f)
            Hair.BOB -> soft(hair, -.56f * w, -.3f, 0f, -.74f, .56f * w, -.3f, .60f * w, .14f, .42f * w, .34f, -.42f * w, .34f, -.60f * w, .14f)
            Hair.CURLS -> for (n in 0..9) { val a = PI * (.92 + n * .13); o(hair.light(n % 2 * .08f), (cos(a) * .5 * w).toFloat(), -.12f + (sin(a) * .5).toFloat(), .22f, .22f) }
            Hair.FLAME -> for (n in 0..12) { val a = PI * 2 * n / 13; o(rgb(if (n % 2 == 0) 0xFFB02E else 0xFF8A2E), (cos(a) * .52).toFloat(), -.06f + (sin(a) * .56).toFloat(), .2f, .2f) }
            Hair.BUN -> { o(hair, 0f, -.70f, .24f, .22f); o(hair.light(.15f), -.05f, -.74f, .13f, .1f) }
            else -> Unit
        }
        // Shoulders inside the round frame
        soft(shirt, -.70f, .74f, -.5f, .52f, -.18f, .42f, .18f, .42f, .5f, .52f, .70f, .74f, .42f, .93f, 0f, 1f, -.42f, .93f)
        soft(skin.dark(.14f), -.15f, .2f, .15f, .2f, .18f, .46f, 0f, .56f, -.18f, .46f)
        if (h.shirt == 0x2B2A5CL || h.shirt == 0x4A4460L || h.shirt == 0x3566D6L) { p.poly(rgb(0xF8F6FF), x(-.16f), y(.45f), x(.16f), y(.45f), x(0f), y(.82f)); p.poly(rgb(0xF0553F), x(-.05f), y(.54f), x(.05f), y(.54f), x(.08f), y(.8f), x(0f), y(.9f), x(-.08f), y(.8f)) }
        // Head
        for (s in listOf(-1f, 1f)) { o(skin.dark(.08f), s * .45f * w, .0f, .09f, .12f) }
        soft(skin, -.44f * w, -.22f, -.26f * w, -.5f, .26f * w, -.5f, .44f * w, -.22f, .41f * w, .14f, .2f * w, .38f, -.2f * w, .38f, -.41f * w, .14f)
        o(rgb(0xFF6F61).alpha(.28f), -.27f * w, .12f, .1f, .07f); o(rgb(0xFF6F61).alpha(.28f), .27f * w, .12f, .1f, .07f)
        if (h.beard) { soft(hair, -.43f * w, .0f, -.36f * w, .14f, -.14f, .15f, .14f, .15f, .36f * w, .14f, .43f * w, .0f, .38f * w, .32f, .0f, .54f, -.38f * w, .32f) }
        // Hair in front
        when (h.cut) {
            Hair.SHORT -> soft(hair, -.47f * w, -.1f, -.48f * w, -.42f, -.2f * w, -.64f, .24f * w, -.62f, .48f * w, -.4f, .47f * w, -.1f, .38f * w, -.3f, 0f, -.36f, -.38f * w, -.3f)
            Hair.SIDE -> soft(hair, -.47f * w, -.06f, -.48f * w, -.42f, -.1f * w, -.66f, .4f * w, -.54f, .48f * w, -.1f, .40f * w, -.26f, -.1f, -.4f, -.36f * w, -.26f)
            Hair.BOB, Hair.LONG -> soft(hair, -.49f * w, -.02f, -.47f * w, -.42f, 0f, -.66f, .47f * w, -.42f, .49f * w, -.02f, .36f * w, -.24f, .1f, -.36f, -.2f * w, -.24f, -.38f * w, -.14f)
            Hair.BUN -> soft(hair, -.47f * w, -.08f, -.46f * w, -.44f, 0f, -.62f, .46f * w, -.44f, .47f * w, -.08f, .34f * w, -.32f, 0f, -.42f, -.34f * w, -.32f)
            Hair.CURLS -> for (n in 0..5) o(hair.light(n % 2 * .08f), (-.36f + n * .145f) * w, -.44f - (if (n in 1..4) .07f else 0f), .15f, .14f)
            Hair.SPIKES -> { soft(hair, -.47f * w, -.12f, -.46f * w, -.42f, 0f, -.56f, .46f * w, -.42f, .47f * w, -.12f, .34f * w, -.3f, 0f, -.36f, -.34f * w, -.3f); for (n in 0..4) p.poly(hair, x((-.42f + n * .18f) * w), y(-.40f), x((-.34f + n * .19f) * w), y(-.78f + kotlin.math.abs(n - 2) * .06f), x((-.2f + n * .17f) * w), y(-.42f)) }
            else -> Unit
        }
        when (h.hat) {
            1 -> { o(rgb(0xD4315C).dark(.2f), .02f, -.46f, .72f, .16f); soft(rgb(0xD4315C), -.38f, -.48f, -.3f, -.82f, .3f, -.86f, .4f, -.48f, 0f, -.42f); o(rgb(0xFFC233), .32f, -.54f, .12f, .12f) }
            2 -> { p.round(rgb(0x2F6B4F), x(-.44f), y(-.78f), x(.44f), y(-.44f), r * .14f); o(rgb(0x1E4A36), 0f, -.44f, .54f, .09f); World.star(p, rgb(0xFFC233), x(0f), y(-.61f), r * .11f) }
            3 -> { soft(rgb(0x8A7A5A), -.5f, -.3f, -.42f, -.62f, 0f, -.8f, .42f, -.62f, .5f, -.3f, 0f, -.4f); o(rgb(0x6A5A3E), 0f, -.36f, .54f, .08f); o(rgb(0x6A5A3E), .02f, -.8f, .07f, .05f) }
            4 -> { soft(rgb(0x2B4EB0), -.5f, -.4f, -.46f, -.7f, 0f, -.8f, .46f, -.7f, .5f, -.4f, 0f, -.46f); o(rgb(0x1E2F6E), 0f, -.38f, .42f, .1f); World.star(p, rgb(0xFFC233), x(0f), y(-.6f), r * .1f) }
        }
        // Eyes, brows
        for (s in listOf(-1f, 1f)) {
            val ex = s * .18f * w
            if (blink || mood > .92f) p.line(ink, .045f * r, x(ex - .07f), y(.0f), x(ex), y(if (mood > .92f) -.05f else .01f), x(ex + .07f), y(.0f))
            else { o(rgb(0xFFFFFF), ex, -.03f, .085f, .1f); o(ink, ex + .01f, -.02f, .055f, .07f); o(rgb(0xFFFFFF), ex + .03f, -.05f, .02f, .02f) }
            p.line(if (h.cut == Hair.BALD || h.old) rgb(0x9A93B0) else hair.dark(.2f), .045f * r, x(ex - s * .09f), y(-.17f + (if (mood < 0) .05f * -mood else -.03f)), x(ex + s * .09f), y(-.17f - (if (mood < 0) .05f else 0f)))
            if (h.glasses) { ring(p, rgb(0x3A3560), x(ex), y(-.02f), .145f * r, .035f * r) }
        }
        if (h.glasses) p.line(rgb(0x3A3560), .035f * r, x(-.04f * w), y(-.03f), x(.04f * w), y(-.03f))
        soft(skin.dark(.16f), -.03f, .03f, .03f, .03f, .065f, .12f, 0f, .145f, -.065f, .12f)
        if (h.old) { p.line(skin.dark(.18f), .02f * r, x(-.34f * w), y(.05f), x(-.29f * w), y(.08f)); p.line(skin.dark(.18f), .02f * r, x(.34f * w), y(.05f), x(.29f * w), y(.08f)) }
        if (h.stache) { val c = if (h.old) rgb(0xE9E7F4) else hair; soft(c, 0f, .15f, .16f, .15f, .27f, .24f, .12f, .24f, 0f, .2f, -.12f, .24f, -.27f, .24f, -.16f, .15f) }
        val my = if (h.stache) .28f else .24f
        if (mood > .7f && !h.stache) { p.poly(rgb(0x7A2438), *FloatArray(18) { j -> val a = PI * (j / 2) / 8; if (j % 2 == 0) x((cos(a) * .13).toFloat()) else y(my - .03f + (sin(a) * .11).toFloat()) }); o(rgb(0xFF8A8A), 0f, my + .045f, .06f, .03f) }
        else p.line(rgb(0x7A2438), .04f * r, x(-.1f), y(my - mood * .03f), x(-.04f), y(my + mood * .03f), x(.04f), y(my + mood * .03f), x(.1f), y(my - mood * .03f))
    }
    fun ring(p: Pen, c: Int, x: Float, y: Float, r: Float, w: Float) = p.line(c, w, *FloatArray(42) { j -> val a = PI * 2 * (j / 2) / 20; if (j % 2 == 0) x + (cos(a) * r).toFloat() else y + (sin(a) * r).toFloat() })
}
