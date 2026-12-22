package com.inkfernstudio.drawinggrid

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.inkfernstudio.drawinggrid.logic.*
import dev.factory.ui.*
import kotlin.math.roundToInt
import kotlinx.coroutines.*

@Composable
fun Heading(title: Int) =
    Text(
        str(title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary,
    )

@Composable
fun Action(title: Int, onClick: () -> Unit) =
    FilledTonalButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(str(title))
    }

@Composable
fun Strip(content: @Composable RowScope.() -> Unit) =
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )

@Composable
fun Level(title: Int, value: Int, low: Int, high: Int, change: (Int) -> Unit) {
    Text(str(R.string.value, str(title), value))
    Slider(
        value.toFloat(),
        { change(it.roundToInt()) },
        valueRange = low.toFloat()..high.toFloat(),
        steps = high - low - 1,
    )
}

@Composable
fun Thumbnail(d: Study, open: () -> Unit) {
    val ctx = LocalContext.current
    val img by
        produceState<Bitmap?>(null, d.id) {
            value =
                withTimeoutOrNull(5000) {
                    withContext(Dispatchers.IO) {
                        BitmapFactory.decodeFile(
                            ctx.imageFile(d.id).path,
                            BitmapFactory.Options().apply { inSampleSize = 8 },
                        )
                    }
                }
        }
    Card(onClick = open, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            img?.let {
                Image(
                    it.asImageBitmap(),
                    str(R.string.desc, d.columns, d.rows),
                    Modifier.size(80.dp),
                )
            }
            Column {
                Text(
                    str(R.string.title, d.id.take(5)),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(str(R.string.progress, d.done.size, d.count))
            }
        }
    }
}

@Composable
fun Reference(
    photo: Bitmap,
    d: Study,
    frame: Boolean = false,
    grid: Boolean = true,
    tap: ((Float, Float) -> Unit)? = null,
) {
    val aspect =
        if (frame) photo.width.toFloat() / photo.height
        else if (d.cell != null) d.cellRatio else d.size.ratio
    val label = str(R.string.desc, d.columns, d.rows)
    val latest by rememberUpdatedState(tap)
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val bound =
            LocalConfiguration.current.screenHeightDp.dp *
                (if (d.locked) .58f else if (tap != null) .60f else .38f)
        val width = minOf(maxWidth, bound * aspect).coerceAtLeast(1.dp)
        Canvas(
            Modifier.width(width)
                .aspectRatio(aspect)
                .semantics { contentDescription = label }
                .pointerInput(tap != null) {
                    if (tap != null)
                        detectTapGestures { latest?.invoke(it.x / size.width, it.y / size.height) }
                }
        ) {
            drawContext.canvas.nativeCanvas.render(photo, d, size.width, size.height, frame, grid)
        }
    }
}

@Composable
fun PaperTools(photo: Bitmap, d: Study, edit: (Study) -> Unit, next: () -> Unit) {
    Action(R.string.grid, next)
    Reference(photo, d, frame = true)
    Text(str(R.string.guide))
    Strip {
        stringArrayResource(R.array.papers).forEachIndexed { i, name ->
            FilterChip(
                d.size == papers[i],
                { edit(d.copy(size = papers[i])) },
                { Text(name) },
                Modifier.heightIn(min = 48.dp),
            )
        }
    }
    Action(R.string.flip) { edit(d.copy(size = Paper(d.size.h, d.size.w))) }
    Heading(R.string.custom)
    var w by rememberSaveable(d.size.w) { mutableStateOf(d.size.w.toString()) }
    var h by rememberSaveable(d.size.h) { mutableStateOf(d.size.h.toString()) }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            w,
            { w = it },
            Modifier.weight(1f),
            label = { Text(str(R.string.width)) },
            singleLine = true,
        )
        OutlinedTextField(
            h,
            { h = it },
            Modifier.weight(1f),
            label = { Text(str(R.string.height)) },
            singleLine = true,
        )
    }
    val size = paper(w, h)
    if (size == null) Text(str(R.string.invalid), color = MaterialTheme.colorScheme.error)
    else Action(R.string.apply) { edit(d.copy(size = size)) }
    Action(R.string.grid, next)
}

@Composable
fun GridTools(photo: Bitmap, d: Study, edit: (Study) -> Unit, next: () -> Unit) {
    Strip { Action(R.string.draw, next) }
    Reference(photo, d.copy(cell = null))
    Text(str(R.string.measure, d.size.w / d.columns, d.size.h / d.rows))
    if (d.done.isNotEmpty()) Text(str(R.string.clear))
    Level(R.string.cols, d.columns, 1, 26) { edit(d.resize(it, d.rows)) }
    Level(R.string.rows, d.rows, 1, 26) { edit(d.resize(d.columns, it)) }
    Level(R.string.weight, d.stroke, 1, 6) { edit(d.weight(it)) }
    Heading(R.string.ink)
    Strip {
        stringArrayResource(R.array.inks).forEachIndexed { i, name ->
            FilterChip(
                d.ink == i,
                { edit(d.copy(ink = i)) },
                { Text(name) },
                Modifier.heightIn(min = 48.dp),
                leadingIcon = { Box(Modifier.size(16.dp).background(Color(inks[i]))) },
            )
        }
    }
    Strip {
        Checkbox(d.labels, { edit(d.copy(labels = it)) })
        Text(str(R.string.labels))
    }
    Strip {
        Checkbox(d.mono, { edit(d.copy(mono = it)) })
        Text(str(R.string.mono))
    }
    Action(R.string.draw, next)
}

@Composable
fun Drawing(
    photo: Bitmap,
    d: Study,
    edit: (Study) -> Unit,
    go: (Screen) -> Unit,
    save: () -> Unit,
    print: () -> Unit,
) {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val current by rememberUpdatedState(d)
    val update by rememberUpdatedState(edit)
    LaunchedEffect(d.id) {
        while (true) {
            delay(5000)
            if (view.hasWindowFocus()) update(current.elapsed(5))
        }
    }
    Action(if (d.locked) R.string.unlock else R.string.lock) { edit(d.copy(locked = !d.locked)) }
    Reference(photo, d) { x, y ->
        if (!d.locked)
            edit(
                d.focus(
                    if (d.cell != null) -1
                    else (x * d.columns).toInt() + (y * d.rows).toInt() * d.columns
                )
            )
    }
    val progress by animateFloatAsState(d.done.size.toFloat() / d.count, label = "progress")
    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
    Text(str(R.string.progress, d.done.size, d.count))
    if (d.locked) return
    d.lesson?.let { Steps(it) }
    val cell = d.cell
    if (cell != null) {
        Text(d.label(cell), style = MaterialTheme.typography.headlineMedium)
        Action(if (cell in d.done) R.string.untick else R.string.tick) { edit(d.tick(cell)) }
        Strip {
            Action(R.string.whole) { edit(d.focus(-1)) }
            Action(R.string.next) { edit(d.focus((cell + 1) % d.count)) }
            Action(R.string.prev) { edit(d.focus((cell + d.count - 1) % d.count)) }
        }
    } else {
        Text(str(R.string.zoom))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(d.count) { i ->
                OutlinedButton(onClick = { edit(d.focus(i)) }) {
                    Text(if (i in d.done) str(R.string.done, d.label(i)) else d.label(i))
                }
            }
        }
    }
    Strip {
        Action(R.string.grid) { go(Screen.Grid) }
        Action(R.string.adjust) { go(Screen.Paper) }
    }
    Strip {
        Action(R.string.save, save)
        Action(R.string.print, print)
    }
    ToolLinks(go)
    Strip {
        Action(R.string.compare) { go(Screen.Compare) }
        Action(R.string.sheet) { go(Screen.Sheet) }
    }
}
