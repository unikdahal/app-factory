package com.inkfernstudio.babyphoneanimals

import android.graphics.BitmapShader
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.inkfernstudio.babyphoneanimals.logic.Ground
import com.inkfernstudio.babyphoneanimals.logic.clay.Affine
import com.inkfernstudio.babyphoneanimals.logic.clay.Dent
import com.inkfernstudio.babyphoneanimals.logic.clay.Kiln
import com.inkfernstudio.babyphoneanimals.logic.clay.Piece
import com.inkfernstudio.babyphoneanimals.logic.clay.Toys
import com.inkfernstudio.babyphoneanimals.logic.clay.ell
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Where a finger is on a lump, in design units, and how deep it has sunk in: 0 to 1, a little below 0 as it bounces back. */
@Stable
class Finger {
    var x by mutableStateOf(0f)
    var y by mutableStateOf(0f)
    val depth = Animatable(0f)

    suspend fun down() = depth.animateTo(1f, spring(0.7f, 2200f))
    suspend fun up() = depth.animateTo(0f, spring(0.28f, Spring.StiffnessMediumLow))

    /** A press without a finger, for TalkBack or for a key that plays by itself. */
    fun tap(scope: CoroutineScope) {
        scope.launch {
            x = 0f
            y = 0f
            down()
            up()
        }
    }
}

/** The grain for designs that are measured in screen points, like keys and bars. */
const val POINTS = 0.42f

private val lamp = LightingColorFilter(0xFFCFC6D8.toInt(), 0)

/** Draws baked clay, straight or bent. Reuses its arrays, because this runs for every limb in every frame. */
class ClayPress {
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val target = RectF()
    private val meshes = HashMap<Int, FloatArray>()

    /**
     * [origin] is where the design's 0,0 is on the screen, [unit] is pixels for one design unit.
     * [finger] is in the same units, after [matrix] has moved the limb.
     */
    @Suppress("LongParameterList")
    fun DrawScope.clay(
        image: ClayImage, origin: Offset, unit: Float, matrix: Affine? = null, finger: Finger? = null,
        reach: Float = 150f, evening: Boolean = false, alpha: Float = 1f, cells: Int = 8,
    ) {
        paint.alpha = (alpha * 255).roundToInt().coerceIn(0, 255)
        if (paint.alpha == 0) return
        paint.colorFilter = if (evening) lamp else null
        val depth = finger?.depth?.value ?: 0f
        drawIntoCanvas { canvas ->
            if (matrix == null && depth == 0f) {
                val l = origin.x + image.left * unit
                val t = origin.y + image.top * unit
                target.set(l, t, l + image.width * unit, t + image.height * unit)
                canvas.nativeCanvas.drawBitmap(image.bitmap, null, target, paint)
            } else {
                val mesh = meshes.getOrPut(cells) { FloatArray((cells + 1) * (cells + 1) * 2) }
                var i = 0
                for (row in 0..cells) for (col in 0..cells) {
                    val ux = image.left + image.width * col / cells
                    val uy = image.top + image.height * row / cells
                    mesh[i++] = matrix?.x(ux, uy) ?: ux
                    mesh[i++] = matrix?.y(ux, uy) ?: uy
                }
                if (finger != null) Dent.press(mesh, finger.x, finger.y, reach, depth)
                i = 0
                while (i < mesh.size) {
                    mesh[i] = origin.x + mesh[i] * unit
                    mesh[i + 1] = origin.y + mesh[i + 1] * unit
                    i += 2
                }
                canvas.nativeCanvas.drawBitmapMesh(image.bitmap, cells, cells, mesh, 0, null, 0, paint)
            }
        }
    }

    /** The hollow under a finger: dark towards the lamp, light on the far side. */
    fun DrawScope.hollow(finger: Finger, origin: Offset, unit: Float, reach: Float) {
        val depth = finger.depth.value.coerceIn(0f, 1f)
        if (depth < 0.02f) return
        val r = reach * unit
        val at = Offset(origin.x + finger.x * unit, origin.y + finger.y * unit)
        val dark = at + Offset(-r * 0.10f, -r * 0.14f)
        val light = at + Offset(r * 0.20f, r * 0.30f)
        drawCircle(Brush.radialGradient(listOf(Color(0x502A1412).copy(alpha = 0.34f * depth), Color.Transparent), dark, r * 0.62f), r * 0.62f, dark)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.16f * depth), Color.Transparent), light, r * 0.36f), r * 0.36f, light)
    }
}

/** A lump that only shows. The design's 0,0 is in the middle of the box, [units] is how many units fit across it. */
@Composable
fun Lump(name: String, units: Float, modifier: Modifier = Modifier, bakeAt: Float = 1f, grain: Float = 1f, pieces: () -> List<Piece>) {
    val press = remember { ClayPress() }
    val evening = LocalEvening.current
    val density = LocalDensity.current
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val px = with(density) { maxWidth.toPx() }
        val unit = px / units
        val image by remember(name, unit) { Studio.image(name, (unit * bakeAt).coerceAtLeast(0.05f), grain, pieces) }
        Box(
            Modifier.matchParentSize().drawBehind {
                image?.let { with(press) { clay(it, center, unit, evening = evening) } }
            },
        )
    }
}

/**
 * A lump that gives way under a finger and springs back. It answers when it is touched, not when it is let go,
 * because that is when a small child looks. [label] is only for TalkBack.
 */
@Composable
fun Squishy(
    name: String,
    label: String,
    units: Float,
    modifier: Modifier = Modifier,
    finger: Finger = remember { Finger() },
    chosen: Boolean? = null,
    grain: Float = 1f,
    pieces: () -> List<Piece>,
    onPress: () -> Unit,
    inside: @Composable BoxScope.() -> Unit = {},
) {
    val press = remember { ClayPress() }
    val evening = LocalEvening.current
    val density = LocalDensity.current
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.poke(label, finger, units, chosen, null, onPress)) {
        val unit = with(density) { maxWidth.toPx() } / units
        val image by remember(name, unit) { Studio.image(name, unit.coerceAtLeast(0.05f), grain, pieces) }
        val pop = remember { Animatable(0.6f) }
        val here = image != null
        androidx.compose.runtime.LaunchedEffect(here) { if (here) pop.animateTo(1f, spring(0.45f, Spring.StiffnessMediumLow)) }
        Box(
            Modifier.matchParentSize().drawBehind {
                val ready = image ?: return@drawBehind
                val d = finger.depth.value
                with(press) {
                    val s = pop.value * (1f - d * 0.055f)
                    clay(ready, center, unit * s, Affine.STILL, finger, units * 0.62f, evening, cells = 10)
                    hollow(finger, center, unit * s, units * 0.40f)
                }
            },
            content = inside,
        )
    }
}

/** The touch itself: a dent where the finger is, a tick in the hand, and [onPress] at once. */
fun Modifier.poke(label: String, finger: Finger, units: Float, chosen: Boolean? = null, locate: ((Offset, IntSize) -> Offset)? = null, onPress: () -> Unit): Modifier = composed {
    val den = LocalDen.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val act by rememberUpdatedState(onPress)
    val where by rememberUpdatedState(locate)
    pointerInput(finger, units) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            val unit = size.width / units
            val at = where?.invoke(down.position, size) ?: Offset((down.position.x - size.width / 2f) / unit, (down.position.y - size.height / 2f) / unit)
            finger.x = at.x
            finger.y = at.y
            scope.launch { finger.down() }
            den.touch(view)
            act()
            waitForUpOrCancellation()
            scope.launch { finger.up() }
        }
    }.semantics(mergeDescendants = true) {
        role = Role.Button
        contentDescription = label
        if (chosen != null) selected = chosen
        onClick {
            finger.tap(scope)
            act()
            true
        }
    }
}

private object Felt {
    val tile by lazy {
        val s = Kiln.feltTile()
        android.graphics.Bitmap.createBitmap(s.pixels, s.width, s.height, android.graphics.Bitmap.Config.ARGB_8888)
    }
    val brush by lazy { ShaderBrush(BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)) }
}

/** A whole table of felt. The colour changes slowly when the room does. */
@Composable
fun FeltTable(ground: Ground, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val evening = LocalEvening.current
    val color by animateColorAsState(Color(if (evening) ground.evening else ground.day), tween(450), label = "felt")
    Box(
        modifier.drawBehind {
            drawRect(color)
            drawRect(Felt.brush, alpha = if (evening) 0.42f else 1f)
            // One lamp, upper left.
            drawRect(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = if (evening) 0.07f else 0.20f), Color.Transparent, Color(0xFF20100C).copy(alpha = if (evening) 0.30f else 0.16f)),
                    Offset(size.width * 0.25f, size.height * 0.12f), maxOf(size.width, size.height) * 1.05f,
                ),
            )
        },
        content = content,
    )
}

/** A soft shadow on the table, wide and flat. */
fun DrawScope.tableShadow(center: Offset, width: Float, strength: Float) {
    scale(1f, 0.17f, center) {
        drawCircle(Brush.radialGradient(listOf(Color(0xFF24100C).copy(alpha = 0.46f * strength), Color(0xFF24100C).copy(alpha = 0.20f * strength), Color.Transparent), center, width / 2), width / 2, center)
    }
}

/** A lighter or deeper version of a felt colour, for patches sewn on top of it. */
fun shade(color: Int, by: Float): Long {
    fun c(shift: Int): Long {
        val v = color shr shift and 255
        return (if (by >= 0) v + (255 - v) * by else v * (1 + by)).toLong().coerceIn(0, 255)
    }
    return 0xFF000000L or (c(16) shl 16) or (c(8) shl 8) or c(0)
}

/** Round clay button of [Toys]: a coloured pebble with something pressed onto it. */
fun pebble(color: Long, vararg top: Piece): List<Piece> = Toys.tile(color) + top

/** The felt that patches are cut from: by day the table's own colour, in the evening its deep one. */
@Composable
fun Ground.cloth(): Int = if (LocalEvening.current) evening else day

/** What is behind a big friend: a hill to stand on and clouds that drift, all cut from the same felt as the table. */
@Composable
fun Hillside(ground: Ground, hill: Float) {
    val den = LocalDen.current
    val cloth = ground.cloth()
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth.value
        val h = maxHeight.value
        listOf(Triple(0.16f, 0.10f, 0.40f), Triple(0.84f, 0.17f, 0.34f), Triple(0.60f, 0.078f, 0.20f)).forEachIndexed { i, (x, y, size) ->
            val cloud = (minOf(w, h) * size).dp
            Lump(
                "cloud-$cloth-$i", 220f,
                Modifier.graphicsLayer {
                    translationX = (w * x).dp.toPx() - cloud.toPx() / 2 + kotlin.math.sin(den.time.floatValue * 0.16f + i * 2f) * 12.dp.toPx() * den.alive
                    translationY = (h * y).dp.toPx()
                }.size(cloud, cloud * 0.5f),
                grain = 0.7f,
            ) { Toys.sewn(Toys.cloud(200f), shade(cloth, 0.42f), shade(cloth, -0.16f), 9f, 0.5f, 1.5f, 9f) }
        }
        Lump("hill-$cloth-${w.toInt()}x${(h * hill).toInt()}", 1000f, Modifier.align(Alignment.BottomCenter).size(w.dp, (h * hill).dp), bakeAt = 0.7f) {
            val tall = 1000f * h * hill / w
            Toys.sewn(ell(0f, tall * 0.60f, 700f, tall), shade(cloth, -0.13f), shade(cloth, 0.35f), 26f, 0.5f, 4f, 28f)
        }
    }
}
