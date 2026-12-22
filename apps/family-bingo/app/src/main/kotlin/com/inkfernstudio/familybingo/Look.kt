package com.inkfernstudio.familybingo

import android.graphics.Bitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkfernstudio.familybingo.logic.Ink
import com.inkfernstudio.familybingo.logic.Linen
import kotlin.random.Random

/** The table. Everything lies on dyed cloth under one lamp; [night] turns the lamp down. */
@Immutable
data class Table(
    val cloth: Color,
    val clothLight: Color,
    val clothDeep: Color,
    val thread: Color,
    val gold: Color,
    val second: Color,
    val paper: Color,
    val paperShade: Color,
    val print: Color,
    val printSoft: Color,
    val patch: Color,
    val night: Boolean,
    val weave: ImageBitmap,
    val fibre: ImageBitmap,
) {
    /** The two threads and the gold, for motifs. */
    fun thread(index: Int): Color = when (index) {
        1 -> thread
        2 -> gold
        else -> second
    }
}

val LocalTable = staticCompositionLocalOf<Table> { error("No table") }

val table: Table @Composable get() = LocalTable.current

private data class Dye(val cloth: Long, val light: Long, val deep: Long, val gold: Long, val second: Long)

private fun dye(linen: Linen) = when (linen) {
    Linen.INDIGO -> Dye(0xFF2A3674, 0xFF3C4C96, 0xFF161D47, 0xFFF5AF35, 0xFFEB7355)
    Linen.BRICK -> Dye(0xFF92382A, 0xFFB04C38, 0xFF561B14, 0xFFF9C04F, 0xFFA9B6F2)
    Linen.FOREST -> Dye(0xFF2B5443, 0xFF3D6F59, 0xFF132E24, 0xFFF4B13C, 0xFFF08C6C)
    Linen.PLUM -> Dye(0xFF5A2B56, 0xFF773E72, 0xFF31142F, 0xFFF7B848, 0xFFF39A86)
}

/** For the little squares in the settings. */
fun clothColor(linen: Linen): Color = Color(dye(linen).cloth)

fun inkColor(ink: Ink): Color = when (ink) {
    Ink.BRICK -> Color(0xFFCF452B)
    Ink.INDIGO -> Color(0xFF4456C8)
    Ink.MARIGOLD -> Color(0xFFEE9A12)
    Ink.LEAF -> Color(0xFF4C9A57)
    Ink.PLUM -> Color(0xFFA8439A)
}

@Composable
fun TableTheme(linen: Linen, content: @Composable () -> Unit) {
    val night = isSystemInDarkTheme()
    val weave = remember { weave() }
    val fibre = remember { fibre() }
    val look = remember(linen, night) {
        val dye = dye(linen)
        fun dim(color: Long, by: Float) = lerp(Color(color), Color(0xFF07070F), if (night) by else 0f)
        Table(
            cloth = dim(dye.cloth, .42f), clothLight = dim(dye.light, .36f), clothDeep = dim(dye.deep, .5f),
            thread = dim(0xFFF8EDD3, .1f), gold = dim(dye.gold, .06f), second = dim(dye.second, .1f),
            paper = if (night) Color(0xFFE9DCBD) else Color(0xFFFDF5E1),
            paperShade = if (night) Color(0xFFD5C39A) else Color(0xFFF0DEB6),
            print = Color(0xFF272050), printSoft = Color(0xFF5F5571),
            patch = lerp(Color(dye.light), Color.White, if (night) 0f else .06f).let { if (night) lerp(it, Color.Black, .34f) else it },
            night = night, weave = weave, fibre = fibre,
        )
    }
    // The shared birth date page uses these, so it sits on the same cloth.
    val scheme = darkColorScheme(
        primary = look.gold, onPrimary = look.print, background = look.clothDeep, onBackground = look.thread,
        surface = look.clothDeep, onSurface = look.thread, onSurfaceVariant = lerp(look.thread, look.clothDeep, .2f),
        outline = lerp(look.thread, look.clothDeep, .45f), error = Color(0xFFFFB4A3), surfaceTint = look.clothDeep,
    )
    MaterialTheme(colorScheme = scheme, typography = Letters) {
        CompositionLocalProvider(LocalTable provides look, content = content)
    }
}

private val print = FontFamily.Serif

/** Printed serif for anything on paper, plain sans for what the app itself says. */
private val Letters = Typography().run {
    copy(
        headlineMedium = headlineMedium.copy(fontFamily = print, fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontFamily = print, fontWeight = FontWeight.Bold),
    )
}

object Type {
    val head = TextStyle(fontFamily = print, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 27.sp)
    val title = TextStyle(fontFamily = print, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 23.sp)
    val body = TextStyle(fontSize = 15.sp, lineHeight = 21.sp)
    val strong = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val small = TextStyle(fontSize = 13.sp, lineHeight = 17.sp)
    val number = TextStyle(fontFamily = print, fontWeight = FontWeight.Bold)
}

/** A twill, drawn thread by thread. It carries only light and shade, so it works on every dye. */
private fun weave(): ImageBitmap {
    val n = 96
    val random = Random(4)
    val warp = IntArray(n) { random.nextInt(-9, 10) }
    val weft = IntArray(n) { random.nextInt(-9, 10) }
    val pixels = IntArray(n * n) { i ->
        val x = i % n
        val y = i / n
        val over = (x + y) % 6
        val shade = when (over) { 0 -> 26; 1 -> 15; 3 -> -22; 4 -> -13; else -> 0 } + warp[x] + weft[y] + random.nextInt(-7, 8)
        val alpha = minOf(kotlin.math.abs(shade), 60)
        if (shade > 0) (alpha shl 24) or 0xFFFFFF else alpha shl 24
    }
    return Bitmap.createBitmap(pixels, n, n, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** Paper with specks and short fibres in it. */
private fun fibre(): ImageBitmap {
    val n = 160
    val random = Random(11)
    val pixels = IntArray(n * n)
    for (i in pixels.indices) {
        val grain = random.nextInt(0, 9)
        pixels[i] = (grain shl 24) or 0x7A5A2E
    }
    repeat(46) {
        var x = random.nextInt(n)
        var y = random.nextInt(n)
        val dx = random.nextInt(-1, 2)
        repeat(random.nextInt(4, 12)) {
            pixels[y * n + x] = (random.nextInt(24, 52) shl 24) or 0x8A6A3A
            x = Math.floorMod(x + dx, n)
            y = Math.floorMod(y + if (random.nextBoolean()) 1 else 0, n)
        }
    }
    return Bitmap.createBitmap(pixels, n, n, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private fun tiled(image: ImageBitmap) = ShaderBrush(ImageShader(image, TileMode.Repeated, TileMode.Repeated))

/** The whole table: dye, weave, the pool of lamplight, and the dark beyond it. */
fun Modifier.tablecloth(table: Table, lamp: Offset = Offset(.5f, .12f)): Modifier = drawWithCache {
    val centre = Offset(size.width * lamp.x, size.height * lamp.y)
    val reach = maxOf(size.width, size.height) * .82f
    val glow = Brush.radialGradient(
        // Warm light on dyed cloth lifts the dye itself. Plain orange on blue would only turn it grey.
        0f to lerp(table.clothLight, Color(0xFFFFD9A0), .2f).copy(alpha = if (table.night) .7f else .95f),
        .4f to table.clothLight.copy(alpha = if (table.night) .35f else .55f),
        1f to table.clothLight.copy(alpha = 0f), center = centre, radius = reach,
    )
    val dusk = Brush.radialGradient(
        0f to Color.Transparent, .45f to Color.Transparent,
        1f to table.clothDeep.copy(alpha = if (table.night) .95f else .8f), center = centre, radius = reach * 1.18f,
    )
    val threads = tiled(table.weave)
    onDrawBehind {
        drawRect(table.cloth)
        drawRect(glow)
        drawRect(threads)
        drawRect(dusk)
    }
}

/** What scrolls away melts into the cloth instead of being cut off. */
fun Modifier.meltingEdges(top: Dp = 12.dp, bottom: Dp = 26.dp): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val high = top.toPx()
        val low = bottom.toPx()
        if (high > 0f) drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), 0f, high), size = Size(size.width, high), blendMode = BlendMode.DstIn)
        if (low > 0f) drawRect(
            Brush.verticalGradient(listOf(Color.Black, Color.Transparent), size.height - low, size.height), Offset(0f, size.height - low), Size(size.width, low), blendMode = BlendMode.DstIn,
        )
    }

/** Torn along the holes: a row of small bites down both short sides. */
class TornEdges(private val bite: Dp = 3.dp, private val step: Dp = 11.dp, private val corner: Dp = 5.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { bite.toPx() }
        val c = with(density) { corner.toPx() }.coerceAtMost(minOf(size.width, size.height) / 3)
        val count = ((size.height - c * 2) / with(density) { step.toPx() }).toInt().coerceAtLeast(1)
        val gap = (size.height - c * 2) / count
        val path = Path().apply {
            moveTo(c, 0f)
            lineTo(size.width - c, 0f)
            quadraticTo(size.width, 0f, size.width, c)
            for (i in 0 until count) {
                val y = c + gap * (i + .5f)
                lineTo(size.width, y - r)
                arcTo(Rect(size.width - r, y - r, size.width + r, y + r), 270f, -180f, false)
            }
            lineTo(size.width, size.height - c)
            quadraticTo(size.width, size.height, size.width - c, size.height)
            lineTo(c, size.height)
            quadraticTo(0f, size.height, 0f, size.height - c)
            for (i in count - 1 downTo 0) {
                val y = c + gap * (i + .5f)
                lineTo(0f, y + r)
                arcTo(Rect(-r, y - r, r, y + r), 90f, -180f, false)
            }
            lineTo(0f, c)
            quadraticTo(0f, 0f, c, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

val Slip = RoundedCornerShape(7.dp)
val Patch = RoundedCornerShape(12.dp)

private fun DrawScope.softShadow(outline: Outline, lift: Float) {
    // Three faint layers. A real blur needs a newer phone, and this looks the same on paper this thin.
    for (i in 1..3) translate(lift * .15f * i, lift * .55f * i) { drawOutline(outline, Color.Black.copy(alpha = .13f)) }
}

/** A piece of paper lying on the cloth. */
fun Modifier.paper(table: Table, shape: Shape = Slip, lift: Dp = 3.dp, tint: Color = table.paper): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val grain = tiled(table.fibre)
    val light = Brush.linearGradient(listOf(tint, tint, lerp(tint, table.paperShade, .55f)), Offset.Zero, Offset(size.width, size.height))
    val edge = Stroke(1.dp.toPx())
    val up = lift.toPx()
    onDrawBehind {
        softShadow(outline, up)
        drawOutline(outline, light)
        drawOutline(outline, grain)
        drawOutline(outline, table.paperShade.copy(alpha = .9f), style = edge)
    }
}

/** A patch of cloth sewn on with a running stitch. */
fun Modifier.patch(table: Table, color: Color, stitch: Color, shape: RoundedCornerShape = Patch, lift: Dp = 2.dp): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val inset = 4.5f.dp.toPx()
    val inner = Size((size.width - inset * 2).coerceAtLeast(1f), (size.height - inset * 2).coerceAtLeast(1f))
    val seam = shape.createOutline(inner, layoutDirection, this)
    val thread = Stroke(1.6f.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.5f.dp.toPx())))
    val threads = tiled(table.weave)
    val up = lift.toPx()
    onDrawBehind {
        if (up > 0f) softShadow(outline, up)
        drawOutline(outline, color)
        drawOutline(outline, threads, alpha = .8f)
        translate(inset, inset + 1f) { drawOutline(seam, Color.Black.copy(alpha = .22f), style = thread) }
        translate(inset, inset) { drawOutline(seam, stitch, style = thread) }
    }
}
