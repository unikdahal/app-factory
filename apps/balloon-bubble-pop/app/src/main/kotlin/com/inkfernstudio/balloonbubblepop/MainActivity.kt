package com.inkfernstudio.balloonbubblepop

import android.os.Bundle
import android.provider.Settings as Phone
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.inkfernstudio.balloonbubblepop.logic.Journey
import dev.factory.core.AudienceProfile
import dev.factory.core.JsonStore
import dev.factory.ui.AdConfig
import dev.factory.ui.AppStage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = JsonStore(File(filesDir, "journey.json"), Journey.serializer(), Journey())
        // No full-screen ads in this app, so that unit is left out and never asked for.
        val ads = AdConfig(BuildConfig.ADMOB_APP_ID, BuildConfig.BANNER_UNIT, interstitialUnit = "", AudienceProfile.CHILD_DIRECTED)
        setContent { Game(store, ads, ::fullScreen, onClose = { finishAndRemoveTask() }) }
    }

    private fun fullScreen(on: Boolean) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (on) bars.hide(WindowInsetsCompat.Type.systemBars()) else bars.show(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun Game(store: JsonStore<Journey>, ads: AdConfig, fullScreen: (Boolean) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val dark = isSystemInDarkTheme()
    val app = remember { App(store, Feel(context, view), Paints(scope, context.cacheDir)).also { it.paints.prepare(it.shownOnBook) } }
    // Someone who has switched animations off on the phone gets the calm version as well.
    LaunchedEffect(Unit) {
        val still = Phone.Global.getFloat(context.contentResolver, Phone.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        if (still && app.journey.pops == 0) app.set(app.journey.settings.copy(calm = true))
    }
    val time = rememberClock()
    val clock = remember { { time.value } }
    LaunchedEffect(app.route) { fullScreen(app.route != Route.GROWN_UPS) }
    LaunchedEffect(dark) {
        var last = withFrameMillis { it }
        while (true) withFrameMillis {
            val playing = app.route == Route.PLAY || app.route == Route.BOOK
            if (app.passTime((it - last).coerceIn(0, 250), playing, dark)) app.go(Route.GOOD_NIGHT)
            last = it
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            withContext(Dispatchers.IO) { app.save() }
        }
    }
    DisposableEffect(Unit) {
        val owner = context as ComponentActivity
        val watch = LifecycleEventObserver { _, event ->
            // Nothing is lost when the app is closed at any moment.
            if (event == Lifecycle.Event.ON_PAUSE) {
                app.save()
                app.feel.hush()
            }
        }
        owner.lifecycle.addObserver(watch)
        onDispose {
            owner.lifecycle.removeObserver(watch)
            app.feel.close()
            app.paints.close()
        }
    }
    // One banner, on the grown-ups' page only.
    AppStage(if (app.route == Route.GROWN_UPS) ads.bannerUnit else "") {
        Box(Modifier.fillMaxSize()) {
            Backdrop(app, clock, Modifier.fillMaxSize(), moon = app.route != Route.GOOD_NIGHT)
            AnimatedContent(
                app.route,
                transitionSpec = { (fadeIn(tween(320)) + scaleIn(tween(380), 0.97f)) togetherWith fadeOut(tween(180)) },
                label = "page",
            ) { route ->
                when (route) {
                    Route.HOME -> HomePage(app, clock, dark, onClose)
                    Route.PLAY -> PlayPage(app, clock)
                    Route.BOOK -> BookPage(app, clock)
                    Route.GOOD_NIGHT -> GoodNightPage(app, clock)
                    Route.GROWN_UPS -> PaperTheme(dark) { GrownUpsPage(app, ads) }
                }
            }
            // The grown-ups' text stays free of the paper's tooth.
            if (app.route != Route.GROWN_UPS) Grain(app, Modifier.fillMaxSize())
        }
    }
}
