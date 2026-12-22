package com.inkfernstudio.twoplayerpack

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.inkfernstudio.twoplayerpack.logic.Side

enum class Mood { CALM, LOOK, THINK, HAPPY, SAD }

/** Ember has a spiky crest and Indigo one long curl, so they can be told apart without colour. */
@Composable
fun Bird(side: Side, mood: Mood, modifier: Modifier = Modifier, faceLeft: Boolean = side == Side.INDIGO) {
    val p = LocalPalette.current
    val clock = rememberInfiniteTransition(label = "bird")
    val pace = if (mood == Mood.HAPPY) 260 else 1300
    val bob by clock.animateFloat(0f, 1f, infiniteRepeatable(tween(pace, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    val blink by clock.animateFloat(
        0f, 0f,
        infiniteRepeatable(
            keyframes {
                durationMillis = if (side == Side.EMBER) 4300 else 5100
                0f at 3300
                1f at 3380
                0f at 3480
            },
        ),
        label = "blink",
    )
    Canvas(modifier) { bird(side, mood, p, bob, blink, faceLeft) }
}

fun DrawScope.bird(side: Side, mood: Mood, p: Palette, bob: Float = 0f, blink: Float = 0f, faceLeft: Boolean = side == Side.INDIGO) {
    val unit = minOf(size.width, size.height) / 100f
    val body = p.of(side)
    val deep = p.lip(side)
    val pen = Stroke(4.5f, cap = StrokeCap.Round)
    withTransform({
        translate((size.width - 100 * unit) / 2, (size.height - 100 * unit) / 2)
        scale(unit, unit, Offset.Zero)
        if (faceLeft) scale(-1f, 1f, Offset(50f, 50f))
    }) {
        // Feet stay on the ground while the body moves.
        drawLine(p.sunLip, Offset(44f, 82f), Offset(43f, 95f), 4.5f, StrokeCap.Round)
        drawLine(p.sunLip, Offset(57f, 82f), Offset(58f, 95f), 4.5f, StrokeCap.Round)
        val lift = if (mood == Mood.HAPPY) -7f * bob else -1.6f * bob
        val lean = when (mood) {
            Mood.SAD -> 7f
            Mood.THINK -> -5f + 3f * bob
            else -> 0f
        }
        translate(0f, lift) {
            rotate(lean, Offset(50f, 84f)) {
                val tail = Path().apply {
                    moveTo(30f, 54f)
                    quadraticTo(12f, 50f, 2f, 36f)
                    quadraticTo(0f, 66f, 26f, 76f)
                    close()
                }
                drawPath(tail, deep)
                if (side == Side.EMBER) {
                    for ((x, y) in listOf(36f to 12f, 48f to 5f, 60f to 11f)) {
                        drawLine(body, Offset(49f, 27f), Offset(x, y), 7f, StrokeCap.Round)
                    }
                } else {
                    val curl = Path().apply {
                        moveTo(50f, 26f)
                        cubicTo(46f, 8f, 28f, 4f, 26f, 15f)
                    }
                    drawPath(curl, body, style = Stroke(7f, cap = StrokeCap.Round))
                }
                val shape = Path().apply {
                    moveTo(51f, 21f)
                    cubicTo(74f, 21f, 84f, 40f, 84f, 57f)
                    cubicTo(84f, 78f, 69f, 88f, 50f, 88f)
                    cubicTo(29f, 88f, 17f, 76f, 17f, 57f)
                    cubicTo(17f, 39f, 29f, 21f, 51f, 21f)
                    close()
                }
                drawPath(shape, body)
                drawOval(lerp(body, Color.White, 0.72f), Offset(42f, 57f), Size(37f, 29f))
                val flap = when (mood) {
                    Mood.HAPPY -> 60f + 45f * bob
                    Mood.SAD -> -8f
                    else -> 4f * bob
                }
                rotate(flap, Offset(44f, 56f)) {
                    val wing = Path().apply {
                        moveTo(46f, 53f)
                        cubicTo(28f, 47f, 17f, 62f, 20f, 80f)
                        cubicTo(36f, 82f, 50f, 71f, 46f, 53f)
                        close()
                    }
                    drawPath(wing, deep)
                }
                drawCircle(Color(0xFFFF9DA8).copy(alpha = 0.75f), 5f, Offset(73f, 59f))
                face(mood, p, blink, body)
                val beak = Path().apply {
                    moveTo(80f, 45f)
                    quadraticTo(92f, 46f, 97f, 53f)
                    quadraticTo(89f, 56f, 81f, 55f)
                    close()
                }
                if (mood == Mood.HAPPY) {
                    val lower = Path().apply {
                        moveTo(81f, 55f)
                        lineTo(92f, 60f)
                        lineTo(80f, 62f)
                        close()
                    }
                    drawPath(lower, p.sunLip)
                }
                drawPath(beak, p.sun)
            }
        }
    }
}

private fun DrawScope.face(mood: Mood, p: Palette, blink: Float, body: Color) {
    val pen = Stroke(4.5f, cap = StrokeCap.Round)
    val at = Offset(64f, 44f)
    if (mood == Mood.HAPPY || blink > 0.5f) {
        val rise = if (mood == Mood.HAPPY) 180f else 0f
        drawArc(DARK_INK, rise + 15f, 150f, false, Offset(at.x - 8, at.y - 6), Size(16f, 14f), style = pen)
        return
    }
    drawCircle(Color.White, 10.5f, at)
    val gaze = when (mood) {
        Mood.THINK -> Offset(1f, -4.5f)
        Mood.SAD -> Offset(-1f, 3.5f)
        Mood.LOOK -> Offset(3.5f, 3f)
        else -> Offset(3f, 0f)
    }
    drawCircle(DARK_INK, 5.8f, at + gaze)
    drawCircle(Color.White, 1.9f, at + gaze + Offset(1.8f, -2f))
    if (mood == Mood.SAD) drawArc(body, 180f, 180f, true, Offset(at.x - 11.5f, at.y - 11.5f), Size(23f, 19f))
}

/** Ember's mark is a cross and Indigo's a ring. They're on every stone, box and score. */
fun DrawScope.mark(side: Side, center: Offset, radius: Float, color: Color, width: Float = radius * 0.42f, grown: Float = 1f) {
    if (grown <= 0f) return
    if (side == Side.EMBER) {
        val r = radius * 0.72f
        val first = (grown * 2).coerceAtMost(1f)
        val second = (grown * 2 - 1).coerceIn(0f, 1f)
        val a = center + Offset(-r, -r)
        drawLine(color, a, a + Offset(2 * r, 2 * r) * first, width, StrokeCap.Round)
        val b = center + Offset(r, -r)
        if (second > 0f) drawLine(color, b, b + Offset(-2 * r, 2 * r) * second, width, StrokeCap.Round)
    } else {
        val r = radius * 0.8f
        drawArc(color, -90f, 360f * grown, false, center - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(width, cap = StrokeCap.Round))
    }
}
