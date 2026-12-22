package com.inkfernstudio.ludosnakes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.abs

/** The shadow of a piece. It stays on the board and shrinks as the piece rises. */
fun DrawScope.pawnShadow(foot: Offset, width: Float, lift: Float = 0f) {
    val s = width / 100f
    val shade = 1f - (lift * .55f).coerceAtMost(.6f)
    drawOval(
        Brush.radialGradient(listOf(Color(0x8C180C06), Color(0x59180C06), Color(0x00180C06)), foot + Offset(6f * s, -8f * s), 52f * s),
        Offset(foot.x - 44f * s * shade + 6f * s, foot.y - 22f * s), Size(88f * s * shade, 30f * s), alpha = shade,
    )
}

/**
 * A turned and painted playing piece, 100 units wide and 150 high, standing with its foot at [foot]. Each colour has its
 * own top: a bud, a crown of rays, a leaf and a peak. [lift] is in widths, [squash] is 0 to 1.
 */
fun DrawScope.pawn(side: Int, foot: Offset, width: Float, lift: Float = 0f, squash: Float = 0f, ring: Color? = null, shadow: Boolean = true) {
    val s = width / 100f
    val main = Ink.sides[side]
    val deep = Ink.sidesDeep[side]
    if (shadow) pawnShadow(foot, width, lift)
    if (ring != null) {
        drawOval(ring, Offset(foot.x - 56f * s, foot.y - 34f * s), Size(112f * s, 46f * s), style = Stroke(8f * s))
    }
    withTransform({
        translate(foot.x - 50f * s, foot.y - 150f * s - lift * width)
        scale(s, s, Offset.Zero)
        scale(1f + squash * .18f, 1f - squash * .22f, Offset(50f, 144f))
    }) {
        val body = Path()
        body.moveTo(8f, 128f)
        body.cubicTo(8f, 116f, 24f, 114f, 29f, 104f)
        body.cubicTo(36f, 90f, 37f, 78f, 35f, 68f)
        body.lineTo(65f, 68f)
        body.cubicTo(63f, 78f, 64f, 90f, 71f, 104f)
        body.cubicTo(76f, 114f, 92f, 116f, 92f, 128f)
        body.lineTo(92f, 135f)
        body.cubicTo(92f, 151f, 8f, 151f, 8f, 135f)
        body.close()
        drawPath(
            body,
            Brush.horizontalGradient(
                0f to deep, .22f to main, .38f to main.light(.42f), .52f to main, 1f to deep.dark(.25f), startX = 6f, endX = 94f,
            ),
        )
        clipPath(body) {
            // Ivory bands with dots, following the round of the wood.
            band(118f, 15f, 88f, Ink.Ivory, 6f)
            band(130f, 14f, 90f, deep.dark(.2f), 3f)
            for (i in 0..6) {
                val x = 14f + i * 12f
                val off = (x - 50f) / 46f
                drawCircle(Ink.Ivory, 2.7f, Offset(x, 130f + (1f - off * off) * 7f))
            }
        }
        sign(side, Offset(50f, 98f), 10.5f, Ink.Ivory, main)

        // The collar.
        drawOval(deep.dark(.15f), Offset(28f, 61f), Size(44f, 15f))
        drawOval(Brush.horizontalGradient(listOf(Ink.IvoryDeep, Ink.Ivory, Ink.IvoryDeep.dark(.2f)), 28f, 72f), Offset(28f, 58f), Size(44f, 13f))

        crown(side, main, deep)
        drawCircle(
            Brush.radialGradient(0f to main.light(.62f), .35f to main.light(.12f), .72f to main, 1f to deep, center = Offset(42f, 32f), radius = 32f),
            22f, Offset(50f, 41f),
        )
        drawOval(Color(0xCCFFFFFF), Offset(36f, 26f), Size(10f, 7f))
    }
}

private fun DrawScope.band(y: Float, left: Float, right: Float, colour: Color, thick: Float) {
    val path = Path()
    path.moveTo(left - 8f, y - 2f)
    path.quadraticTo(50f, y + 14f, right + 8f, y - 2f)
    drawPath(path, colour, style = Stroke(thick))
}

private fun DrawScope.crown(side: Int, main: Color, deep: Color) {
    when (side) {
        0 -> {
            drawPath(petal(Offset(50f, 26f), 24f, 11f, -122f), deep)
            drawPath(petal(Offset(50f, 26f), 24f, 11f, -58f), deep)
            drawPath(petal(Offset(50f, 27f), 28f, 15f, -90f), main.light(.2f))
        }
        1 -> for (i in 0..4) {
            drawPath(petal(Offset(50f, 34f), 34f - abs(i - 2) * 3f, 9f, -150f + i * 30f), if (i % 2 == 0) main.light(.25f) else deep)
        }
        2 -> {
            drawPath(petal(Offset(50f, 30f), 34f, 13f, -90f), deep)
            drawPath(petal(Offset(50f, 28f), 26f, 10f, -52f), main.light(.25f))
        }
        else -> {
            drawPath(shape(listOf(Offset(30f, 28f), Offset(50f, -4f), Offset(70f, 28f))), deep)
            drawPath(shape(listOf(Offset(50f, -4f), Offset(42f, 9f), Offset(50f, 7f), Offset(58f, 9f))), Ink.Ivory)
        }
    }
}
