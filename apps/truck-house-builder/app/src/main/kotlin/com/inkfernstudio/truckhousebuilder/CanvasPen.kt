package com.inkfernstudio.truckhousebuilder

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import com.inkfernstudio.truckhousebuilder.paper.Box
import com.inkfernstudio.truckhousebuilder.paper.Pen
import com.inkfernstudio.truckhousebuilder.paper.Shape
import com.inkfernstudio.truckhousebuilder.paper.fibres
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.roundToInt

private val fibre: Bitmap by lazy {
    createBitmap(256, 256).also { it.setPixels(fibres(), 0, 256, 0, 0, 256, 256) }
}

private class Print(val picture: Bitmap, var used: Long)

/** Finished pictures of paper pieces. The ones that weren't seen for the longest time go first. */
class Drawer(private val most: Long = minOf(96L shl 20, Runtime.getRuntime().maxMemory() / 3)) {
    private val prints = HashMap<Any, Print>()
    private var bytes = 0L
    var frame = 0L

    internal fun find(key: Any): Bitmap? = prints[key]?.let { it.used = frame; it.picture }

    internal fun keep(key: Any, picture: Bitmap) {
        prints[key] = Print(picture, frame)
        bytes += picture.allocationByteCount
        if (bytes <= most) return
        for ((k, v) in prints.entries.filter { frame - it.value.used > 20 }.sortedBy { it.value.used }.map { it.key to it.value }) {
            prints.remove(k)
            bytes -= v.picture.allocationByteCount
            if (bytes <= most * 3 / 4) break
        }
    }
}

/** Draws the game's paper on an Android canvas. */
class CanvasPen(private val drawer: Drawer, making: Boolean = false) : Pen() {
    lateinit var canvas: Canvas
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val stamp = Paint(Paint.FILTER_BITMAP_FLAG)
    private val target = RectF()

    init { this.making = making }

    override fun push() { canvas.save() }
    override fun pop() = canvas.restore()
    override fun move(x: Float, y: Float) = canvas.translate(x, y)
    override fun turn(degrees: Float) = canvas.rotate(degrees)
    override fun zoom(sx: Float, sy: Float) = canvas.scale(sx, sy)

    private fun path(s: Shape): Path = s.native as? Path ?: Path().apply {
        fillType = Path.FillType.EVEN_ODD
        val p = s.points
        var i = 0
        for (op in s.ops) when (op) {
            Shape.MOVE -> { moveTo(p[i], p[i + 1]); i += 2 }
            Shape.LINE -> { lineTo(p[i], p[i + 1]); i += 2 }
            Shape.QUAD -> { quadTo(p[i], p[i + 1], p[i + 2], p[i + 3]); i += 4 }
            Shape.CUBIC -> { cubicTo(p[i], p[i + 1], p[i + 2], p[i + 3], p[i + 4], p[i + 5]); i += 6 }
            Shape.CLOSE -> close()
        }
        s.native = this
    }

    private inline fun with(color: Int, act: Paint.() -> Unit) {
        brush.reset()
        brush.isAntiAlias = true
        brush.isFilterBitmap = true
        brush.color = color
        brush.act()
    }

    override fun clip(s: Shape) { canvas.clipPath(path(s)) }
    override fun fill(s: Shape, color: Int) = with(color) { canvas.drawPath(path(s), this) }

    override fun wash(s: Shape, top: Int, bottom: Int) = with(BLACK) {
        shader = LinearGradient(0f, s.box.top, 0f, s.box.bottom, top, bottom, Shader.TileMode.CLAMP)
        canvas.drawPath(path(s), this)
    }

    override fun line(s: Shape, color: Int, width: Float, dash: Float, gap: Float) = with(color) {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        if (dash > 0) pathEffect = DashPathEffect(floatArrayOf(dash, gap), 0f)
        canvas.drawPath(path(s), this)
    }

    override fun blur(s: Shape, color: Int, radius: Float) = with(color) {
        maskFilter = BlurMaskFilter(radius * 1.15f, BlurMaskFilter.Blur.NORMAL)
        canvas.drawPath(path(s), this)
    }

    private val fibreShader by lazy {
        BitmapShader(fibre, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply { setLocalMatrix(Matrix().apply { setScale(0.5f, 0.5f) }) }
    }

    override fun grain(s: Shape, strength: Float) = with(BLACK) {
        shader = fibreShader
        alpha = (strength * 255).roundToInt().coerceIn(0, 255)
        canvas.drawPath(path(s), this)
    }

    override fun glow(x: Float, y: Float, radius: Float, color: Int) {
        if (radius < 0.5f || color ushr 24 == 0) return
        with(BLACK) {
            shader = RadialGradient(x, y, radius, color, color and 0xFFFFFF, Shader.TileMode.CLAMP)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            canvas.drawCircle(x, y, radius, this)
        }
    }

    override fun film(s: Shape, color: Int) = with(color) {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        canvas.drawPath(path(s), this)
    }

    override fun sprite(key: Any, box: Box, alpha: Float, draw: Pen.() -> Unit) {
        if (alpha <= 0.004f) return
        if (making) return draw()
        target.set(box.left, box.top, box.right, box.bottom)
        @Suppress("DEPRECATION") // The one without an edge type needs Android 11.
        val away = canvas.quickReject(target, Canvas.EdgeType.AA)
        if (away) return
        val scale = abs(detail).coerceAtLeast(0.01f)
        val full = key to (ln(scale) * 40).roundToInt()
        val picture = drawer.find(full) ?: make(box, scale, draw).also { drawer.keep(full, it) }
        stamp.alpha = (alpha * 255).roundToInt().coerceIn(0, 255)
        // The picture was made at a scale at most a little different from this one.
        canvas.drawBitmap(picture, null, target, stamp)
    }

    private fun make(box: Box, scale: Float, draw: Pen.() -> Unit): Bitmap {
        val w = ceil(box.width * scale).toInt().coerceIn(1, MOST)
        val h = ceil(box.height * scale).toInt().coerceIn(1, MOST)
        val picture = createBitmap(w, h)
        val pen = CanvasPen(drawer, making = true)
        pen.canvas = Canvas(picture)
        pen.canvas.scale(w / box.width, h / box.height)
        pen.canvas.translate(-box.left, -box.top)
        pen.detail = scale
        pen.draw()
        return picture
    }

    private companion object {
        const val BLACK = 0xFF000000.toInt()
        const val MOST = 4096
    }
}
