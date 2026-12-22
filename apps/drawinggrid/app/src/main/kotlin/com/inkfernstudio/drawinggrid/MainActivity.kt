package com.inkfernstudio.drawinggrid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import com.inkfernstudio.drawinggrid.logic.*
import dev.factory.core.JsonStore
import dev.factory.ui.*
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Ads.start(
            this,
            AdConfig(
                BuildConfig.ADMOB_APP_ID,
                BuildConfig.BANNER_UNIT,
                BuildConfig.INTERSTITIAL_UNIT,
            ),
        )
        val store = JsonStore(File(filesDir, "state.json"), Book.serializer(), Book())
        setContent {
            AppTheme(if (isSystemInDarkTheme()) Color(0xFF94E4D2) else Color(0xFF155850)) {
                Studio(store)
            }
        }
    }
}
