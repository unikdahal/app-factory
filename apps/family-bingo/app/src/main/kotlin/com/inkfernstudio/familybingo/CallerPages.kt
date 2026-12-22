package com.inkfernstudio.familybingo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inkfernstudio.familybingo.logic.Calling
import com.inkfernstudio.familybingo.logic.Check
import com.inkfernstudio.familybingo.logic.Kind
import com.inkfernstudio.familybingo.logic.Prize
import com.inkfernstudio.familybingo.logic.TicketId
import kotlinx.coroutines.delay

@Composable
fun CallerPage(app: App, front: Boolean) {
    val calling = app.evening.calling
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (calling == null || choosing) CallerSetup(app, calling != null, { if (calling != null) choosing = false else app.back() }) { choosing = false }
    else CallerTable(app, calling, front) { choosing = true }
}

@Composable
private fun CallerSetup(app: App, open: Boolean, onBack: () -> Unit, onStart: () -> Unit) {
    val settings = app.settings
    val voice = LocalVoice.current
    val speak = rememberSpeaker(app)
    var kind by rememberSaveable { mutableStateOf(app.evening.calling?.kind ?: Kind.NINETY) }
    LaunchedEffect(settings.voice) { if (settings.voice) voice.wake() }
    ScrollPage(stringResource(R.string.call_title), onBack, 920.dp) {
        Text(stringResource(R.string.call_how), color = table.thread, style = Type.body)
        TwoSides(
            first = {
                Sheet(stringResource(R.string.which_tickets)) {
                    Choices {
                        Choice(kind == Kind.NINETY, { kind = Kind.NINETY }) { Text(stringResource(R.string.numbers_90), style = Type.strong) }
                        Choice(kind == Kind.SEVENTY_FIVE, { kind = Kind.SEVENTY_FIVE }) { Text(stringResource(R.string.numbers_75), style = Type.strong) }
                    }
                    PatchButton(stringResource(R.string.need_tickets), Modifier.fillMaxWidth(), bright = false, icon = Icon.PRINT) { app.go("print") }
                }
                Sheet(stringResource(R.string.setup_speed)) {
                    Choices {
                        for (option in listOf(0, 5, 8, 12, 20)) Choice(settings.callerSeconds == option, { app.change(settings.copy(callerSeconds = option)) }) {
                            Text(if (option == 0) stringResource(R.string.by_hand) else stringResource(R.string.seconds, option), style = Type.strong)
                        }
                    }
                }
            },
            second = { VoiceSheet(app) { speak(kind, if (kind == Kind.NINETY) 22 else 12) } },
        )
        PatchButton(stringResource(R.string.start_calling), Modifier.fillMaxWidth(), icon = Icon.PLAY) {
            app.save(app.evening.copy(calling = Calling(kind, App.freshSeed())))
            onStart()
        }
        if (open) Text(stringResource(R.string.replaces_calls), color = table.thread, style = Type.small)
    }
}

/** The phone's own voice: on or off, its language, and the short verses. */
@Composable
fun VoiceSheet(app: App, onTry: () -> Unit) {
    val settings = app.settings
    val voice = LocalVoice.current
    Sheet(stringResource(R.string.voice_title)) {
        Switch(stringResource(R.string.voice_say), stringResource(R.string.voice_note), settings.voice) { app.change(settings.copy(voice = it)) }
        if (settings.voice) {
            when (voice.state) {
                Voice.State.NONE -> Note(stringResource(R.string.voice_none))
                Voice.State.READY -> {
                    Text(stringResource(R.string.voice_language), color = table.print, style = Type.strong)
                    Choices {
                        Choice(settings.language.isEmpty(), { app.change(settings.copy(language = "")) }) { Text(stringResource(R.string.voice_phone), style = Type.strong) }
                        for (locale in voice.languages) {
                            val tag = locale.toLanguageTag()
                            Choice(settings.language == tag, { app.change(settings.copy(language = tag)) }) { Text(locale.getDisplayLanguage(locale).replaceFirstChar { it.uppercase() }, style = Type.strong) }
                        }
                    }
                }
                else -> Note(stringResource(R.string.voice_waking))
            }
        }
        Switch(stringResource(R.string.verses_title), stringResource(R.string.verses_note), settings.verses) { app.change(settings.copy(verses = it)) }
        if (settings.voice) PatchButton(stringResource(R.string.voice_try), bright = false, icon = Icon.VOICE, onTap = onTry)
    }
}

@Composable
private fun CallerTable(app: App, calling: Calling, front: Boolean, onNew: () -> Unit) {
    KeepAwake()
    val look = table
    val feel = LocalFeel.current
    val voice = LocalVoice.current
    val speak = rememberSpeaker(app)
    val now by rememberUpdatedState(calling)
    val seconds = app.settings.callerSeconds
    var going by rememberSaveable(calling.seed) { mutableStateOf(false) }
    val clock = remember(calling.seed) { mutableFloatStateOf(0f) }
    DisposableEffect(Unit) { onDispose { voice.hush() } }

    fun draw() {
        val next = now.draw()
        if (next === now) return
        clock.floatValue = 0f
        app.save(app.evening.copy(calling = next))
        feel.play(Sound.BUTTON)
        next.current?.let { speak(next.kind, it) }
    }

    val running = going && front && seconds > 0 && !calling.empty
    LaunchedEffect(running, calling.called) {
        if (!running) return@LaunchedEffect
        while (clock.floatValue < 1f) {
            delay(50)
            clock.floatValue += 50f / (seconds * 1000)
        }
        draw()
    }

    val top: @Composable () -> Unit = {
        TopRow(stringResource(R.string.call_short), { app.back() }) {
            RoundPatch(if (app.settings.voice) Icon.VOICE else Icon.MUTE, stringResource(if (app.settings.voice) R.string.voice_off else R.string.voice_on)) {
                voice.hush()
                app.change(app.settings.copy(voice = !app.settings.voice))
            }
            RoundPatch(Icon.PLUS, stringResource(R.string.new_calls), onTap = onNew)
        }
    }
    val number: @Composable (Dp) -> Unit = { size -> BigNumber(calling, size, app.settings.verses, if (seconds > 0) ({ clock.floatValue }) else null) }
    val controls: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            RoundPatch(Icon.UNDO, stringResource(R.string.step_back), size = 56.dp) {
                going = false
                app.save(app.evening.copy(calling = calling.back()))
            }
            if (seconds > 0) RoundPatch(if (going) Icon.PAUSE else Icon.PLAY, stringResource(if (going) R.string.pause else R.string.call_by_itself), size = 56.dp) { going = !going }
            PatchButton(stringResource(if (calling.empty) R.string.bag_empty else R.string.next_number), Modifier.weight(1f), enabled = !calling.empty) { draw() }
            RoundPatch(Icon.VOICE, stringResource(R.string.say_again), size = 56.dp) { calling.current?.let { speak(calling.kind, it) } }
        }
    }
    val below: @Composable () -> Unit = {
        CalledBoard(calling.kind, calling.calls(), stamping(app))
        PatchButton(stringResource(R.string.check_title), Modifier.fillMaxWidth(), bright = false, icon = Icon.SEARCH) {
            going = false
            app.go("check")
        }
        if (calling.wins.isNotEmpty()) Sheet(stringResource(R.string.winners)) {
            for (win in calling.wins) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Marigold(Modifier.size(24.dp))
                Column {
                    Text(nameOf(win.prize), color = look.print, style = Type.strong)
                    Text(if (win.name.isEmpty()) stringResource(R.string.on_call, win.call) else stringResource(R.string.won_on, win.name, win.call), color = look.printSoft, style = Type.small)
                }
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), Alignment.TopCenter) {
        if (maxWidth > maxHeight && maxWidth >= 560.dp) {
            val tall = maxHeight
            Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(18.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.SpaceBetween, Alignment.CenterHorizontally) {
                    top()
                    number((tall - 226.dp).coerceIn(110.dp, 420.dp))
                    controls()
                }
                Column(Modifier.weight(1f).fillMaxHeight().meltingEdges(0.dp, 16.dp).verticalScroll(rememberScrollState()).padding(vertical = 6.dp), Arrangement.spacedBy(12.dp)) { below() }
            }
        } else {
            val size = minOf(maxWidth * .62f, maxHeight * .34f)
            Column(Modifier.widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 14.dp)) {
                Box(Modifier.padding(top = 4.dp)) { top() }
                Column(Modifier.weight(1f).meltingEdges(10.dp, 20.dp).verticalScroll(rememberScrollState()).padding(top = 10.dp, bottom = 20.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
                    number(size)
                    below()
                }
                Box(Modifier.padding(vertical = 10.dp)) { controls() }
            }
        }
    }
}

@Composable
private fun BigNumber(calling: Calling, size: Dp, verses: Boolean, timer: (() -> Float)?) {
    val look = table
    val current = calling.current
    val calls = calling.calls()
    val out = remember { Animatable(1f) }
    LaunchedEffect(calling.called) {
        if (calling.called > 0) {
            out.snapTo(0f)
            out.animateTo(1f, spring(dampingRatio = .58f, stiffness = 200f))
        }
    }
    val drop = with(LocalDensity.current) { 160.dp.toPx() }
    val words = if (current == null) stringResource(R.string.no_number) else stringResource(R.string.called_number, listOfNotNull(Voice.letter(calling.kind, current), current).joinToString(" "))
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        Box(Modifier.size(size).clearAndSetSemantics { contentDescription = words; liveRegion = LiveRegionMode.Polite }, Alignment.Center) {
            if (current == null) Pouch(Modifier.fillMaxSize(.86f)) else NumberButton(
                calling.kind, current, size,
                Modifier.graphicsLayer {
                    translationY = (1f - out.value) * drop
                    rotationZ = (1f - out.value) * -200f
                    scaleX = .3f + .7f * out.value
                    scaleY = .3f + .7f * out.value
                },
                Voice.letter(calling.kind, current), timer,
            )
        }
        if (current != null && verses) Text(stringArrayResource(R.array.verses)[current - 1], color = look.gold, style = Type.head, textAlign = TextAlign.Center)
        Row(Modifier.heightIn(min = 44.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            for (number in calls.dropLast(1).takeLast(4).asReversed()) NumberButton(calling.kind, number, 42.dp, Modifier.semantics { contentDescription = number.toString() })
            Text(stringResource(R.string.count, calling.called, calling.kind.numbers), color = look.thread, style = Type.strong)
        }
    }
}

// Somebody shouts

@Composable
fun CheckPage(app: App) {
    val calling = app.evening.calling
    if (calling == null) {
        LaunchedEffect(Unit) { app.back() }
        return
    }
    val look = table
    val feel = LocalFeel.current
    var prize by rememberSaveable { mutableStateOf(Prize.usual(calling.kind).first()) }
    var byCode by rememberSaveable { mutableStateOf(true) }
    var code by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable { mutableStateOf(listOf<Int>()) }
    var name by rememberSaveable { mutableStateOf("") }
    val id = TicketId.read(code)
    val ticket = remember(id, calling.kind) { id?.ticket(calling.kind) }
    val check = if (byCode) ticket?.let { calling.check(it, prize) } else if (picked.isEmpty()) null else calling.checkNumbers(picked.toSet())
    LaunchedEffect(check?.good, id) { if (check != null && byCode) feel.play(if (check.good) Sound.PRIZE else Sound.NOT_YET) }

    ScrollPage(stringResource(R.string.check_title), { app.back() }) {
        Sheet(stringResource(R.string.check_what)) {
            Choices {
                for (one in Prize.of(calling.kind)) if (one in Prize.usual(calling.kind) || calling.kind == Kind.NINETY || one in app.settings.prizes75) {
                    Choice(prize == one, { prize = one }) { Text(nameOf(one), style = Type.strong) }
                }
            }
        }
        Sheet(stringResource(R.string.check_ticket)) {
            Choices {
                Choice(byCode, { byCode = true }) { Text(stringResource(R.string.check_code), style = Type.strong) }
                Choice(!byCode, { byCode = false }) { Text(stringResource(R.string.check_numbers), style = Type.strong) }
            }
            if (byCode) {
                WriteLine(code, stringResource(R.string.check_code_hint), max = 9, style = Type.head, capitals = KeyboardCapitalization.Characters) { code = it.uppercase() }
                if (id == null && code.count { it.isLetterOrDigit() } >= 6) Note(stringResource(R.string.check_no_such))
            } else {
                Note(stringResource(R.string.check_numbers_hint))
                NumberPad(calling, picked) { number -> picked = if (number in picked) picked - number else picked + number }
                if (picked.isNotEmpty()) PatchButton(stringResource(R.string.clear), bright = false) { picked = emptyList() }
            }
        }
        if (check != null) Verdict(check, calling)
        if (byCode && ticket != null) {
            val ways = prize.ways(ticket)
            val out = calling.calls().toSet()
            val won = if (check?.good == true) ways.firstOrNull { out.containsAll(it) }.orEmpty() else emptySet()
            TicketPaper(ticket, out.intersect(ticket.numbers.toSet()), stamping(app), code = id?.code, bold = won, ring = check?.missing.orEmpty().toSet(), tall = 54.dp)
        }
        if (check?.good == true && calling.wins.none { it.prize == prize && it.name == name.trim() }) Sheet(stringResource(R.string.write_winner)) {
            WriteLine(name, stringResource(R.string.write_name)) { name = it }
            PatchButton(stringResource(R.string.write_down), Modifier.fillMaxWidth()) {
                app.save(app.evening.copy(calling = calling.note(prize, name)))
                app.back()
            }
        }
        if (check == null) Text(stringResource(R.string.check_wait), color = look.thread, style = Type.body)
    }
}

@Composable
private fun Verdict(check: Check, calling: Calling) {
    val look = table
    val green = lerp(androidx.compose.ui.graphics.Color(0xFF2F7A52), look.clothDeep, if (look.night) .25f else 0f)
    val red = lerp(androidx.compose.ui.graphics.Color(0xFFB23A26), look.clothDeep, if (look.night) .25f else 0f)
    Row(
        Modifier.fillMaxWidth().patch(look, if (check.good) green else red, look.thread.copy(alpha = .8f)).padding(18.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
    ) {
        Drawn(if (check.good) Icon.TICK else Icon.CROSS, 40.dp, look.thread)
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
            Text(stringResource(if (check.good) R.string.check_yes else R.string.check_no), color = look.thread, style = Type.head)
            val call = check.call
            Text(
                when {
                    check.good && call != null && call < calling.called -> stringResource(R.string.check_since, call, calling.called - call)
                    check.good -> stringResource(R.string.check_now)
                    else -> stringResource(R.string.check_missing, check.missing.joinToString(", "))
                },
                color = look.thread, style = Type.body,
            )
        }
    }
}

/** Every number, large enough for a thumb. A number that isn't out yet turns into a crossed one. */
@Composable
private fun NumberPad(calling: Calling, picked: List<Int>, onTap: (Int) -> Unit) {
    val look = table
    val out = calling.calls().toSet()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val across = (maxWidth / 50.dp).toInt().coerceIn(5, 10)
        Column {
            for (row in (1..calling.kind.numbers).chunked(across)) Row(Modifier.fillMaxWidth()) {
                for (number in row) {
                    val on = number in picked
                    Box(
                        Modifier.weight(1f).heightIn(min = 48.dp).padding(2.dp).press { onTap(number) }.semantics { selected = on }
                            .patch(look, if (!on) lerp(look.paper, look.paperShade, .6f) else if (number in out) look.print else androidx.compose.ui.graphics.Color(0xFFB23A26), look.printSoft.copy(alpha = if (on) 0f else .3f), lift = 0.dp)
                            .heightIn(min = 44.dp),
                        Alignment.Center,
                    ) {
                        Text(number.toString(), color = if (on) look.paper else look.print, style = fixed(Type.number, 17.dp))
                        if (on && number !in out) Drawn(Icon.CROSS, 34.dp, look.paper.copy(alpha = .55f))
                    }
                }
                repeat(across - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}
