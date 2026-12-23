package com.inkfernstudio.shiftcalendar.ui

import androidx.compose.ui.res.stringResource
import com.inkfernstudio.shiftcalendar.R
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.inkfernstudio.shiftcalendar.Ads
import com.inkfernstudio.shiftcalendar.Banner
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.AppData
import com.inkfernstudio.shiftcalendar.domain.Roster
import java.time.LocalDate
import kotlinx.coroutines.delay

sealed interface Route {
    data object Tabs : Route
    data class Patterns(val jobId: Long) : Route
    data class Types(val jobId: Long) : Route
    data class TypeEditor(val jobId: Long, val typeId: Long?) : Route
    data class PayRules(val jobId: Long) : Route
    data object Reports : Route
    data object AlarmCheck : Route
    data object AlarmLog : Route
    data object Sounds : Route
    data object Leave : Route
    data object Compare : Route
    data object Jobs : Route
    data class JobEditor(val jobId: Long?) : Route
    data class Share(val report: Boolean) : Route
    data object Backup : Route
    data object Settings : Route
    data object Widgets : Route
}

enum class Tab(val icon: Icon) { CALENDAR(Icon.Calendar), PAY(Icon.Pay), ALARMS(Icon.Alarm), MORE(Icon.More) }

data class Message(val text: String, val undo: Roster?, val at: Long = System.nanoTime())

/** Where the user is. Lives as long as the activity. */
class Nav {
    val stack = mutableStateListOf<Route>(Route.Tabs)
    var tab by mutableStateOf(Tab.CALENDAR)
    var message by mutableStateOf<Message?>(null)
    val calendar = CalendarState()

    fun go(route: Route) { if (stack.last() != route) stack.add(route) }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    fun home(tab: Tab) { while (stack.size > 1) stack.removeAt(stack.lastIndex); this.tab = tab }

    fun openDay(date: LocalDate) {
        home(Tab.CALENDAR)
        calendar.painting = false
        calendar.view = CalendarView.MONTH
        calendar.day = date
        calendar.jump = date
    }

    fun say(text: String, undo: Roster? = null) { message = Message(text, undo) }

    /** Changes the roster and offers to take it back. */
    fun edit(text: String, change: (Roster) -> Roster) {
        val before = Store.now.roster
        Store.edit(change)
        if (Store.now.roster != before) say(text, before)
    }
}

val LocalNav = staticCompositionLocalOf<Nav> { error("no Nav") }

@Composable
fun AppRoot(nav: Nav, data: AppData) {
    CompositionLocalProvider(LocalNav provides nav) {
        Box(Modifier.fillMaxSize().background(tones.back).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            if (!data.settings.setUp) Welcome(data) else Main(nav, data)
            Snack(nav, Modifier.align(Alignment.BottomCenter).bottomSafe())
        }
    }
}

@Composable
private fun Main(nav: Nav, data: AppData) {
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    BackHandler(nav.stack.size > 1 || nav.calendar.painting || nav.tab != Tab.CALENDAR || nav.calendar.view != CalendarView.MONTH) {
        when {
            nav.stack.size > 1 -> nav.back()
            nav.tab != Tab.CALENDAR -> nav.tab = Tab.CALENDAR
            nav.calendar.painting -> nav.calendar.painting = false
            else -> nav.calendar.view = CalendarView.MONTH
        }
    }
    val activity = LocalActivity.current
    var depth by hold { nav.stack.size }
    AnimatedContent(
        nav.stack.last(), label = "page",
        transitionSpec = {
            val deeper = nav.stack.size >= depth
            depth = nav.stack.size
            val side = if (deeper) 1 else -1
            (slideInHorizontally(tween(240)) { side * it / 6 } + fadeIn(tween(200))) togetherWith (slideOutHorizontally(tween(240)) { -side * it / 8 } + fadeOut(tween(140)))
        },
    ) { route ->
        when (route) {
            Route.Tabs -> {
                val bannerHere = nav.tab == Tab.PAY || (nav.tab == Tab.CALENDAR && !nav.calendar.painting)
                if (wide) Row(Modifier.fillMaxSize()) {
                    Rail(nav)
                    Column(Modifier.weight(1f).bottomSafe()) { Box(Modifier.weight(1f)) { TabPage(nav, data) }; if (bannerHere) Banner() }
                } else Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) { TabPage(nav, data) }
                    if (bannerHere) Banner()
                    AnimatedVisibility(!nav.calendar.painting || nav.tab != Tab.CALENDAR) { TabBar(nav) }
                }
            }
            is Route.Patterns -> PatternsPage(data, route.jobId)
            is Route.Types -> TypesPage(data, route.jobId)
            is Route.TypeEditor -> TypeEditorPage(data, route.jobId, route.typeId)
            is Route.PayRules -> PayRulesPage(data, route.jobId)
            Route.Reports -> ReportsPage(data)
            Route.AlarmCheck -> AlarmCheckPage(data)
            Route.AlarmLog -> AlarmLogPage(data)
            Route.Sounds -> SoundsPage(data)
            Route.Leave -> LeavePage(data)
            Route.Compare -> ComparePage(data)
            Route.Jobs -> JobsPage(data)
            is Route.JobEditor -> JobEditorPage(data, route.jobId)
            is Route.Share -> SharePage(data)
            Route.Backup -> BackupPage(data)
            Route.Settings -> SettingsPage(data)
            Route.Widgets -> WidgetsPage(data)
        }
    }
    LaunchedEffect(nav.stack.size) { activity?.let(Ads::backFromExport) }
}

@Composable
private fun TabPage(nav: Nav, data: AppData) {
    AnimatedContent(nav.tab, label = "tab", transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(90)) }) { tab ->
        when (tab) {
            Tab.CALENDAR -> CalendarPage(data)
            Tab.PAY -> PayPage(data)
            Tab.ALARMS -> AlarmsPage(data)
            Tab.MORE -> MorePage(data)
        }
    }
}

@Composable
private fun name(tab: Tab) = when (tab) {
    Tab.CALENDAR -> stringResource(R.string.calendar)
    Tab.PAY -> stringResource(R.string.pay)
    Tab.ALARMS -> stringResource(R.string.alarms)
    Tab.MORE -> stringResource(R.string.more_2)
}

@Composable
private fun TabBar(nav: Nav) = Row(
    Modifier.fillMaxWidth().background(tones.card).bottomSafe().padding(horizontal = 8.dp, vertical = 6.dp), Arrangement.SpaceAround, Alignment.CenterVertically,
) { Tab.entries.forEach { TabItem(nav, it, Modifier.weight(1f)) } }

@Composable
private fun Rail(nav: Nav) = Column(
    Modifier.fillMaxHeight().width(92.dp).background(tones.card).padding(6.dp), Arrangement.spacedBy(6.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
) { Tab.entries.forEach { TabItem(nav, it, Modifier.fillMaxWidth()) } }

@Composable
private fun TabItem(nav: Nav, tab: Tab, modifier: Modifier) {
    val on = nav.tab == tab
    val ink by animateColorAsState(if (on) tones.act else tones.soft, label = "tab")
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Tab) { nav.tab = tab }.semantics { selected = on }.heightIn(min = 52.dp).padding(vertical = 5.dp),
        Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        Glyph(tab.icon, 24.dp, ink)
        Text(name(tab), style = Type.tiny.capped(1.4f), color = ink, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Snack(nav: Nav, modifier: Modifier) {
    val message = nav.message
    LaunchedEffect(message) {
        if (message != null) {
            delay(if (message.undo != null) 10_000 else 4_000)
            if (nav.message == message) nav.message = null
        }
    }
    var last by hold { message }
    if (message != null) last = message
    AnimatedVisibility(message != null, modifier.padding(start = 14.dp, end = 14.dp, bottom = 78.dp), enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
        val m = last ?: return@AnimatedVisibility
        Row(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tones.ink).padding(start = 18.dp, end = 6.dp)
                .heightIn(min = 54.dp).semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(m.text, Modifier.weight(1f).padding(vertical = 10.dp), style = Type.strong, color = tones.back)
            if (m.undo != null) Text(
                stringResource(R.string.undo),
                Modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { Store.back(m.undo); nav.message = null }.padding(horizontal = 16.dp, vertical = 14.dp),
                style = Type.strong, color = if (tones.dark) androidx.compose.ui.graphics.Color(0xFF2B4BC9) else androidx.compose.ui.graphics.Color(0xFFF6B04A),
            )
        }
    }
}

/** Room for the system's bar or the keyboard, inside the coloured part, so no strip in another colour shows. */
@Composable
fun Modifier.bottomSafe(): Modifier = windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))

/** A light tick, unless the user switched it off. */
@Composable
fun tick(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return { if (Store.now.settings.haptics) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
}
