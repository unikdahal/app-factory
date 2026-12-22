package com.inkfernstudio.drawinggrid

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.inkfernstudio.drawinggrid.logic.*
import dev.factory.ui.*
import java.io.File
import kotlinx.coroutines.*

val subjects =
    listOf(
        R.drawable.s0,
        R.drawable.s1,
        R.drawable.s2,
        R.drawable.s3,
        R.drawable.s4,
        R.drawable.s5,
        R.drawable.s6,
        R.drawable.s7,
        R.drawable.s8,
        R.drawable.s9,
        R.drawable.s10,
        R.drawable.s11,
        R.drawable.s12,
        R.drawable.s13,
        R.drawable.s14,
        R.drawable.s15,
        R.drawable.s16,
        R.drawable.s17,
        R.drawable.s18,
        R.drawable.s19,
    )

@Composable
fun Course(start: (Int) -> Unit) {
    Text(str(R.string.courseintro))
    val names = stringArrayResource(R.array.subjects)
    names.forEachIndexed { i, name ->
        Card(onClick = { start(i) }, modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val resources = androidx.compose.ui.platform.LocalResources.current
                val icon by
                    produceState<Bitmap?>(null, i) {
                        value =
                            withTimeoutOrNull(5000) {
                                withContext(Dispatchers.IO) {
                                    BitmapFactory.decodeResource(
                                        resources,
                                        subjects[i],
                                        BitmapFactory.Options().apply { inSampleSize = 8 },
                                    )
                                }
                            }
                    }
                icon?.let { Image(it.asImageBitmap(), name, Modifier.size(72.dp)) }
                Text(
                    str(R.string.lesson, i + 1, name),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
fun Steps(i: Int) {
    Text(stringArrayResource(R.array.subjects)[i], style = MaterialTheme.typography.headlineSmall)
    val steps = stringArrayResource(R.array.steps)
    repeat(3) { Text(str(R.string.instructions, it + 1, steps[3 * i + it])) }
}

fun Context.shareStudy(photo: Bitmap, after: Bitmap?, d: Study): Intent {
    val dir = File(cacheDir, "pages").apply { mkdirs() }
    val file = File(dir, d.id + ".png")
    val w = if (after == null) 1200 else 800
    val h = (w / d.size.ratio).toInt().coerceAtMost(1600)
    val width = (h * d.size.ratio).toInt()
    val result =
        Bitmap.createBitmap(
            width * (if (after == null) 1 else 2) + 64,
            h + 144,
            Bitmap.Config.ARGB_8888,
        )
    val canvas = android.graphics.Canvas(result)
    canvas.drawColor(0xfffff6de.toInt())
    val label =
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 30f
            color = 0xff155850.toInt()
        }
    val text = getString(R.string.time, d.seconds / 3600, d.seconds / 60 % 60)
    canvas.drawText(text, 32f, h + 96f, label)
    canvas.translate(32f, 32f)
    canvas.render(
        photo,
        d.copy(cell = null, mono = false),
        width.toFloat(),
        h.toFloat(),
        grid = false,
    )
    if (after != null) {
        canvas.translate(width.toFloat(), 0f)
        canvas.render(
            after,
            d.copy(cell = null, mono = false, x = .5f, y = .5f),
            width.toFloat(),
            h.toFloat(),
            grid = false,
        )
    }
    file.outputStream().use { check(result.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    val uri = FileProvider.getUriForFile(this, packageName + ".pages", file)
    return Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

@Composable
fun StudyPage(
    compare: Boolean,
    photo: Bitmap,
    d: Study,
    edit: (Study) -> Unit,
    pick: () -> Unit,
    go: (Screen) -> Unit,
    share: (Bitmap?) -> Unit,
) {
    val ctx = LocalContext.current
    val after by
        key(d.after) {
            produceState<Bitmap?>(null, d.after) {
                val id = d.after
                if (id != null)
                    value =
                        withTimeoutOrNull(10000) {
                            withContext(Dispatchers.IO) {
                                BitmapFactory.decodeFile(ctx.imageFile(id).path)
                            }
                        }
            }
        }
    val ref = d.copy(cell = null, mono = false)
    Text(str(R.string.time, d.seconds / 3600, d.seconds / 60 % 60))
    if (compare) {
        Text(str(R.string.comparetip))
        Box {
            Reference(photo, ref, grid = false)
            after?.let { bmp ->
                Box(Modifier.then(Modifier.graphicsLayer(alpha = d.blend / 100f))) {
                    Reference(bmp, ref.copy(x = .5f, y = .5f), grid = false)
                }
            }
        }
        Level(R.string.overlay, d.blend, 0, 100) { edit(d.copy(blend = it)) }
        Action(R.string.addafter, pick)
        Action(R.string.sheet) { go(Screen.Sheet) }
    } else {
        Heading(R.string.before)
        Reference(photo, ref, grid = false)
        Heading(R.string.after)
        after?.let { Reference(it, ref.copy(x = .5f, y = .5f), grid = false) }
            ?: Text(str(R.string.blankafter))
        Strip {
            Action(R.string.compare) { go(Screen.Compare) }
            Action(R.string.draw) { go(Screen.Draw) }
            Action(R.string.share) { share(after) }
        }
        var note by rememberSaveable(d.id) { mutableStateOf("") }
        OutlinedTextField(
            note,
            { note = it },
            label = { Text(str(R.string.note)) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (note.isNotBlank())
            Action(R.string.add) {
                edit(d.copy(notes = d.notes.add(note, System.currentTimeMillis())))
                note = ""
            }
        d.notes.all.forEach { Text(it.text) }
    }
}
