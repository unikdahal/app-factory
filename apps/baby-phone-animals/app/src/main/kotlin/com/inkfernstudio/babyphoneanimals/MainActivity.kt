package com.inkfernstudio.babyphoneanimals

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.factory.core.AudienceProfile
import dev.factory.ui.AdConfig
import dev.factory.ui.Ads
import dev.factory.ui.AppStage

class MainActivity : ComponentActivity() {
    private lateinit var den: Den

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        volumeControlStream = AudioManager.STREAM_MUSIC
        // No full-screen ads in this app, so none is ever loaded: the third ID stays empty on purpose.
        Ads.start(this, AdConfig(BuildConfig.ADMOB_APP_ID, BuildConfig.BANNER_UNIT, "", AudienceProfile.CHILD_DIRECTED))
        den = Den.of(this)
        setContent {
            CompositionLocalProvider(LocalDen provides den, LocalEvening provides isSystemInDarkTheme()) {
                // The banner is on the grown-ups' page only. Everywhere else a child is tapping.
                AppStage(bannerUnit = if (den.room == Room.GROWN_UPS) BuildConfig.BANNER_UNIT else "") { Table() }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        den.arrive()
    }

    override fun onPause() {
        den.leave()
        super.onPause()
    }

    /** The system bars come back with a swipe and leave again, so small hands don't pull them down all the time. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
