package com.inkfernstudio.shiftcalendar.alarm

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.inkfernstudio.shiftcalendar.R
import com.inkfernstudio.shiftcalendar.domain.AlarmKind
import com.inkfernstudio.shiftcalendar.domain.PlannedAlarm
import com.inkfernstudio.shiftcalendar.ui.clock

object Notices {
    const val RINGING_ID = 1
    private const val RINGING = "ringing"
    private const val REMINDERS = "reminders"

    fun allowed(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        val granted = Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return granted && manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(RINGING)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun mayFillScreen(context: Context): Boolean =
        Build.VERSION.SDK_INT < 34 || context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    private fun channels(c: Context) {
        val manager = c.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(RINGING, c.getString(R.string.shift_alarms), NotificationManager.IMPORTANCE_HIGH).apply {
                // The service plays the sound itself, on the alarm channel.
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        manager.createNotificationChannel(NotificationChannel(REMINDERS, c.getString(R.string.reminders_and_missed_alarms), NotificationManager.IMPORTANCE_HIGH))
    }

    private fun base(c: Context, channel: String): Notification.Builder {
        channels(c)
        return Notification.Builder(c, channel).setSmallIcon(R.drawable.ic_note).setColor(0xFF343A86.toInt())
    }

    private fun post(c: Context, id: Int, note: Notification) {
        if (allowed(c)) c.getSystemService(NotificationManager::class.java).notify(id, note)
    }

    fun ringing(c: Context, alarm: PlannedAlarm): Notification {
        val screen = PendingIntent.getActivity(
            c, 0, Intent(c, RingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        fun act(action: String) = PendingIntent.getService(
            c, action.hashCode(), Intent(c, RingService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return base(c, RINGING)
            .setContentTitle(alarm.title)
            .setContentText(c.getString(R.string.starts_at, clock(c, alarm.shiftStart)))
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(screen)
            .setFullScreenIntent(screen, true)
            .addAction(Notification.Action.Builder(null, c.getString(R.string.snooze), act(RingService.SNOOZE)).build())
            .addAction(Notification.Action.Builder(null, c.getString(R.string.stop), act(RingService.STOP)).build())
            .build()
    }

    fun reminder(c: Context, alarm: PlannedAlarm) {
        val leave = alarm.kind == AlarmKind.LEAVE_HOME
        post(
            c, alarm.id.hashCode(),
            base(c, REMINDERS)
                .setContentTitle(if (leave) c.getString(R.string.time_to_leave) else c.getString(R.string.your_note_for_today))
                .setContentText(if (leave) c.getString(R.string.starts_at_2, alarm.title, clock(c, alarm.shiftStart)) else alarm.title)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(Planner.open(c, alarm.date))
                .build(),
        )
    }

    fun missed(c: Context, alarm: PlannedAlarm, phoneOff: Boolean) = post(
        c, alarm.id.hashCode(),
        base(c, REMINDERS)
            .setContentTitle(c.getString(R.string.missed_alarm, clock(c, alarm.at)))
            .setContentText(
                if (phoneOff) c.getString(R.string.the_phone_was_off_starts_at, alarm.title, clock(c, alarm.shiftStart))
                else c.getString(R.string.nobody_stopped_it_starts_at, alarm.title, clock(c, alarm.shiftStart)),
            )
            .setCategory(Notification.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(Planner.open(c, alarm.date))
            .build(),
    )
}
