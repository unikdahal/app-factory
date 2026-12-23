package com.inkfernstudio.shiftcalendar

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.inkfernstudio.shiftcalendar.alarm.Planner
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.ui.AppRoot
import com.inkfernstudio.shiftcalendar.ui.Nav
import com.inkfernstudio.shiftcalendar.ui.ShiftTheme
import java.time.LocalDate
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    private val nav = Nav()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Read before the first frame, so the calendar is there at once and nothing waits for an ad.
        Store.open(this)
        if (savedInstanceState == null) follow(intent)
        setContent {
            val data by Store.data.collectAsState()
            ShiftTheme(data.settings.theme) { AppRoot(nav, data) }
        }
        window.decorView.post { Ads.start(this) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        follow(intent)
    }

    /** A widget or notification opens its own day. */
    private fun follow(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme != "shift-day") return
        runCatching { LocalDate.parse(uri.schemeSpecificPart) }.getOrNull()?.let(nav::openDay)
    }

    override fun onStart() {
        super.onStart()
        val app = applicationContext
        // Also puts alarms back that Android dropped, for example after a force stop.
        thread { Store.collectLog(app); Planner.plan(app) }
    }
}
