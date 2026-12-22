package com.inkfernstudio.ludosnakes

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A direction in the room: x to the right, y down, z towards the eye. */
private class V(val x: Float, val y: Float, val z: Float)

private class Turn(rx: Float, ry: Float, rz: Float) {
    private val cx = cos(rx)
    private val sx = sin(rx)
    private val cy = cos(ry)
    private val sy = sin(ry)
    private val cz = cos(rz)
    private val sz = sin(rz)

    /** Around x, then y, then z. */
    operator fun invoke(v: V): V {
        val y1 = v.y * cx - v.z * sx
        val z1 = v.y * sx + v.z * cx
        val x2 = v.x * cy + z1 * sy
        val z2 = -v.x * sy + z1 * cy
        return V(x2 * cz - y1 * sz, x2 * sz + y1 * cz, z2)
    }
}

private class Face(val value: Int, val out: V, val side: V) {
    /** Down the picture on this face. */
    val down: V get() = V(out.y * side.z - out.z * side.y, out.z * side.x - out.x * side.z, out.x * side.y - out.y * side.x)
}

/** Each face with the way out of it and the way its picture runs. Opposite faces add up to seven. */
private val faces = listOf(
    Face(1, V(0f, 0f, 1f), V(1f, 0f, 0f)),
    Face(6, V(0f, 0f, -1f), V(-1f, 0f, 0f)),
    Face(3, V(1f, 0f, 0f), V(0f, 0f, -1f)),
    Face(4, V(-1f, 0f, 0f), V(0f, 0f, 1f)),
    Face(2, V(0f, 1f, 0f), V(1f, 0f, 0f)),
    Face(5, V(0f, -1f, 0f), V(1f, 0f, 0f)),
)

private const val QUARTER = (PI / 2).toFloat()

/** Brings [value] round to the eye. */
private fun rest(value: Int): Turn = when (value) {
    1 -> Turn(0f, 0f, 0f)
    6 -> Turn(0f, QUARTER * 2, 0f)
    3 -> Turn(0f, -QUARTER, 0f)
    4 -> Turn(0f, QUARTER, 0f)
    2 -> Turn(QUARTER, 0f, 0f)
    else -> Turn(-QUARTER, 0f, 0f)
}

private val pips = listOf(
    listOf(Offset(0f, 0f)),
    listOf(Offset(-.5f, -.5f), Offset(.5f, .5f)),
    listOf(Offset(-.52f, -.52f), Offset(0f, 0f), Offset(.52f, .52f)),
    listOf(Offset(-.48f, -.48f), Offset(.48f, -.48f), Offset(-.48f, .48f), Offset(.48f, .48f)),
    listOf(Offset(-.52f, -.52f), Offset(.52f, -.52f), Offset(0f, 0f), Offset(-.52f, .52f), Offset(.52f, .52f)),
    listOf(Offset(-.45f, -.55f), Offset(-.45f, 0f), Offset(-.45f, .55f), Offset(.45f, -.55f), Offset(.45f, 0f), Offset(.45f, .55f)),
)

/**
 * A real cube, turned and lit, of old ivory. [spin] runs from 1 at the throw to 0 at rest, where [value] faces the eye
 * and the die leans a little so that two more sides show. [size] is the length of an edge, [lift] is in edges.
 */
fun DrawScope.die(value: Int, centre: Offset, size: Float, spin: Float = 0f, lift: Float = 0f, shadow: Boolean = true) {
    val first = rest(value)
    val second = Turn(-.34f + spin * 9.4f, .28f + spin * 7.1f, -.08f + spin * 2.2f)
    val h = size / 2f
    val wide = 1f + lift * .4f
    val ground = centre + Offset(size * .12f, size * .6f)
    if (shadow) withTransform({ scale(1f, .38f, ground) }) {
        drawCircle(
            Brush.radialGradient(listOf(Color(0xA6100704), Color(0x66100704), Color(0x00100704)), ground, size * .92f * wide),
            size * .92f * wide, ground, alpha = 1f - (lift * .45f).coerceAtMost(.7f),
        )
    }
    val middle = Offset(centre.x, centre.y - lift * size)
    val shown = faces.map { Face(it.value, second(first(it.out)), second(first(it.side))) }.filter { it.out.z > .02f }.sortedBy { it.out.z }
    // A dark cube underneath closes the hairlines between the rounded faces.
    for (f in shown) {
        val d = f.down
        fun corner(x: Float, y: Float) = Offset(
            middle.x + (f.out.x + f.side.x * x + d.x * y) * h * .93f, middle.y + (f.out.y + f.side.y * x + d.y * y) * h * .93f,
        )
        drawPath(shape(listOf(corner(-1f, -1f), corner(1f, -1f), corner(1f, 1f), corner(-1f, 1f))), Color(0xFFCDB68A))
    }
    for (f in shown) {
        val d = f.down
        val light = (f.out.z * .98f - f.out.y * .34f - f.out.x * .12f).coerceIn(0f, 1f)
        val face = Matrix()
        // A face is 200 units wide. Columns: the picture's right, its down, and the middle of the face.
        face.values[0] = f.side.x * h / 100f
        face.values[1] = f.side.y * h / 100f
        face.values[4] = d.x * h / 100f
        face.values[5] = d.y * h / 100f
        face.values[12] = middle.x + f.out.x * h
        face.values[13] = middle.y + f.out.y * h
        withTransform({ transform(face) }) {
            val base = Color(0xFFFFF6E0).dark(.34f * (1f - light))
            drawRoundRect(base.dark(.07f), Offset(-100f, -100f), Size(200f, 200f), CornerRadius(34f, 34f))
            drawRoundRect(base, Offset(-93f, -93f), Size(186f, 186f), CornerRadius(36f, 36f))
            for (pip in pips[f.value - 1]) {
                val at = pip * 100f
                val one = f.value == 1
                val r = if (one) 33f else 19f
                val ink = if (one) Ink.Vermilion else Ink.TealDeep
                drawCircle(ink.dark(.4f), r, at)
                drawCircle(ink.dark(.12f * (1f - light)), r * .88f, Offset(at.x + r * .06f, at.y + r * .1f))
                if (one) repeat(6) { drawCircle(Ink.Ivory, 3.5f, polar(at, r * .62f, it * 60f)) }
            }
        }
    }
}
