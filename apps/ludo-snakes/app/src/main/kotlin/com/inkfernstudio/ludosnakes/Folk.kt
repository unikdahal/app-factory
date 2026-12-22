package com.inkfernstudio.ludosnakes

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** The paints on the shelf. Everything in the app is mixed from these. */
object Ink {
    val Teal = Color(0xFF0E4F55)
    val TealDeep = Color(0xFF07343A)
    val TealNight = Color(0xFF05232A)
    val TealSoft = Color(0xFF2C7A7B)
    val Vermilion = Color(0xFFD5402B)
    val VermilionDeep = Color(0xFF962617)
    val Saffron = Color(0xFFF2A51F)
    val SaffronDeep = Color(0xFFB96C08)
    val Ivory = Color(0xFFFCF2DC)
    val IvoryDeep = Color(0xFFEBD7AE)
    val Leaf = Color(0xFF4F9A3F)
    val LeafDeep = Color(0xFF27621F)
    val Blue = Color(0xFF3A62BE)
    val BlueDeep = Color(0xFF1F3A80)
    val Soot = Color(0xFF26201C)

    /** The four players' colours, each with its darker side. The sign on the piece says the same without colour. */
    val sides = listOf(Vermilion, Saffron, Leaf, Blue)
    val sidesDeep = listOf(VermilionDeep, SaffronDeep, LeafDeep, BlueDeep)
}

fun Color.dark(by: Float): Color = lerp(this, Color(0xFF120A06), by).copy(alpha = alpha)
fun Color.light(by: Float): Color = lerp(this, Color(0xFFFFF8E8), by).copy(alpha = alpha)

fun polar(centre: Offset, radius: Float, degrees: Float): Offset {
    val a = degrees * PI.toFloat() / 180f
    return Offset(centre.x + cos(a) * radius, centre.y + sin(a) * radius)
}

/** A drop with its point at [from], as a loaded round brush leaves it. */
fun petal(from: Offset, length: Float, width: Float, degrees: Float): Path {
    val a = degrees * PI.toFloat() / 180f
    val c = cos(a)
    val s = sin(a)
    fun at(x: Float, y: Float) = Offset(from.x + x * c - y * s, from.y + x * s + y * c)
    val path = Path()
    val b1 = at(length * .35f, -width * .42f)
    val b2 = at(length * .98f, -width * .78f)
    val tip = at(length, 0f)
    val b3 = at(length * .98f, width * .78f)
    val b4 = at(length * .35f, width * .42f)
    path.moveTo(from.x, from.y)
    path.cubicTo(b1.x, b1.y, b2.x, b2.y, tip.x, tip.y)
    path.cubicTo(b3.x, b3.y, b4.x, b4.y, from.x, from.y)
    path.close()
    return path
}

fun DrawScope.flower(centre: Offset, radius: Float, petals: Int, colour: Color, core: Color, turn: Float = -90f, fat: Float = 1f) {
    val width = radius * 3.9f / petals * fat
    repeat(petals) { i -> drawPath(petal(centre, radius, width, turn + i * 360f / petals), colour) }
    drawCircle(core, radius * .27f, centre)
}

/** A closed shape round a line whose width changes along the way: snakes, brush strokes, stems. */
fun taper(line: List<Offset>, width: (Float) -> Float): Path {
    val left = ArrayList<Offset>(line.size)
    val right = ArrayList<Offset>(line.size)
    val last = line.lastIndex
    for (i in line.indices) {
        val a = line[maxOf(0, i - 1)]
        val b = line[minOf(last, i + 1)]
        val angle = atan2(b.y - a.y, b.x - a.x)
        val half = width(i.toFloat() / last) / 2f
        val nx = -sin(angle) * half
        val ny = cos(angle) * half
        left += Offset(line[i].x + nx, line[i].y + ny)
        right += Offset(line[i].x - nx, line[i].y - ny)
    }
    val path = Path()
    path.moveTo(left[0].x, left[0].y)
    for (p in left.drop(1)) path.lineTo(p.x, p.y)
    for (p in right.asReversed()) path.lineTo(p.x, p.y)
    path.close()
    return path
}

fun line(from: Offset, to: Offset, bend: Float = 0f, steps: Int = 12): List<Offset> = List(steps + 1) {
    val t = it.toFloat() / steps
    val swell = sin(t * PI.toFloat()) * bend
    val dx = to.x - from.x
    val dy = to.y - from.y
    Offset(from.x + dx * t - dy * swell, from.y + dy * t + dx * swell)
}

/** One stroke of the brush: thin, full, thin. */
fun DrawScope.stroke(from: Offset, to: Offset, width: Float, colour: Color, bend: Float = 0f) {
    drawPath(taper(line(from, to, bend)) { t -> width * (.25f + .75f * sin(PI.toFloat() * (t * .86f + .07f))) }, colour)
}

fun roundRect(rect: Rect, radius: Float): Path {
    val path = Path()
    val r = minOf(radius, rect.width / 2, rect.height / 2)
    path.moveTo(rect.left + r, rect.top)
    path.lineTo(rect.right - r, rect.top)
    path.quadraticTo(rect.right, rect.top, rect.right, rect.top + r)
    path.lineTo(rect.right, rect.bottom - r)
    path.quadraticTo(rect.right, rect.bottom, rect.right - r, rect.bottom)
    path.lineTo(rect.left + r, rect.bottom)
    path.quadraticTo(rect.left, rect.bottom, rect.left, rect.bottom - r)
    path.lineTo(rect.left, rect.top + r)
    path.quadraticTo(rect.left, rect.top, rect.left + r, rect.top)
    path.close()
    return path
}

/**
 * A lacquered block of wood seen from a little above: a dark lower edge, a warm face, a soft gleam near the top and a
 * thin painted line inside the edge.
 */
fun DrawScope.lacquer(rect: Rect, colour: Color, radius: Float, depth: Float, trim: Color? = null, gleam: Float = .16f) {
    if (depth > 0f) {
        drawRoundRect(
            colour.dark(.45f), Offset(rect.left, rect.top + depth), Size(rect.width, rect.height - depth), CornerRadius(radius, radius),
        )
    }
    val face = Rect(rect.left, rect.top, rect.right, rect.bottom - depth)
    drawRoundRect(
        Brush.verticalGradient(listOf(colour.light(gleam), colour, colour.dark(.10f)), face.top, face.bottom),
        face.topLeft, face.size, CornerRadius(radius, radius),
    )
    if (trim != null) {
        val inset = minOf(face.height * .09f, radius * .42f).coerceAtLeast(2f)
        val r = (radius - inset).coerceAtLeast(1f)
        drawRoundRect(
            trim, Offset(face.left + inset, face.top + inset), Size(face.width - inset * 2, face.height - inset * 2),
            CornerRadius(r, r), style = Stroke(maxOf(1.2f, inset * .28f)), alpha = .75f,
        )
    }
}

/** A row of small petals and dots along a straight edge, the way a frame is finished. */
fun DrawScope.petalRow(from: Offset, to: Offset, gap: Float, size: Float, colour: Color, dot: Color) {
    val d = to - from
    val length = d.getDistance()
    val count = maxOf(1, (length / gap).toInt())
    val angle = atan2(d.y, d.x) * 180f / PI.toFloat()
    for (i in 0 until count) {
        val at = from + d * ((i + .5f) / count)
        drawPath(petal(at, size, size * .62f, angle), colour)
        drawPath(petal(at, size, size * .62f, angle + 180f), colour)
        drawCircle(dot, size * .2f, at)
        if (i < count - 1) drawCircle(colour, size * .13f, from + d * ((i + 1f) / count))
    }
}

/** The sign of a player: a flower, a sun, a leaf and two peaks. */
fun DrawScope.sign(side: Int, centre: Offset, radius: Float, colour: Color, core: Color) {
    when (side) {
        0 -> flower(centre, radius, 5, colour, core, fat = 1.05f)
        1 -> {
            repeat(8) { drawPath(petal(polar(centre, radius * .5f, it * 45f), radius * .52f, radius * .3f, it * 45f), colour) }
            drawCircle(colour, radius * .5f, centre)
            drawCircle(core, radius * .22f, centre)
        }
        2 -> {
            val foot = Offset(centre.x, centre.y + radius * .95f)
            drawPath(petal(foot, radius * 1.95f, radius * .82f, -90f), colour)
            drawPath(petal(foot, radius * 1.35f, radius * .62f, -148f), colour)
            drawPath(petal(foot, radius * 1.35f, radius * .62f, -32f), colour)
            drawLine(core, Offset(centre.x, centre.y - radius * .45f), Offset(centre.x, centre.y + radius * .6f), radius * .13f, StrokeCap.Round)
        }
        else -> {
            fun at(x: Float, y: Float) = Offset(centre.x + x * radius, centre.y + y * radius)
            val peaks = shape(listOf(at(-1f, .72f), at(-.3f, -.82f), at(.12f, .02f), at(.42f, -.42f), at(1f, .72f)))
            drawPath(peaks, colour)
            drawPath(peaks, colour, style = Stroke(radius * .2f, join = StrokeJoin.Round))
            drawPath(shape(listOf(at(-.3f, -.8f), at(-.58f, -.16f), at(-.3f, -.32f), at(-.04f, -.16f))), core)
        }
    }
}

/** A closed shape with straight sides. */
fun shape(points: List<Offset>): Path {
    val path = Path()
    points.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
    path.close()
    return path
}

/** Draws in a square of 100 units, wherever that square is and however large. */
inline fun DrawScope.hundred(topLeft: Offset, size: Float, crossinline block: DrawScope.() -> Unit) {
    withTransform({
        translate(topLeft.x, topLeft.y)
        scale(size / 100f, size / 100f, Offset.Zero)
    }) { block() }
}
