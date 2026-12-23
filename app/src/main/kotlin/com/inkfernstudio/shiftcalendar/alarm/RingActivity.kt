package com.inkfernstudio.shiftcalendar.alarm

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.inkfernstudio.shiftcalendar.R
import com.inkfernstudio.shiftcalendar.domain.PlannedAlarm
import com.inkfernstudio.shiftcalendar.domain.ThemeChoice
import com.inkfernstudio.shiftcalendar.ui.Badge
import com.inkfernstudio.shiftcalendar.ui.Glyph
import com.inkfernstudio.shiftcalendar.ui.Icon
import com.inkfernstudio.shiftcalendar.ui.ShiftTheme
import com.inkfernstudio.shiftcalendar.ui.Sky
import com.inkfernstudio.shiftcalendar.ui.SkyPicture
import com.inkfernstudio.shiftcalendar.ui.SoftButton
import com.inkfernstudio.shiftcalendar.ui.Type
import com.inkfernstudio.shiftcalendar.ui.clock
import com.inkfernstudio.shiftcalendar.ui.ctx
import com.inkfernstudio.shiftcalendar.ui.dayLong
import com.inkfernstudio.shiftcalendar.ui.hours
import com.inkfernstudio.shiftcalendar.ui.minuteOfDay
import com.inkfernstudio.shiftcalendar.ui.rememberNow
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Over the lock screen while an alarm rings. Must not touch the roster, because the phone may still be locked. */
class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            val alarm by RingService.ringing.collectAsState()
            var shown by remember { mutableStateOf(alarm) }
            if (alarm != null) shown = alarm
            LaunchedEffect(alarm) { if (alarm == null) { delay(150); finish() } }
            ShiftTheme(ThemeChoice.DARK) { shown?.let { Ringing(it, ::snooze, ::stop) } }
        }
    }

    private fun stop() = RingService.act(this, RingService.STOP)
    private fun snooze(minutes: Int) = RingService.act(this, RingService.SNOOZE, minutes)
}

@Composable
private fun Ringing(alarm: PlannedAlarm, onSnooze: (Int) -> Unit, onStop: () -> Unit) {
    // Back does nothing, so a sleepy thumb can't hide a ringing alarm.
    BackHandler { }
    val c = ctx()
    val now = rememberNow()
    val (top, low) = Sky.at(now.minuteOfDay())
    val usual = remember { AlarmBook.settings(c).snoozeMinutes }
    Box(Modifier.fillMaxSize()) {
        SkyPicture(Modifier.fillMaxSize(), now.minuteOfDay(), top, low, night = (top.luminance() + low.luminance()) / 2 <= 0.42f, body = false)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xA610163A), Color(0x7310163A)))))
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            Arrangement.SpaceBetween, Alignment.CenterHorizontally,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Spacer(Modifier.height(36.dp))
                Text(dayLong(c, now.toLocalDate()), style = Type.strong, color = Color.White)
                Text(clock(c, now.minuteOfDay()), style = Type.huge.copy(fontSize = Type.huge.fontSize * 1.9f, lineHeight = Type.huge.lineHeight * 1.9f), color = Color.White, textAlign = TextAlign.Center)
                Spacer(Modifier.height(22.dp))
                Badge(alarm.title.take(1), alarm.color, size = 64.dp)
                Spacer(Modifier.height(6.dp))
                Text(alarm.title, style = Type.title, color = Color.White, textAlign = TextAlign.Center)
                if (alarm.shiftStart > alarm.at) Text(c.getString(R.string.starts_at, clock(c, alarm.shiftStart)), style = Type.head, color = Color.White, textAlign = TextAlign.Center)
            }
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(top = 32.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
                Text(c.getString(R.string.snooze), style = Type.strong, color = Color.White)
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                    listOf(5, 10, 15).forEach { m ->
                        SoftButton(hours(c, m), Modifier.weight(1f).height(64.dp), color = if (m == usual) Color(0xFF0E1226) else Color.White, back = if (m == usual) Color(0xFFF6B04A) else Color(0x40FFFFFF)) { onSnooze(m) }
                    }
                }
                SlideToStop(onStop)
            }
        }
    }
}

@Composable
private fun SlideToStop(onStop: () -> Unit) {
    val c = ctx()
    val words = c.getString(R.string.stop_the_alarm)
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(38.dp)).background(Color(0x40FFFFFF))
            .semantics { contentDescription = words; role = Role.Button; onClick { onStop(); true } },
        Alignment.CenterStart,
    ) {
        val knob = 64.dp
        val far = with(LocalDensity.current) { (maxWidth - knob - 12.dp).toPx() }
        var x by remember { mutableFloatStateOf(0f) }
        Text(c.getString(R.string.slide_to_stop), Modifier.fillMaxWidth().padding(start = 60.dp), style = Type.head, color = Color.White.copy(alpha = (1f - x / far * 1.4f).coerceIn(0f, 1f)), textAlign = TextAlign.Center)
        Box(
            Modifier.padding(6.dp).offset { IntOffset(x.roundToInt(), 0) }.size(knob).clip(CircleShape).background(Color.White).draggable(
                rememberDraggableState { x = (x + it).coerceIn(0f, far) }, Orientation.Horizontal,
                onDragStopped = { if (x > far * 0.72f) onStop() else x = 0f },
            ),
            Alignment.Center,
        ) { Glyph(Icon.Next, 30.dp, Color(0xFF17203A)) }
    }
}
