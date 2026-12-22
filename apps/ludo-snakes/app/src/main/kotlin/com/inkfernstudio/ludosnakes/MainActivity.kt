package com.inkfernstudio.ludosnakes

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.inkfernstudio.ludosnakes.logic.*
import dev.factory.core.AudienceProfile
import dev.factory.core.JsonStore
import dev.factory.ui.AdConfig
import dev.factory.ui.Ads
import dev.factory.ui.AppStage
import java.io.File
import java.io.IOException
import java.security.SecureRandom
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var shelf: Shelf

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Ads.start(
            this,
            AdConfig(BuildConfig.ADMOB_APP_ID, BuildConfig.BANNER_UNIT, BuildConfig.INTERSTITIAL_UNIT, AudienceProfile.MIXED_AUDIENCE),
        )
        shelf = Shelf(File(filesDir, "house.json"))
        setContent { Whole(shelf) }
    }

    override fun onStop() {
        super.onStop()
        shelf.flush()
    }

    override fun onDestroy() {
        shelf.close()
        super.onDestroy()
    }
}

/** Keeps the house on disk. Writing happens beside the screen, in order, and is finished before the app goes away. */
class Shelf(private val file: File) {
    private val store = JsonStore(file, House.serializer(), House())
    private val writer = Executors.newSingleThreadExecutor()

    fun load(): House = try {
        store.load()
    } catch (_: IllegalArgumentException) {
        // Readable, but not a possible game. Keep it aside and start clean.
        file.copyTo(File(file.path + ".bad"), overwrite = true)
        House()
    }

    fun save(house: House) {
        writer.execute {
            try {
                store.save(house)
            } catch (_: IOException) {
                // A full phone. The next move tries again.
            }
        }
    }

    fun flush() {
        try {
            writer.submit { }.get(2, TimeUnit.SECONDS)
        } catch (_: TimeoutException) {
            // The writer goes on by itself.
        }
    }

    fun close() {
        writer.shutdown()
    }
}

/** A short line at the bottom of the screen, with a way back. */
class Notice(val text: String, val undo: () -> Unit)

/** What all screens share: the house, the way back, and the feel. */
@Stable
class App(private val shelf: Shelf, private val stack: SnapshotStateList<String>, val feel: Feel) {
    var house by mutableStateOf(shelf.load())
        private set
    var forward by mutableStateOf(true)
        private set
    var notice by mutableStateOf<Notice?>(null)
    private val laid = HashMap<Long, Pair<Laid, Int>>()

    val page: String get() = stack.lastOrNull() ?: HOME

    fun set(next: House) {
        house = next
        feel.sound = next.manner.sound
        feel.touch = next.manner.touch
        shelf.save(next)
    }

    fun manner(change: (Manner) -> Manner) = set(house.copy(manner = change(house.manner)))

    /** Saves a table after each step. A finished one goes straight into the book. */
    fun keep(table: Table) {
        val now = System.currentTimeMillis()
        if (table.over) {
            laid[table.id] = Laid(table.players, table.ludo?.rules ?: LudoRules.CLASSIC, table.climb?.rules ?: SnakeRules.CLASSIC, table.climb?.hill ?: "OLD_ROAD", table.ownDice) to table.ranking().last()
            set(house.finish(table, now))
        } else {
            set(house.put(table, now))
        }
    }

    fun newId(): Long = house.lastId + 1

    /** Lays a table and sits down at it. */
    fun start(kind: Kind, how: Laid, box: DiceBox, first: Int = 0) {
        val table = Table(
            newId(), how.players, box, ownDice = how.ownDice,
            ludo = if (kind == Kind.LUDO) Ludo.new(how.ludo, how.players.size, first) else null,
            climb = if (kind == Kind.SNAKES) Climb.new(how.snakes, how.hill, how.players.size, first) else null,
        )
        house = if (kind == Kind.LUDO) house.copy(ludo = how) else house.copy(snakes = how)
        sit(table)
    }

    fun level(number: Int, names: List<String>) {
        val stop = Road.of(number)
        val open = house.tables.firstOrNull { it.stop == number }
        if (open != null) sit(open) else sit(stop.table(newId(), you(names), rivals(names).take(stop.foes.size), house.tries[number] ?: 0, System.currentTimeMillis()))
    }

    fun today(day: String, names: List<String>) {
        val open = house.tables.firstOrNull { it.day == day }
        sit(open ?: Daily.table(newId(), day, you(names), rivals(names), System.currentTimeMillis()))
    }

    private fun sit(table: Table) {
        keep(table)
        val here = page.substringBefore(":")
        if (here == "setup" || here == "result") swap("table:${table.id}") else go("table:${table.id}")
    }

    /** The first person who sat down last time. */
    fun you(names: List<String>): Player = (house.ludo ?: house.snakes)?.players?.firstOrNull { it.person } ?: Player(names.last(), 5)

    /** Three animals with other faces than yours. The last of [names] is the word for a person without a name. */
    private fun rivals(names: List<String>): List<Player> {
        val mine = you(names).face
        return (0 until FACES).filter { it != mine }.take(3).map { Player(names[it], it) }
    }

    /** The same people once more, with new dice. Whoever came last goes first. */
    fun again(chapter: Chapter, names: List<String>) {
        chapter.stop?.let { return level(it, names) }
        chapter.day?.let { return today(it, names) }
        val (how, last) = laid[chapter.id] ?: ((if (chapter.kind == Kind.LUDO) house.ludo else house.snakes) ?: Laid(chapter.players)).copy(players = chapter.players) to chapter.ranking.last()
        start(chapter.kind, how, DiceBox(secret()), last)
    }

    fun go(page: String) {
        forward = true
        stack.remove(page)
        stack += page
    }

    /** Goes to a page without leaving the current one behind it. */
    fun swap(page: String) {
        forward = true
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
        stack.remove(page)
        stack += page
    }

    fun back() {
        forward = false
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
    }

    fun home() {
        forward = false
        stack.clear()
    }

    companion object {
        const val HOME = "home"
        private val random = SecureRandom()

        /** 128 bits from the phone's own source of randomness. */
        fun secret(): String = ByteArray(16).also(random::nextBytes).joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
    }
}

/** Calm pages only, never beside a board that is being played on. */
private val WITH_BANNER = setOf(App.HOME, "dice", "book", "help")

@Composable
private fun Whole(shelf: Shelf) {
    val view = LocalView.current
    val stack = rememberSaveable(
        saver = listSaver<SnapshotStateList<String>, String>(save = { it.toList() }, restore = { it.toMutableStateList() }),
    ) { mutableStateListOf<String>() }
    val feel = remember { Feel(view) }
    val app = remember {
        App(shelf, stack, feel).also {
            feel.sound = it.house.manner.sound
            feel.touch = it.house.manner.touch
        }
    }
    DisposableEffect(feel) { onDispose { feel.close() } }
    val dark = when (app.house.manner.night) {
        Night.PHONE -> isSystemInDarkTheme()
        Night.DAY -> false
        Night.NIGHT -> true
    }
    Room(dark) {
        CompositionLocalProvider(LocalFeel provides feel) {
            val route = app.page.substringBefore(":")
            val ageNeeded by Ads.ageNeeded.collectAsState()
            // Only the morning sky and the first question are light behind the clock.
            StatusBar(light = !dark && (ageNeeded || route == App.HOME))
            Box(Modifier.fillMaxSize().background(look.groundLow)) {
                AppStage(
                    bannerUnit = if (route in WITH_BANNER) BuildConfig.BANNER_UNIT else "",
                    ageHeader = {
                        Picture(Modifier.fillMaxWidth().height(170.dp), dark) {
                            town(Light(dark), .72f)
                            garland(Offset(-10f, 20f), Offset(size.width + 10f, 20f), size.height * .16f, 7.dp.toPx())
                        }
                    },
                ) { Pages(app) }
                Notices(app, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun StatusBar(light: Boolean) {
    val view = LocalView.current
    val activity: Activity? = LocalActivity.current
    SideEffect {
        val window = activity?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = light
    }
}

@Composable
private fun Notices(app: App, modifier: Modifier) {
    val shown = app.notice ?: return
    LaunchedEffect(shown) {
        delay(7000)
        if (app.notice === shown) app.notice = null
    }
    Row(
        modifier.navigationBarsPadding().padding(12.dp).widthIn(max = 560.dp).fillMaxWidth().sheet(look, 20.dp).padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
    ) {
        Say(shown.text, Modifier.weight(1f))
        Block(stringResource(R.string.undo), size = 17.sp, height = 48.dp) {
            shown.undo()
            app.notice = null
        }
    }
}

@Composable
private fun Pages(app: App) {
    BackHandler(app.page != App.HOME) { app.back() }
    AnimatedContent(
        app.page,
        transitionSpec = {
            val way = if (app.forward) 1 else -1
            (slideInHorizontally(tween(300)) { way * it / 4 } + fadeIn(tween(240))) togetherWith (slideOutHorizontally(tween(300)) { -way * it / 6 } + fadeOut(tween(160)))
        },
        label = "page",
    ) { page ->
        val what = page.substringAfter(":", "")
        when (page.substringBefore(":")) {
            "setup" -> SetupPage(app, if (what == Kind.SNAKES.name) Kind.SNAKES else Kind.LUDO)
            "table" -> TablePage(app, what.toLong())
            "result" -> ResultPage(app, what.toLong())
            "check" -> CheckPage(app, what.toLong())
            "dice" -> DicePage(app)
            "levels" -> LevelsPage(app)
            "book" -> BookPage(app)
            "help" -> HelpPage(app, what)
            "settings" -> SettingsPage(app)
            else -> HomePage(app)
        }
    }
}
