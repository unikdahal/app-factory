package com.inkfernstudio.balloonbubblepop

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.inkfernstudio.balloonbubblepop.logic.BalloonForm
import com.inkfernstudio.balloonbubblepop.logic.Figure
import com.inkfernstudio.balloonbubblepop.logic.Page
import com.inkfernstudio.balloonbubblepop.logic.Sky
import com.inkfernstudio.balloonbubblepop.logic.Sticker
import com.inkfernstudio.balloonbubblepop.logic.paint.Aloft
import com.inkfernstudio.balloonbubblepop.logic.paint.Glass
import com.inkfernstudio.balloonbubblepop.logic.paint.Picture
import com.inkfernstudio.balloonbubblepop.logic.paint.Scenery
import com.inkfernstudio.balloonbubblepop.logic.paint.Stickers
import com.inkfernstudio.balloonbubblepop.logic.paint.paperGrain
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun Picture.toBitmap(): Bitmap = Bitmap.createBitmap(argb, width, height, Bitmap.Config.ARGB_8888)

/**
 * Every picture is painted once, away from the main thread, and kept. Asking for one that isn't dry yet gives null
 * and starts it. The answer is a state, so whatever draws it is drawn again when it's ready.
 */
class Paints(private val scope: CoroutineScope) {
    private val ready = mutableStateMapOf<String, ImageBitmap>()
    private val begun = HashSet<String>()
    private val since = HashMap<String, Long>()

    /** Two at a time: each one already uses all the cores it can get. The land has a place of its own and never waits. */
    private val easel = Dispatchers.Default.limitedParallelism(2)
    private val field = Dispatchers.Default.limitedParallelism(1)

    private fun get(key: String, on: CoroutineDispatcher = easel, paint: () -> Picture): ImageBitmap? {
        ready[key]?.let { return it }
        if (begun.add(key)) scope.launch {
            val image = withContext(on) { paint().toBitmap().asImageBitmap() }
            since[key] = SystemClock.uptimeMillis()
            ready[key] = image
        }
        return null
    }

    val grain: ImageBitmap? get() = get("grain") { paperGrain() }
    val sun: ImageBitmap? get() = get("sun") { Aloft.sun(SPRITE) }
    fun moon(asleep: Boolean): ImageBitmap? = get("moon$asleep") { Aloft.moon(if (asleep) 560 else SPRITE, true) }
    fun cloud(seed: Int): ImageBitmap? = get("cloud$seed") { Aloft.cloud(420, 210, seed) }
    fun bloom(seed: Int): ImageBitmap? = get("bloom$seed") { Aloft.bloom(300, seed) }
    fun bubble(hue: Int): ImageBitmap? = get("bubble$hue") { Glass.bubble(SPRITE, hue) }
    fun balloon(form: BalloonForm, hue: Int): ImageBitmap? = get("balloon$form$hue") { Glass.balloon(SPRITE, form, hue) }
    fun shape(figure: Figure, hue: Int): ImageBitmap? = get("shape$figure$hue") { Glass.shape(SPRITE, figure, hue) }
    fun lantern(hue: Int): ImageBitmap? = get("lantern$hue") { Aloft.lantern(SPRITE, hue) }
    fun sticker(sticker: Sticker): ImageBitmap? = get("sticker$sticker") { Stickers.paint(SPRITE, sticker) }
    fun page(page: Page, width: Int, height: Int): ImageBitmap? {
        val (w, h) = half(width, height)
        val quick = get("quick page$page $w $h", field) { Scenery.page(w / QUICK + 1, h / QUICK + 1, page) }
        return get("page$page $w $h", field) { Scenery.page(w, h, page) } ?: quick
    }

    /** The land at one hour: first a quick wash, then the whole picture. Only a few hours are kept, because they are the largest pictures. */
    fun hour(hour: Int, width: Int, height: Int): ImageBitmap? {
        val (w, h) = half(width, height)
        val key = "hour$hour $w $h"
        ready[key]?.let { return it }
        val old = begun.filter { it.startsWith("hour") && !(it.endsWith(" $w $h") && near(it[4] - '0', hour)) }
        for (k in old) if (ready.remove(k) != null) begun.remove(k)
        val quick = get("hour$hour quick $w $h", field) { Scenery.paint(w / QUICK + 1, h / QUICK + 1, hour) }
        return get(key, field) { Scenery.paint(w, h, hour) } ?: quick
    }

    /** How much of the land has come up, 0 to 1. It fades in, so that nothing jumps. */
    fun risen(hour: Int, width: Int, height: Int): Float {
        val (w, h) = half(width, height)
        return ((SystemClock.uptimeMillis() - (since["hour$hour quick $w $h"] ?: return 0f)) / 450f).coerceIn(0f, 1f)
    }

    private fun near(a: Int, b: Int) = (a - b).mod(7).let { it <= 1 || it >= 5 }

    /** Watercolour is soft, so half the screen's sharpness is plenty. The paper on top is drawn at full size. */
    private fun half(width: Int, height: Int): Pair<Int, Int> {
        val part = (1000f / maxOf(width, height)).coerceAtMost(0.5f)
        return (width * part).toInt().coerceAtLeast(1) to (height * part).toInt().coerceAtLeast(1)
    }

    /** The things a child meets first are painted before they are asked for. */
    fun prepare(newest: List<Sticker>) {
        grain
        for (i in 0 until Sky.HUES) bubble(i)
        for (i in listOf(3, 1, 0)) balloon(BalloonForm.ROUND, i)
        shape(Figure.STAR, 1); shape(Figure.HEART, 0); shape(Figure.SQUARE, 4)
        newest.forEach { sticker(it) }
        moon(false); lantern(1); sun
        for (i in 0..2) { cloud(i + 1); bloom(i) }
        for (i in 0 until Sky.HUES) balloon(BalloonForm.ROUND, i)
    }

    private companion object {
        const val SPRITE = 320

        /** The first wash has this much less detail each way, and is ready that much sooner. */
        const val QUICK = 5
    }
}
