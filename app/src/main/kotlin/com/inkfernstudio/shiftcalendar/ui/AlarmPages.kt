package com.inkfernstudio.shiftcalendar.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.inkfernstudio.shiftcalendar.R
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.luminance
import com.inkfernstudio.shiftcalendar.alarm.Notices
import com.inkfernstudio.shiftcalendar.alarm.Planner
import com.inkfernstudio.shiftcalendar.alarm.RingService
import com.inkfernstudio.shiftcalendar.alarm.Tone
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.AlarmKind
import com.inkfernstudio.shiftcalendar.domain.AlarmResult
import com.inkfernstudio.shiftcalendar.domain.AppData
import com.inkfernstudio.shiftcalendar.domain.Kind
import com.inkfernstudio.shiftcalendar.domain.PlannedAlarm
import com.inkfernstudio.shiftcalendar.domain.add
import com.inkfernstudio.shiftcalendar.domain.days
import com.inkfernstudio.shiftcalendar.domain.planAlarms
import com.inkfernstudio.shiftcalendar.domain.planned
import com.inkfernstudio.shiftcalendar.domain.updateType
import java.time.Instant
import java.time.LocalDate


@Composable
fun AlarmsPage(data: AppData) {
    val c = ctx()
    val nav = LocalNav.current
    val roster = data.roster
    val now = rememberNow()
    val list = remember(roster, now.minute) { roster.planAlarms(now.toInstant(), phoneZone(), limit = 30, horizon = 14, withSkipped = true) }
    val next = list.firstOrNull { it.id !in roster.skipped }
    var pause by remember { mutableStateOf(false) }
    val types = roster.types.filter { ty -> !ty.archived && ty.kind != Kind.OFF && roster.myJobs.any { it.id == ty.jobId } }
    val problems = alarmProblems(c)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.alarms), Modifier.weight(1f).semantics { heading() }, style = Type.title)
            RoundButton(Icon.Bell, stringResource(R.string.alarm_sound)) { nav.go(Route.Sounds) }
            RoundButton(Icon.Clock, stringResource(R.string.alarm_log)) { nav.go(Route.AlarmLog) }
        }
        val at = next?.let { Instant.ofEpochMilli(it.at).atZone(phoneZone()) }
        val (top, low) = Sky.at(at?.minuteOfDay() ?: 1380)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))) {
            SkyPicture(Modifier.matchParentSize(), at?.minuteOfDay() ?: 1380, top, low, (top.luminance() + low.luminance()) / 2 <= 0.42f)
            Column(Modifier.fillMaxWidth().background(Color(0x7310163A)).padding(22.dp), Arrangement.spacedBy(4.dp)) {
                if (next == null || at == null) {
                    Text(stringResource(R.string.no_alarm_set), style = Type.title, color = Color.White)
                    Text(if (roster.alarmsPausedUntil != null) stringResource(R.string.paused_until, dayLong(c, roster.alarmsPausedUntil!!)) else stringResource(R.string.choose_below_which_shifts_should_wake), style = Type.body, color = Color.White)
                } else {
                    Text(stringResource(R.string.next_alarm, dayLong(c, at.toLocalDate())), style = Type.smallStrong, color = Color.White)
                    Text(clock(c, next.at), style = Type.huge, color = Color.White)
                    Text(if (next.kind == AlarmKind.NOTE) next.title else stringResource(R.string.starts_at_3, next.title, clock(c, next.shiftStart)), style = Type.strong, color = Color.White)
                }
            }
        }
        if (types.any { it.alarm.any } || list.isNotEmpty()) Card(onClick = { nav.go(Route.AlarmCheck) }) {
            val fine = problems.isEmpty() && data.settings.alarmsReady
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Glyph(if (fine) Icon.Shield else Icon.Info, 28.dp, if (fine) tones.good else tones.bad)
                Column(Modifier.weight(1f)) {
                    Text(if (fine) stringResource(R.string.alarms_are_ready) else if (problems.isNotEmpty()) pluralStringResource(R.plurals.things_can_stop_your_alarm, problems.size, problems.size) else stringResource(R.string.try_a_test_alarm), style = Type.strong)
                    Quiet(if (fine) stringResource(R.string.checked_and_the_test_alarm_rang) else stringResource(R.string.takes_one_minute))
                }
                Glyph(Icon.Next, 18.dp, tones.soft)
            }
        }
        Heading(stringResource(R.string.wake_me_for))
        Card {
            if (types.isEmpty()) Quiet(stringResource(R.string.add_a_shift_type_first))
            types.forEachIndexed { i, type ->
                if (i > 0) Line()
                val v = type.at(now.toLocalDate())
                var open by remember(type.id) { mutableStateOf(false) }
                val job = roster.job(type.jobId)?.name.takeIf { roster.myJobs.size > 1 }
                ListRow(
                    listOfNotNull(type.name, job).joinToString(", "), leading = { Badge(type.letter, type.color) },
                    sub = type.alarm.wake?.let { stringResource(R.string.before, clock(c, v.start - it), hours(c, it)) } ?: stringResource(R.string.no_alarm),
                    trailing = { Glyph(if (open) Icon.Up else Icon.Down, 20.dp, tones.soft) },
                ) { open = !open }
                AnimatedVisibility(open) {
                    Column(Modifier.padding(bottom = 10.dp)) {
                        AlarmRuleEditor(type.alarm, v.start) { rule ->
                            val fresh = !type.alarm.any && rule.any
                            Store.edit { it.updateType(type.copy(alarm = rule)) }
                            if (fresh && !data.settings.alarmsReady) nav.go(Route.AlarmCheck)
                        }
                    }
                }
            }
        }
        if (list.isNotEmpty()) {
            Heading(stringResource(R.string.next_14_days), trailing = { SoftButton(stringResource(R.string.pause), icon = Icon.BellOff) { pause = true } })
            Card {
                list.forEachIndexed { i, a ->
                    if (i > 0) Line()
                    val off = a.id in roster.skipped
                    val day = Instant.ofEpochMilli(a.at).atZone(phoneZone()).toLocalDate()
                    ListRow(
                        clock(c, a.at) + "  " + dayShort(c, day),
                        sub = if (off) stringResource(R.string.skipped_once) else when (a.kind) { AlarmKind.WAKE -> a.title; AlarmKind.SECOND -> stringResource(R.string.second_alarm, a.title); AlarmKind.LEAVE_HOME -> stringResource(R.string.time_to_leave_2, a.title); AlarmKind.NOTE -> stringResource(R.string.note, a.title) },
                        icon = if (off) Icon.BellOff else if (a.kind == AlarmKind.WAKE || a.kind == AlarmKind.SECOND) Icon.Alarm else Icon.Bell, tint = if (off) tones.soft else tones.act,
                        trailing = { SoftButton(if (off) stringResource(R.string.turn_on) else stringResource(R.string.skip)) { Store.edit { it.copy(skipped = if (off) it.skipped - a.id else it.skipped + a.id) } } },
                    )
                }
            }
        }
        if (roster.alarmsPausedUntil != null) SoftButton(stringResource(R.string.end_the_pause_now), Modifier.fillMaxWidth(), Icon.Bell) { Store.edit { it.copy(alarmsPausedUntil = null) } }
        Spacer(Modifier.height(20.dp))
    }
    if (pause) DateDialog(LocalDate.now().plusDays(7), { pause = false }) { d ->
        pause = false
        if (!d.isBefore(LocalDate.now())) nav.edit(c.getString(R.string.no_alarms_until, dayLong(c, d))) { it.copy(alarmsPausedUntil = d) }
    }
}

enum class Problem { NOTIFICATIONS, EXACT, FULL_SCREEN, VOLUME, BATTERY }

fun alarmProblems(c: Context): List<Problem> = listOfNotNull(
    Problem.NOTIFICATIONS.takeIf { !Notices.allowed(c) },
    Problem.EXACT.takeIf { !Planner.canBeExact(c) },
    Problem.FULL_SCREEN.takeIf { !Notices.mayFillScreen(c) },
    Problem.VOLUME.takeIf { c.getSystemService(android.media.AudioManager::class.java).getStreamVolume(android.media.AudioManager.STREAM_ALARM) <= c.getSystemService(android.media.AudioManager::class.java).let { if (Build.VERSION.SDK_INT >= 28) it.getStreamMinVolume(android.media.AudioManager.STREAM_ALARM) else 0 } },
)

private fun batteryFree(c: Context) = c.getSystemService(android.os.PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)

private fun Context.openSetting(vararg options: Intent) {
    for (i in options.toList() + Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))) {
        try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: android.content.ActivityNotFoundException) { } catch (_: SecurityException) { }
    }
}

@Composable
fun AlarmCheckPage(data: AppData) {
    val c = ctx()
    val nav = LocalNav.current
    val now = rememberNow()
    var look by remember { mutableIntStateOf(0) }
    val problems = remember(now, look) { alarmProblems(c) }
    val free = remember(now, look) { batteryFree(c) }
    val pkg = Uri.fromParts("package", c.packageName, null)
    val askNotes = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        look++
        if (!granted) c.openSetting(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.packageName))
    }
    var testAt by remember { mutableStateOf<Long?>(null) }
    val ringing by RingService.ringing.collectAsState()
    var rang by remember { mutableStateOf(false) }
    if (ringing?.id?.startsWith("test") == true) rang = true
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(rang, ringing) { if (rang && ringing == null) confirm = true }
    Page(stringResource(R.string.alarm_check)) {
        Text(stringResource(R.string.android_can_hold_back_alarms_these), Modifier.padding(4.dp))
        Card {
            @Composable
            fun check(ok: Boolean, title: String, sub: String, action: String, must: Boolean = true, fix: () -> Unit) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(if (ok) tones.good else if (must) tones.bad else tones.act), Alignment.Center) { Glyph(if (ok) Icon.Check else if (must) Icon.Close else Icon.Bell, 20.dp, tones.card) }
                    Column(Modifier.weight(1f)) { Text(title, style = Type.strong); if (!ok) Quiet(sub) }
                    if (!ok) SoftButton(action, onClick = fix)
                }
            }
            check(Problem.NOTIFICATIONS !in problems, stringResource(R.string.notifications_allowed), stringResource(R.string.without_them_an_alarm_cant_show), stringResource(R.string.allow)) {
                if (Build.VERSION.SDK_INT >= 33) askNotes.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                else c.openSetting(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.packageName))
            }
            check(Problem.EXACT !in problems, stringResource(R.string.exact_times_allowed), stringResource(R.string.otherwise_an_alarm_can_come_late), stringResource(R.string.allow)) {
                if (Build.VERSION.SDK_INT >= 31) c.openSetting(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg))
            }
            check(Problem.FULL_SCREEN !in problems, stringResource(R.string.full_screen_allowed), stringResource(R.string.without_it_the_alarm_still_rings), stringResource(R.string.allow)) {
                if (Build.VERSION.SDK_INT >= 34) c.openSetting(Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg))
            }
            check(Problem.VOLUME !in problems, stringResource(R.string.alarm_volume_is_up), stringResource(R.string.it_is_at_zero_now), stringResource(R.string.turn_up)) {
                c.getSystemService(android.media.AudioManager::class.java).let { it.setStreamVolume(android.media.AudioManager.STREAM_ALARM, it.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM) * 3 / 4, 0) }
                look++
            }
            check(free, stringResource(R.string.no_battery_limits), stringResource(R.string.choose_unrestricted_or_dont_optimise_for), stringResource(R.string.open), must = false) {
                c.openSetting(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
        makerSteps(c)?.let { (maker, steps) ->
            Card {
                Text(stringResource(R.string.on_phones, maker), style = Type.head)
                Quiet(stringResource(R.string.the_app_cant_read_these_settings))
                steps.forEachIndexed { i, s -> Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(10.dp)) { Text("${i + 1}", style = Type.strong, color = tones.act); Text(s, Modifier.weight(1f)) } }
                Spacer(Modifier.height(10.dp))
                SoftButton(stringResource(R.string.open_app_settings), Modifier.fillMaxWidth(), Icon.Gear) { c.openSetting() }
            }
        }
        Card {
            Text(stringResource(R.string.test_alarm), style = Type.head)
            val left = testAt?.let { ((it - System.currentTimeMillis()) / 1000).toInt() }
            Text(
                if (left != null && left > -30 && !rang) stringResource(R.string.lock_your_phone_now_and_put) else stringResource(R.string.rings_in_20_seconds_the_same),
                Modifier.padding(vertical = 8.dp),
            )
            BigButton(if (testAt == null) stringResource(R.string.start_the_test) else stringResource(R.string.test_again), Modifier.fillMaxWidth(), Icon.Play, enabled = Problem.NOTIFICATIONS !in problems) {
                val at = System.currentTimeMillis() + 20_000
                rang = false
                testAt = at
                Planner.cancelExtra(c, "test")
                Planner.addExtra(c, PlannedAlarm("test|$at", at, AlarmKind.WAKE, c.getString(R.string.test_alarm), at, 0, LocalDate.now()))
            }
        }
        Quiet(stringResource(R.string.if_you_forcestop_the_app_in), Modifier.padding(4.dp))
    }
    if (confirm) Ask(stringResource(R.string.did_it_ring), stringResource(R.string.was_it_loud_enough_to_wake), stringResource(R.string.yes_it_rang), stringResource(R.string.no), onClose = { confirm = false; rang = false; Store.settings { it.copy(alarmsReady = false) } }) {
        confirm = false
        rang = false
        testAt = null
        Store.settings { it.copy(alarmsReady = true, alarmCardDone = true) }
        nav.say(c.getString(R.string.alarms_are_ready))
        nav.home(Tab.ALARMS)
    }
}

/** Short steps for makers that add their own limits. Names of settings differ between versions, so they stay general. */
private fun makerSteps(c: Context): Pair<String, List<String>>? {
    val maker = Build.MANUFACTURER.lowercase()
    val name = Build.MANUFACTURER.replaceFirstChar { it.titlecase() }
    return when {
        maker in listOf("xiaomi", "redmi", "poco") -> name to listOf(c.getString(R.string.turn_on_autostart_for_this_app), c.getString(R.string.set_the_battery_saver_for_this), c.getString(R.string.allow_show_on_lock_screen_under))
        maker in listOf("vivo", "iqoo") -> name to listOf(c.getString(R.string.allow_autostart_for_this_app), c.getString(R.string.allow_high_background_power_use_for))
        maker in listOf("oppo", "realme", "oneplus") -> name to listOf(c.getString(R.string.allow_auto_launch_for_this_app), c.getString(R.string.allow_background_activity_under_battery_usage))
        maker == "samsung" -> name to listOf(c.getString(R.string.set_battery_use_for_this_app), c.getString(R.string.keep_this_app_out_of_sleeping))
        maker in listOf("huawei", "honor") -> name to listOf(c.getString(R.string.under_app_launch_manage_this_app))
        else -> null
    }
}

@Composable
fun AlarmLogPage(data: AppData) {
    val c = ctx()
    LaunchedEffect(Unit) { Store.collectLog(c) }
    Page(stringResource(R.string.alarm_log)) {
        if (data.log.isEmpty()) Empty(Icon.Clock, stringResource(R.string.no_alarms_yet), stringResource(R.string.every_alarm_is_written_down_here))
        else Card {
            data.log.reversed().forEachIndexed { i, e ->
                if (i > 0) Line()
                val late = (e.rang - e.planned) / 1000
                val day = Instant.ofEpochMilli(e.planned).atZone(phoneZone()).toLocalDate()
                val good = e.result != AlarmResult.MISSED && e.result != AlarmResult.PHONE_OFF
                ListRow(
                    "${clock(c, e.planned)}  ${dayShort(c, day)}", icon = if (good) Icon.Check else Icon.Info, tint = if (good) tones.good else tones.bad,
                    sub = e.title + "  ·  " + when (e.result) {
                        AlarmResult.RINGING -> stringResource(R.string.rang); AlarmResult.STOPPED -> stringResource(R.string.rang_stopped); AlarmResult.SNOOZED -> stringResource(R.string.rang_snoozed)
                        AlarmResult.MISSED -> stringResource(R.string.rang_nobody_stopped_it); AlarmResult.SHOWN -> stringResource(R.string.shown); AlarmResult.PHONE_OFF -> stringResource(R.string.phone_was_off)
                    },
                    trailing = { if (e.rang > 0) Quiet(if (late < 5) stringResource(R.string.on_time) else if (late < 120) stringResource(R.string.s_late, late) else stringResource(R.string.min_late, late / 60)) },
                )
            }
        }
    }
}

@Composable
fun SoundsPage(data: AppData) {
    val c = ctx()
    var tone by remember { mutableStateOf<Tone?>(null) }
    val s = data.settings
    DisposableEffect(Unit) { onDispose { tone?.stop() } }
    val names = listOf(stringResource(R.string.dawn), stringResource(R.string.harbour), stringResource(R.string.songbird), stringResource(R.string.marimba), stringResource(R.string.classic), stringResource(R.string.hard_to_ignore))
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.let { if (Build.VERSION.SDK_INT >= 33) it.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java) else @Suppress("DEPRECATION") it.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI) }
        if (uri != null) {
            val name = runCatching { android.media.RingtoneManager.getRingtone(c, uri)?.getTitle(c) }.getOrNull()
            Store.settings { it.copy(soundUri = uri.toString(), soundUriName = name) }
        }
    }
    Page(stringResource(R.string.alarm_sound)) {
        Card {
            names.forEachIndexed { i, name ->
                if (i > 0) Line()
                val on = s.soundUri == null && s.sound == i
                ListRow(name, icon = Icon.Play, trailing = { if (on) Glyph(Icon.Check, 22.dp, tones.act) }) {
                    tone?.stop()
                    tone = Tone(i).also { it.play(loop = false) }
                    Store.settings { it.copy(sound = i, soundUri = null, soundUriName = null) }
                }
            }
            Line()
            ListRow(stringResource(R.string.a_sound_from_this_phone), sub = s.soundUriName, icon = Icon.Bell, trailing = { if (s.soundUri != null) Glyph(Icon.Check, 22.dp, tones.act) }) {
                tone?.stop()
                try {
                    picker.launch(Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER).putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_ALARM).putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false))
                } catch (_: android.content.ActivityNotFoundException) { }
            }
        }
        Card {
            Toggle(stringResource(R.string.vibrate), s.vibrate) { v -> Store.settings { it.copy(vibrate = v) } }
            Quiet(stringResource(R.string.snooze_for), Modifier.padding(4.dp, 8.dp, 4.dp, 0.dp))
            Picks(listOf(5, 10, 15).map { it to hours(c, it) }, s.snoozeMinutes) { v -> Store.settings { it.copy(snoozeMinutes = v) } }
        }
        Quiet(stringResource(R.string.the_alarm_starts_softly_and_is), Modifier.padding(4.dp))
    }
}
