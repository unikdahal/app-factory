package com.inkfernstudio.balloonbubblepop

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush as Fill
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize
import com.inkfernstudio.balloonbubblepop.logic.paint.Scenery
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** What is behind the first picture until it's dry: the same colours without the paint. Top and bottom of the sky, by hour. */
private val wash = listOf(
    0xFFB9B4E3 to 0xFFFFE6C4, 0xFF79BEEA to 0xFFFDF1D8, 0xFF55A9E6 to 0xFFE4F6F4, 0xFF7DB6DC to 0xFFFFCE8A,
    0xFF6F6CB4 to 0xFFFFC078, 0xFF37407F to 0xFFD693A6, 0xFF141C46 to 0xFF46598C,
)

/** The whole world behind everything: land, light, sun or moon, clouds, stars. */
@Composable
fun Backdrop(app: App, clock: () -> Long, modifier: Modifier = Modifier, moon: Boolean = true) {
    Canvas(modifier) {
        val light = app.light.coerceAtLeast(0f)
        val t = clock()
        land(app.paints, light)
        stars(light, t)
        heavens(app.paints, light, moon)
        clouds(app.paints, light, if (app.journey.settings.calm) 0L else t)
        // Pictures for the next hour are painted before they are needed.
        app.paints.hour((light.toInt() + 1) % 7, size.width.toInt(), size.height.toInt())
    }
}

private fun DrawScope.land(paints: Paints, light: Float) {
    val now = light.toInt() % 7
    val next = (now + 1) % 7
    val part = (light - light.toInt()).let { x -> ((x - 0.42f) / 0.5f).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) } }
    val w = size.width.toInt()
    val h = size.height.toInt()
    val top = lerp(Color(wash[now].first), Color(wash[next].first), part)
    val low = lerp(Color(wash[now].second), Color(wash[next].second), part)
    val layers = paints.hour(now, w, h)
    if (layers.isEmpty() || layers[0].second < 1f) drawRect(Fill.verticalGradient(listOf(top, low)))
    for ((image, clear) in layers) drawImage(image, dstSize = IntSize(w, h), alpha = clear)
    if (part > 0f) for ((image, clear) in paints.hour(next, w, h)) drawImage(image, dstSize = IntSize(w, h), alpha = part * clear)
}

private fun DrawScope.stars(light: Float, t: Long) {
    val dark = Scenery.starlight(light)
    if (dark < 0.05f) return
    for (i in 0 until 64) {
        // A fixed scatter that never looks like rows.
        val x = (i * 0.6180340f) % 1f
        val y = (i * 0.7548777f) % 1f * 0.68f
        val blink = 0.62f + 0.38f * sin(t / 900f + i * 2.4f)
        val r = (0.7f + (i * 7 % 5) * 0.28f) * density
        val at = Offset(x * size.width, y * size.height)
        drawCircle(Color(0xFFFFF4D6), r * 2.6f, at, alpha = dark * blink * 0.13f)
        drawCircle(Color(0xFFFFFBEE), r, at, alpha = dark * blink * 0.95f)
    }
}

/** The sun goes over from dawn to sunset, and the moon from dusk to the end of the night. */
private fun DrawScope.heavens(paints: Paints, light: Float, moon: Boolean) {
    val ground = size.height * Scenery.HORIZON
    val wide = min(size.width, size.height) * 0.36f
    fun place(way: Float) = Offset(size.width * (0.16f + 0.66f * way), ground * (0.62f - 0.45f * sin(PI.toFloat() * way.coerceIn(0f, 1f))))
    val day = (light + 0.6f) / 5.4f
    val shine = ((4.9f - light) / 0.5f).coerceIn(0f, 1f)
    val dawn = ((light - 6.6f) / 0.4f).coerceIn(0f, 1f)
    sprite(paints.sun, place(if (light > 6f) 0.10f else day), wide, alpha = max(shine, dawn))
    val night = ((light - 4.7f) / 0.6f).coerceIn(0f, 1f) * ((7f - light) / 0.5f).coerceIn(0f, 1f)
    if (moon) sprite(paints.moon(false), place(0.42f + 0.24f * (light - 5f)), wide * 0.92f, alpha = night)
}

private fun DrawScope.clouds(paints: Paints, light: Float, t: Long) {
    val dark = Scenery.starlight(light)
    val i = light.toInt() % 7
    val low = lerp(Color(wash[i].second), Color(wash[(i + 1) % 7].second), light - light.toInt())
    val tint = lerp(Color.White, low, 0.18f + 0.5f * dark)
    val wide = min(size.width * 0.56f, size.height * 0.62f)
    for (c in 0..2) {
        val span = size.width + wide
        val x = ((c * 0.41f + 0.16f) * span + t / 1000f * (3.2f + c * 1.3f) * density) % span - wide / 2
        val y = size.height * (0.115f + c * 0.125f)
        sprite(paints.cloud(c + 1), Offset(x, y), wide * (1f - c * 0.13f), alpha = 0.92f - 0.6f * dark, tint = tint)
    }
}

/** The tooth of the paper, at full sharpness, over everything that is painted. */
@Composable
fun Grain(app: App, modifier: Modifier) {
    val fill = androidx.compose.runtime.remember(app.paints.grain) { app.paints.grain?.let(::tile) }
    Canvas(modifier) { fill?.let { drawRect(it) } }
}

private fun tile(image: ImageBitmap) = ShaderBrush(ImageShader(image, TileMode.Repeated, TileMode.Repeated))
