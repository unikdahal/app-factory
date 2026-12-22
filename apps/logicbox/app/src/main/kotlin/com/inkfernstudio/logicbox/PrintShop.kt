package com.inkfernstudio.logicbox

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource as names
import androidx.compose.ui.res.stringResource as str
import com.inkfernstudio.logicbox.logic.*
import com.inkfernstudio.logicbox.logic.puzzles.*
import dev.factory.ui.*
import java.io.OutputStream
import kotlinx.coroutines.*

private suspend fun printPages(
    output: OutputStream,
    boards: List<Session>,
    titles: List<String>,
    heading: String,
    rule: String,
) {
    val document = PdfDocument()
    val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 16f }
    try {
        repeat(20) { pageNumber ->
            currentCoroutineContext().ensureActive()
            val page =
                document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber + 1).create())
            try {
                val c = page.canvas
                pen.textSize = 17f
                c.drawText(heading, 36f, 36f, pen)
                pen.textSize = 11f
                var start = 0
                var y = 54f
                while (start < rule.length) {
                    val end =
                        minOf(
                            rule.length,
                            start +
                                pen.breakText(rule, start, rule.length, true, 518f, null)
                                    .coerceAtLeast(1),
                        )
                    val split =
                        if (end < rule.length)
                            rule.lastIndexOf(' ', end).takeIf { it > start } ?: end
                        else end
                    c.drawText(rule, start, split, 36f, y, pen)
                    y += 14f
                    start = split + 1
                }
                repeat(2) { row ->
                    val index = pageNumber * 2 + row
                    val s = boards[index % 20]
                    c.save()
                    c.translate(137f, 106f + row * 360f)
                    pen.textSize = 13f
                    c.drawText(titles[index], 0f, 0f, pen)
                    c.translate(0f, 12f)
                    c.board(
                        s.puzzle,
                        if (index < 20) s.puzzle.fixed else s.answer,
                        320f / (s.puzzle.n + 2),
                    )
                    c.restore()
                }
            } finally {
                document.finishPage(page)
            }
        }
        document.writeTo(output)
    } finally {
        document.close()
    }
}

@Composable
fun PrintShop(j: Journal, save: (Journal) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    var message by rememberSaveable { mutableIntStateOf(0) }
    val fileName = str(R.string.pdfname)
    val title = str(R.string.pdfheader, names(R.array.types)[j.kind.ordinal])
    val rule = names(R.array.rules)[j.kind.ordinal]
    val labels =
        (0 until 40).map { str(if (it < 20) R.string.question else R.string.answer, it % 20 + 1) }
    val picker =
        rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
            if (uri != null)
                job =
                    scope.launch {
                        try {
                            withTimeout(90000) {
                                withContext(Dispatchers.IO) {
                                    val token = currentCoroutineContext()
                                    val pages =
                                        booklet(j.kind, j.n, j.level, 300 + j.serial) {
                                            token.ensureActive()
                                        }
                                    requireNotNull(ctx.contentResolver.openOutputStream(uri)).use {
                                        printPages(it, pages, labels, title, rule)
                                    }
                                }
                            }
                            save(j.copy(serial = j.serial + 20))
                            message = R.string.pdfdone
                        } catch (e: TimeoutCancellationException) {
                            message = R.string.invalid
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            message = R.string.error
                        } finally {
                            job = null
                        }
                    }
        }
    Text(str(R.string.book))
    if (job == null) {
        PickType(j, save)
        Settings(j, save)
        Big(R.string.pdf) {
            message = 0
            picker.launch(fileName)
        }
        if (message != 0) Text(str(message))
    } else {
        LinearProgressIndicator()
        Small(R.string.canceljob) { job?.cancel() }
    }
}
