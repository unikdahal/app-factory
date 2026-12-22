package com.inkfernstudio.familybingo

import android.content.Context
import android.graphics.Color.TRANSPARENT
import android.media.AudioManager
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.inkfernstudio.familybingo.logic.Daily
import com.inkfernstudio.familybingo.logic.Evening
import com.inkfernstudio.familybingo.logic.Kind
import com.inkfernstudio.familybingo.logic.Pace
import com.inkfernstudio.familybingo.logic.Prize
import com.inkfernstudio.familybingo.logic.Round
import com.inkfernstudio.familybingo.logic.Settings
import com.inkfernstudio.familybingo.logic.mix
import dev.factory.core.AudienceProfile
import dev.factory.core.JsonStore
import dev.factory.ui.AdConfig
import dev.factory.ui.Ads
import dev.factory.ui.AppStage
import java.io.File
import java.io.IOException
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    /** False while the app is behind another one. A game doesn't go on without its people. */
    private val front = mutableStateOf(true)

    /** Asked before our own first sound, or we would hear ourselves. */
    private val musicOn = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The cloth is dark by day and by night, so the clock on top is always light.
        enableEdgeToEdge(SystemBarStyle.dark(TRANSPARENT), SystemBarStyle.dark(TRANSPARENT))
        Ads.start(
            this,
            AdConfig(BuildConfig.ADMOB_APP_ID, BuildConfig.BANNER_UNIT, BuildConfig.INTERSTITIAL_UNIT, AudienceProfile.MIXED_AUDIENCE),
        )
        val store = JsonStore(File(filesDir, "evening.json"), Evening.serializer(), Evening())
        setContent { FamilyBingo(store, front.value, musicOn.value) }
    }

    override fun onResume() {
        super.onResume()
        musicOn.value = (getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.isMusicActive == true
        front.value = true
    }

    override fun onPause() {
        front.value = false
        super.onPause()
    }
}

/** What all screens share: everything that is saved, and the way back. */
@Stable
class App(private val store: JsonStore<Evening>, private val stack: SnapshotStateList<String>) {
    var evening by mutableStateOf(store.load())
        private set
    var unsaved by mutableStateOf(false)
        private set
    var forward by mutableStateOf(true)
        private set

    val settings: Settings get() = evening.settings
    val page: String get() = stack.lastOrNull() ?: HOME

    fun save(next: Evening) {
        if (next === evening) return
        evening = next
        unsaved = try {
            store.save(next)
            false
        } catch (_: IOException) {
            true
        }
    }

    fun change(settings: Settings) = save(evening.copy(settings = settings))

    fun keep(round: Round) = save(
        if (round.passing) evening.copy(passed = round) else evening.copy(rounds = evening.rounds + (round.kind to round)),
    )

    fun go(page: String) {
        forward = true
        stack.remove(page)
        stack += page
    }

    /** Goes to a page without leaving this one behind it. */
    fun swap(page: String) {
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

    /** A game that was left in the middle. */
    fun waiting(kind: Kind): Round? = evening.rounds[kind]?.takeIf { !it.finished && it.called > 0 }

    /** Deals a new game against the phone. The very first one of each kind is the same for everybody, because it teaches. */
    fun deal(kind: Kind, you: String, others: List<String>, prizes: List<Prize> = settings.prizes(kind), daily: Long? = null) {
        val lesson = kind !in evening.taught && daily == null
        val seed = when {
            daily != null -> Daily.seed(daily)
            lesson -> if (kind == Kind.NINETY) 49_945L else 43_991L
            else -> freshSeed()
        }
        val fixed = lesson || daily != null
        val round = Round.deal(
            kind, seed, listOf(settings.names.firstOrNull().orEmpty().ifBlank { you }),
            others.take(if (fixed) 3 else settings.rivals).map { it to if (fixed) Pace.STEADY else settings.pace },
            if (fixed) Prize.usual(kind) else prizes, if (fixed) 1 else settings.each, daily,
        )
        save(evening.copy(rounds = evening.rounds + (kind to round), taught = evening.taught + kind))
    }

    fun pass(kind: Kind, names: List<String>) = keep(Round.deal(kind, freshSeed(), names, prizes = settings.prizes(kind)))

    companion object {
        const val HOME = "home"

        fun freshSeed(): Long = mix(System.currentTimeMillis(), SystemClock.elapsedRealtimeNanos())
        fun today(): Long = LocalDate.now().toEpochDay()
    }
}

/** Only on pages where nobody is playing. */
private val WITH_BANNER = setOf(App.HOME, "past", "patterns", "rules")

@Composable
private fun FamilyBingo(store: JsonStore<Evening>, front: Boolean, musicOn: Boolean) {
    val view = LocalView.current
    val stack = rememberSaveable(saver = listSaver<SnapshotStateList<String>, String>({ it.toList() }, { it.toMutableStateList() })) { mutableStateListOf() }
    val app = remember { App(store, stack) }
    val feel = remember { Feel(view) }
    val voice = remember { Voice(view.context) }
    feel.sound = app.settings.sound
    feel.touch = app.settings.touch
    feel.hush = musicOn && !app.settings.overMusic
    DisposableEffect(Unit) {
        onDispose {
            feel.close()
            voice.close()
        }
    }
    TableTheme(app.settings.linen) {
        CompositionLocalProvider(LocalFeel provides feel, LocalVoice provides voice) {
            Box(Modifier.fillMaxSize().tablecloth(table)) {
                AppStage(
                    bannerUnit = if (app.page.substringBefore(":") in WITH_BANNER) BuildConfig.BANNER_UNIT else "",
                    ageHeader = {
                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
                            Cup(0, Modifier.size(84.dp), steaming = true)
                            Stitched(stringResource(R.string.app_name))
                            Band(cell = 2.5f.dp)
                        }
                    },
                ) { Pages(app, front) }
            }
        }
    }
}

@Composable
private fun Pages(app: App, front: Boolean) {
    BackHandler(app.page != App.HOME) { app.back() }
    AnimatedContent(
        app.page, Modifier.fillMaxSize(),
        transitionSpec = {
            // Paper is laid on the table, and lifted off again
            if (app.forward) (slideInVertically(tween(320)) { it / 6 } + fadeIn(tween(220)) + scaleIn(tween(320), .97f)) togetherWith fadeOut(tween(160))
            else fadeIn(tween(260)) togetherWith (slideOutVertically(tween(260)) { it / 6 } + fadeOut(tween(180)))
        },
        label = "page",
    ) { page ->
        val kind = if (page.endsWith(Kind.SEVENTY_FIVE.name)) Kind.SEVENTY_FIVE else Kind.NINETY
        when (page.substringBefore(":")) {
            "play" -> PlayPage(app, kind, front)
            "setup" -> SetupPage(app, kind)
            "pass" -> PassPage(app)
            "caller" -> CallerPage(app, front)
            "check" -> CheckPage(app)
            "hand" -> HandPage(app)
            "print" -> PrintPage(app)
            "past" -> PastPage(app)
            "patterns" -> PatternsPage(app)
            "rules" -> RulesPage(app)
            "settings" -> SettingsPage(app)
            else -> HomePage(app)
        }
    }
}

@Composable
fun nameOf(prize: Prize): String = stringArrayResource(R.array.prizes)[prize.ordinal]

@Composable
fun nameOf(kind: Kind): String = stringResource(if (kind == Kind.NINETY) R.string.tambola else R.string.bingo)

@Composable
fun stamping(app: App) = Stamping(inkColor(app.settings.ink), app.settings.mark)
