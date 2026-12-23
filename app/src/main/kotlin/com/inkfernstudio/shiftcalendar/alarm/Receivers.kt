package com.inkfernstudio.shiftcalendar.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.AlarmEvent
import com.inkfernstudio.shiftcalendar.domain.AlarmKind
import com.inkfernstudio.shiftcalendar.domain.AlarmResult
import com.inkfernstudio.shiftcalendar.domain.AppJson
import com.inkfernstudio.shiftcalendar.domain.PlannedAlarm
import com.inkfernstudio.shiftcalendar.widget.Widgets
import kotlin.concurrent.thread

/** Android calls this at the minute of an alarm, also when the app isn't running. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Planner.RING) return
        val alarm = intent.getStringExtra(Planner.ALARM)
            ?.let { runCatching { AppJson.decodeFromString(PlannedAlarm.serializer(), it) }.getOrNull() } ?: return
        AlarmBook.done(context, alarm.id)
        when (alarm.kind) {
            AlarmKind.WAKE, AlarmKind.SECOND -> RingService.start(context, alarm, intent.getIntExtra(Planner.ATTEMPT, 0))
            AlarmKind.LEAVE_HOME, AlarmKind.NOTE -> {
                Notices.reminder(context, alarm)
                AlarmBook.note(context, AlarmEvent(alarm.id, alarm.title, alarm.kind, alarm.at, System.currentTimeMillis(), AlarmResult.SHOWN))
            }
        }
        inBackground { Store.collectLog(context); Planner.plan(context) }
    }
}

/** Restart, update, new time or time zone: every alarm is planned again. */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val started = intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED || intent.action == Intent.ACTION_BOOT_COMPLETED
        inBackground {
            Planner.plan(context, afterStart = started)
            if (Store.unlocked(context)) {
                Store.collectLog(context)
                Widgets.update(context)
            }
        }
    }
}

private fun BroadcastReceiver.inBackground(work: () -> Unit) {
    val pending = goAsync()
    thread {
        try {
            work()
        } finally {
            pending.finish()
        }
    }
}
