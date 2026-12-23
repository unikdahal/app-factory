package com.inkfernstudio.streettospace

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.inkfernstudio.streettospace.art.Pen

/** The phone's own canvas behind the strokes that all pictures are made of. */
class Ink(var canvas: Canvas) : Pen {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val path = Path()

    private fun trace(xy: FloatArray) {
        path.rewind()
        for (i in 0 until xy.size - 1 step 2) if (i == 0) path.moveTo(xy[0], xy[1]) else path.lineTo(xy[i], xy[i + 1])
    }

    override fun poly(color: Int, vararg xy: Float) {
        trace(xy)
        path.close()
        fill.color = color
        canvas.drawPath(path, fill)
    }

    override fun oval(color: Int, cx: Float, cy: Float, rx: Float, ry: Float) {
        fill.color = color
        canvas.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, fill)
    }

    override fun line(color: Int, width: Float, vararg xy: Float) {
        trace(xy)
        stroke.color = color
        stroke.strokeWidth = width
        canvas.drawPath(path, stroke)
    }

    override fun blob(color: Int, vararg xy: Float) {
        val n = xy.size / 2
        fun x(i: Int): Float = xy[Math.floorMod(i, n) * 2]
        fun y(i: Int): Float = xy[Math.floorMod(i, n) * 2 + 1]
        path.rewind()
        path.moveTo(x(0), y(0))
        for (i in 0 until n) {
            path.cubicTo(
                x(i) + (x(i + 1) - x(i - 1)) / 6, y(i) + (y(i + 1) - y(i - 1)) / 6,
                x(i + 1) - (x(i + 2) - x(i)) / 6, y(i + 1) - (y(i + 2) - y(i)) / 6, x(i + 1), y(i + 1),
            )
        }
        path.close()
        fill.color = color
        canvas.drawPath(path, fill)
    }

    override fun fade(top: Int, bottom: Int, l: Float, t: Float, r: Float, b: Float) {
        shade.shader = LinearGradient(0f, t, 0f, b, top, bottom, Shader.TileMode.CLAMP)
        canvas.drawRect(l, t, r, b, shade)
    }

    override fun glow(color: Int, cx: Float, cy: Float, r: Float) {
        if (r <= 0f) return
        shade.shader = RadialGradient(cx, cy, r, color, color and 0xFFFFFF, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r, shade)
    }

    override fun round(color: Int, l: Float, t: Float, r: Float, b: Float, corner: Float) {
        fill.color = color
        canvas.drawRoundRect(l, t, r, b, corner, corner, fill)
    }

    companion object {
        /** Draws once onto its own picture. */
        fun picture(w: Int, h: Int, draw: (Ink) -> Unit): Bitmap {
            val bitmap = Bitmap.createBitmap(w.coerceAtLeast(1), h.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            draw(Ink(Canvas(bitmap)))
            return bitmap
        }
    }
}
