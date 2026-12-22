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
import androidx.compose.ui.Alignment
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
    fun practice(index: Int) {
        work {
            val id = UUID.randomUUID().toString()
            val lake = index < 0
            withContext(Dispatchers.IO) {
                val source = if (lake) R.drawable.ridgeline else subjects[index]
                val image = requireNotNull(BitmapFactory.decodeResource(resources, source))
                ctx.imageFile(id).outputStream().use {
                    check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
            val study =
                if (lake) Study(id, size = Paper(288f, 212f), columns = 6, rows = 4)
                else
                    Study(
                        id,
                        size = papers.last(),
                        lesson = index,
                        columns = lessons[index],
                        rows = lessons[index],
                        ink = 1,
                    )
            go(Screen.Draw, study)
        }
    }
    val tabs = listOf(Screen.Start, Screen.Course, Screen.Portfolio)
    val nav =
        listOf(
            Destination(Symbol.Home, str(R.string.desk)) { go(Screen.Start) },
            Destination(Symbol.Book, str(R.string.learn)) {
                commit(book.copy(stack = listOf("Start", "Course")))
            },
            Destination(Symbol.Layers, str(R.string.portfolio)) {
                commit(book.copy(stack = listOf("Start", "Portfolio")))
            },
        )
    val locked = page == Screen.Draw && active?.locked == true
    val privacy = str(R.string.privacy_url)
    var showTools by rememberSaveable(page.key) { mutableStateOf(false) }
    val bitmap = photo
    fun pick() = picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
    fun printSheet() {
        if (active == null || bitmap == null) return
        runCatching {
                (ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager).print(
                    appTitle,
                    SheetPrinter(ctx, bitmap, active),
                    null,
                )
            }
            .onFailure { issue = true }
    }
    AppFrame(
        str(page.title),
        privacy,
        if (page == Screen.Start) BuildConfig.BANNER_UNIT else "",
        header = {
            if (locked) Spacer(Modifier.statusBarsPadding())
            else
                PageHeader(
                    str(page.title),
                    privacy,
                    back = if (page in tabs) null else ({ back() }),
                    brand = if (page == Screen.Start) ({ Plume() }) else null,
                ) {
                    if (page !in tabs && active != null) {
                        if (page == Screen.Draw) {
                            GlyphButton(Symbol.Lock, str(R.string.lock)) {
                                commit(book.put(active.copy(locked = true)))
                            }
                            GlyphButton(Symbol.Save, str(R.string.export_options)) {
                                showTools = true
                            }
                        } else if (page != Screen.Sheet && page != Screen.Compare) {
                            Button(
                                onClick = {
                                    go(if (page == Screen.Paper) Screen.Grid else Screen.Draw)
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    str(
                                        if (page == Screen.Paper) R.string.confirm_grid
                                        else R.string.draw
                                    )
                                )
                            }
                        }
                    }
                }
        },
        navigation = { if (page in tabs) SectionBar(nav, tabs.indexOf(page)) },
    ) { padding ->
        key(page, active?.id) {
            val base = Modifier.padding(padding).fillMaxSize()
            val edit: (Study) -> Unit = { commit(book.put(it)) }
            if (
                page in tabs ||
                    page == Screen.Sheet ||
                    page == Screen.Compare ||
                    active == null ||
                    bitmap == null
            ) {
                Box(base, contentAlignment = Alignment.TopCenter) {
                    Column(
                        Modifier.widthIn(max = 720.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (page) {
                            Screen.Start ->
                                EaselHome(
                                    book.recent.isNotEmpty(),
                                    { pick() },
                                    { practice(-1) },
                                    { go(Screen.Course) },
                                    { practice(it) },
                                ) {
                                    book.recent.forEach { d ->
                                        key(d.id) { Thumbnail(d) { go(Screen.Draw, d) } }
                                    }
                                }
                            Screen.Course -> {
                                Text(str(R.string.courseintro))
                                Gallery(false) { practice(it) }
                            }
                            Screen.Portfolio -> {
                                if (book.all.isEmpty()) {
                                    Art(
                                        R.drawable.ridgeline,
                                        str(R.string.scene_title),
                                        Modifier.fillMaxWidth().aspectRatio(2f),
                                    )
                                    Text(str(R.string.empty))
                                    Action(R.string.choose) { pick() }
                                }
                                book.all.forEach { entry ->
                                    key(entry.id) { Thumbnail(entry) { go(Screen.Sheet, entry) } }
                                }
                            }
                            else ->
                                if (active != null && bitmap != null) {
                                    StudyPage(
                                        page == Screen.Compare,
                                        bitmap,
                                        active,
                                        edit,
                                        { pick() },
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
                                } else {
                                    CircularProgressIndicator()
                                    Action(R.string.home) { go(Screen.Start) }
                                }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            } else if (page == Screen.Draw) {
                Drawing(base, bitmap, active, edit, { go(it) }, { showTools = true })
            } else {
                Adjustments(base, bitmap, active, page, developing, edit, { showTools = true }) {
                    when (page) {
                        Screen.Paper ->
                            PaperTools(active, bitmap.width.toFloat() / bitmap.height, edit)
                        Screen.Grid -> GridTools(active, edit)
                        else -> Tools(page, raw ?: bitmap, bitmap, active, edit) { go(it) }
                    }
                }
            }
        }
    }
    if (showTools && !locked)
        ToolSheet(
            { showTools = false },
            { go(it) },
            { if (!developing) export.launch(fileName) },
            { printSheet() },
        )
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
