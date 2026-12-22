package com.inkfernstudio.glowcolouring

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import com.inkfernstudio.glowcolouring.logic.Act
import com.inkfernstudio.glowcolouring.logic.Box
import com.inkfernstudio.glowcolouring.logic.Brush
import com.inkfernstudio.glowcolouring.logic.Ink
import com.inkfernstudio.glowcolouring.logic.Light
import com.inkfernstudio.glowcolouring.logic.Mark
import com.inkfernstudio.glowcolouring.logic.Outline
import com.inkfernstudio.glowcolouring.logic.Page
import com.inkfernstudio.glowcolouring.logic.Picture
import com.inkfernstudio.glowcolouring.logic.Props
import com.inkfernstudio.glowcolouring.logic.Shape
import com.inkfernstudio.glowcolouring.logic.Spot
import com.inkfernstudio.glowcolouring.logic.Stamp
import com.inkfernstudio.glowcolouring.logic.Strokes
import com.inkfernstudio.glowcolouring.logic.Weave
import com.inkfernstudio.glowcolouring.logic.star
import kotlin.math.max
import kotlin.math.min

/** The colours of the night. Everything else is light. */
object Night {
    const val PAGE = 0x0C1130
    const val FAR = 0x121A40
    const val DEEP = 0x070A20
    const val MOON = 0x8EA6F0
    const val WHITE = 0xFFFFFF
    const val EYE = 0x0A0D26
}

fun mix(a: Int, b: Int, t: Float): Int {
    fun part(shift: Int): Int {
        val x = (a shr shift) and 255
        val y = (b shr shift) and 255
        return (x + (y - x) * t).toInt().coerceIn(0, 255) shl shift
    }
    return part(16) or part(8) or part(0)
}

fun Int.at(alpha: Float): Int = ((alpha.coerceIn(0f, 1f) * 255).toInt() shl 24) or (this and 0xFFFFFF)

fun Outline.path(): Path = Path().also { path ->
    path.fillType = Path.FillType.EVEN_ODD
    for (track in tracks) {
        path.moveTo(track.start.x, track.start.y)
        for (b in track.bends) path.cubicTo(b.x1, b.y1, b.x2, b.y2, b.x, b.y)
        if (track.closed) path.close()
    }
}

/** Draws light. All sizes are in page units, so the canvas has to be scaled first. */
object Glow {
    private val rainbow = intArrayOf(0, 2, 4, 6, 8, 10, 12, 0).map { Light.entries[it].rgb.at(1f) }.toIntArray()

    private fun line(rgb: Int, width: Float, alpha: Float = 1f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        color = rgb.at(alpha)
    }

    private fun solid(rgb: Int, alpha: Float = 1f) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rgb.at(alpha) }

    /** A wide soft light and a narrow bright one. The blur works on bitmaps only, not on the screen itself. */
    fun halo(canvas: Canvas, path: Path, rgb: Int, width: Float, strength: Float) {
        canvas.drawPath(path, line(rgb, width * 3, .5f * strength).apply { maskFilter = BlurMaskFilter(width * 3f, BlurMaskFilter.Blur.NORMAL) })
        canvas.drawPath(path, line(rgb, width * 1.6f, .75f * strength).apply { maskFilter = BlurMaskFilter(width * 1.1f, BlurMaskFilter.Blur.NORMAL) })
    }

    /** One bent glass tube. */
    fun tube(canvas: Canvas, path: Path, rgb: Int, width: Float, on: Float = 1f) {
        if (on > 0) halo(canvas, path, rgb, width, .85f * on)
        canvas.drawPath(path, line(mix(mix(rgb, Night.PAGE, .72f), rgb, on), width))
        if (on > 0) canvas.drawPath(path, line(mix(rgb, Night.WHITE, .75f), width * .45f, on))
    }

    /** One region of a page with everything on it, and the small lines that belong to it. */
    fun group(canvas: Canvas, shapes: List<Shape>, marks: List<Mark>, sheer: Boolean = false) {
        var light = Night.MOON
        for (shape in shapes) {
            val path = shape.outline.path()
            when (shape.ink) {
                Ink.REGION, Ink.BACKDROP -> {
                    val fill = marks.lastOrNull { it.act == Act.FILL }
                    val since = marks.indexOfLast { it.act == Act.FILL }
                    val strokes = marks.drop(since + 1).filter { it.act == Act.STROKE }
                    light = region(canvas, shape, path, fill, strokes, sheer)
                }
                Ink.WIRE -> if (light == Night.MOON) {
                    halo(canvas, path, Night.MOON, 5f, .4f)
                    canvas.drawPath(path, line(Night.MOON, 6f, .9f))
                } else {
                    canvas.drawPath(path, line(mix(light, Night.PAGE, .72f), 9f, .9f))
                }
                Ink.SHADE -> {
                    canvas.drawPath(path, solid(Night.EYE))
                    canvas.drawPath(path, line(if (light == Night.MOON) light else mix(light, Night.PAGE, .6f), 4f, .8f))
                }
                Ink.GLINT -> {
                    halo(canvas, path, Night.WHITE, 3f, .5f)
                    canvas.drawPath(path, solid(Night.WHITE))
                }
            }
        }
    }

    private fun region(canvas: Canvas, shape: Shape, path: Path, fill: Mark?, strokes: List<Mark>, sheer: Boolean): Int {
        val back = shape.ink == Ink.BACKDROP
        val box = shape.outline.box.let { Box(max(it.left, 0f), max(it.top, 0f), min(it.right, 1000f), min(it.bottom, 1000f)) }
        val middle = box.middle
        val wide = max(box.width, box.height).coerceAtLeast(40f) * .62f
        var light = Night.MOON
        if (fill == null) {
            if (!back) halo(canvas, path, Night.MOON, 6f, .38f)
            if (!sheer || !back) canvas.drawPath(path, solid(if (back) mix(Night.PAGE, 0x18224F, .5f) else Night.PAGE))
        } else {
            light = if (fill.weave == Weave.RAINBOW) Light.MOON.rgb else Light.entries[fill.light.coerceIn(0, 15)].rgb
            if (back) {
                val paint = solid(light)
                paint.shader = RadialGradient(
                    middle.x, box.top + box.height * .75f, wide * 1.3f,
                    intArrayOf(mix(light, Night.PAGE, .42f).at(1f), mix(light, Night.PAGE, .68f).at(1f), mix(light, Night.PAGE, .84f).at(1f)),
                    floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP,
                )
                canvas.drawPath(path, paint)
                if (fill.weave == Weave.RAINBOW) canvas.drawPath(path, solid(light, .3f).apply { shader = bow() })
            } else {
                halo(canvas, path, light, 10f, .62f)
                val paint = solid(light)
                paint.shader = if (fill.weave == Weave.RAINBOW) {
                    bow()
                } else {
                    RadialGradient(
                        middle.x - wide * .12f, middle.y - wide * .2f, wide * 1.15f,
                        intArrayOf(mix(light, Night.WHITE, .3f).at(1f), light.at(1f), mix(light, Night.PAGE, .3f).at(1f)),
                        floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawPath(path, paint)
            }
            if (fill.weave != Weave.PLAIN && fill.weave != Weave.RAINBOW) {
                canvas.save()
                canvas.clipPath(path)
                weave(canvas, fill.weave, shape.outline.box, mix(light, Night.WHITE, .72f), if (back) .28f else .72f)
                canvas.restore()
            }
        }
        if (strokes.isNotEmpty() || (fill != null && !back)) {
            canvas.save()
            canvas.clipPath(path)
            if (fill != null && !back) {
                // The glass is brighter towards its edge.
                val edge = line(mix(light, Night.WHITE, .5f), 26f, .42f)
                edge.maskFilter = BlurMaskFilter(16f, BlurMaskFilter.Blur.NORMAL)
                canvas.drawPath(path, edge)
            }
            for (mark in strokes) stroke(canvas, mark.spots, mark, onPage = true)
            canvas.restore()
        }
        when {
            fill == null -> canvas.drawPath(path, line(Night.MOON, if (back) 4f else 7f, if (back) .55f else .95f))
            back -> {
                halo(canvas, path, light, 5f, .4f)
                canvas.drawPath(path, line(mix(light, Night.WHITE, .25f), 4f, .75f))
            }
            else -> canvas.drawPath(path, line(mix(light, Night.WHITE, .72f), 6.5f))
        }
        return light
    }

    private fun bow(alpha: Float = 1f) = LinearGradient(
        0f, 0f, 460f, 330f,
        if (alpha == 1f) rainbow else rainbow.map { it.at(alpha) }.toIntArray(), null, Shader.TileMode.REPEAT,
    )

    private val little = star(0f, 0f, 1f, 5, .5f)
    private val spark = star(0f, 0f, 1f, 4, .2f, soft = false)

    private fun weave(canvas: Canvas, weave: Weave, box: Box, rgb: Int, alpha: Float) {
        val left = max(box.left, -300f)
        val right = min(box.right, 1300f)
        val top = max(box.top, -600f)
        val bottom = min(box.bottom, 1600f)
        val paint = solid(rgb, alpha)
        when (weave) {
            Weave.DOTS, Weave.STARS -> {
                val gap = if (weave == Weave.DOTS) 46f else 66f
                val unit = little.path()
                var row = 0
                var y = top + gap / 2
                while (y < bottom) {
                    var x = left + if (row % 2 == 0) gap / 2 else gap
                    while (x < right) {
                        if (weave == Weave.DOTS) {
                            canvas.drawCircle(x, y, 9f, paint)
                        } else {
                            canvas.save()
                            canvas.translate(x, y)
                            canvas.scale(19f, 19f)
                            canvas.drawPath(unit, paint)
                            canvas.restore()
                        }
                        x += gap
                    }
                    row++
                    y += gap * .8f
                }
            }
            Weave.STRIPES -> {
                val pen = line(rgb, 13f, alpha * .85f)
                var x = left - (bottom - top)
                while (x < right) {
                    canvas.drawLine(x, bottom, x + (bottom - top), top, pen)
                    x += 48f
                }
            }
            Weave.WAVES -> {
                val pen = line(rgb, 9f, alpha)
                var y = top + 16
                while (y < bottom + 30) {
                    val path = Path()
                    path.moveTo(left, y)
                    var x = left
                    while (x < right) {
                        path.quadTo(x + 16, y - 20, x + 32, y)
                        path.quadTo(x + 48, y + 20, x + 64, y)
                        x += 64
                    }
                    canvas.drawPath(path, pen)
                    y += 42
                }
            }
            else -> Unit
        }
    }

    /**
     * A brush line, under every turn of its mirror. The same code draws the line under a moving finger and the
     * finished one, so nothing changes when the finger lifts.
     */
    fun stroke(canvas: Canvas, spots: List<Spot>, mark: Mark, onPage: Boolean, paint: Int? = null, coarse: Boolean = false) {
        if (spots.isEmpty()) return
        val turns = if (onPage) listOf(null) else mark.mirror.turns
        val path = Strokes.outline(spots).path()
        val rgb = Light.entries[mark.light.coerceIn(0, 15)].rgb
        val width = mark.nib.width
        val stamps = when (mark.brush) {
            Brush.FAIRY -> Strokes.stamps(spots, 34f + width, mark.seed)
            Brush.STARDUST -> Strokes.stamps(spots, 7f, mark.seed, spread = 12f + width * 1.1f)
            Brush.STARS, Brush.HEARTS -> Strokes.stamps(spots, 26f + width * 1.5f, mark.seed)
            Brush.BUBBLES -> Strokes.stamps(spots, 16f + width * .8f, mark.seed, spread = width * .7f)
            else -> emptyList()
        }
        for (turn in turns) {
            canvas.save()
            if (turn != null) {
                canvas.translate(500f, 500f)
                canvas.rotate(turn.degrees)
                if (turn.reflected) canvas.scale(-1f, 1f)
                canvas.translate(-500f, -500f)
            }
            when (mark.brush) {
                Brush.GLOW, Brush.RAINBOW -> light(canvas, path, rgb, width, if (mark.brush == Brush.RAINBOW) bow() else null, coarse)
                Brush.DARK -> {
                    val pen = line(paint ?: Night.PAGE, width * 1.7f)
                    if (!onPage && paint == null) pen.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                    canvas.drawPath(path, pen)
                }
                Brush.FAIRY -> {
                    canvas.drawPath(path, line(mix(rgb, Night.PAGE, .45f), 4f))
                    for (stamp in stamps) bulb(canvas, stamp, Light.entries[(mark.light + stamp.tone % 3 * 5) % 16].rgb, 7f + width * .3f)
                }
                Brush.STARDUST -> {
                    val unit = spark.path()
                    stamps.forEachIndexed { i, stamp ->
                        val tone = mix(rgb, Night.WHITE, stamp.tone % 100 / 100f)
                        if (i % 7 == 0) {
                            shape(canvas, unit, stamp, tone, 9f + width * .42f, turned = false)
                        } else {
                            canvas.drawCircle(stamp.x, stamp.y, stamp.size * (2f + width * .05f), solid(tone, .45f + stamp.size * .5f))
                        }
                    }
                }
                Brush.STARS -> stamps.forEach { shape(canvas, little.path(), it, shade(rgb, it), 9f + width * .72f, turned = true) }
                Brush.HEARTS -> {
                    val heart = Props.heart.path().apply { transform(Matrix().apply { setScale(.02f, .02f) }) }
                    stamps.forEach { shape(canvas, heart, it.copy(turn = it.turn % 50 - 25), shade(rgb, it), 9f + width * .7f, turned = true) }
                }
                Brush.BUBBLES -> stamps.forEach { bubble(canvas, it, shade(rgb, it), (6f + width * .75f) * it.size) }
            }
            canvas.restore()
        }
    }

    private fun shade(rgb: Int, stamp: Stamp) = mix(rgb, Night.WHITE, stamp.tone % 5 * .1f)

    /** Layers of the same line, each narrower and brighter. */
    private fun light(canvas: Canvas, path: Path, rgb: Int, width: Float, shader: Shader?, coarse: Boolean) {
        fun layer(size: Float, alpha: Float, tone: Int = rgb, colours: Shader? = shader) {
            canvas.drawPath(path, line(tone, size, alpha).apply { this.shader = colours })
        }
        // Many faint layers look like one soft light. Under a moving finger half of them will do.
        val layers = if (coarse) 7 else 14
        for (i in 0 until layers) {
            val t = i / (layers - 1f)
            layer(width * (3.6f - 2.5f * t), (.018f + .075f * t * t) * 14 / layers)
        }
        layer(width, 1f)
        layer(width * .62f, .35f, Night.WHITE, null)
        layer(width * .36f, .75f, Night.WHITE, null)
    }

    private fun glow(canvas: Canvas, x: Float, y: Float, r: Float, rgb: Int) {
        val paint = solid(rgb)
        paint.shader = RadialGradient(
            x, y, r * 2.6f, intArrayOf(rgb.at(.62f), rgb.at(.4f), rgb.at(.13f), rgb.at(0f)), floatArrayOf(0f, .36f, .66f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(x, y, r * 2.6f, paint)
    }

    private fun bulb(canvas: Canvas, stamp: Stamp, rgb: Int, r: Float) {
        glow(canvas, stamp.x, stamp.y + r, r, rgb)
        canvas.drawCircle(stamp.x, stamp.y + r, r, solid(rgb))
        canvas.drawCircle(stamp.x - r * .25f, stamp.y + r * .75f, r * .42f, solid(mix(rgb, Night.WHITE, .8f)))
    }

    private fun shape(canvas: Canvas, unit: Path, stamp: Stamp, rgb: Int, size: Float, turned: Boolean) {
        val r = size * stamp.size
        glow(canvas, stamp.x, stamp.y, r * .9f, rgb)
        canvas.save()
        canvas.translate(stamp.x, stamp.y)
        if (turned) canvas.rotate(stamp.turn)
        canvas.scale(r, r)
        canvas.drawPath(unit, solid(rgb))
        canvas.scale(.5f, .5f)
        canvas.drawPath(unit, solid(Night.WHITE, .65f))
        canvas.restore()
    }

    private fun bubble(canvas: Canvas, stamp: Stamp, rgb: Int, r: Float) {
        glow(canvas, stamp.x, stamp.y, r * .8f, rgb)
        canvas.drawCircle(stamp.x, stamp.y, r, solid(rgb, .22f))
        canvas.drawCircle(stamp.x, stamp.y, r, line(mix(rgb, Night.WHITE, .35f), max(2.2f, r * .13f)))
        canvas.drawCircle(stamp.x - r * .36f, stamp.y - r * .38f, r * .2f, solid(Night.WHITE, .85f))
    }

    // Whole pictures, for thumbnails and sharing.

    /** The marks each region of a page shows. */
    fun byRegion(picture: Picture?): Map<Int, List<Mark>> = picture?.visible.orEmpty().filter { it.region >= 0 }.groupBy { it.region }

    fun picture(page: Page?, picture: Picture?, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (page != null) {
            canvas.drawColor(Night.PAGE.at(1f))
            canvas.scale(size / 1000f, size / 1000f)
            val marks = byRegion(picture)
            for (group in groups(page)) group(canvas, group.shapes, marks[group.region].orEmpty())
        } else {
            sky(canvas, size.toFloat(), size.toFloat())
            val marks = picture?.visible.orEmpty()
            // A drawing can run past the square. Then it's shown a little smaller.
            var reach = 500f
            for (mark in marks) for (turn in mark.mirror.turns) for (spot in mark.spots) {
                val place = mark.mirror.place(spot, turn)
                reach = max(reach, max(kotlin.math.abs(place.x - 500), kotlin.math.abs(place.y - 500)) + mark.nib.width)
            }
            val layer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val ink = Canvas(layer)
            ink.scale(size / (2 * reach), size / (2 * reach))
            ink.translate(reach - 500, reach - 500)
            for (mark in marks) stroke(ink, mark.spots, mark, onPage = false)
            canvas.drawBitmap(layer, 0f, 0f, null)
            layer.recycle()
        }
        return bitmap
    }

    /** A prop without a background. */
    fun prop(page: Page, lights: List<Int>, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(size / 1000f, size / 1000f)
        for (group in groups(page)) group(canvas, group.shapes, sample(lights, group.region))
        return bitmap
    }

    fun sample(lights: List<Int>, region: Int): List<Mark> =
        lights.getOrNull(region)?.let { listOf(Mark(Act.FILL, it, region)) }.orEmpty()

    fun sky(canvas: Canvas, width: Float, height: Float) {
        val paint = Paint()
        paint.shader = LinearGradient(0f, 0f, 0f, height, intArrayOf(0x0A0D2A.at(1f), 0x121944.at(1f), 0x1A2358.at(1f)), null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width, height, paint)
    }
}

/** A region with the lines that sit on it. It's painted as one piece. */
class Group(val region: Int, val part: Int, val shapes: List<Shape>) {
    val box: Box = shapes.map { it.outline.box }.reduce(Box::join).grow(64f)
}

fun groups(page: Page): List<Group> {
    val out = ArrayList<Group>()
    page.parts.forEachIndexed { p, part ->
        var shapes = ArrayList<Shape>()
        var region = -1
        fun close() {
            if (shapes.isNotEmpty()) out += Group(region, p, shapes)
            shapes = ArrayList()
        }
        for (shape in part.shapes) {
            if (shape.region >= 0) {
                close()
                region = shape.region
            }
            shapes += shape
        }
        close()
    }
    return out
}
