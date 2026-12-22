package com.inkfernstudio.drawinggrid

import android.content.Context
import android.graphics.*
import android.media.ExifInterface
import android.net.Uri
import android.os.*
import android.print.*
import android.print.pdf.PrintedPdfDocument
import com.inkfernstudio.drawinggrid.logic.*
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.*

fun Context.imageFile(id: String) = File(filesDir, "$id.png")

fun Context.capture(uri: Uri, id: String) {
    fun open() = requireNotNull(contentResolver.openInputStream(uri))
    val opts =
        BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inSampleSize = 1
        }
    open().use { BitmapFactory.decodeStream(it, null, opts) }
    require(opts.outWidth > 0 && opts.outHeight > 0)
    opts.inJustDecodeBounds = false
    while (maxOf(opts.outWidth, opts.outHeight) / opts.inSampleSize > 2048) opts.inSampleSize *= 2
    val orientation =
        runCatching {
                open().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
            }
            .getOrDefault(1)
    val raw = requireNotNull(open().use { BitmapFactory.decodeStream(it, null, opts) })
    val matrix =
        Matrix().apply {
            if (orientation in listOf(2, 4, 5, 7)) postScale(-1f, 1f)
            postRotate(
                when (orientation) {
                    3,
                    4 -> 180f
                    6,
                    7 -> 90f
                    5,
                    8 -> 270f
                    else -> 0f
                }
            )
        }
    val picture = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    imageFile(id).outputStream().use { check(picture.compress(Bitmap.CompressFormat.PNG, 100, it)) }
}

val inks =
    intArrayOf(Color.WHITE, Color.BLACK, 0xffffbd43.toInt(), 0xff00ffce.toInt(), 0xfff43a68.toInt())

fun Canvas.render(
    photo: Bitmap,
    d: Study,
    w: Float,
    h: Float,
    frame: Boolean = false,
    grid: Boolean = true,
    marks: Boolean = true,
) {
    val src = RectF(0f, 0f, photo.width.toFloat(), photo.height.toFloat())
    val box = RectF(0f, 0f, w, h)
    val c = crop(src.width() / src.height(), d.size.ratio, d.x, d.y)
    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    save()
    clipRect(box)
    if (frame) {
        drawBitmap(photo, null, box, p)
        save()
        clipOutRect(c.x * w, c.y * h, (c.x + c.w) * w, (c.y + c.h) * h)
        drawColor(0x88051012.toInt())
        restore()
        p.color = Color.WHITE
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        drawRect(c.x * w, c.y * h, (c.x + c.w) * w, (c.y + c.h) * h, p)
        restore()
        return
    }
    if (d.mono)
        p.colorFilter =
            ColorMatrixColorFilter(
                ColorMatrix(
                    floatArrayOf(
                        1f / 3,
                        1f / 3,
                        1f / 3,
                        0f,
                        0f,
                        1f / 3,
                        1f / 3,
                        1f / 3,
                        0f,
                        0f,
                        1f / 3,
                        1f / 3,
                        1f / 3,
                        0f,
                        0f,
                        0f,
                        0f,
                        0f,
                        1f,
                        0f,
                    )
                )
            )
    val a = w / d.columns
    val b = h / d.rows
    d.cell?.let {
        scale(d.columns.toFloat(), d.rows.toFloat())
        translate(-a * (it % d.columns), -b * (it / d.columns))
    }
    drawBitmap(
        photo,
        null,
        RectF(-c.x * w / c.w, -c.y * h / c.h, (1 - c.x) * w / c.w, (1 - c.y) * h / c.h),
        p,
    )
    p.colorFilter = null
    if (grid && d.cell == null) {
        p.color = inks[d.ink]
        p.strokeWidth = maxOf(1f, minOf(w, h) * d.stroke / 900)
        for (i in 0..d.columns) drawLine(a * i, 0f, a * i, h, p)
        for (j in 0..d.rows) drawLine(0f, b * j, w, b * j, p)
        p.textSize = minOf(a, b) * .32f
        p.textAlign = Paint.Align.CENTER
        p.setShadowLayer(3f, 0f, 1f, Color.BLACK)
        p.color = Color.WHITE
        if (d.labels) {
            repeat(d.columns) { drawText(('A' + it).toString(), a * (it + .5f), p.textSize, p) }
            repeat(d.rows) { drawText((it + 1).toString(), p.textSize * .73f, b * (it + .6f), p) }
        }
        if (marks)
            d.done.forEach {
                drawText("✓", a * (it % d.columns + .65f), b * (it / d.columns + .75f), p)
            }
    }
    restore()
}

fun printable(photo: Bitmap, d: Study): Bitmap {
    val r = d.size.ratio
    val out =
        Bitmap.createBitmap(
            (1900 * minOf(r, 1f)).toInt(),
            (1900 * minOf(1 / r, 1f)).toInt(),
            Bitmap.Config.ARGB_8888,
        )
    Canvas(out)
        .render(
            photo,
            d.copy(cell = null),
            out.width.toFloat(),
            out.height.toFloat(),
            marks = false,
        )
    return out
}

class SheetPrinter(
    private val context: Context,
    private val photo: Bitmap,
    private val study: Study,
) : PrintDocumentAdapter() {
    private lateinit var attrs: PrintAttributes
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        signal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        attrs = newAttributes
        if (signal.isCanceled) callback.onLayoutCancelled()
        else
            callback.onLayoutFinished(
                PrintDocumentInfo.Builder(study.id + ".pdf").setPageCount(1).build(),
                oldAttributes != newAttributes,
            )
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        signal: CancellationSignal,
        callback: WriteResultCallback,
    ) {
        val task =
            scope.launch {
                try {
                    withTimeout(30000) {
                        withContext(Dispatchers.IO) {
                            val pdf = PrintedPdfDocument(context, attrs)
                            try {
                                val page = pdf.startPage(0)
                                val c = page.canvas
                                val w = minOf(c.width.toFloat(), c.height * study.size.ratio)
                                val h = w / study.size.ratio
                                c.translate((c.width - w) / 2, (c.height - h) / 2)
                                c.render(photo, study.copy(cell = null), w, h, marks = false)
                                pdf.finishPage(page)
                                FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
                            } finally {
                                pdf.close()
                            }
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: CancellationException) {
                    callback.onWriteCancelled()
                } catch (e: Exception) {
                    callback.onWriteFailed(context.getString(R.string.error))
                }
            }
        signal.setOnCancelListener { task.cancel() }
    }

    override fun onFinish() {
        scope.cancel()
    }
}
