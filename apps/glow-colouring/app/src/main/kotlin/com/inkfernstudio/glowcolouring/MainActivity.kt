package com.inkfernstudio.glowcolouring

import android.graphics.Color as Argb
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.inkfernstudio.glowcolouring.logic.Light
import dev.factory.core.AudienceProfile
import dev.factory.ui.AdConfig
import dev.factory.ui.Ads
import dev.factory.ui.AppStage
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val studio by viewModels<Studio>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Argb.TRANSPARENT), SystemBarStyle.dark(Argb.TRANSPARENT))
        // Without the bars a small hand can't leave the app or pull down the notifications by accident. A swipe from the
        // edge still shows them.
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        // No full-screen ads in this app, so there is no unit for them.
        Ads.start(this, AdConfig(BuildConfig.ADMOB_APP_ID, BuildConfig.BANNER_UNIT, "", AudienceProfile.CHILD_DIRECTED))
        if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
            studio.color(com.inkfernstudio.glowcolouring.logic.PageBook.find("owl")!!)
        }
        setContent { NightTheme { App(studio) } }
    }
}

/** For the few parts that come from the shared code, such as the question for grown-ups. */
@Composable
fun NightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = tint(Light.HONEY.rgb),
            onPrimary = tint(Night.EYE),
            background = tint(Night.DEEP),
            onBackground = tint(0xE6EBFF),
            surface = tint(0x161F52),
            onSurface = tint(0xE6EBFF),
            onSurfaceVariant = tint(0xC3CCF2),
            surfaceContainerHigh = tint(0x1A245E),
            outline = tint(0x7F8FDB),
            error = tint(Light.PETAL.rgb),
        ),
        content = content,
    )
}

@Composable
private fun App(studio: Studio) {
    val wishes = studio.shelf.wishes
    val calm = stillWanted(wishes.calm)
    val feel = remember(wishes, calm) { Feel(studio.chimes, wishes.buzz, calm) }
    // The banner shows on two quiet screens only, and never next to something a child taps.
    val quiet = studio.route is Route.Show || studio.route == Route.GrownUps
    Alive(feel) {
        Box(Modifier.fillMaxSize().background(tint(Night.DEEP))) {
            // Behind the banner's place lies the ground of the night, so an empty place still looks finished.
            if (quiet) NightGround(Modifier.align(Alignment.BottomCenter))
            AppStage(if (quiet) BuildConfig.BANNER_UNIT else "") {
                BackHandler(studio.route != Route.Home) { studio.back() }
                AnimatedContent(
                    studio.route,
                    transitionSpec = {
                        (fadeIn(tween(320)) + scaleIn(tween(320), .94f)) togetherWith fadeOut(tween(200))
                    },
                    label = "screen",
                ) { route ->
                    when (route) {
                        Route.Home -> HomeScreen(studio)
                        is Route.Book -> BookScreen(studio, route.world)
                        Route.Easel -> EaselScreen(studio)
                        is Route.Show -> ShowScreen(studio, route.fresh)
                        Route.Wall -> WallScreen(studio)
                        Route.GrownUps -> GrownUpsScreen(studio)
                    }
                }
            }
            Bedtime(studio)
        }
    }
}

/** Counts the time the app is on the screen, and brings the night when a grown-up asked for it. */
@Composable
private fun Bedtime(studio: Studio) {
    val minutes = studio.shelf.wishes.bedtime
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(minutes, owner) {
        if (minutes == 0) return@LaunchedEffect
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            now = System.currentTimeMillis()
            var last = SystemClock.elapsedRealtime()
            while (true) {
                if (!studio.shelf.rest.asleep(minutes, now)) {
                    val tick = SystemClock.elapsedRealtime()
                    studio.rest { tick(tick - last, System.currentTimeMillis()) }
                    last = tick
                }
                delay(5_000)
                now = System.currentTimeMillis()
            }
        }
    }
    val rest = studio.shelf.rest
    if (minutes > 0 && rest.asleep(minutes, now)) {
        GoodNight(onWake = { studio.rest { wake(System.currentTimeMillis()) } })
    } else if (minutes > 0 && rest.drowsy(minutes) > 0) {
        Box(Modifier.fillMaxSize().background(tint(0x02030C, .6f * rest.drowsy(minutes))))
    }
}
