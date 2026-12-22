package com.inkfernstudio.twoplayerpack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.inkfernstudio.twoplayerpack.logic.*
import dev.factory.core.AudienceProfile
import dev.factory.core.JsonStore
import dev.factory.ui.AdConfig
import dev.factory.ui.Ads
import dev.factory.ui.AppStage
import java.io.File
import java.io.IOException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Ads.start(
            this,
            AdConfig(BuildConfig.ADMOB_APP_ID, BuildConfig.BANNER_UNIT, BuildConfig.INTERSTITIAL_UNIT, AudienceProfile.MIXED_AUDIENCE),
        )
        val store = JsonStore(File(filesDir, "club.json"), Club.serializer(), Club())
        setContent { TwoPlayer(store) }
    }
}

/** What the screens share: the club, the way back, and sound. */
@Stable
class App(private val store: JsonStore<Club>, private val stack: SnapshotStateList<String>, val feel: Feel) {
    var club by mutableStateOf(store.load())
        private set
    var unsaved by mutableStateOf(false)
        private set

    /** The page on top, such as "play:FOUR". */
    val page: String get() = stack.lastOrNull() ?: HOME
    var forward by mutableStateOf(true)
        private set

    fun set(next: Club) {
        if (next === club) return
        club = next
        feel.sound = next.sound
        feel.touch = next.touch
        unsaved = try {
            store.save(next)
            false
        } catch (_: IOException) {
            true
        }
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
        go(page)
    }

    fun back() {
        forward = false
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
    }

    fun home() {
        forward = false
        stack.clear()
    }

    /** One tap from the first screen: carry on, or sit down to a fresh game. */
    fun open(game: Game) {
        if (!club.waiting(game)) set(club.sit(game))
        go("play:${game.name}")
    }

    companion object {
        const val HOME = "home"
    }
}

@Composable
private fun TwoPlayer(store: JsonStore<Club>) {
    val view = LocalView.current
    val stack = rememberSaveable(saver = listSaver<SnapshotStateList<String>, String>(save = { it.toList() }, restore = { it.toMutableStateList() })) { mutableStateListOf<String>() }
    val feel = remember { Feel(view) }
    val app = remember { App(store, stack, feel).also { feel.sound = it.club.sound; feel.touch = it.club.touch } }
    DisposableEffect(feel) { onDispose { feel.close() } }
    GameTheme(app.club.look) {
        CompositionLocalProvider(LocalFeel provides feel) {
            val route = app.page.substringBefore(":")
            Box(Modifier.fillMaxSize().background(LocalPalette.current.page)) {
                AppStage(
                    bannerUnit = if (route in WITH_BANNER) BuildConfig.BANNER_UNIT else "",
                    ageHeader = {
                        Row(Modifier.fillMaxWidth().height(120.dp), Arrangement.Center) {
                            Bird(Side.EMBER, Mood.CALM, Modifier.size(120.dp))
                            Bird(Side.INDIGO, Mood.CALM, Modifier.size(120.dp))
                        }
                    },
                ) { Pages(app) }
            }
        }
    }
}

/** Never beside a board that is being played on. */
private val WITH_BANNER = setOf(App.HOME, "scores", "puzzles", "evening")

@Composable
private fun Pages(app: App) {
    BackHandler(app.page != App.HOME) { app.back() }
    AnimatedContent(
        app.page,
        transitionSpec = {
            val way = if (app.forward) 1 else -1
            (slideInHorizontally(tween(280)) { way * it / 5 } + fadeIn(tween(220))) togetherWith
                (slideOutHorizontally(tween(280)) { -way * it / 5 } + fadeOut(tween(140)))
        },
        label = "page",
    ) { page ->
        val what = page.substringAfter(":", "")
        val game = Game.entries.find { it.name == what } ?: Game.TICTACTOE
        when (page.substringBefore(":")) {
            "setup" -> SetupPage(app, game)
            "play" -> PlayPage(app, game)
            "rules" -> RulesPage(app, game)
            "evening" -> EveningPage(app)
            "scores" -> ScoresPage(app)
            "replay" -> ReplayPage(app, what.toIntOrNull() ?: 0)
            "puzzles" -> PuzzlesPage(app)
            "puzzle" -> PuzzlePage(app, (what.toIntOrNull() ?: 1).coerceIn(1, Puzzles.COUNT))
            "nest" -> NestPage(app)
            else -> HomePage(app)
        }
    }
}

@Composable
fun title(game: Game): String = stringArrayResource(R.array.games)[game.ordinal]

@Composable
fun levels(): List<String> = stringArrayResource(R.array.levels).toList()

/** What a seat is called. Against the phone, the far seat says how strong it is. */
@Composable
fun naming(club: Club, solo: Boolean, level: Int): (Side) -> String {
    val ember = club.emberName.trim().ifEmpty { stringResource(R.string.ember) }
    val far = if (solo) stringResource(R.string.versus, levels()[level]) else club.indigoName.trim().ifEmpty { stringResource(R.string.indigo) }
    return { if (it == Side.EMBER) ember else far }
}
