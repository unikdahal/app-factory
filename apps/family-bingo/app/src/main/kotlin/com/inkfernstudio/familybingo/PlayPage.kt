package com.inkfernstudio.familybingo

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inkfernstudio.familybingo.logic.Answer
import com.inkfernstudio.familybingo.logic.Kind
import com.inkfernstudio.familybingo.logic.Prize
import com.inkfernstudio.familybingo.logic.Round
import dev.factory.ui.Ads
import kotlinx.coroutines.delay

/** What the table has just said, such as "Nima called Top line". */
private data class Said(val text: String, val seat: Int?, val at: Int)

@Composable
fun KeepAwake() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

/** Says a number the way the settings ask for. */
@Composable
fun rememberSpeaker(app: App): (Kind, Int) -> Unit {
    val voice = LocalVoice.current
    val verses = stringArrayResource(R.array.verses)
    val single = stringResource(R.string.say_single)
    val double = stringResource(R.string.say_double)
    val lettered = stringResource(R.string.say_letter)
    val settings by rememberUpdatedState(app.settings)
    return remember(voice, verses) {
        { kind, number ->
            if (settings.voice) {
                val letter = Voice.letter(kind, number)
                val words = when {
                    !Voice.english(settings.language) -> number.toString()
                    letter != null -> lettered.format(letter, number)
                    number < 10 -> single.format(number)
                    else -> double.format(number, number / 10, number % 10)
                }
                voice.say(if (settings.verses && Voice.english(settings.language)) words + ". " + verses[number - 1] else words, settings.language)
            }
        }
    }
}

@Composable
fun PlayPage(app: App, kind: Kind, front: Boolean) {
    val round = app.evening.rounds[kind]
    if (round == null) {
        LaunchedEffect(Unit) { app.home() }
        return
    }
    if (round.finished) ResultPage(app, round) else Playing(app, round, front)
}

@Composable
private fun Playing(app: App, round: Round, front: Boolean) {
    KeepAwake()
    val feel = LocalFeel.current
    val voice = LocalVoice.current
    val speak = rememberSpeaker(app)
    val now by rememberUpdatedState(round)
    // A game that is opened again waits for its people.
    var paused by rememberSaveable(round.seed) { mutableStateOf(round.called > 0) }
    var said by remember(round.seed) { mutableStateOf<Said?>(null) }
    var petals by remember { mutableIntStateOf(0) }
    var board by rememberSaveable { mutableStateOf(false) }
    val clock = remember(round.seed) { mutableFloatStateOf(0f) }
    var spoke by remember(round.seed, round.called) { mutableStateOf(false) }

    val prizeNames = stringArrayResource(R.array.prizes)
    val calledWords = stringResource(R.string.somebody_called)
    val sharedWords = stringResource(R.string.somebody_shared)
    val notYetWords = stringResource(R.string.not_yet)
    val goneWords = stringResource(R.string.already_gone)

    // The first calls of the first game wait until the number is stamped. That is the whole lesson.
    val lesson = app.evening.games == 0 && round.called in 1..4 && round.seats[0].tickets.indices.any { round.current in round.missed(0, it) }

    fun announce(next: Round, before: Round) {
        val win = next.wins.lastOrNull { win -> win !in before.wins } ?: return
        val others = win.seats.filter { it != 0 && it !in before.winOf(win.prize)?.seats.orEmpty() }
        if (others.isEmpty()) return
        feel.play(Sound.OTHERS)
        val who = others.joinToString(" + ") { next.seats[it].name }
        said = Said((if (0 in win.seats) sharedWords else calledWords).format(who, prizeNames[win.prize.ordinal]), others.first(), next.called)
    }

    fun othersSpeak() {
        spoke = true
        val next = now.rivalsSpeak()
        if (next !== now) {
            announce(next, now)
            app.keep(next)
        }
    }

    fun draw() {
        val heard = if (spoke) now else now.rivalsSpeak().also { announce(it, now) }
        var next = heard.draw()
        if (app.settings.stampForMe) next = next.stampAll(0)
        clock.floatValue = 0f
        app.keep(next)
        next.current?.takeIf { !next.finished }?.let {
            feel.play(Sound.BUTTON)
            speak(next.kind, it)
        }
    }

    fun claim(prize: Prize) {
        when (now.answer(0, prize)) {
            Answer.YES -> {
                app.keep(now.claim(0, prize))
                feel.play(if (prize.last) Sound.HOUSE else Sound.PRIZE)
                petals++
                said = Said(calledWords.format(now.seats[0].name, prizeNames[prize.ordinal]), 0, now.called)
            }
            Answer.NOT_YET -> {
                feel.play(Sound.NOT_YET)
                said = Said(notYetWords.format(prizeNames[prize.ordinal], now.toGo(0, prize)), null, now.called)
            }
            Answer.GONE -> {
                feel.play(Sound.NOT_YET)
                said = Said(goneWords.format(prizeNames[prize.ordinal]), null, now.called)
            }
        }
    }

    val running = front && !paused && !board && !lesson
    LaunchedEffect(running, round.called) {
        if (!running) return@LaunchedEffect
        val whole = when {
            round.called == 0 -> 1_100
            app.settings.seconds == 0 -> 0
            else -> app.settings.seconds * 1000
        }
        if (whole == 0) {
            delay(2_500)
            othersSpeak()
            return@LaunchedEffect
        }
        while (clock.floatValue < 1f) {
            delay(50)
            clock.floatValue += 50f / whole
            if (!spoke && clock.floatValue > .55f && now.called > 0) othersSpeak()
        }
        draw()
    }
    // The house was called and there is nobody left to share it with.
    LaunchedEffect(round.houseCalled, round.called) {
        if (round.houseCalled) {
            delay(2_600)
            app.keep(now.rivalsSpeak().end())
        }
    }
    LaunchedEffect(said) {
        if (said != null) {
            delay(3_600)
            said = null
        }
    }
    DisposableEffect(Unit) { onDispose { voice.hush() } }

    val help = app.settings.help || app.evening.games == 0
    val late = round.current
    val rings = round.seats[0].tickets.indices.map { ticket ->
        if (!help) emptySet() else round.missed(0, ticket).let { if (lesson) it else it - setOfNotNull(late) }
    }
    val ready = round.ready(0)

    Box(Modifier.fillMaxSize()) {
        // While the board lies on top, nothing under it can be reached or read out
        BoxWithConstraints(Modifier.fillMaxSize().then(if (board) Modifier.clearAndSetSemantics { } else Modifier).safeDrawingPadding(), Alignment.TopCenter) {
            val wide = maxWidth > maxHeight && maxWidth >= 560.dp
            val space = maxHeight
            val pageWidth = maxWidth
            val top: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    RoundPatch(Icon.BACK, stringResource(R.string.back)) { app.back() }
                    if (wide) {
                        val words = stringResource(if (paused) R.string.paused_count else R.string.count, round.called, round.kind.numbers)
                        Text(
                            stringResource(R.string.count_short, round.called, round.kind.numbers), Modifier.weight(1f).semantics { contentDescription = words },
                            color = if (paused) table.gold else table.thread, style = fixed(Type.number, 15.dp), maxLines = 1, softWrap = false, textAlign = TextAlign.Center,
                        )
                    } else Column(Modifier.weight(1f).padding(start = 4.dp)) {
                        Text(nameOf(round.kind), color = table.thread, style = Type.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            stringResource(if (paused) R.string.paused_count else R.string.count, round.called, round.kind.numbers),
                            color = if (paused) table.gold else table.thread.copy(alpha = .8f), style = Type.small, maxLines = 2,
                        )
                    }
                    RoundPatch(if (app.settings.voice) Icon.VOICE else Icon.MUTE, stringResource(if (app.settings.voice) R.string.voice_off else R.string.voice_on)) {
                        voice.hush()
                        app.change(app.settings.copy(voice = !app.settings.voice))
                    }
                    RoundPatch(Icon.GRID, stringResource(R.string.show_numbers)) { board = true }
                    RoundPatch(if (paused) Icon.PLAY else Icon.PAUSE, stringResource(if (paused) R.string.carry_on_button else R.string.pause)) { paused = !paused }
                }
            }
            val calls: @Composable (Dp) -> Unit = { size ->
                CallRow(round, size, if (app.settings.seconds == 0) null else ({ clock.floatValue }), app.settings.verses, if (wide) 2 else 3) { draw() }
            }
            val seats: @Composable () -> Unit = { Seats(round, ready.isNotEmpty(), space < 700.dp) }
            val prizes: @Composable () -> Unit = { Box(Modifier.graphicsLayer { alpha = if (ready.isNotEmpty() && !wide) 0f else 1f }) { Prizes(round, ready) { claim(it) } } }
            val tickets: @Composable (Dp) -> Unit = { tall ->
                round.seats[0].tickets.forEachIndexed { i, _ ->
                    TicketPaper(
                        round.tickets(0)[i], round.marks[0][i], stamping(app), Modifier.widthIn(max = 620.dp), ring = rings[i], tall = tall,
                    ) { number ->
                        if (number in round.calls()) app.keep(now.stamp(0, i, number)) else {
                            feel.play(Sound.NOT_YET)
                        }
                    }
                }
            }
            val tip: @Composable () -> Unit = {
                val words = when {
                    lesson -> stringResource(R.string.tip_stamp, round.current ?: 0)
                    app.evening.games == 0 && ready.isNotEmpty() -> stringResource(R.string.tip_claim)
                    else -> null
                }
                if (words != null) Text(
                    words, Modifier.fillMaxWidth().padding(vertical = 2.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = table.gold, style = Type.title, textAlign = TextAlign.Center,
                )
            }
            val rows = round.seats[0].tickets.size * round.kind.rows
            if (wide) {
                Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(18.dp)) {
                    Column(Modifier.weight(.8f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                        top()
                        calls(minOf(124.dp, space * .28f))
                        seats()
                        prizes()
                    }
                    Column(Modifier.weight(1.2f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                        tip()
                        tickets(((space - (if (round.kind == Kind.NINETY) 60.dp else 92.dp)) / rows).coerceIn(46.dp, 96.dp))
                    }
                }
            } else {
                Column(Modifier.widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 10.dp).padding(top = 6.dp), Arrangement.spacedBy(10.dp)) {
                    top()
                    val several = round.seats[0].tickets.size > 1
                    calls(if (several) 92.dp else if (space < 700.dp) 112.dp else minOf(140.dp, pageWidth * .34f))
                    Column(Modifier.weight(1f).meltingEdges(0.dp, 10.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                        if (!several) seats()
                        tip()
                        val left = space - 56.dp - (if (several) 110.dp else if (space < 700.dp) 172.dp else 270.dp) - (if (round.kind == Kind.NINETY) 140.dp else 190.dp)
                        tickets((left / rows).coerceIn(48.dp, 70.dp))
                        prizes()
                        if (several) seats()
                        Gap(if (ready.isEmpty()) 12.dp else 76.dp)
                    }
                }
            }
            // The button a winning ticket is waiting for, under the thumb
            AnimatedVisibility(ready.isNotEmpty(), Modifier.align(Alignment.BottomCenter), slideInVertically(spring(.6f, 380f)) { it } + fadeIn(), slideOutVertically { it } + fadeOut()) {
                val beat = rememberInfiniteTransition(label = "beat").animateFloat(1f, 1.035f, infiniteRepeatable(tween(620), RepeatMode.Reverse), label = "beat")
                val prize = ready.lastOrNull()
                if (prize != null) PatchButton(
                    stringResource(R.string.call_prize, nameOf(prize)),
                    Modifier.padding(bottom = 10.dp).widthIn(min = 260.dp, max = 420.dp).graphicsLayer { scaleX = beat.value; scaleY = beat.value },
                ) { claim(prize) }
            }
            AnimatedVisibility(said != null, Modifier.align(Alignment.TopCenter), slideInVertically(spring(.7f, 420f)) { -it * 2 } + fadeIn(), slideOutVertically { -it * 2 } + fadeOut()) {
                said?.let { SaidRibbon(it, if (wide) 58.dp else 214.dp) }
            }
        }
        if (petals > 0) key(petals) { Petals(petals) }
        AnimatedVisibility(board, enter = fadeIn() + slideInVertically { it / 5 }, exit = fadeOut() + slideOutVertically { it / 5 }) {
            BoardOverlay(round.kind, round.calls(), stamping(app)) { board = false }
        }
    }
}

@Composable
private fun SaidRibbon(said: Said, from: Dp) {
    val look = table
    Row(
        Modifier.padding(top = from).widthIn(max = 460.dp).paper(look, lift = 6.dp).padding(horizontal = 18.dp, vertical = 10.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        if (said.seat != null) Cup(said.seat, Modifier.size(38.dp))
        Text(said.text, color = look.print, style = Type.title)
    }
}

/** Every number so far, laid over the table. */
@Composable
fun BoardOverlay(kind: Kind, called: List<Int>, stamping: Stamping, onClose: () -> Unit) {
    val look = table
    androidx.activity.compose.BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().tablecloth(look).safeDrawingPadding(), Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 12.dp).meltingEdges(0.dp, 18.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(14.dp)) {
            TopRow(stringResource(R.string.numbers_title), onClose, Modifier.padding(vertical = 4.dp))
            CalledBoard(kind, called, stamping, tall = if (kind == Kind.NINETY) 38.dp else 36.dp)
            Text(stringResource(R.string.in_order), color = look.thread, style = Type.title)
            Choices { called.asReversed().forEach { NumberButton(kind, it, 47.dp, Modifier.semantics { contentDescription = it.toString() }) } }
            Gap(20.dp)
        }
    }
}

/** The number that is out now, the ones before it on a thread, and the bag. */
@Composable
fun CallRow(round: Round, size: Dp, timer: (() -> Float)?, verses: Boolean, past: Int, onDraw: () -> Unit) {
    val look = table
    val calls = round.calls()
    val current = calls.lastOrNull()
    val words = if (current == null) stringResource(R.string.no_number) else stringResource(R.string.called_number, listOfNotNull(Voice.letter(round.kind, current), current).joinToString(" "))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        val out = remember { Animatable(1f) }
        LaunchedEffect(round.called) {
            if (round.called > 0) {
                out.snapTo(0f)
                out.animateTo(1f, spring(dampingRatio = .62f, stiffness = 260f))
            }
        }
        val travel = with(LocalDensity.current) { 210.dp.toPx() }
        Box(Modifier.size(size).clearAndSetSemantics { contentDescription = words; liveRegion = LiveRegionMode.Polite }, Alignment.Center) {
            if (current == null) EmptyPlace(Modifier.fillMaxSize()) else NumberButton(
                round.kind, current, size,
                Modifier.graphicsLayer {
                    // It rolls out of the bag on the right
                    translationX = (1f - out.value) * travel
                    rotationZ = (1f - out.value) * 300f
                    val grown = .4f + .6f * out.value
                    scaleX = grown
                    scaleY = grown
                },
                Voice.letter(round.kind, current), timer,
            )
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
            Box(contentAlignment = Alignment.CenterStart) {
                Canvas(Modifier.fillMaxWidth().heightIn(min = 42.dp)) {
                    drawLine(look.thread.copy(alpha = .75f), Offset(-12.dp.toPx(), this.size.height / 2), Offset(this.size.width, this.size.height / 2), 1.6f.dp.toPx(), StrokeCap.Round)
                }
                Row(Modifier.clearAndSetSemantics { }, Arrangement.spacedBy(4.dp)) {
                    calls.dropLast(1).takeLast(past).asReversed().forEachIndexed { i, number -> NumberButton(round.kind, number, (if (past < 3) 38 - i * 2 else 42 - i * 4).dp) }
                }
            }
            if (current != null && verses) Text(
                stringArrayResource(R.array.verses)[current - 1], color = look.thread.copy(alpha = .92f), style = Type.small, maxLines = 3, overflow = TextOverflow.Ellipsis,
            )
        }
        val next = stringResource(R.string.next_number)
        Column(Modifier.width(74.dp).press(next, onTap = onDraw), horizontalAlignment = Alignment.CenterHorizontally) {
            Pouch(Modifier.size(64.dp), 1f - round.called.toFloat() / round.kind.numbers)
            // "number" has to stay one word, whatever the text size
            Text(next, color = look.gold, style = if (LocalDensity.current.fontScale > 1.3f) fixed(Type.small, 17.dp) else Type.small, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun EmptyPlace(modifier: Modifier) {
    val look = table
    Canvas(modifier) {
        val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))
        drawCircle(look.thread.copy(alpha = .6f), size.minDimension * .44f, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = dash))
    }
}

@Composable
private fun Seats(round: Round, mineReady: Boolean, low: Boolean) {
    val look = table
    val open = round.prizes.filter { round.winOf(it) == null }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
        round.seats.forEachIndexed { i, seat ->
            val left = open.minOfOrNull { round.toGo(i, it) }
            val flowers = round.flowers(i)
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Cup(seat.cup, Modifier.size(if (low) 44.dp else 54.dp), steaming = left == 1)
                    if (flowers > 0) Row(Modifier.align(Alignment.BottomEnd).offset(6.dp, 2.dp)) {
                        repeat(minOf(flowers, 4)) { Marigold(Modifier.size(17.dp).offset((-5 * it).dp)) }
                    }
                }
                Text(seat.name, color = look.thread, style = Type.strong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (left == null) "" else if (i == 0 && mineReady) stringResource(R.string.call_it) else stringResource(R.string.to_go, left), color = if (left == 1 || (i == 0 && mineReady)) look.gold else look.thread.copy(alpha = .8f), style = Type.small, maxLines = 1)
            }
        }
    }
}

/** What there is to win. Tapping one calls it, or says how much is missing. */
@Composable
private fun Prizes(round: Round, ready: List<Prize>, onTap: (Prize) -> Unit) {
    val look = table
    // Up to five fit side by side. More of them, or large text, can be pushed along.
    val fits = round.prizes.size <= 5 && LocalDensity.current.fontScale < 1.3f
    Row(Modifier.fillMaxWidth().then(if (fits) Modifier.height(IntrinsicSize.Min) else Modifier.horizontalScroll(rememberScrollState())).padding(vertical = 4.dp), Arrangement.spacedBy(if (fits) 6.dp else 8.dp, Alignment.CenterHorizontally)) {
        for (prize in round.prizes) {
            val win = round.winOf(prize)
            val lit = prize in ready
            val color = when { lit -> look.gold; win != null -> lerp(look.patch, look.clothDeep, .6f); else -> look.patch }
            val ink = if (lit) look.print else look.thread
            Column(
                (if (fits) Modifier.weight(1f).fillMaxHeight() else Modifier.widthIn(min = 82.dp)).press(onTap = { onTap(prize) }).patch(look, color, if (lit) look.print.copy(alpha = .5f) else look.thread.copy(alpha = if (win == null) .55f else .25f), lift = if (win == null) 2.dp else 0.dp)
                    .padding(horizontal = if (fits) 8.dp else 12.dp, vertical = 10.dp),
                Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally,
            ) {
                Box(Modifier.widthIn(max = 56.dp).fillMaxWidth().height(26.dp), Alignment.Center) {
                    if (win == null) PrizeArt(prize, Modifier.fillMaxSize(), if (lit) look.print else look.gold, ink.copy(alpha = .26f))
                    else Row { win.seats.take(3).forEach { Cup(round.seats[it].cup, Modifier.size(27.dp)) } }
                }
                Text(nameOf(prize), color = ink.copy(alpha = if (win == null || lit) 1f else .75f), style = Type.small, textAlign = TextAlign.Center)
            }
        }
    }
}

// The end of a game

fun finishTask(activity: Activity?) {
    if (activity != null) Ads.onTaskFinished(activity)
}

@Composable
fun ResultPage(app: App, round: Round) {
    val look = table
    val feel = LocalFeel.current
    val activity = LocalActivity.current
    val you = stringResource(R.string.you)
    val others = stringArrayResource(R.array.players).toList()
    LaunchedEffect(round.seed) { app.save(app.evening.sew(round, App.today())) }
    val needle = remember(round.seed) { Animatable(0f) }
    LaunchedEffect(round.seed) {
        delay(350)
        needle.animateTo(1f, tween(1_700, easing = LinearEasing))
        feel.play(Sound.THREAD)
    }
    val best = round.seats.indices.maxOf { round.flowers(it) }
    val winners = round.seats.indices.filter { best > 0 && round.flowers(it) == best }
    val mine = round.passing || 0 in winners
    val title = stringResource(if (mine) R.string.result_won else R.string.result_lost)
    Box(Modifier.fillMaxSize()) {
        ScrollPage(nameOf(round.kind), { app.home() }) {
            Centered(Modifier.padding(top = 2.dp)) { Stitched(title, color = if (mine) look.gold else look.thread, cell = 6.2f.dp) }
            val names = winners.joinToString(" + ") { round.seats[it].name }
            Text(
                when {
                    winners.isEmpty() -> stringResource(R.string.result_nobody)
                    winners.size > 1 -> stringResource(R.string.result_shared, names)
                    winners[0] == 0 && !round.passing -> stringResource(R.string.result_you)
                    else -> stringResource(R.string.result_name, names)
                },
                Modifier.fillMaxWidth(), color = look.thread, style = Type.title, textAlign = TextAlign.Center,
            )
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.Bottom) {
                round.seats.forEachIndexed { i, seat ->
                    val won = i in winners
                    Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }, Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                        Cup(seat.cup, Modifier.size(if (won) 86.dp else 60.dp), steaming = won)
                        Text(seat.name, color = look.thread, style = Type.strong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Marigold(Modifier.size(20.dp))
                            Text(round.flowers(i).toString(), color = look.gold, style = Type.title)
                        }
                    }
                }
            }
            TwoSides(
                first = {
                    Sheet(stringResource(R.string.result_prizes)) {
                        for (prize in round.prizes) {
                            val win = round.winOf(prize)
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                                PrizeArt(prize, Modifier.size(44.dp, 24.dp), look.print, look.paperShade)
                                Column(Modifier.weight(1f)) {
                                    Text(nameOf(prize), color = look.print, style = Type.strong)
                                    Text(
                                        if (win == null) stringResource(R.string.nobody) else stringResource(R.string.won_on, win.seats.joinToString(" + ") { round.seats[it].name }, win.call),
                                        color = look.printSoft, style = Type.small,
                                    )
                                }
                                if (win != null) Row { win.seats.take(3).forEach { Cup(round.seats[it].cup, Modifier.size(32.dp)) } }
                            }
                        }
                    }
                },
                second = {
                    Row(Modifier.fillMaxWidth().patch(look, look.patch, look.thread.copy(alpha = .5f)).padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                        MotifArt(round.seed, Modifier.size(92.dp)) { needle.value }
                        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.sewn_title), color = look.thread, style = Type.title)
                            Text(stringResource(R.string.sewn_note), color = look.thread.copy(alpha = .85f), style = Type.small)
                        }
                    }
                    if (!round.passing) round.tickets(0).forEachIndexed { i, ticket ->
                        TicketPaper(ticket, round.marks[0][i], stamping(app), Modifier.fillMaxWidth(), code = round.seats[0].tickets[i].code, tall = if (round.kind == Kind.NINETY) 40.dp else 34.dp)
                    }
                },
            )
            PatchButton(stringResource(R.string.play_again), Modifier.fillMaxWidth(), icon = Icon.PLAY) {
                if (round.passing) app.pass(round.kind, round.seats.map { it.name })
                else app.deal(round.kind, you, others, prizes = if (round.daily != null) app.settings.prizes(round.kind) else round.prizes)
                finishTask(activity)
            }
            PatchButton(stringResource(R.string.home), Modifier.fillMaxWidth(), bright = false) {
                app.home()
                finishTask(activity)
            }
        }
        if (mine) Petals(round.seed, count = 70)
    }
}
