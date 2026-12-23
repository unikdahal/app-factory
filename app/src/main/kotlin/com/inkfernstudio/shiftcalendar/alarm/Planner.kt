package com.inkfernstudio.shiftcalendar.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import com.inkfernstudio.shiftcalendar.MainActivity
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.AlarmEvent
import com.inkfernstudio.shiftcalendar.domain.AlarmKind
import com.inkfernstudio.shiftcalendar.domain.AlarmResult
import com.inkfernstudio.shiftcalendar.domain.AppJson
import com.inkfernstudio.shiftcalendar.domain.PlannedAlarm
import com.inkfernstudio.shiftcalendar.domain.planAlarms
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Hands the next alarms to Android. Safe to call at any time and as often as you like. */
object Planner {
    const val RING = "com.inkfernstudio.shiftcalendar.RING"
    const val ALARM = "alarm"
    const val ATTEMPT = "attempt"
    private const val TAG = "Planner"
    private const val LATE = 15 * 60_000L

    /** An alarm this young may still be on its way, so it isn't called missed yet. */
    private const val ON_ITS_WAY = 90_000L

    fun canBeExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    @Synchronized
    fun plan(context: Context, afterStart: Boolean = false) {
        val old = AlarmBook.planned(context)
        val now = System.currentTimeMillis()
        val waiting = old.filter { it.at in (now - ON_ITS_WAY)..now }
        if (afterStart) (old + AlarmBook.extra(context)).filter { it.at < now - if (rebooted(context)) 0 else ON_ITS_WAY }.forEach { missed(context, it, now) }
        val next = if (Store.open(context)) {
            val data = Store.now
            AlarmBook.saveSettings(context, data.settings)
            data.roster.planAlarms(Instant.ofEpochMilli(now), ZoneId.systemDefault())
        } else {
            old.filter { it.at > now }
        }
        val keep = next + waiting.filter { w -> !afterStart && next.none { it.id == w.id } }
        val ids = keep.map { it.id }.toSet()
        val manager = context.getSystemService(AlarmManager::class.java)
        old.filter { it.id !in ids }.forEach { gone -> intent(context, gone, 0, create = false)?.let { manager.cancel(it); it.cancel() } }
        AlarmBook.savePlanned(context, keep)
        next.forEach { set(context, it, 0) }
        AlarmBook.extra(context).filter { it.at > now }.forEach { set(context, it, attemptOf(it)) }
    }

    private fun rebooted(context: Context): Boolean = Store.unlocked(context).not() || android.os.SystemClock.elapsedRealtime() < 5 * 60_000

    fun attemptOf(alarm: PlannedAlarm): Int = alarm.id.substringAfterLast("|try", "0").toIntOrNull() ?: 0

    /** A snoozed, repeated or test alarm. */
    fun addExtra(context: Context, alarm: PlannedAlarm) {
        AlarmBook.saveExtra(context, AlarmBook.extra(context).filterNot { it.id == alarm.id } + alarm)
        set(context, alarm, attemptOf(alarm))
    }

    fun cancelExtra(context: Context, prefix: String) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val (gone, stay) = AlarmBook.extra(context).partition { it.id.startsWith(prefix) }
        gone.forEach { a -> intent(context, a, 0, create = false)?.let { manager.cancel(it); it.cancel() } }
        AlarmBook.saveExtra(context, stay)
    }

    private fun set(context: Context, alarm: PlannedAlarm, attempt: Int) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val fire = intent(context, alarm, attempt, create = true) ?: return
        try {
            when {
                !canBeExact(context) -> manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarm.at, fire)
                alarm.kind == AlarmKind.WAKE || alarm.kind == AlarmKind.SECOND ->
                    manager.setAlarmClock(AlarmManager.AlarmClockInfo(alarm.at, open(context, alarm.date)), fire)
                else -> manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarm.at, fire)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarms were switched off just now", e)
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarm.at, fire)
        }
    }

    private fun intent(context: Context, alarm: PlannedAlarm, attempt: Int, create: Boolean): PendingIntent? {
        val fire = Intent(context, AlarmReceiver::class.java).setAction(RING)
            .setData(Uri.fromParts("shift-alarm", alarm.id, null))
            .putExtra(ALARM, AppJson.encodeToString(PlannedAlarm.serializer(), alarm))
            .putExtra(ATTEMPT, attempt)
        val flag = if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(context, 0, fire, flag or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Opens the app on the day of an alarm. */
    fun open(context: Context, date: LocalDate): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).setData(Uri.fromParts("shift-day", date.toString(), null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** An alarm whose time passed while the phone was off. It still rings when that helps. */
    private fun missed(context: Context, alarm: PlannedAlarm, now: Long) {
        AlarmBook.done(context, alarm.id)
        val wakes = alarm.kind == AlarmKind.WAKE || alarm.kind == AlarmKind.SECOND
        if (wakes && now - alarm.at < LATE && alarm.shiftStart > now) {
            RingService.start(context, alarm, 0)
        } else {
            AlarmBook.note(context, AlarmEvent(alarm.id, alarm.title, alarm.kind, alarm.at, 0, AlarmResult.PHONE_OFF))
            Notices.missed(context, alarm, phoneOff = true)
        }
    }
}
