package com.inkfernstudio.twoplayerpack

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.inkfernstudio.twoplayerpack.logic.*

/** Both thumbs at once. The ball only moves while someone is there: leaving, a call or the back key all pause it. */
@Composable
fun PongPage(app: App, table: Table) {
    val p = LocalPalette.current
    val name = naming(app.club, table.solo, table.setup.level)
    var live by remember(table.seed) { mutableStateOf(table.pong ?: Pong(table.setup.size)) }
    var running by remember(table.seed) { mutableStateOf(false) }
    val goals = remember(table.seed) { floatArrayOf(live.ember, live.indigo) }
    val trail = remember(table.seed) { ArrayDeque<Offset>() }
    val activity = LocalActivity.current
    val view = LocalView.current
    DisposableEffect(activity) {
        val lifecycle = (activity as? ComponentActivity)?.lifecycle
        val watch = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) running = false }
        lifecycle?.addObserver(watch)
        onDispose { lifecycle?.removeObserver(watch) }
    }
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }
    BackHandler(running) { running = false }
    LaunchedEffect(running, table.seed) {
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (running && !live.over) {
            val now = withFrameNanos { it }
            val seconds = (now - last) / 1e9f
            last = now
            val far = if (table.solo) live.rivalGoal(table.setup.level, seconds) else goals[1]
            live = live.step(seconds, goals[0], far)
            trail.addFirst(Offset(live.x, live.y))
            while (trail.size > 9) trail.removeLast()
            when (live.event) {
                Pong.Event.BAT, Pong.Event.SERVE -> app.feel.play(Note.BAT)
                Pong.Event.WALL -> app.feel.play(Note.WALL)
                Pong.Event.PIN -> app.feel.play(Note.PIN)
                Pong.Event.POINT -> {
                    trail.clear()
                    val at = app.club.table(Game.PONG, table.solo)
                    if (at != null) app.set(app.club.keep(at, live, System.currentTimeMillis()))
                    app.feel.play(if (!live.over) Note.POINT else if (table.solo && live.winner == Side.INDIGO) Note.LOSE else Note.WIN)
                }
                null -> Unit
            }
        }
        running = false
    }
    val digits = rememberTextMeasurer()
    Box(Modifier.fillMaxSize().background(p.page)) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
            val wide = maxWidth > maxHeight
            val field: @Composable () -> Unit = {
                Field(live, trail, digits, wide, turned = app.club.facing && !table.solo, solo = table.solo, goals = goals) {
                    if (!running && !table.counted) running = true
                }
            }
            val tools: @Composable () -> Unit = {
                RoundTool(Glyph.BACK, stringResource(R.string.back)) { if (running) running = false else app.back() }
                RoundTool(if (running) Glyph.PAUSE else Glyph.PLAY, stringResource(if (running) R.string.pause else R.string.start), enabled = !table.counted) { running = !running }
                RoundTool(Glyph.RULES, stringResource(R.string.rules)) {
                    running = false
                    app.go("rules:${Game.PONG.name}")
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { tools() }
                    Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) { field() }
                }
            } else {
                Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { tools() }
                    Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { field() }
                }
            }
            if (!running && !table.counted) {
                val fresh = live.emberScore + live.indigoScore == 0
                Card(Modifier.align(Alignment.Center).padding(24.dp).widthIn(max = 340.dp)) {
                    Column(Modifier.padding(20.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                        Loud(stringResource(if (fresh) R.string.pong_ready else R.string.paused), 26, align = TextAlign.Center)
                        Plain(stringResource(if (table.solo) R.string.pong_hint_solo else R.string.pong_hint_duo), align = TextAlign.Center)
                        MainButton(stringResource(if (fresh) R.string.start else R.string.resume), Modifier.fillMaxWidth()) { running = true }
                    }
                }
            }
        }
        Outcome(app, table, name)
    }
}

@Composable
private fun Field(live: Pong, trail: List<Offset>, digits: TextMeasurer, wide: Boolean, turned: Boolean, solo: Boolean, goals: FloatArray, onTouch: () -> Unit) {
    val p = LocalPalette.current
    val said = stringResource(R.string.pong_said, live.emberScore, live.indigoScore)
    Canvas(
        Modifier.aspectRatio(if (wide) Pong.LENGTH else 1 / Pong.LENGTH)
            .semantics { contentDescription = said }
            .pointerInput(wide, solo, goals) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        for (change in event.changes) {
                            if (!change.pressed) continue
                            // Along the table from Indigo's end to Ember's, and across it.
                            val along = if (wide) change.position.x / size.width else change.position.y / size.height
                            val across = if (wide) 1 - change.position.y / size.height else change.position.x / size.width
                            goals[if (solo || along > 0.5f) 0 else 1] = across
                            change.consume()
                        }
                        if (event.changes.any { it.pressed && !it.previousPressed }) onTouch()
                    }
                }
            },
    ) {
        val unit = if (wide) size.height else size.width
        fun at(x: Float, y: Float) = if (wide) Offset(y * unit, (1 - x) * unit) else Offset(x * unit, y * unit)
        val round = CornerRadius(unit * 0.09f)
        drawRoundRect(p.plateLip, size = size, cornerRadius = round)
        val rim = unit * 0.018f
        drawRoundRect(p.card, Offset(rim, rim), Size(size.width - 2 * rim, size.height - 2 * rim), CornerRadius(unit * 0.075f))
        half(live, Side.INDIGO, wide, rim, unit, p)
        half(live, Side.EMBER, wide, rim, unit, p)
        for (i in 1..15) drawCircle(p.soft.copy(alpha = 0.35f), unit * 0.008f, at(i / 16f, Pong.LENGTH / 2))
        number(digits, "${live.emberScore}", at(0.5f, Pong.LENGTH * 0.72f), p.of(Side.EMBER), unit, 0f)
        number(digits, "${live.indigoScore}", at(0.5f, Pong.LENGTH * 0.28f), p.of(Side.INDIGO), unit, if (turned && !wide) 180f else 0f)
        for (pin in live.pins) {
            drawCircle(p.sunLip, pin.radius * unit, at(pin.x, pin.y) + Offset(0f, unit * 0.012f))
            drawCircle(p.sun, pin.radius * unit, at(pin.x, pin.y))
            drawCircle(Color.White.copy(alpha = 0.5f), pin.radius * unit * 0.4f, at(pin.x, pin.y))
        }
        bat(Side.EMBER, live.ember, Pong.LENGTH - Pong.EDGE + 0.03f, unit, p, ::at)
        bat(Side.INDIGO, live.indigo, Pong.EDGE - 0.03f, unit, p, ::at)
        trail.forEachIndexed { i, spot ->
            if (i > 0) drawCircle(p.sun.copy(alpha = 0.32f * (1 - i / 9f)), Pong.BALL * unit * (1 - i * 0.07f), at(spot.x, spot.y))
        }
        drawCircle(p.sunLip, Pong.BALL * unit * 1.08f, at(live.x, live.y) + Offset(0f, unit * 0.007f))
        drawCircle(p.sun, Pong.BALL * unit, at(live.x, live.y))
    }
}

private fun DrawScope.half(live: Pong, side: Side, wide: Boolean, rim: Float, unit: Float, p: Palette) {
    val near = side == Side.EMBER
    // The side that has to hit next glows a little stronger.
    val hot = live.vy != 0f && (live.vy > 0) == near
    val color = p.of(side).copy(alpha = if (hot) 0.17f else 0.09f)
    val w = if (wide) size.width / 2 - rim else size.width - 2 * rim
    val h = if (wide) size.height - 2 * rim else size.height / 2 - rim
    val from = Offset(if (wide && near) size.width / 2 else rim, if (!wide && near) size.height / 2 else rim)
    drawRoundRect(color, from, Size(w, h), CornerRadius(unit * 0.07f))
}

private fun DrawScope.bat(side: Side, x: Float, y: Float, unit: Float, p: Palette, at: (Float, Float) -> Offset) {
    val reach = Pong.BAT - 0.03f
    val shade = Offset(0f, unit * 0.014f)
    drawLine(p.lip(side), at(x - reach, y) + shade, at(x + reach, y) + shade, unit * 0.06f, StrokeCap.Round)
    drawLine(p.of(side), at(x - reach, y), at(x + reach, y), unit * 0.06f, StrokeCap.Round)
    mark(side, at(x, y), unit * 0.017f, Color.White.copy(alpha = 0.9f), unit * 0.009f)
}

private fun DrawScope.number(digits: TextMeasurer, text: String, at: Offset, color: Color, unit: Float, turn: Float) {
    val laid = digits.measure(text, loud(10).copy(fontSize = (unit * 0.3f).toSp(), lineHeight = (unit * 0.33f).toSp()))
    rotate(turn, at) { drawText(laid, color.copy(alpha = 0.3f), at - Offset(laid.size.width / 2f, laid.size.height / 2f)) }
}
