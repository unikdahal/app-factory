package com.inkfernstudio.balloonbubblepop

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.util.Log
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
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun Picture.toBitmap(): Bitmap = Bitmap.createBitmap(argb, width, height, Bitmap.Config.ARGB_8888)

/**
 * Every picture is painted once, away from the main thread, and kept: in memory, and in the phone's cache for the next start.
 * Asking for one that isn't dry yet gives null and starts it. The answer is a state, so whatever draws it is drawn again.
 */
class Paints(private val scope: CoroutineScope, cache: File) {
    private val drawer = File(cache, "art-${BuildConfig.VERSION_CODE}-$EDITION")
    private val ready = mutableStateMapOf<String, ImageBitmap>()
    private val begun = HashSet<String>()
    private val since = HashMap<String, Long>()

    /** Small things share the cores. The land has a painter of its own, so it never waits behind them. */
    private val easel = Dispatchers.Default.limitedParallelism(2)
    private val field = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    init {
        // Pictures of an older edition are of no use any more.
        scope.launch(Dispatchers.IO) { cache.listFiles { f -> f.name.startsWith("art-") && f != drawer }?.forEach { it.deleteRecursively() } }
    }

    private fun get(key: String, on: CoroutineDispatcher = easel, paint: () -> Picture): ImageBitmap? {
        ready[key]?.let { return it }
        if (begun.add(key)) scope.launch {
            val file = File(drawer, key.replace(' ', '-') + ".png")
            val image = withContext(on) { BitmapFactory.decodeFile(file.path) ?: paint().toBitmap().also { keep(it, file) } }
            since[key] = SystemClock.uptimeMillis()
            ready[key] = image.asImageBitmap()
        }
        return null
    }

    private fun keep(image: Bitmap, file: File) {
        scope.launch(Dispatchers.IO) {
            try {
                drawer.mkdirs()
                val part = File(file.path + ".part")
                part.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                part.renameTo(file)
            } catch (e: IOException) {
                Log.d("Paints", "Not kept, so it's painted again next time: ${e.message}")
            }
        }
    }

    val grain: ImageBitmap? get() = get("grain") { paperGrain() }
    val sun: ImageBitmap? get() = get("sun") { Aloft.sun(SPRITE) }
    fun moon(asleep: Boolean): ImageBitmap? = get("moon $asleep") { Aloft.moon(if (asleep) 560 else SPRITE, true) }
    fun cloud(seed: Int): ImageBitmap? = get("cloud $seed") { Aloft.cloud(420, 210, seed) }
    fun bloom(seed: Int): ImageBitmap? = get("bloom $seed") { Aloft.bloom(300, seed) }
    fun bubble(hue: Int): ImageBitmap? = get("bubble $hue") { Glass.bubble(SPRITE, hue) }
    fun balloon(form: BalloonForm, hue: Int): ImageBitmap? = get("balloon ${form.ordinal} $hue") { Glass.balloon(SPRITE, form, hue) }
    fun shape(figure: Figure, hue: Int): ImageBitmap? = get("shape ${figure.ordinal} $hue") { Glass.shape(SPRITE, figure, hue) }
    fun lantern(hue: Int): ImageBitmap? = get("lantern $hue") { Aloft.lantern(SPRITE, hue) }
    fun sticker(sticker: Sticker): ImageBitmap? = get("sticker ${sticker.ordinal}") { Stickers.paint(SPRITE, sticker) }

    /** A page of the book, as layers with how clearly each is seen: a quick wash first, and the whole picture over it. */
    fun page(page: Page, width: Int, height: Int): List<Pair<ImageBitmap, Float>> =
        washed("page ${page.ordinal}", width, height) { w, h -> Scenery.page(w, h, page) }

    /** The land at one hour, in the same two layers. Only a few hours are kept in memory, because they are the largest pictures. */
    fun hour(hour: Int, width: Int, height: Int): List<Pair<ImageBitmap, Float>> {
        if ("hour $hour ${size(width, height)}" !in begun) {
            val old = begun.filter { it.startsWith("hour ") && !(it.endsWith(" " + size(width, height)) && near(it[5] - '0', hour)) }
            for (k in old) if (ready.remove(k) != null) begun.remove(k)
        }
        return washed("hour $hour", width, height) { w, h -> Scenery.paint(w, h, hour) }
    }

    private fun washed(name: String, width: Int, height: Int, paint: (Int, Int) -> Picture): List<Pair<ImageBitmap, Float>> {
        val (w, h) = half(width, height)
        val key = "$name ${size(width, height)}"
        val whole = ready[key]
        val clear = if (whole == null) 0f else age(key)
        if (whole != null && clear >= 1f) return listOf(whole to 1f)
        val quick = get("$name quick ${size(width, height)}", field) { paint(w / QUICK + 1, h / QUICK + 1) }
        if (whole == null) get(key, field) { paint(w, h) }
        return listOfNotNull(quick?.let { it to age("$name quick ${size(width, height)}") }, whole?.let { it to clear })
    }

    private fun age(key: String): Float = ((SystemClock.uptimeMillis() - (since[key] ?: return 0f)) / 450f).coerceIn(0f, 1f)
    private fun size(width: Int, height: Int) = half(width, height).let { (w, h) -> "$w-$h" }
    private fun near(a: Int, b: Int) = (a - b).mod(7).let { it <= 1 || it >= 5 }

    /** Watercolour is soft, so half the screen's sharpness is plenty. The paper on top is drawn at full size. */
    private fun half(width: Int, height: Int): Pair<Int, Int> {
        val part = (1000f / maxOf(width, height)).coerceAtMost(0.5f)
        return (width * part).toInt().coerceAtLeast(1) to (height * part).toInt().coerceAtLeast(1)
    }

    /** The things a child meets first are painted before they are asked for, the home screen's own first. */
    fun prepare(newest: List<Sticker>) {
        for (i in 0 until Sky.HUES) bubble(i)
        for (i in listOf(3, 1, 0)) balloon(BalloonForm.ROUND, i)
        moon(false)
        lantern(1)
        shape(Figure.STAR, 1)
        shape(Figure.HEART, 0)
        shape(Figure.SQUARE, 4)
        newest.forEach { sticker(it) }
        sun
        grain
        for (i in 0..2) cloud(i + 1)
        for (i in 0..2) bloom(i)
        for (i in 0 until Sky.HUES) balloon(BalloonForm.ROUND, i)
    }

    fun close() = field.close()

    private companion object {
        const val SPRITE = 320

        /** Raise it when the painting changes, so that old pictures in the cache aren't used. */
        const val EDITION = 1

        /** The first wash has this much less detail each way, and is ready that much sooner. */
        const val QUICK = 3
    }
}
