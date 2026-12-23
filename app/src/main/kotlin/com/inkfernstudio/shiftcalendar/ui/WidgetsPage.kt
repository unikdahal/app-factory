package com.inkfernstudio.shiftcalendar.ui

import androidx.compose.ui.res.stringResource
import com.inkfernstudio.shiftcalendar.R
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.FrameLayout
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.AppData
import com.inkfernstudio.shiftcalendar.widget.MonthWidget
import com.inkfernstudio.shiftcalendar.widget.NextShiftWidget
import com.inkfernstudio.shiftcalendar.widget.ShiftWidget
import com.inkfernstudio.shiftcalendar.widget.WeekWidget

/** Shows each widget as it really looks, and puts it on the home screen. */
@Composable
fun WidgetsPage(data: AppData) {
    val c = ctx()
    val roster = data.roster
    Page(stringResource(R.string.home_screen_widgets)) {
        if (roster.myJobs.size > 1) Card {
            Text(stringResource(R.string.show), style = Type.head)
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Pick(stringResource(R.string.all_jobs), data.settings.widgetJob == null) { Store.settings { it.copy(widgetJob = null) } }
                roster.myJobs.forEach { j -> Pick(j.name, data.settings.widgetJob == j.id, dot = Palette.of(j.color, tones.dark)) { Store.settings { it.copy(widgetJob = j.id) } } }
            }
        }
        Sample(data, stringResource(R.string.widget_next), NextShiftWidget(), Modifier.size(170.dp, 150.dp))
        Sample(data, stringResource(R.string.widget_week), WeekWidget(), Modifier.fillMaxWidth().height(100.dp))
        Sample(data, stringResource(R.string.widget_month), MonthWidget(), Modifier.fillMaxWidth().height(330.dp))
        Quiet(stringResource(R.string.some_home_screens_dont_take_widgets))
    }
}

@Composable
private fun Sample(data: AppData, name: String, widget: ShiftWidget, size: Modifier) = Card {
    val c = ctx()
    Text(name, style = Type.head)
    Spacer(Modifier.height(10.dp))
    key(data.roster, data.settings, tones.dark) {
        AndroidView(factory = { context -> FrameLayout(context).also { box -> box.addView(widget.draw(context, Bundle.EMPTY).apply(context, box)) } }, modifier = size)
    }
    Spacer(Modifier.height(12.dp))
    SoftButton(stringResource(R.string.add_to_home_screen), Modifier.fillMaxWidth(), Icon.Plus) {
        val manager = AppWidgetManager.getInstance(c)
        if (manager.isRequestPinAppWidgetSupported) manager.requestPinAppWidget(ComponentName(c, widget::class.java), null, null)
    }
}
