package com.inkfernstudio.twoplayerpack

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inkfernstudio.twoplayerpack.logic.*

@Composable
fun HomePage(app: App) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val wide = maxWidth > maxHeight && maxWidth > 560.dp
        val big = LocalDensity.current.fontScale > 1.4f
        val art = if (maxWidth > 500.dp) 150.dp else 88.dp
        if (wide) {
            Row(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(
                    Modifier.weight(0.8f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Masthead(app)
                    Rivals(app)
                    Seats(app)
                    Extras(app, stacked = big)
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) { Tiles(app, big, 96.dp) }
            }
        } else {
            Column(
                Modifier.align(Alignment.TopCenter).widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Masthead(app)
                Rivals(app)
                Seats(app)
                Tiles(app, big, art)
                Extras(app, stacked = big)
                if (app.unsaved) Plain(stringResource(R.string.unsaved), color = LocalPalette.current.ember)
            }
        }
    }
}

@Composable
private fun Masthead(app: App) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Heading(stringResource(R.string.app_name), Modifier.weight(1f), 28)
        RoundTool(Glyph.TROPHY, stringResource(R.string.scores)) { app.go("scores") }
        RoundTool(Glyph.GEAR, stringResource(R.string.nest)) { app.go("nest") }
    }
}

/** The two birds on their perch, and the score between them. */
@Composable
private fun Rivals(app: App) {
    val p = LocalPalette.current
    val club = app.club
    val name = naming(club, club.solo, club.setup(Game.FOUR).level)
    val far = if (club.solo) stringResource(R.string.phone) else name(Side.INDIGO)
    val ember = club.won(Side.EMBER, club.solo)
    val indigo = club.won(Side.INDIGO, club.solo)
    Box(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Canvas(Modifier.fillMaxWidth().fillMaxHeight()) { stage(p) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Perched(Side.EMBER, name(Side.EMBER), if (ember >= indigo) Mood.CALM else Mood.LOOK, Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Loud("$ember–$indigo", 34, color = p.ink, align = TextAlign.Center)
                Plain(stringResource(R.string.total_wins), 14, color = p.ink)
            }
            Perched(Side.INDIGO, far, if (indigo >= ember) Mood.CALM else Mood.LOOK, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Perched(side: Side, name: String, mood: Mood, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Bird(side, mood, Modifier.size(80.dp))
        Loud(name, 16, color = LocalPalette.current.ink, align = TextAlign.Center, lines = 1)
    }
}

/** A low sun behind a hill, in the colours of the look. */
private fun DrawScope.stage(p: Palette) {
    val round = CornerRadius(28.dp.toPx())
    drawRoundRect(p.tray, size = size, cornerRadius = round)
    val sun = size.height * 0.52f
    drawContext.canvas.save()
    drawContext.canvas.clipPath(androidx.compose.ui.graphics.Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height, round))
    })
    drawCircle(p.sun.copy(alpha = if (p.dark) 0.28f else 0.6f), sun, Offset(size.width / 2, size.height * 0.62f))
    drawCircle(p.plate.copy(alpha = if (p.dark) 0.16f else 0.35f), sun * 1.55f, Offset(size.width / 2, size.height * 0.62f))
    val y = 10.dp.toPx() + 76.dp.toPx()
    drawLine(p.plateLip, Offset(size.width * 0.06f, y), Offset(size.width * 0.36f, y), 6.dp.toPx(), StrokeCap.Round)
    drawLine(p.plateLip, Offset(size.width * 0.64f, y), Offset(size.width * 0.94f, y), 6.dp.toPx(), StrokeCap.Round)
    drawContext.canvas.restore()
}

@Composable
private fun Seats(app: App) {
    val club = app.club
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Picker(listOf(stringResource(R.string.two_people), stringResource(R.string.one_person)), if (club.solo) 1 else 0) {
            app.set(club.copy(solo = it == 1))
        }
        AnimatedVisibility(club.solo) {
            // One strength for all games. Each game's own page can still change it.
            Picker(levels(), club.setup(Game.FOUR).level, face = LocalPalette.current.indigo) { level ->
                app.set(Game.entries.fold(club) { c, game -> c.configure(c.setup(game).copy(level = level)) })
            }
        }
    }
}

@Composable
private fun Tiles(app: App, single: Boolean, art: Dp) {
    val rows = if (single) Game.entries.map { listOf(it) } else Game.entries.chunked(2)
    rows.forEach { row ->
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { game -> Tile(app, game, art, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

private data class Coat(val face: Color, val lip: Color, val ink: Color)

@Composable
private fun coat(game: Game): Coat {
    val p = LocalPalette.current
    return when (game) {
        Game.TICTACTOE -> Coat(p.sun, p.sunLip, DARK_INK)
        Game.DOTS -> Coat(p.mint, p.mintLip, DARK_INK)
        Game.FOUR -> Coat(p.indigo, p.indigoLip, Color.White)
        Game.PONG -> Coat(p.ember, p.emberLip, Color.White)
    }
}

@Composable
private fun Tile(app: App, game: Game, art: Dp, modifier: Modifier) {
    val p = LocalPalette.current
    val coat = coat(game)
    val clock = rememberInfiniteTransition(label = "tile")
    val beat by clock.animateFloat(0f, 1f, infiniteRepeatable(tween(2600 + 350 * game.ordinal, easing = LinearEasing), RepeatMode.Reverse), label = "beat")
    Box(modifier) {
        Toy({ app.open(game) }, Modifier.fillMaxWidth().fillMaxHeight(), coat.face, coat.lip, 28.dp) {
            Column(Modifier.fillMaxWidth().align(Alignment.TopStart).padding(12.dp)) {
                Canvas(Modifier.fillMaxWidth().height(art)) { emblem(game, p, beat) }
                Loud(title(game), 18, Modifier.padding(top = 8.dp), color = coat.ink)
                val waiting = app.club.waiting(game)
                val setup = app.club.setup(game)
                Plain(if (waiting) stringResource(R.string.go_on) else stringArrayResource(R.array.game_notes)[game.ordinal], 14, color = coat.ink, lines = 3)
                if (!waiting && setup.copy(level = 1) != Setup(game)) Plain(about(setup), 13, color = coat.ink, lines = 1)
            }
        }
        Toy(
            { app.go("setup:${game.name}") },
            Modifier.align(Alignment.TopEnd).padding(4.dp).size(48.dp, 52.dp),
            Color.White.copy(alpha = 0.3f), Color.Transparent, 24.dp, label = stringResource(R.string.change, title(game)),
        ) { Icon(Glyph.TUNE, coat.ink, 22.dp) }
    }
}

/** "4 × 4 · best of 3" */
@Composable
fun about(setup: Setup): String {
    val size = when (setup.game) {
        Game.TICTACTOE, Game.DOTS -> stringResource(R.string.size, setup.size, setup.size)
        Game.FOUR -> stringResource(R.string.size, setup.size, setup.size - 1)
        Game.PONG -> stringResource(R.string.first_to, setup.size)
    }
    return if (setup.bestOf == 1) size else stringResource(R.string.with_length, size, setup.bestOf)
}

/** A little moment from each game. */
fun DrawScope.emblem(game: Game, p: Palette, beat: Float) {
    val h = size.height
    when (game) {
        Game.TICTACTOE -> {
            val s = h / 3
            val left = 0f
            val marks = listOf(Side.EMBER, null, Side.INDIGO, null, Side.EMBER, Side.INDIGO, null, null, Side.EMBER)
            marks.forEachIndexed { i, side ->
                val at = Offset(left + (i % 3) * s, (i / 3) * s)
                drawRoundRect(p.sunLip.copy(alpha = 0.5f), at + Offset(s * 0.05f, s * 0.12f), Size(s * 0.9f, s * 0.86f), CornerRadius(s * 0.22f))
                drawRoundRect(Color.White, at + Offset(s * 0.05f, s * 0.04f), Size(s * 0.9f, s * 0.86f), CornerRadius(s * 0.22f))
                if (side != null) mark(side, at + Offset(s / 2, s * 0.47f), s * 0.27f, if (side == Side.EMBER) Color(0xFFE8412D) else Color(0xFF3B5BFF), grown = if (i == 8) (beat * 1.6f).coerceAtMost(1f) else 1f)
            }
        }
        Game.DOTS -> {
            val s = h / 3.2f
            fun dot(c: Int, r: Int) = Offset(s * (0.1f + c), s * (0.1f + r))
            val pen = s * 0.17f
            fun box(c: Int, r: Int, side: Side) {
                val color = if (side == Side.EMBER) Color(0xFFE8412D) else Color(0xFF3B5BFF)
                drawRoundRect(Color.White, dot(c, r) + Offset(s * 0.12f, s * 0.12f), Size(s * 0.76f, s * 0.76f), CornerRadius(s * 0.14f))
                mark(side, dot(c, r) + Offset(s / 2, s / 2), s * 0.2f, color)
            }
            box(0, 0, Side.EMBER)
            box(1, 1, Side.INDIGO)
            if (beat > 0.75f) box(0, 1, Side.INDIGO)
            val red = Color(0xFFE8412D)
            val blue = Color(0xFF3B5BFF)
            for ((a, b, c) in listOf(
                Triple(dot(0, 0), dot(1, 0), red), Triple(dot(0, 0), dot(0, 1), blue), Triple(dot(1, 0), dot(1, 1), red), Triple(dot(0, 1), dot(1, 1), red),
                Triple(dot(1, 1), dot(2, 1), blue), Triple(dot(2, 1), dot(2, 2), blue), Triple(dot(1, 2), dot(2, 2), red), Triple(dot(1, 1), dot(1, 2), blue),
                Triple(dot(0, 1), dot(0, 2), red), Triple(dot(2, 2), dot(2, 3), red),
            )) drawLine(c, a, b, pen, StrokeCap.Round)
            val grow = (beat / 0.75f).coerceAtMost(1f)
            drawLine(blue, dot(0, 2), dot(0, 2) + (dot(1, 2) - dot(0, 2)) * grow, pen, StrokeCap.Round)
            for (c in 0..3) for (r in 0..3) drawCircle(DARK_INK, s * 0.1f, dot(c, r))
        }
        Game.FOUR -> {
            val s = h / 3
            val cols = ((size.width - 40.dp.toPx()) / s).toInt().coerceIn(3, 5)
            val stones = mapOf((0 to 0) to Side.INDIGO, (1 to 0) to Side.EMBER, (2 to 0) to Side.INDIGO, (1 to 1) to Side.EMBER, (0 to 1) to Side.EMBER, (3 to 0) to Side.EMBER)
            drawRoundRect(p.sunLip, Offset(0f, s * 0.12f), Size(cols * s, h - s * 0.12f), CornerRadius(s * 0.3f))
            drawRoundRect(p.sun, Offset.Zero, Size(cols * s, h - s * 0.1f), CornerRadius(s * 0.3f))
            for (c in 0 until cols) for (r in 0..2) {
                val at = Offset((c + 0.5f) * s, h - (r + 0.53f) * s)
                drawCircle(p.indigoLip, s * 0.37f, at)
                stones[c to r]?.let { stone(it, at, s * 0.37f, p) }
            }
            val drop = (beat * 1.5f).coerceAtMost(1f)
            stone(Side.EMBER, Offset(2.5f * s, h - (1.53f + (1 - drop) * 1f) * s), s * 0.37f, p)
        }
        Game.PONG -> {
            val w = minOf(size.width * 0.72f, h * 1.3f)
            drawRoundRect(p.emberLip, Offset(0f, 0f), Size(w, h), CornerRadius(h * 0.14f))
            for (i in 0..6) drawCircle(Color.White.copy(alpha = 0.5f), h * 0.016f, Offset(w * (0.08f + 0.14f * i), h / 2))
            val x = w * (0.2f + 0.6f * beat)
            val y = h * (0.2f + 0.6f * kotlin.math.abs(2 * beat - 1))
            drawLine(Color(0xFF8FA2FF), Offset(w * 0.3f, h * 0.13f), Offset(w * 0.58f, h * 0.13f), h * 0.1f, StrokeCap.Round)
            drawLine(Color.White, Offset(x - w * 0.13f, h * 0.88f), Offset(x + w * 0.13f, h * 0.88f), h * 0.1f, StrokeCap.Round)
            drawCircle(p.sun, h * 0.085f, Offset(x, y))
        }
    }
}

@Composable
private fun Extras(app: App, stacked: Boolean) {
    val evening = app.club.evening
    val going = evening != null && !evening.over
    val items: List<@Composable (Modifier) -> Unit> = listOf(
        { m -> SmallButton(stringResource(if (going) R.string.evening_on else R.string.evening), Glyph.MOON, m) { app.go("evening") } },
        { m -> SmallButton(stringResource(R.string.puzzles), Glyph.PUZZLE, m) { app.go("puzzles") } },
    )
    if (stacked) items.forEach { it(Modifier.fillMaxWidth()) }
    else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items.forEach { it(Modifier.weight(1f)) } }
}
