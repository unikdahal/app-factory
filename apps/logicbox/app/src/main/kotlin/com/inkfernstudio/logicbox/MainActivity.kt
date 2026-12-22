package com.inkfernstudio.logicbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import com.inkfernstudio.logicbox.logic.*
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
        val store = JsonStore(File(filesDir, "state.json"), Journal.serializer(), Journal())
        setContent {
            AppTheme(if (isSystemInDarkTheme()) Color(0xFFBEC9FF) else Color(0xFF344480)) {
                Desk(store)
            }
        }
    }
}
