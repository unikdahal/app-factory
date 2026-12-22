package com.inkfernstudio.logicbox

import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource as names
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.unit.dp
import com.inkfernstudio.logicbox.logic.*
import com.inkfernstudio.logicbox.logic.puzzles.*
import dev.factory.core.JsonStore
import dev.factory.ui.*
import java.time.LocalDate
import kotlinx.coroutines.*

sealed class Screen(val key: String, val title: Int) {
    object Today : Screen("Today", R.string.today)

    object Extras : Screen("Extras", R.string.extras)

    object Types : Screen("Types", R.string.types)

    object Lesson : Screen("Lesson", R.string.lesson)

    object Play : Screen("Play", R.string.play)

    object Journey : Screen("Journey", R.string.journey)

    object Stats : Screen("Stats", R.string.stats)

    object Editor : Screen("Editor", R.string.editor)

    object Print : Screen("Print", R.string.print)

    object Endless : Screen("Endless", R.string.endless)

    object School : Screen("School", R.string.school)

    object Saved : Screen("Saved", R.string.saved)

    companion object {
        val all =
            listOf(
                Today,
                Extras,
                Types,
                Lesson,
                Play,
                Saved,
                Journey,
                Stats,
                Editor,
                Print,
                Endless,
                School,
            )
    }
}

@Composable
fun Big(id: Int, click: () -> Unit) =
    Button(onClick = click, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Text(str(id))
    }

@Composable
fun Small(id: Int, click: () -> Unit) =
    OutlinedButton(onClick = click, modifier = Modifier.heightIn(min = 48.dp)) { Text(str(id)) }

@Composable
fun Rail(content: @Composable RowScope.() -> Unit) =
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )

@Composable
fun Header(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary,
    )

@Composable
fun Tile(kind: Kind, caption: String, solved: Boolean = false, open: () -> Unit) {
    Card(
        onClick = open,
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (solved) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
            ),
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Island(kind, Modifier.size(68.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    names(R.array.types)[kind.ordinal],
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(if (solved) str(R.string.solved) else caption)
            }
            Glyph(
                if (solved) Symbol.Tick else Symbol.Next,
                17.dp,
                MaterialTheme.colorScheme.primary,
            )
        }
    }
}

data class Request(
    val id: String,
    val kind: Kind,
    val n: Int,
    val level: Int,
    val seed: Long,
    val custom: Puzzle? = null,
)

fun dayRequest(day: Long, k: Kind) = Request("D$day-${k.name}", k, 4, 1, day * 31 + k.ordinal)

fun lessonRequest(k: Kind, i: Int) = Request("L${k.name}$i", k, 4, i, 110L + i)

@Composable
fun Desk(store: JsonStore<Journal>) {
    val ctx = LocalContext.current
    val db = remember { Archive(ctx) }
    DisposableEffect(db) { onDispose { db.close() } }
    val activity = LocalActivity.current
    val initial = remember { runCatching { store.load() } }
    if (initial.getOrNull()?.version != 1) {
        Text(str(R.string.error), Modifier.systemBarsPadding())
        return
    }
    var j by remember { mutableStateOf(initial.getOrThrow()) }
    var active by remember { mutableStateOf<Session?>(null) }
    var error by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    val page = Screen.all.find { it.key == j.stack.lastOrNull() } ?: Screen.Today
    var day by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    LaunchedEffect(page, day) {
        while (page == Screen.Today) {
            day = LocalDate.now().toEpochDay()
            delay(30000)
        }
    }
    fun save(next: Journal) {
        j = next
        runCatching { store.save(next) }.onFailure { error = true }
    }
    fun go(s: Screen, next: Journal = j) {
        save(next.copy(stack = next.stack.takeWhile { it != s.key } + s.key))
    }
    fun back() {
        save(j.copy(stack = j.stack.dropLast(1)))
    }
    fun keep(id: String, s: Session) {
        active = s
        runCatching { db.save(id, s) }.onFailure { error = true }
    }
    fun open(r: Request) {
        job =
            scope.launch {
                try {
                    val session =
                        withTimeout(10000) {
                            withContext(Dispatchers.Default) {
                                val worker = currentCoroutineContext()
                                db.load(r.id)
                                    ?: run {
                                        val stop = { worker.ensureActive() }
                                        val p =
                                            r.custom
                                                ?: when {
                                                    r.id.startsWith("J") ->
                                                        journey(r.id.drop(1).toInt(), stop)
                                                    r.id.startsWith("M") -> mix(r.seed, stop)
                                                    else ->
                                                        generate(
                                                            r.kind,
                                                            r.n,
                                                            r.level,
                                                            r.seed,
                                                            false,
                                                            stop,
                                                        )
                                                }
                                        val proof = solve(p, 40000) { worker.ensureActive() }
                                        check(proof.count == 1)
                                        Session(p, proof.answer)
                                    }
                            }
                        }
                    keep(r.id, session)
                    go(
                        Screen.Play,
                        j.visit(day).copy(current = r.id, learned = j.learned + session.puzzle.kind),
                    )
                } catch (e: TimeoutCancellationException) {
                    error = true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = true
                } finally {
                    job = null
                }
            }
    }
    fun newGame() {
        val seed = j.serial + 1
        save(j.copy(serial = seed))
        open(Request("N$seed", j.kind, j.n, j.level, seed))
    }
    LaunchedEffect(page) {
        if (page == Screen.Play && active == null)
            open(Request(j.current, j.kind, j.n, j.level, j.serial))
    }
    BackHandler(page != Screen.Today) { back() }
    val tabs = listOf(Screen.Today, Screen.Types, Screen.Journey, Screen.Extras)
    val menu =
        listOf(
                Symbol.Sun to R.string.today,
                Symbol.Tiles to R.string.library,
                Symbol.Route to R.string.journey,
                Symbol.Layers to R.string.extras,
            )
            .mapIndexed { i, (icon, name) ->
                Destination(icon, str(name)) { go(tabs[i], j.copy(stack = listOf("Today"))) }
            }
    val privacy = str(R.string.privacy_url)
    val puzzle = active?.puzzle
    val title =
        if (page == Screen.Play && puzzle != null) {
            if (puzzle.mix) str(R.string.mix) else names(R.array.types)[puzzle.kind.ordinal]
        } else str(page.title)
    AppFrame(
        title,
        privacy,
        "",
        header = {
            PageHeader(
                title,
                privacy,
                back = if (page in tabs) null else ({ back() }),
                brand = if (page == Screen.Today) ({ CoveBrand() }) else null,
            ) {
                if (page == Screen.Today)
                    GlyphButton(Symbol.Chart, str(R.string.stats)) { go(Screen.Stats) }
                else if (page !in tabs)
                    GlyphButton(Symbol.Home, str(R.string.today)) { go(Screen.Today) }
            }
        },
        navigation = { if (page in tabs) SectionBar(menu, tabs.indexOf(page)) },
    ) { padding ->
        key(page, j.current) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 660.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = if (page == Screen.Play) 12.dp else 18.dp,
                            vertical = 8.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (page) {
                        Screen.Today -> {
                            val requests = remember(day) { daily(day).map { dayRequest(day, it) } }
                            val flags = remember(day) { requests.map { db.solved(it.id) } }
                            val resume =
                                remember(j.current) {
                                    j.current.isNotBlank() && !db.solved(j.current)
                                }
                            DailyDeck(day, requests, flags, resume, { open(it) }) {
                                open(Request(j.current, j.kind, j.n, j.level, j.serial))
                            }
                            ChoiceRow(
                                Symbol.Clock,
                                str(R.string.savedwork),
                                str(R.string.days, j.days.size),
                            ) {
                                go(Screen.Saved)
                            }
                        }
                        Screen.Extras ->
                            Extras({ go(it) }) {
                                open(Request("M" + weekend(day), Kind.SUDOKU, 4, 2, day))
                            }
                        Screen.School -> {
                            Text(str(R.string.testintro))
                            Kind.entries.forEach { k ->
                                val progress =
                                    remember(k) {
                                        (0..2).count { db.solved(lessonRequest(k, it).id) }
                                    }
                                Tile(
                                    k,
                                    str(R.string.courseprogress, progress),
                                    db.solved("T" + k.name),
                                ) {
                                    go(Screen.Lesson, j.copy(kind = k, n = 4))
                                }
                            }
                        }
                        Screen.Types ->
                            Kind.entries.forEach { k ->
                                Tile(
                                    k,
                                    str(if (k in j.learned) R.string.lesson else R.string.learn),
                                ) {
                                    go(Screen.Lesson, j.copy(kind = k, n = 4))
                                }
                            }
                        Screen.Journey -> Journey(j, db, { save(it) }, { open(it) })
                        Screen.Endless -> {
                            PickType(j) { save(it) }
                            Settings(j) { save(it) }
                            Big(R.string.start) { newGame() }
                        }
                        Screen.Stats ->
                            Stats(db) { k -> go(Screen.Lesson, j.copy(kind = k, n = 4)) }
                        Screen.Print -> PrintShop(j) { save(it) }
                        Screen.Editor ->
                            Editor(j, { save(it) }) { p ->
                                val seq = j.serial + 1
                                save(j.copy(serial = seq))
                                open(Request("E$seq", p.kind, p.n, 0, seq, p))
                            }
                        Screen.Lesson -> {
                            Lesson(j, db, { save(it) }, { open(it) }, { newGame() })
                        }
                        Screen.Saved -> {
                            val recent = remember { db.recent() }
                            if (recent.isEmpty()) Text(str(R.string.empty))
                            recent.forEach { (id, type, seconds) ->
                                val k = Kind.valueOf(type)
                                Tile(k, str(R.string.time, seconds)) {
                                    open(Request(id, k, 4, 0, 1))
                                }
                            }
                        }
                        Screen.Play ->
                            active?.let { s ->
                                PuzzlePage(s, j.current.startsWith("T"), { keep(j.current, it) }) {
                                    if (!s.acknowledged) {
                                        keep(j.current, s.copy(acknowledged = true))
                                        if (activity != null) Ads.onTaskFinished(activity)
                                    }
                                    back()
                                }
                            }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
    if (job != null)
        AlertDialog(
            onDismissRequest = { job?.cancel() },
            text = { Text(str(R.string.busy)) },
            confirmButton = { Small(R.string.cancel) { job?.cancel() } },
        )
    if (error)
        AlertDialog(
            onDismissRequest = { error = false },
            text = { Text(str(R.string.error)) },
            confirmButton = { Small(R.string.dismiss) { error = false } },
        )
}

@Composable
fun Lesson(
    j: Journal,
    db: Archive,
    save: (Journal) -> Unit,
    open: (Request) -> Unit,
    start: () -> Unit,
) {
    val k = j.kind
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Island(k, Modifier.size(80.dp))
        Header(names(R.array.types)[k.ordinal])
    }
    Text(names(R.array.rules)[k.ordinal])

    Text(str(R.string.tip))
    repeat(3) { i ->
        val r = lessonRequest(k, i)
        val tips = listOf(R.array.tricks, R.array.second, R.array.advanced_tricks)
        Surface(shape = MaterialTheme.shapes.large) {
            ChoiceRow(
                if (db.solved(r.id)) Symbol.Tick else Symbol.Play,
                str(R.string.stepno, i + 1),
                names(tips[i])[k.ordinal],
            ) {
                open(r)
            }
        }
    }
    Text(str(R.string.testintro))
    Tile(k, str(R.string.test), db.solved("T" + k.name)) {
        open(Request("T" + k.name, k, if (k.even) 6 else 5, 1, 491))
    }
    Settings(j, save)
    Big(R.string.start, start)
}

@Composable
fun Settings(j: Journal, save: (Journal) -> Unit) {
    Text(str(R.string.size))
    Rail {
        j.kind.sizes.forEach { n ->
            FilterChip(j.n == n, { save(j.copy(n = n)) }, { Text(str(R.string.dimensions, n, n)) })
        }
    }
    Text(str(R.string.level))
    Rail {
        names(R.array.levels).forEachIndexed { i, name ->
            FilterChip(j.level == i, { save(j.copy(level = i)) }, { Text(name) })
        }
    }
}
