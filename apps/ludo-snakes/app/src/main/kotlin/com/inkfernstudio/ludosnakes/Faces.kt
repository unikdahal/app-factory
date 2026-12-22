package com.inkfernstudio.ludosnakes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.Rect

/** How many painted faces there are to choose from. Their names are in strings.xml, in the same order. */
const val FACES = 8

private val grounds = listOf(
    Color(0xFF17646A), Color(0xFFF2B544), Color(0xFF9CCB86), Color(0xFFE9795E),
    Color(0xFF2E3F78), Color(0xFFF0A9A0), Color(0xFF5FA9A6), Color(0xFFF7D67F),
)

/** A round portrait of an animal, painted flat with dots and petals. The box is 100 units wide. */
fun DrawScope.face(which: Int, topLeft: Offset, size: Float, rim: Color = Ink.Ivory) = hundred(topLeft, size) {
    val c = Offset(50f, 50f)
    val disc = Path()
    disc.addOval(Rect(3f, 3f, 97f, 97f))
    val ground = grounds[which % FACES]
    clipPath(disc) {
        drawRect(ground, Offset.Zero, Size(100f, 100f))
        repeat(20) { drawPath(petal(polar(c, 38f, it * 18f), 13f, 7f, it * 18f), ground.light(.3f), alpha = .55f) }
        when (which % FACES) {
            0 -> tiger()
            1 -> elephant()
            2 -> redPanda()
            3 -> yak()
            4 -> owl()
            5 -> rabbit()
            6 -> monkey()
            else -> peacock()
        }
    }
    drawCircle(rim.dark(.35f), 47.5f, c, style = Stroke(5f))
    drawCircle(rim, 47f, c, style = Stroke(3.6f))
}

/** Almond eyes with a dark rim, both sides at once. */
private fun DrawScope.eyes(y: Float, apart: Float, r: Float, iris: Color = Ink.Soot) {
    for (x in listOf(50f - apart, 50f + apart)) {
        drawOval(Ink.Soot, Offset(x - r * 1.45f, y - r * 1.12f), Size(r * 2.9f, r * 2.24f))
        drawOval(Color.White, Offset(x - r * 1.15f, y - r * .86f), Size(r * 2.3f, r * 1.72f))
        drawCircle(iris, r * .74f, Offset(x, y))
        drawCircle(Ink.Soot, r * .5f, Offset(x, y))
        drawCircle(Color.White, r * .22f, Offset(x + r * .24f, y - r * .26f))
    }
}

private fun DrawScope.smile(y: Float, wide: Float, colour: Color = Ink.Soot, thick: Float = 2.2f) {
    val path = Path()
    path.moveTo(50f - wide, y)
    path.quadraticTo(50f - wide * .5f, y + wide * .62f, 50f, y)
    path.quadraticTo(50f + wide * .5f, y + wide * .62f, 50f + wide, y)
    drawPath(path, colour, style = Stroke(thick, cap = StrokeCap.Round))
}

private fun DrawScope.oval(colour: Color, x: Float, y: Float, w: Float, h: Float) =
    drawOval(colour, Offset(x - w / 2, y - h / 2), Size(w, h))

private fun DrawScope.head(colour: Color, x: Float, y: Float, w: Float, h: Float) {
    oval(colour.dark(.35f), x, y + 1.4f, w + 3f, h + 3f)
    drawOval(
        Brush.verticalGradient(listOf(colour.light(.22f), colour, colour.dark(.08f)), y - h / 2, y + h / 2), Offset(x - w / 2, y - h / 2), Size(w, h),
    )
}

private fun DrawScope.mirror(block: DrawScope.(Float) -> Unit) {
    block(-1f)
    block(1f)
}

private fun DrawScope.tiger() {
    val fur = Color(0xFFF08A24)
    mirror { s ->
        oval(fur.dark(.3f), 50f + s * 25f, 30f, 23f, 23f)
        oval(fur, 50f + s * 25f, 30f, 19f, 19f)
        oval(Ink.Ivory, 50f + s * 25f, 31f, 10f, 10f)
    }
    head(fur, 50f, 56f, 66f, 62f)
    mirror { s ->
        oval(Ink.Ivory, 50f + s * 23f, 66f, 20f, 22f)
        for (i in 0..2) drawPath(petal(Offset(50f + s * 34f, 50f + i * 8f), 15f - i * 2f, 5f, if (s < 0) 8f - i * 14f else 172f + i * 14f), Ink.Soot)
        drawPath(petal(Offset(50f + s * 8f, 27f), 13f, 5f, 90f - s * 14f), Ink.Soot)
    }
    drawPath(petal(Offset(50f, 25f), 19f, 6f, 90f), Ink.Soot)
    oval(Ink.Ivory, 50f, 72f, 30f, 22f)
    eyes(52f, 14f, 6f, Ink.Leaf)
    drawPath(shape(listOf(Offset(43f, 63f), Offset(57f, 63f), Offset(50f, 70f))), Ink.VermilionDeep)
    smile(72f, 10f)
    mirror { s -> for (i in 0..1) drawCircle(Ink.Soot, 1.1f, Offset(50f + s * (9f + i * 4f), 70f + i * 3f)) }
}

private fun DrawScope.elephant() {
    val skin = Color(0xFF6E93A8)
    mirror { s ->
        oval(skin.dark(.35f), 50f + s * 30f, 50f, 38f, 50f)
        oval(skin, 50f + s * 30f, 49f, 34f, 46f)
        oval(Color(0xFFF0A79A), 50f + s * 31f, 51f, 21f, 31f)
        for (i in 0..2) drawCircle(Ink.Ivory, 1.5f, Offset(50f + s * 31f, 41f + i * 9f))
    }
    head(skin, 50f, 46f, 46f, 50f)
    val trunk = List(16) { i -> Offset(50f + (if (i > 9) (i - 9) * 1.9f else 0f), 52f + i * 2.7f) }
    drawPath(taper(trunk) { 21f - it * 9f }, skin.dark(.35f))
    drawPath(taper(trunk) { 18f - it * 8f }, skin)
    for (i in 0..4) drawLine(skin.dark(.28f), Offset(45f + i * .5f, 62f + i * 6f), Offset(55f + i * .7f, 62f + i * 6f), 1.4f, StrokeCap.Round)
    mirror { s -> drawPath(petal(Offset(50f + s * 11f, 64f), 17f, 7f, 90f - s * 22f), Ink.Ivory) }
    // A painted cloth on the forehead.
    drawPath(petal(Offset(50f, 46f), 24f, 17f, -90f), Ink.Vermilion)
    drawPath(petal(Offset(50f, 42f), 15f, 9f, -90f), Ink.Saffron)
    for (i in -2..2) drawCircle(Ink.Ivory, 1.5f, Offset(50f + i * 5.5f, 23.5f + i * i * .9f))
    eyes(50f, 14f, 4.8f)
}

private fun DrawScope.redPanda() {
    val fur = Color(0xFFC2512A)
    mirror { s ->
        drawPath(shape(listOf(Offset(50f + s * 14f, 32f), Offset(50f + s * 37f, 14f), Offset(50f + s * 38f, 44f))), fur.dark(.3f))
        drawPath(shape(listOf(Offset(50f + s * 18f, 33f), Offset(50f + s * 34f, 19f), Offset(50f + s * 35f, 41f))), Ink.Ivory)
    }
    head(fur, 50f, 57f, 68f, 58f)
    mirror { s ->
        oval(Ink.Ivory, 50f + s * 24f, 66f, 19f, 20f)
        drawPath(petal(Offset(50f + s * 9f, 47f), 12f, 7f, -90f + s * 20f), Ink.Ivory)
        drawPath(petal(Offset(50f + s * 15f, 56f), 23f, 8f, 90f - s * 20f), fur.dark(.45f))
    }
    oval(Ink.Ivory, 50f, 70f, 27f, 22f)
    eyes(55f, 14.5f, 5.4f, Color(0xFF6B3A12))
    oval(Ink.Soot, 50f, 65f, 11f, 7.5f)
    smile(70.5f, 8f)
}

private fun DrawScope.yak() {
    val fur = Color(0xFF4A342B)
    mirror { s ->
        val horn = List(14) { i -> val t = i / 13f; Offset(50f + s * (15f + 25f * t), 34f + 5f * t - 27f * t * t) }
        drawPath(taper(horn) { 11f * (1f - it * .82f) }, Ink.Soot)
        drawPath(taper(horn) { 8.4f * (1f - it * .82f) }, Ink.IvoryDeep)
        drawPath(petal(Offset(50f + s * 21f, 45f), 21f, 12f, if (s < 0) 160f else 20f), fur)
    }
    head(fur, 50f, 57f, 52f, 60f)
    for (i in -4..4) drawPath(petal(Offset(50f + i * 5.4f, 26f + i * i * .5f), 24f - i * i * .6f, 8f, 90f + i * 2f), if (i % 2 == 0) fur.light(.12f) else fur.dark(.2f))
    oval(Color(0xFFE2C2A2), 50f, 74f, 36f, 26f)
    mirror { s -> oval(Ink.Soot, 50f + s * 8f, 71f, 5f, 6.5f) }
    eyes(56f, 15f, 5f)
    smile(79f, 8f)
    drawCircle(Ink.Vermilion, 5f, Offset(50f, 31f))
    drawCircle(Ink.Saffron, 2.2f, Offset(50f, 31f))
}

private fun DrawScope.owl() {
    val plume = Color(0xFFB98548)
    mirror { s -> drawPath(petal(Offset(50f + s * 15f, 36f), 27f, 13f, if (s < 0) -120f else -60f), plume.dark(.3f)) }
    head(plume, 50f, 58f, 62f, 66f)
    for (row in 0..2) for (i in -2..2) drawPath(petal(Offset(50f + i * 9f + (row % 2) * 4.5f, 74f + row * 7f), 9f, 7f, 90f), if (row % 2 == 0) Ink.Ivory else plume.dark(.2f))
    mirror { s ->
        val eye = Offset(50f + s * 14.5f, 51f)
        repeat(14) { drawPath(petal(polar(eye, 7f, it * 360f / 14), 11f, 6f, it * 360f / 14), if (it % 2 == 0) Ink.Ivory else Ink.IvoryDeep) }
        drawCircle(Ink.Soot, 9.4f, eye)
        drawCircle(Ink.Saffron, 8f, eye)
        drawCircle(Ink.Soot, 5f, eye)
        drawCircle(Color.White, 1.9f, eye + Offset(1.9f, -2f))
    }
    drawPath(petal(Offset(50f, 71f), 16f, 9f, -90f), Ink.SaffronDeep)
    drawPath(petal(Offset(50f, 70f), 13f, 6f, -90f), Ink.Saffron)
}

private fun DrawScope.rabbit() {
    val fur = Color(0xFFFFF6E6)
    mirror { s ->
        val tilt = if (s < 0) -99f else -81f
        drawPath(petal(Offset(50f + s * 9f, 46f), 45f, 17f, tilt), fur.dark(.3f))
        drawPath(petal(Offset(50f + s * 9f, 46f), 43f, 14f, tilt), fur)
        drawPath(petal(Offset(50f + s * 10f, 42f), 34f, 7f, tilt), Color(0xFFF08F86))
    }
    head(fur, 50f, 62f, 56f, 50f)
    mirror { s -> oval(Color(0xFFF6A79C), 50f + s * 19f, 69f, 11f, 7f) }
    eyes(58f, 13f, 5.4f, Color(0xFF8C3A28))
    drawPath(shape(listOf(Offset(46f, 66f), Offset(54f, 66f), Offset(50f, 70.5f))), Ink.Vermilion)
    drawPath(shape(listOf(Offset(46.6f, 74f), Offset(53.4f, 74f), Offset(53f, 80f), Offset(47f, 80f))), Color.White)
    smile(72f, 8f)
    flower(Offset(72f, 42f), 8f, 5, Ink.Vermilion, Ink.Saffron)
}

private fun DrawScope.monkey() {
    val fur = Color(0xFF7A4A2A)
    val skin = Color(0xFFF1C595)
    mirror { s ->
        oval(fur.dark(.3f), 50f + s * 33f, 53f, 22f, 25f)
        oval(skin, 50f + s * 33f, 53f, 13f, 16f)
    }
    head(fur, 50f, 53f, 62f, 62f)
    mirror { s -> oval(skin, 50f + s * 11f, 50f, 25f, 27f) }
    oval(skin, 50f, 68f, 42f, 28f)
    for (a in listOf(-112f, -90f, -68f)) drawPath(petal(Offset(50f, 30f), 15f, 8f, a), fur.dark(.25f))
    eyes(50f, 11f, 5.2f)
    mirror { s -> oval(Ink.Soot, 50f + s * 3.4f, 62f, 3f, 4f) }
    val grin = Path()
    grin.moveTo(36f, 69f)
    grin.quadraticTo(50f, 87f, 64f, 69f)
    grin.quadraticTo(50f, 74f, 36f, 69f)
    grin.close()
    drawPath(grin, Ink.VermilionDeep)
}

private fun DrawScope.peacock() {
    val c = Offset(50f, 60f)
    for (i in 0..8) {
        val a = -174f + i * 21f
        drawPath(petal(polar(c, 8f, a), 44f, 17f, a), if (i % 2 == 0) Color(0xFF1C7C6B) else Color(0xFF2C9A7C))
        val eye = polar(c, 42f, a)
        drawCircle(Ink.Saffron, 6f, eye)
        drawCircle(Ink.Blue, 4f, eye)
        drawCircle(Ink.TealDeep, 2f, eye)
    }
    val neck = List(12) { Offset(50f, 48f + it * 5f) }
    drawPath(taper(neck) { 21f + it * 26f }, Ink.BlueDeep)
    drawPath(taper(neck) { 18f + it * 24f }, Ink.Blue)
    for (i in -1..1) {
        drawLine(Ink.BlueDeep, Offset(50f, 34f), Offset(50f + i * 9f, 16f), 1.8f, StrokeCap.Round)
        drawCircle(Ink.Saffron, 3f, Offset(50f + i * 9f, 15f))
    }
    head(Ink.Blue, 50f, 47f, 32f, 32f)
    mirror { s -> oval(Ink.Ivory, 50f + s * 8f, 45f, 13f, 10f) }
    eyes(45.5f, 7.6f, 3.7f)
    drawPath(petal(Offset(50f, 60f), 11f, 8f, -90f), Ink.Saffron)
    for (i in -1..1) drawPath(petal(Offset(50f + i * 9f, 72f), 10f, 7f, 90f), Ink.Ivory, alpha = .8f)
}
