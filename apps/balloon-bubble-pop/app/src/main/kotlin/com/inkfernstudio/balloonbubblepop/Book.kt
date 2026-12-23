package com.inkfernstudio.balloonbubblepop

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as Sheetlet
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect as Rectangle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush as Fill
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.core.content.FileProvider
import com.inkfernstudio.balloonbubblepop.logic.Page
import com.inkfernstudio.balloonbubblepop.logic.Sheet
import com.inkfernstudio.balloonbubblepop.logic.Sticker
import com.inkfernstudio.balloonbubblepop.logic.Stuck
import com.inkfernstudio.balloonbubblepop.logic.Tone
import com.inkfernstudio.balloonbubblepop.logic.paint.Scenery
import com.inkfernstudio.balloonbubblepop.logic.paint.Stickers
import java.io.File
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A sticker that a finger is holding. [from] is the one on the page that it was, or null when it comes from the tray. */
private class Held(val sticker: Sticker, val from: Stuck?, val start: Offset, at: Offset) {
    var at by mutableStateOf(at)
    val slip: Offset = (at - start)
    var travelled = false
}

/** How wide a sticker is on a page, as a share of the page's shorter side. */
private const val STICKER = 0.27f

/** The sticker book: four painted pages, a tray of ten for each, and any number of hands. */
@Composable
fun BookPage(app: App, clock: () -> Long) {
    var nudge by remember { mutableIntStateOf(0) }
    BackHandler { nudge++ }
    val pages = stringArrayResource(R.array.pages)
    val names = stringArrayResource(R.array.stickers)
    val page = app.page
    val sheet = app.journey.sheet(page)
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        val wide = maxWidth > maxHeight
        val slot: Dp
        val leaf: Rect
        val tray: Rect
        val density = LocalDensity.current
        with(density) {
            if (wide) {
                slot = min((maxHeight - 28.dp) / 5, 84.dp)
                val trayWide = slot * 2
                tray = Rect((maxWidth - trayWide - 6.dp).toPx(), ((maxHeight - slot * 5) / 2).toPx(), (maxWidth - 6.dp).toPx(), ((maxHeight + slot * 5) / 2).toPx())
                leaf = Rect(84.dp.toPx(), 78.dp.toPx(), tray.left - 14.dp.toPx(), (maxHeight - 10.dp).toPx())
            } else {
                slot = min(maxWidth / 5 - 3.dp, 96.dp)
                val trayWide = slot * 5
                tray = Rect(((maxWidth - trayWide) / 2).toPx(), (maxHeight - slot * 2 - 8.dp).toPx(), ((maxWidth + trayWide) / 2).toPx(), (maxHeight - 8.dp).toPx())
                leaf = Rect(12.dp.toPx(), 84.dp.toPx(), (maxWidth - 12.dp).toPx(), tray.top - 14.dp.toPx())
            }
        }
        val slotPx = with(density) { slot.toPx() }
        val stickers = Sticker.on(page)
        val columns = if (wide) 2 else 5
        fun slotCentre(i: Int) = Offset(tray.left + slotPx * (i % columns + 0.5f), tray.top + slotPx * (i / columns + 0.5f))
        val held = remember(page) { mutableStateMapOf<PointerId, Held>() }
        val size = minOf(leaf.width, leaf.height) * STICKER
        fun spot(s: Stuck) = Offset(leaf.left + s.x * leaf.width, leaf.top + s.y * leaf.height)
        var hop by remember(page) { mutableLongStateOf(-9999L) }
        var turn by remember { mutableIntStateOf(0) }

        /** A tap in the tray: the sticker hops onto the page by itself, each time to another place. */
        fun hopOn(s: Sticker) {
            val i = turn++
            app.sheet(app.journey.sheet(page).put(s, 0.2f + 0.6f * ((i * 0.618f + 0.3f) % 1f), 0.24f + 0.56f * ((i * 0.7549f + 0.4f) % 1f)))
            hop = clock()
            app.feel.play(Tone.STICK)
            app.feel.buzz()
            app.feel.say(names[s.ordinal])
        }
        val grab by rememberUpdatedState { id: PointerId, at: Offset ->
            val busy = held.values.mapNotNull { it.from }
            val onPage = app.journey.sheet(page).stuck.lastOrNull { s -> s !in busy && hypot(spot(s).x - at.x, spot(s).y - at.y) < size * 0.52f }
            val slotAt = stickers.indices.firstOrNull { i -> (slotCentre(i) - at).let { maxOf(kotlin.math.abs(it.x), kotlin.math.abs(it.y)) } < slotPx / 2 }
            when {
                onPage != null -> held[id] = Held(onPage.sticker, onPage, at, spot(onPage))
                slotAt != null && stickers[slotAt] in app.journey.earned -> held[id] = Held(stickers[slotAt], null, at, slotCentre(slotAt))
                slotAt != null -> app.feel.play(Tone.MISS)
            }
            if (held[id] != null) { app.feel.buzz(); app.feel.play(Tone.MISS) }
        }
        val drag by rememberUpdatedState { id: PointerId, at: Offset ->
            held[id]?.let { h ->
                if (hypot(at.x - h.start.x, at.y - h.start.y) > with(density) { 14.dp.toPx() }) h.travelled = true
                h.at = at + h.slip
            }
            Unit
        }
        val drop by rememberUpdatedState { id: PointerId ->
            held.remove(id)?.let { h ->
                val now = app.journey.sheet(page)
                val index = h.from?.let { f -> now.stuck.indexOfLast { it == f } } ?: -1
                val x = (h.at.x - leaf.left) / leaf.width
                val y = (h.at.y - leaf.top) / leaf.height
                val onPage = x in -0.04f..1.04f && y in -0.04f..1.04f
                when {
                    !h.travelled && h.from == null -> hopOn(h.sticker)
                    !h.travelled -> {
                        app.sheet(now.flip(index))
                        app.feel.play(Tone.BUBBLE)
                        app.feel.say(names[h.sticker.ordinal])
                    }
                    onPage -> {
                        app.sheet(if (h.from == null) now.put(h.sticker, x, y) else now.move(index, x, y))
                        app.feel.play(Tone.STICK)
                        app.feel.buzz()
                    }
                    h.from != null -> {
                        app.sheet(now.take(index))
                        app.feel.play(Tone.BUBBLE, -5)
                    }
                }
            }
            Unit
        }
        val about = pluralStringResource(R.plurals.page_about, sheet.stuck.size, pages[page.ordinal], sheet.stuck.size)
        Canvas(
            Modifier.fillMaxSize().semantics { contentDescription = about }.pointerInput(page) {
                awaitPointerEventScope {
                    while (true) for (c in awaitPointerEvent().changes) {
                        when {
                            c.changedToDown() -> grab(c.id, c.position)
                            c.pressed -> drag(c.id, c.position)
                            else -> drop(c.id)
                        }
                        c.consume()
                    }
                }
            },
        ) {
            val now = clock()
            val corner = 26.dp.toPx()
            val shape = Path().apply { addRoundRect(RoundRect(leaf, CornerRadius(corner))) }
            drawRoundRect(Fill.verticalGradient(listOf(Ink.copy(alpha = 0.10f), Ink.copy(alpha = 0.34f)), leaf.top, leaf.bottom + 14f), leaf.topLeft + Offset(0f, 5.dp.toPx()), leaf.size, CornerRadius(corner))
            clipPath(shape) {
                val layers = app.paints.page(page, leaf.width.toInt(), leaf.height.toInt())
                if (layers.isEmpty() || layers[0].second < 1f) drawRect(Fill.verticalGradient(tabColour(page), leaf.top, leaf.bottom), leaf.topLeft, leaf.size)
                withTransform({ translate(leaf.left, leaf.top) }) {
                    for ((image, clear) in layers) drawImage(image, dstSize = IntSize(leaf.width.toInt() + 1, leaf.height.toInt() + 1), alpha = clear)
                }
                val busy = held.values.mapNotNull { it.from }
                sheet.stuck.forEachIndexed { i, s ->
                    if (s in busy) return@forEachIndexed
                    val fresh = if (i == sheet.stuck.lastIndex) ((now - hop) / 420f).coerceIn(0f, 1f) else 1f
                    val k = if (fresh < 1f) 1f + 0.35f * sin(fresh * 3.1416f) else 1f
                    sprite(app.paints.sticker(s.sticker), spot(s), size * k, lean(s), flip = s.flipped)
                }
            }
            drawRoundRect(Cream, leaf.topLeft, leaf.size, CornerRadius(corner), Stroke(5.dp.toPx()))
            // The tray is a strip of paper with a place for each of the ten.
            val pad = 4.dp.toPx()
            drawRoundRect(Ink.copy(alpha = 0.18f), tray.topLeft + Offset(-pad, pad), Size(tray.width + 2 * pad, tray.height + pad), CornerRadius(corner))
            drawRoundRect(Cream, tray.topLeft - Offset(pad, pad), Size(tray.width + 2 * pad, tray.height + 2 * pad), CornerRadius(corner), alpha = 0.95f)
            stickers.forEachIndexed { i, s ->
                val at = slotCentre(i)
                if (s in app.journey.earned) sprite(app.paints.sticker(s), at, slotPx * 0.94f, 2.5f * sin(now / 700f + i))
                else sprite(app.paints.sticker(s), at, slotPx * 0.74f, tint = Color(0xFFDCD0BC))
            }
            for (h in held.values) {
                drawOval(Ink, h.at + Offset(-size * 0.34f, size * 0.50f), Size(size * 0.68f, size * 0.16f), alpha = 0.16f)
                sprite(app.paints.sticker(h.sticker), h.at, size * 1.18f, 4f * sin(now / 160f), flip = h.from?.flipped == true)
            }
        }
        // The same ten places again for TalkBack and other helpers, without getting in the way of fingers.
        val put = stringResource(R.string.put_on_page)
        val hidden = stringResource(R.string.not_found_yet)
        stickers.forEachIndexed { i, s ->
            val got = s in app.journey.earned
            val c = slotCentre(i)
            Box(
                with(density) { Modifier.offset((c.x - slotPx / 2).toDp(), (c.y - slotPx / 2).toDp()) }.size(slot).semantics {
                    contentDescription = if (got) names[s.ordinal] else hidden
                    if (got) { role = Role.Button; onClick(put) { hopOn(s); true } }
                },
            )
        }
        if (app.journey.earned.isEmpty()) {
            val lines = stringResource(R.string.book_empty).split('\n')
            val middle = with(density) { (leaf.top + leaf.height * 0.42f).toDp() }
            lines.forEachIndexed { i, line ->
                Lettering(line, 17.dp, Modifier.align(Alignment.TopCenter).offset(x = with(density) { (leaf.center.x - constraints.maxWidth / 2f).toDp() }, y = middle + 40.dp * i), edge = Color.White)
            }
        }
        HoldButton(Mark.HOME, stringResource(R.string.go_home), stringResource(R.string.hold_home), app.feel, Modifier.padding(6.dp).align(Alignment.TopStart), nudge) { app.go(Route.HOME) }
        Row(Modifier.align(Alignment.TopCenter).padding(top = 8.dp, start = if (wide) 0.dp else 74.dp), Arrangement.spacedBy(2.dp)) {
            for (p in Page.entries) PageTab(app, p, pages[p.ordinal], p == page)
        }
        PebbleButton(
            Mark.UNDO, stringResource(R.string.undo),
            with(density) { Modifier.offset(if (wide) 10.dp else (leaf.right).toDp() - 72.dp, leaf.bottom.toDp() - 72.dp) }, sheet.past.isNotEmpty(),
        ) {
            app.sheet(app.journey.sheet(page).undo())
            app.feel.play(Tone.BUBBLE, -7)
        }
    }
}

/** Stickers lean a little, each in its own way, as if a hand had put them there. */
private fun lean(s: Stuck): Float = (s.sticker.ordinal * 37 % 17 - 8).toFloat() + s.x * 6f

@Composable
private fun PageTab(app: App, page: Page, name: String, chosen: Boolean) {
    val first = Sticker.on(page).firstOrNull { it in app.journey.earned } ?: when (page) {
        Page.GARDEN -> Sticker.MUSHROOM
        Page.WATER -> Sticker.FISH
        Page.SKY -> Sticker.CLOUD
        Page.NIGHT -> Sticker.MOON
    }
    Canvas(
        Modifier.size(66.dp)
            .semantics {
                contentDescription = name
                role = Role.Tab
                selected = chosen
                onClick { app.page = page; true }
            }
            .pointerInput(page) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    if (app.page != page) {
                        app.page = page
                        app.feel.play(Tone.MISS, page.ordinal * 2)
                        app.feel.buzz()
                    }
                }
            },
    ) {
        val r = this.size.width * (if (chosen) 0.46f else 0.38f)
        drawCircle(Fill.radialGradient(tabColour(page), center, r), r, center)
        drawCircle(Cream, r, center, style = Stroke(r * (if (chosen) 0.17f else 0.10f)))
        sprite(app.paints.sticker(first), center, r * 1.36f)
    }
}

private fun tabColour(page: Page): List<Color> = when (page) {
    Page.GARDEN -> listOf(Color(0xFFCBE8A4), Color(0xFF8CC76A))
    Page.WATER -> listOf(Color(0xFF9FE0E2), Color(0xFF3FA9CF))
    Page.SKY -> listOf(Color(0xFFD6EFFA), Color(0xFF79BEEA))
    Page.NIGHT -> listOf(Color(0xFF52639E), Color(0xFF1F2C5C))
}

/** A page as a picture that can be sent. Only the grown-ups' page asks for it. */
suspend fun picture(context: Context, page: Page, sheet: Sheet): Intent = withContext(Dispatchers.Default) {
    val w = 1080
    val h = 1440
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Sheetlet(out)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    // Watercolour is soft, so the background is painted at half size.
    canvas.drawBitmap(Scenery.page(w / 2, h / 2, page).toBitmap(), null, Rectangle(0, 0, w, h), paint)
    val size = w * STICKER
    val drawn = HashMap<Sticker, Bitmap>()
    for (s in sheet.stuck) {
        val b = drawn.getOrPut(s.sticker) { Stickers.paint(400, s.sticker).toBitmap() }
        val k = size / b.width
        canvas.drawBitmap(b, Matrix().apply {
            postTranslate(-b.width / 2f, -b.height / 2f)
            postScale(if (s.flipped) -k else k, k)
            postRotate(lean(s))
            postTranslate(s.x * w, s.y * h)
        }, paint)
    }
    val file = File(context.cacheDir, "pages/sticker-page.png")
    file.parentFile?.mkdirs()
    file.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(context, context.packageName + ".pages", file))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
