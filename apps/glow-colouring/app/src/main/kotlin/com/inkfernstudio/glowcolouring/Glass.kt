package com.inkfernstudio.glowcolouring

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntSize
import com.inkfernstudio.glowcolouring.logic.Act
import com.inkfernstudio.glowcolouring.logic.Box
import com.inkfernstudio.glowcolouring.logic.Mark
import com.inkfernstudio.glowcolouring.logic.Motion
import com.inkfernstudio.glowcolouring.logic.Page
import com.inkfernstudio.glowcolouring.logic.Picture
import com.inkfernstudio.glowcolouring.logic.Spot
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where the 1000 by 1000 page lies on a canvas. */
data class Frame(val left: Float, val top: Float, val scale: Float) {
    fun toPage(at: Offset) = Spot((at.x - left) / scale, (at.y - top) / scale)

    fun toScreen(spot: Spot) = Offset(left + spot.x * scale, top + spot.y * scale)

    companion object {
        /** The largest page that fits in this part of the canvas. */
        fun fit(left: Float, top: Float, right: Float, bottom: Float): Frame {
            val side = min(right - left, bottom - top).coerceAtLeast(1f)
            return Frame(left + (right - left - side) / 2, top + (bottom - top - side) / 2, side / 1000)
        }
    }
}

/** A line under a finger that is still moving. */
class Live(val mark: Mark, val spots: MutableList<Spot>)

/** One painted piece of the picture. When its light changes, the new piece spreads over the old one. */
private class Tile(val group: Group?, val motion: Motion, val pivot: Spot) {
    var marks: List<Mark>? = null
    var image by mutableStateOf<Bitmap?>(null)
    var before by mutableStateOf<Bitmap?>(null)
    var left = 0f
    var top = 0f
    var reveal by mutableFloatStateOf(1f)
    var from = Spot(500f, 500f)
}

/**
 * Keeps a picture as painted pieces, so that a tap repaints one shape and not the page. Painting happens away from
 * the main thread.
 */
class Glass(private val page: Page?, private val size: IntSize, val frame: Frame, private val scope: CoroutineScope) {
    private val tiles: List<Tile> = page?.let { book ->
        groups(book).map { Tile(it, book.parts[it.part].motion, book.parts[it.part].pivot) }
    } ?: listOf(Tile(null, Motion.STILL, Spot(500f, 500f)))

    /** Grows with every repaint, so that a line under a finger is let go only when the page has it. */
    var painted by mutableIntStateOf(-1)
        private set
    val ready get() = painted >= 0

    private val recent = ArrayDeque<Pair<List<Mark>, Bitmap>>()
    private val view = Box(-frame.left / frame.scale, -frame.top / frame.scale, (size.width - frame.left) / frame.scale, (size.height - frame.top) / frame.scale)

    suspend fun show(picture: Picture, spread: Boolean) {
        if (page == null) draw(picture) else light(picture, spread)
        painted = picture.marks.size
    }

    private suspend fun light(picture: Picture, spread: Boolean) = coroutineScope {
        val marks = Glow.byRegion(picture)
        tiles.filter { it.marks != marks[it.group!!.region].orEmpty() }.map { tile ->
            async {
                val now = marks[tile.group!!.region].orEmpty()
                val image = withContext(Dispatchers.Default) { paint(tile, now) } ?: return@async
                val old = tile.image
                val last = now.lastOrNull()
                tile.marks = now
                val spreads = spread && old != null && last?.act == Act.FILL
                tile.before = if (spreads) old else null
                tile.from = Spot(last?.x?.toFloat() ?: 500f, last?.y?.toFloat() ?: 500f)
                tile.reveal = if (spreads) 0f else 1f
                tile.image = image
                if (spreads) {
                    scope.launch {
                        animate(0f, 1f, animationSpec = tween(460, easing = FastOutSlowInEasing)) { value, _ -> if (tile.image === image) tile.reveal = value }
                        if (tile.image === image) tile.before = null
                    }
                }
            }
        }.awaitAll()
        Unit
    }

    private fun paint(tile: Tile, marks: List<Mark>): Bitmap? {
        val group = tile.group ?: return null
        val moves = tile.motion != Motion.STILL
        // A piece that moves keeps a margin beyond the screen, so that its edge never shows.
        val room = if (moves) view.grow(120f) else view
        val box = Box(max(group.box.left, room.left), max(group.box.top, room.top), min(group.box.right, room.right), min(group.box.bottom, room.bottom))
        if (box.width <= 1 || box.height <= 1) return null
        tile.left = box.left
        tile.top = box.top
        val bitmap = Bitmap.createBitmap(ceil(box.width * frame.scale).toInt().coerceAtLeast(1), ceil(box.height * frame.scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(frame.scale, frame.scale)
        canvas.translate(-box.left, -box.top)
        Glow.group(canvas, group.shapes, marks)
        return bitmap
    }

    private suspend fun draw(picture: Picture) {
        val tile = tiles.single()
        val marks = picture.visible
        if (tile.marks == marks) return
        val image = withContext(Dispatchers.Default) {
            recent.lastOrNull { it.first == marks }?.second ?: run {
                val base = recent.lastOrNull { (old, _) -> old.size < marks.size && marks.subList(0, old.size) == old }
                val bitmap = base?.second?.copy(Bitmap.Config.ARGB_8888, true)
                    ?: Bitmap.createBitmap(size.width.coerceAtLeast(1), size.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.translate(frame.left, frame.top)
                canvas.scale(frame.scale, frame.scale)
                for (mark in marks.drop(base?.first?.size ?: 0)) Glow.stroke(canvas, mark.spots, mark, onPage = false)
                bitmap
            }
        }
        recent.removeAll { it.first == marks }
        recent.addLast(marks to image)
        while (recent.size > KEPT) recent.removeFirst()
        tile.left = view.left
        tile.top = view.top
        tile.marks = marks
        tile.image = image
    }

    /** [time] is in seconds. When [awake], each part moves in its own way. */
    fun drawOn(canvas: Canvas, live: List<Live>, awake: Float, time: Float) {
        for (tile in tiles) {
            val image = tile.image
            if (image != null) {
                canvas.save()
                canvas.translate(frame.left, frame.top)
                canvas.scale(frame.scale, frame.scale)
                if (awake > 0) move(canvas, tile, awake, time)
                canvas.translate(tile.left, tile.top)
                canvas.scale(1 / frame.scale, 1 / frame.scale)
                val before = tile.before
                if (before != null && tile.reveal < 1f) {
                    canvas.drawBitmap(before, 0f, 0f, smooth)
                    val x = (tile.from.x - tile.left) * frame.scale
                    val y = (tile.from.y - tile.top) * frame.scale
                    val far = max(hypot(max(x, image.width - x), max(y, image.height - y)), 1f)
                    val clip = android.graphics.Path().apply { addCircle(x, y, far * tile.reveal + 1, android.graphics.Path.Direction.CW) }
                    canvas.clipPath(clip)
                }
                canvas.drawBitmap(image, 0f, 0f, smooth)
                canvas.restore()
            }
            for (line in live) {
                if (tile.group != null && (line.mark.region < 0 || line.mark.region != tile.group.region)) continue
                val erasing = page == null && line.mark.brush == com.inkfernstudio.glowcolouring.logic.Brush.DARK
                canvas.save()
                canvas.translate(frame.left, frame.top)
                canvas.scale(frame.scale, frame.scale)
                if (tile.group != null) canvas.clipPath(tile.group.shapes.first { it.region == line.mark.region }.outline.path())
                if (erasing) {
                    // On the screen itself there is nothing to cut out, so the line shows the night instead.
                    Glow.stroke(canvas, line.spots, line.mark, onPage = false, paint = Night.FAR)
                } else {
                    Glow.stroke(canvas, line.spots, line.mark, onPage = page != null, coarse = true)
                }
                canvas.restore()
            }
        }
    }

    private fun move(canvas: Canvas, tile: Tile, awake: Float, time: Float) {
        val x = tile.pivot.x
        val y = tile.pivot.y
        val beat = time * 2 * PI.toFloat()
        val own = tile.group!!.part * .7f
        when (tile.motion) {
            Motion.STILL -> Unit
            Motion.SWAY -> canvas.rotate(3.6f * awake * sin(beat * .42f + own), x, y)
            Motion.BOB -> canvas.translate(0f, 13f * awake * sin(beat * .45f + own))
            Motion.SPIN -> canvas.rotate(time * 120f * awake, x, y)
            Motion.FLAP -> canvas.scale(1 - .24f * awake * (.5f + .5f * sin(beat * 1.1f)), 1f, x, y)
            Motion.DRIFT -> canvas.translate(26f * awake * sin(beat * .16f + own), 0f)
            Motion.PULSE -> {
                val size = 1 + .05f * awake * sin(beat * 1.3f + own)
                canvas.scale(size, size, x, y)
            }
        }
    }

    private companion object {
        const val KEPT = 5
        val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
    }
}

/**
 * A picture on its page, filling whatever room it gets. [place] says where the page itself lies, and scenery runs on
 * to the edges.
 */
@Composable
fun GlassView(
    page: Page?,
    picture: Picture,
    size: IntSize,
    frame: Frame,
    time: State<Float>,
    modifier: Modifier = Modifier,
    live: List<Live> = emptyList(),
    /** Changes whenever a finger moves. */
    tick: State<Int>? = null,
    awake: State<Float>? = null,
    spread: Boolean = true,
    onPainted: (Int) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val glass = remember(page, size, frame) { Glass(page, size, frame, scope) }
    LaunchedEffect(glass, picture.marks) {
        glass.show(picture, spread)
        onPainted(picture.marks.size)
    }
    Canvas(modifier) {
        tick?.value
        val moving = awake?.value ?: 0f
        val now = if (moving > 0) time.value else 0f
        drawIntoCanvas { glass.drawOn(it.nativeCanvas, live, moving, now) }
    }
}
