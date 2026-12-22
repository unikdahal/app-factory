package com.inkfernstudio.drawinggrid

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.font.FontWeight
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
                    d.lesson?.let { stringArrayResource(R.array.subjects)[it] }
                        ?: str(R.string.label_grid, d.columns, d.rows),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(str(R.string.progress, d.done.size, d.count))
                LinearProgressIndicator(
                    progress = { d.done.size.toFloat() / d.count },
                    modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                )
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
    fit: Boolean = false,
    tap: ((Float, Float) -> Unit)? = null,
) {
    val aspect =
        if (frame) photo.width.toFloat() / photo.height
        else if (d.cell != null) d.cellRatio else d.size.ratio
    val label = str(R.string.desc, d.columns, d.rows)
    val latest by rememberUpdatedState(tap)
    BoxWithConstraints(
        if (fit) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val bound =
            LocalConfiguration.current.screenHeightDp.dp *
                (if (d.locked) .58f else if (tap != null) .60f else .38f)
        val width = minOf(maxWidth, (if (fit) maxHeight else bound) * aspect).coerceAtLeast(1.dp)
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

private val mat = Color(0xff102321)

@Composable
fun Adjustments(
    base: Modifier,
    photo: Bitmap,
    d: Study,
    page: Screen,
    developing: Boolean,
    edit: (Study) -> Unit,
    tools: () -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(base) {
        val stage: @Composable (Modifier) -> Unit = { m ->
            Box(m.background(mat).padding(12.dp)) {
                Reference(
                    photo,
                    d.copy(cell = null),
                    frame = page == Screen.Paper,
                    grid = page == Screen.Grid,
                    fit = true,
                )
                if (developing)
                    LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.BottomCenter))
            }
        }
        val panel: @Composable (Modifier) -> Unit = { m ->
            Column(
                m.imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                controls()
                HorizontalDivider()
                ChoiceRow(Symbol.Tools, str(R.string.work), action = tools)
            }
        }
        if (maxWidth > maxHeight && maxWidth >= 530.dp)
            Row {
                stage(Modifier.weight(1f).fillMaxHeight())
                panel(Modifier.weight(1f).fillMaxHeight())
            }
        else
            Column {
                stage(Modifier.fillMaxWidth().weight(.47f))
                panel(Modifier.fillMaxWidth().weight(.53f))
            }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaperTools(d: Study, aspect: Float, edit: (Study) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            str(R.string.shape_step, d.size.w, d.size.h),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        TextButton(onClick = { edit(d.copy(size = Paper(d.size.h, d.size.w))) }) {
            Text(str(R.string.flip))
        }
    }
    var custom by rememberSaveable { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        stringArrayResource(R.array.papers).forEachIndexed { i, name ->
            val p = papers[i]
            FilterChip(
                !custom && (d.size == p || d.size == Paper(p.h, p.w)),
                {
                    custom = false
                    edit(d.copy(size = p))
                },
                { Text(name) },
                Modifier.heightIn(min = 48.dp),
            )
        }
        FilterChip(
            custom,
            { custom = !custom },
            { Text(str(R.string.change_size)) },
            Modifier.heightIn(min = 48.dp),
        )
    }
    if (custom) {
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
    }
    Text(str(R.string.guide), color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (aspect > d.size.ratio) {
        Text(str(R.string.left))
        Slider(d.x, { edit(d.copy(x = it)) })
    } else if (aspect < d.size.ratio) {
        Text(str(R.string.up))
        Slider(d.y, { edit(d.copy(y = it)) })
    }
}

@Composable
private fun GridCounter(label: Int, value: Int, update: (Int) -> Unit) {
    val name = str(label)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(name, style = MaterialTheme.typography.labelLarge)
        Row(
            Modifier.background(
                MaterialTheme.colorScheme.primaryContainer,
                RoundedCornerShape(16.dp),
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val less = str(R.string.decrease, name)
            val more = str(R.string.increase, name)
            IconButton(
                enabled = value > 1,
                onClick = { update(value - 1) },
                modifier = Modifier.size(48.dp).semantics { contentDescription = less },
            ) {
                Text(str(R.string.minus), style = MaterialTheme.typography.titleLarge)
            }
            Box(Modifier.widthIn(min = 54.dp), contentAlignment = Alignment.Center) {
                Text(
                    value.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            IconButton(
                enabled = value < 26,
                onClick = { update(value + 1) },
                modifier = Modifier.size(48.dp).semantics { contentDescription = more },
            ) {
                Glyph(Symbol.Plus, 18.dp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GridTools(d: Study, edit: (Study) -> Unit) {
    Text(
        str(R.string.measure, d.size.w / d.columns, d.size.h / d.rows),
        style = MaterialTheme.typography.titleMedium,
    )
    if (d.done.isNotEmpty())
        Text(
            str(R.string.clear),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GridCounter(R.string.cols, d.columns) { edit(d.resize(it, d.rows)) }
        GridCounter(R.string.rows, d.rows) { edit(d.resize(d.columns, it)) }
    }
    Level(R.string.weight, d.stroke, 1, 6) { edit(d.weight(it)) }
    val colors = stringArrayResource(R.array.inks)
    Text(str(R.string.ink) + " · " + colors[d.ink], style = MaterialTheme.typography.titleMedium)
    Strip {
        colors.forEachIndexed { i, name ->
            val active = d.ink == i
            Box(
                Modifier.size(48.dp)
                    .clip(CircleShape)
                    .clickable { edit(d.copy(ink = i)) }
                    .semantics {
                        contentDescription = name
                        selected = active
                    }
                    .border(
                        if (active) 3.dp else 1.dp,
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape,
                    )
                    .padding(6.dp)
                    .background(Color(inks[i]), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (active) Glyph(Symbol.Tick, 18.dp, if (i == 1) Color.White else Color.Black)
            }
        }
    }
    val labelsText = str(R.string.labels)
    val monoText = str(R.string.mono)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(str(R.string.labels), Modifier.weight(1f))
        Switch(
            d.labels,
            { edit(d.copy(labels = it)) },
            Modifier.semantics { contentDescription = labelsText },
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(str(R.string.mono), Modifier.weight(1f))
        Switch(
            d.mono,
            { edit(d.copy(mono = it)) },
            Modifier.semantics { contentDescription = monoText },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Drawing(
    base: Modifier,
    photo: Bitmap,
    d: Study,
    edit: (Study) -> Unit,
    go: (Screen) -> Unit,
    tools: () -> Unit,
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
    var cells by rememberSaveable { mutableStateOf(false) }
    var steps by rememberSaveable { mutableStateOf(false) }
    val progress by animateFloatAsState(d.done.size.toFloat() / d.count, label = "cells")
    val cell = d.cell
    val lesson = d.lesson
    BoxWithConstraints(base) {
        val stage: @Composable (Modifier) -> Unit = { m ->
            Box(m.background(mat).padding(8.dp)) {
                Reference(photo, d, fit = true) { x, y ->
                    if (!d.locked)
                        edit(
                            d.focus(
                                if (cell != null) -1
                                else (x * d.columns).toInt() + (y * d.rows).toInt() * d.columns
                            )
                        )
                }
            }
        }
        val rail: @Composable (Modifier) -> Unit = { m ->
            Column(
                m.verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        str(R.string.progress, d.done.size, d.count),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    if (lesson != null)
                        GlyphButton(Symbol.Book, str(R.string.see_steps)) { steps = true }
                    GlyphButton(Symbol.Grid, str(R.string.grid)) { go(Screen.Grid) }
                    GlyphButton(Symbol.Tools, str(R.string.work), tools)
                }
                if (cell == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            str(R.string.zoom),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Action(R.string.choose_cell) { cells = true }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        GlyphButton(Symbol.Back, str(R.string.prev)) {
                            edit(d.focus((cell + d.count - 1) % d.count))
                        }
                        Text(
                            d.label(cell),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Button(
                            onClick = { edit(d.tick(cell)) },
                            modifier = Modifier.heightIn(min = 48.dp).weight(1f, false),
                        ) {
                            Text(
                                str(
                                    if (cell in d.done) R.string.undo_cell
                                    else R.string.complete_cell
                                )
                            )
                        }
                        GlyphButton(Symbol.Next, str(R.string.next)) {
                            edit(d.focus((cell + 1) % d.count))
                        }
                    }
                }
            }
        }
        if (d.locked) {
            stage(Modifier.fillMaxSize())
            Surface(Modifier.align(Alignment.TopEnd).padding(6.dp), shape = CircleShape) {
                GlyphButton(Symbol.Unlock, str(R.string.unlock)) { edit(d.copy(locked = false)) }
            }
        } else if (maxWidth > maxHeight && maxWidth > 530.dp)
            Row {
                stage(Modifier.weight(1f).fillMaxHeight())
                rail(Modifier.width(288.dp))
            }
        else
            Column {
                stage(Modifier.weight(1f).fillMaxWidth())
                rail(
                    Modifier.fillMaxWidth().heightIn(max = this@BoxWithConstraints.maxHeight * .46f)
                )
            }
    }
    if (cells)
        ModalBottomSheet(onDismissRequest = { cells = false }) {
            Text(
                str(R.string.choose_cell),
                Modifier.padding(16.dp),
                style = MaterialTheme.typography.titleLarge,
            )
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(88.dp),
                modifier = Modifier.padding(12.dp),
            ) {
                items(d.count) { i ->
                    TextButton(
                        onClick = {
                            cells = false
                            edit(d.focus(i))
                        }
                    ) {
                        Text(if (i in d.done) str(R.string.done, d.label(i)) else d.label(i))
                    }
                }
            }
        }
    if (steps && lesson != null)
        ModalBottomSheet(onDismissRequest = { steps = false }) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Steps(lesson)
            }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolSheet(close: () -> Unit, go: (Screen) -> Unit, save: () -> Unit, print: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 10.dp)) {
            Text(
                str(R.string.work),
                Modifier.padding(12.dp),
                style = MaterialTheme.typography.headlineSmall,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(10.dp),
            ) {
                Button(
                    {
                        close()
                        save()
                    },
                    Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(str(R.string.save))
                }
                OutlinedButton(
                    {
                        close()
                        print()
                    },
                    Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(str(R.string.print))
                }
            }
            listOf(
                    Screen.Grid to Symbol.Grid,
                    Screen.Paper to Symbol.Paper,
                    Screen.Studio to Symbol.Tools,
                    Screen.Shades to Symbol.Sun,
                    Screen.Colours to Symbol.Palette,
                    Screen.Outline to Symbol.Draw,
                    Screen.Compare to Symbol.Photo,
                    Screen.Sheet to Symbol.Layers,
                )
                .forEach { (s, icon) ->
                    ChoiceRow(icon, str(s.title)) {
                        close()
                        go(s)
                    }
                }
        }
    }
}
