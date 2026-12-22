package com.inkfernstudio.drawinggrid

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.print.PrintManager
import androidx.activity.compose.*
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.unit.dp
import com.inkfernstudio.drawinggrid.logic.*
import dev.factory.core.JsonStore
import dev.factory.ui.*
import java.util.UUID
import kotlinx.coroutines.*

sealed class Screen(val key: String, val title: Int) {
    object Start : Screen("Start", R.string.app_name)

    object Paper : Screen("Paper", R.string.paper)

    object Grid : Screen("Grid", R.string.grid)

    object Draw : Screen("Draw", R.string.draw)

    object Studio : Screen("Studio", R.string.studio)

    object Shades : Screen("Shades", R.string.shades)

    object Colours : Screen("Colours", R.string.colours)

    object Outline : Screen("Outline", R.string.outline)

    object Portfolio : Screen("Portfolio", R.string.portfolio)

    object Course : Screen("Course", R.string.course)

    object Sheet : Screen("Sheet", R.string.sheet)

    object Compare : Screen("Compare", R.string.compare)

    companion object {
        val pages =
            listOf(
                Start,
                Paper,
                Grid,
                Draw,
                Studio,
                Shades,
                Colours,
                Outline,
                Portfolio,
                Course,
                Sheet,
                Compare,
            )
    }
}

@Composable
fun Studio(store: JsonStore<Book>) {
    val ctx = LocalContext.current
    val fileName = str(R.string.exportname)
    val appTitle = str(R.string.app_name)
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var issue by remember { mutableStateOf(false) }
    val original = remember { runCatching { store.load() } }
    if (original.isFailure || original.getOrNull()?.version != 1) {
        Text(str(R.string.error), Modifier.systemBarsPadding().padding(24.dp))
        return
    }
    var book by remember { mutableStateOf(original.getOrThrow()) }
    val page = Screen.pages.find { it.key == book.stack.lastOrNull() } ?: Screen.Start
    val active = book.all.firstOrNull()
    var busy by remember { mutableStateOf<Job?>(null) }
    var saved by rememberSaveable { mutableStateOf(false) }
    fun commit(b: Book) {
        book = b
        runCatching { store.save(b) }.onFailure { issue = true }
    }
    fun go(s: Screen, d: Study? = null) {
        val stack = book.stack.takeWhile { it != s.key } + s.key
        commit((d?.let { book.put(it) } ?: book).copy(stack = stack))
    }
    fun back() {
        if (page == Screen.Draw && active?.locked == true) return
        if (page == Screen.Draw && active?.cell != null) commit(book.put(active.focus(-1)))
        else commit(book.copy(stack = book.stack.dropLast(1).ifEmpty { listOf("Start") }))
    }
    fun work(action: suspend () -> Unit) {
        busy =
            scope.launch {
                try {
                    withTimeout(30000) { action() }
                } catch (e: TimeoutCancellationException) {
                    issue = true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    issue = true
                } finally {
                    busy = null
                }
            }
    }
    val picker =
        rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
            if (uri != null)
                work {
                    val id = UUID.randomUUID().toString()
                    withContext(Dispatchers.IO) { ctx.capture(uri, id) }
                    if (page == Screen.Compare && active != null)
                        commit(book.put(active.copy(after = id)))
                    else go(Screen.Paper, Study(id))
                }
        }
    val resources = androidx.compose.ui.platform.LocalResources.current
    val raw by
        key(active?.id) {
            produceState<Bitmap?>(null, active?.id) {
                value = null
                if (active != null) {
                    value =
                        withTimeoutOrNull(15000) {
                            withContext(Dispatchers.IO) {
                                BitmapFactory.decodeFile(ctx.imageFile(active.id).path)
                            }
                        }
                    if (value == null) issue = true
                }
            }
        }
    var photo by remember(active?.id) { mutableStateOf<Bitmap?>(null) }
    var developing by remember { mutableStateOf(false) }
    LaunchedEffect(raw, active?.effects) {
        val src = raw ?: return@LaunchedEffect
        val effects = active?.effects ?: return@LaunchedEffect
        developing = true
        try {
            if (photo != null) delay(90)
            photo =
                withTimeout(10000) { withContext(Dispatchers.Default) { develop(src, effects) } }
        } catch (e: TimeoutCancellationException) {
            issue = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            issue = true
        } finally {
            developing = false
        }
    }
    val export =
        rememberLauncherForActivityResult(CreateDocument("image/png")) { uri ->
            if (uri != null && active != null)
                work {
                    withContext(Dispatchers.IO) {
                        val bmp = printable(requireNotNull(photo), active)
                        requireNotNull(ctx.contentResolver.openOutputStream(uri)).use {
                            check(bmp.compress(Bitmap.CompressFormat.PNG, 100, it))
                        }
                    }
                    saved = true
                }
        }
    BackHandler(page != Screen.Start) { back() }
    AppFrame(
        str(page.title),
        str(R.string.privacy_url),
        if (page == Screen.Start) BuildConfig.BANNER_UNIT else "",
    ) { padding ->
        key(page, active?.id, active?.locked) {
            Column(
                Modifier.padding(padding)
                    .fillMaxSize()
                    .verticalScroll(
                        rememberScrollState(),
                        enabled = page != Screen.Draw || active?.locked != true,
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (page != Screen.Start && !(page == Screen.Draw && active?.locked == true))
                    Row {
                        TextButton(onClick = { back() }) { Text(str(R.string.back)) }
                        TextButton(onClick = { go(Screen.Start) }) { Text(str(R.string.home)) }
                    }
                if (developing) LinearProgressIndicator()
                val bitmap = photo
                if (page == Screen.Start) {
                    Button(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp),
                        onClick = {
                            picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                        },
                    ) {
                        Text(str(R.string.choose), style = MaterialTheme.typography.titleLarge)
                    }
                    Text(str(R.string.start))
                    Strip {
                        Action(R.string.course) { go(Screen.Course) }
                        Action(R.string.portfolio) { go(Screen.Portfolio) }
                    }
                    Heading(R.string.recent)
                    book.recent.forEach { d -> Thumbnail(d) { go(Screen.Draw, d) } }
                } else if (page == Screen.Course) {
                    Course { i ->
                        work {
                            val id = UUID.randomUUID().toString()
                            withContext(Dispatchers.IO) {
                                resources.openRawResource(subjects[i]).use { input ->
                                    ctx.imageFile(id).outputStream().use { input.copyTo(it) }
                                }
                            }
                            go(
                                Screen.Draw,
                                Study(
                                    id,
                                    size = papers.last(),
                                    lesson = i,
                                    columns = lessons[i],
                                    rows = lessons[i],
                                    ink = 1,
                                ),
                            )
                        }
                    }
                } else if (page == Screen.Portfolio) {
                    if (book.all.isEmpty()) Text(str(R.string.empty))
                    book.all.forEach { entry ->
                        key(entry.id) { Thumbnail(entry) { go(Screen.Sheet, entry) } }
                    }
                } else if (active == null || bitmap == null) {
                    CircularProgressIndicator()
                    Action(R.string.home) { go(Screen.Start) }
                } else {
                    val edit: (Study) -> Unit = { commit(book.put(it)) }
                    when (page) {
                        Screen.Paper -> {
                            ToolLinks { go(it) }
                            PaperTools(bitmap, active, edit) { go(Screen.Grid) }
                        }
                        Screen.Grid -> {
                            ToolLinks { go(it) }
                            GridTools(bitmap, active, edit) { go(Screen.Draw) }
                        }
                        Screen.Draw ->
                            Drawing(
                                bitmap,
                                active,
                                edit,
                                { go(it) },
                                { if (!developing) export.launch(fileName) },
                                {
                                    runCatching {
                                            (ctx.getSystemService(Context.PRINT_SERVICE)
                                                    as PrintManager)
                                                .print(
                                                    appTitle,
                                                    SheetPrinter(ctx, bitmap, active),
                                                    null,
                                                )
                                        }
                                        .onFailure { issue = true }
                                },
                            )
                        Screen.Sheet,
                        Screen.Compare ->
                            StudyPage(
                                page == Screen.Compare,
                                bitmap,
                                active,
                                edit,
                                {
                                    picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                                },
                                { go(it) },
                            ) { after ->
                                work {
                                    val intent =
                                        withContext(Dispatchers.IO) {
                                            ctx.shareStudy(bitmap, after, active)
                                        }
                                    ctx.startActivity(
                                        android.content.Intent.createChooser(intent, null)
                                    )
                                }
                            }
                        else -> Tools(page, raw ?: bitmap, bitmap, active, edit) { go(it) }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
    if (busy != null)
        AlertDialog(
            onDismissRequest = { busy?.cancel() },
            text = { LinearProgressIndicator() },
            confirmButton = { Action(R.string.cancel) { busy?.cancel() } },
        )
    if (issue || saved)
        AlertDialog(
            onDismissRequest = {
                issue = false
                saved = false
            },
            text = { Text(str(if (issue) R.string.error else R.string.saved)) },
            confirmButton = {
                Action(R.string.dismiss) {
                    if (saved && !issue && activity != null) Ads.onTaskFinished(activity)
                    issue = false
                    saved = false
                }
            },
        )
}
