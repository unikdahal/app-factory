package com.inkfernstudio.drawinggrid

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.unit.dp
import com.inkfernstudio.drawinggrid.logic.*
import dev.factory.ui.*
import java.util.Locale
import kotlin.math.*
import kotlinx.coroutines.*

suspend fun develop(src: Bitmap, e: Effects): Bitmap {
    if (e == Effects()) return src
    val w = src.width
    val h = src.height
    val pixels = IntArray(w * h)
    src.getPixels(pixels, 0, w, 0, 0, w, h)
    for (y in 0 until h) {
        currentCoroutineContext().ensureActive()
        for (i in y * w until (y + 1) * w) pixels[i] = e.pixel(pixels[i])
    }
    if (e.line > 0)
        for (y in 0 until h) {
            currentCoroutineContext().ensureActive()
            for (i in y * w until (y + 1) * w) {
                val next = if (i % w == w - 1) i else i + 1
                val below = if (y == h - 1) i else i + w
                val v = edge(grey(pixels[i]), grey(pixels[next]), grey(pixels[below]), 102 - e.line)
                pixels[i] = -0x1000000 or (v * 0x010101)
            }
        }
    val bmp = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    if (e.angle == 0) return bmp
    val radians = Math.toRadians(e.angle.toDouble())
    val scale =
        (cos(radians) + abs(sin(radians)) * maxOf(w.toDouble() / h, h.toDouble() / w)).toFloat()
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val matrix =
        Matrix().apply {
            setScale(scale, scale, w / 2f, h / 2f)
            postRotate(e.angle.toFloat(), w / 2f, h / 2f)
        }
    android.graphics
        .Canvas(out)
        .drawBitmap(bmp, matrix, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
    return out
}

@Composable
fun ToolLinks(go: (Screen) -> Unit) {
    Strip {
        listOf(Screen.Studio, Screen.Shades, Screen.Colours, Screen.Outline).forEach { s ->
            Action(s.title) { go(s) }
        }
    }
}

@Composable
fun Tools(
    page: Screen,
    raw: Bitmap,
    photo: Bitmap,
    d: Study,
    edit: (Study) -> Unit,
    go: (Screen) -> Unit,
) {
    val e = d.effects
    fun change(next: Effects) = edit(d.copy(effects = next, mono = false))
    Reference(photo, d.copy(cell = null, mono = false), grid = false)
    when (page) {
        Screen.Studio -> {
            Level(R.string.turn, e.angle, -45, 45) { change(e.copy(angle = it)) }
            Level(R.string.contrast, e.contrast, 25, 200) { change(e.copy(contrast = it)) }
            Text(str(R.string.left))
            Slider(d.x, { edit(d.copy(x = it)) })
            Text(str(R.string.up))
            Slider(d.y, { edit(d.copy(y = it)) })
            Text(str(R.string.remove))
            Reference(raw, d, frame = true) { x, y ->
                change(
                    e.copy(
                        key =
                            raw.getPixel(
                                (x * raw.width).toInt().coerceIn(0, raw.width - 1),
                                (y * raw.height).toInt().coerceIn(0, raw.height - 1),
                            )
                    )
                )
            }
            if (e.key != null) {
                Level(R.string.tolerance, e.tolerance, 0, 150) { change(e.copy(tolerance = it)) }
                Action(R.string.restore) { change(e.copy(key = null)) }
            }
            Action(R.string.reset) { edit(d.copy(effects = Effects(), x = .5f, y = .5f)) }
        }
        Screen.Shades -> {
            Strip {
                listOf(2, 3, 5).forEach { n ->
                    FilterChip(
                        e.tones == n,
                        { change(e.copy(tones = n, line = 0)) },
                        { Text(str(R.string.levels, n)) },
                    )
                }
            }
            Action(R.string.original) { change(e.copy(tones = 0, line = 0)) }
        }
        Screen.Outline -> {
            Level(R.string.detail, e.line, 0, 100) { change(e.copy(line = it, tones = 0)) }
            Action(R.string.off) { change(e.copy(line = 0)) }
        }
        Screen.Colours -> {
            val colors by
                produceState<List<Int>>(emptyList(), photo, d.x, d.y, d.size) {
                    value =
                        withTimeoutOrNull(4000) {
                            withContext(Dispatchers.Default) {
                                val c =
                                    crop(
                                        photo.width.toFloat() / photo.height,
                                        d.size.ratio,
                                        d.x,
                                        d.y,
                                    )
                                palette(
                                    List(4096) { i ->
                                        photo.getPixel(
                                            ((c.x + c.w * (i % 64) / 64) * photo.width)
                                                .toInt()
                                                .coerceAtMost(photo.width - 1),
                                            ((c.y + c.h * (i / 64) / 64) * photo.height)
                                                .toInt()
                                                .coerceAtMost(photo.height - 1),
                                        )
                                    }
                                )
                            }
                        } ?: emptyList()
                }
            Text(str(R.string.trymix))
            val names = stringArrayResource(R.array.mixes)
            colors.forEach { color ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier.size(48.dp)
                            .background(Color(color), androidx.compose.foundation.shape.CircleShape)
                    )
                    Text(
                        str(
                            R.string.swatch,
                            String.format(Locale.ROOT, "#%06X", color and 0xffffff),
                            names[mix(color)],
                        )
                    )
                }
            }
        }
        else -> Unit
    }
    ToolLinks(go)
    Action(R.string.draw) { go(Screen.Draw) }
}
