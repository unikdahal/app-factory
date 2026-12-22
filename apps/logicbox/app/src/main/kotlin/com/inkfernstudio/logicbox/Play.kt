package com.inkfernstudio.logicbox

import androidx.activity.compose.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringArrayResource as names
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.inkfernstudio.logicbox.logic.*
import com.inkfernstudio.logicbox.logic.puzzles.*
import dev.factory.ui.*
import kotlinx.coroutines.*

@Composable
fun PuzzlePage(s: Session, test: Boolean, save: (Session) -> Unit, done: () -> Unit) {
    val p = s.puzzle
    val k = p.kind
    val view = LocalView.current
    val latest by rememberUpdatedState(s)
    val update by rememberUpdatedState(save)
    var input by rememberSaveable { mutableIntStateOf(1) }
    var checked by rememberSaveable { mutableStateOf(false) }
    var marked by rememberSaveable { mutableIntStateOf(-1) }
    var explain by rememberSaveable { mutableStateOf(false) }
    var showClues by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(s.complete) {
        if (!s.complete)
            while (true) {
                delay(1000)
                if (view.hasWindowFocus() && !latest.complete)
                    update(latest.copy(seconds = latest.seconds + 1))
            }
    }
    var details by rememberSaveable { mutableStateOf(false) }
    val count = s.cells.indices.count { p.fixed[it] == 0 && p.walls[it] < 0 }
    val blanks = s.cells.indices.count { p.fixed[it] == 0 && p.walls[it] < 0 && s.cells[it] == 0 }
    val progress by
        animateFloatAsState(
            (count - blanks).toFloat() / count.coerceAtLeast(1),
            label = "completion",
        )
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Glyph(Symbol.Clock, 18.dp, scheme.primary)
        Text(
            str(R.string.clocklabel, s.seconds / 60, s.seconds % 60),
            style = MaterialTheme.typography.labelLarge,
        )
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.weight(1f))
        Text(str(R.string.remaining, blanks), style = MaterialTheme.typography.labelLarge)
        GlyphButton(Symbol.Book, str(R.string.playrule)) { details = true }
    }
    if (s.complete) {
        Surface(color = scheme.primaryContainer, shape = MaterialTheme.shapes.large) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Island(k, Modifier.size(76.dp), feature = true)
                Column(Modifier.weight(1f)) {
                    Header(str(if (test) R.string.congrats else R.string.solved))
                    Text(str(R.string.track, s.seconds, s.misses))
                }
            }
        }
        Big(R.string.next, done)
    }
    AdaptivePair(
        primary = {
            BoardView(p, s.cells, marked, arrow = explain) { i ->
                if (!s.complete) {
                    save(s.set(i, if (k.numbers) input else (s.cells[i] + 1) % 3))
                    marked = i
                    checked = false
                    explain = false
                }
            }
        },
        secondary = {
            if (!s.complete) {
                if (explain) {
                    Explain(s, { explain = false }) {
                        save(s.hint())
                        explain = false
                    }
                } else {
                    if (k.numbers) Inputs(p, input) { input = it }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Command(Symbol.Undo, R.string.undo, s.history.isNotEmpty()) {
                            save(s.undo())
                            checked = false
                            marked = -1
                        }
                        Command(Symbol.Tick, R.string.check, true) {
                            checked = true
                            save(s.checked())
                        }
                        if (!test)
                            Command(Symbol.Hint, R.string.hint, true) {
                                marked = s.target()
                                explain = true
                                checked = false
                            }
                    }
                    if (checked)
                        Text(
                            if (s.errors == 0) str(R.string.allclear)
                            else str(R.string.wrong, s.errors),
                            color = if (s.errors == 0) scheme.primary else scheme.error,
                        )
                    else
                        Text(
                            str(if (k.numbers) R.string.numbermove else R.string.guidemove),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    Surface(shape = MaterialTheme.shapes.medium) {
                        ChoiceRow(
                            Symbol.Book,
                            str(R.string.howtoplay),
                            names(R.array.tricks)[k.ordinal],
                        ) {
                            details = true
                        }
                    }
                }
            }
        },
    )
    if (details)
        AlertDialog(
            onDismissRequest = { details = false },
            title = { Text(str(R.string.show)) },
            confirmButton = {
                TextButton(onClick = { details = false }) { Text(str(R.string.dismiss)) }
            },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(str(if (k.numbers) R.string.numguide else R.string.guide))
                    if (p.mix) Text(str(R.string.mixrule))
                    Text(names(R.array.rules)[k.ordinal])
                    if (p.side.any { it.isNotEmpty() }) {
                        Small(R.string.guideclues) { showClues = !showClues }
                        if (showClues) {
                            Text(str(R.string.cluetip))
                            for (i in 0 until p.n * 2) {
                                val a = p.side[i].joinToString(" ")
                                val b = p.side[i + p.n * 2].joinToString(" ")
                                Text(
                                    str(
                                        if (i < p.n) R.string.rowclue else R.string.colclue,
                                        i % p.n + 1,
                                        if (b.isEmpty()) a else str(R.string.sidevalue, a, b),
                                    )
                                )
                            }
                        }
                    }
                }
            },
        )
}

@Composable
private fun RowScope.Command(icon: Symbol, title: Int, enabled: Boolean, click: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val active = icon == Symbol.Hint
    val ink =
        if (active) scheme.onPrimary else if (enabled) scheme.primary else scheme.onSurfaceVariant
    Column(
        Modifier.weight(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) scheme.primary else scheme.surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = click)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Glyph(icon, 20.dp, ink)
        Text(
            str(title),
            style = MaterialTheme.typography.labelLarge,
            color = ink,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun Explain(s: Session, close: () -> Unit, apply: () -> Unit) {
    val p = s.puzzle
    var answer by remember(s.cells) { mutableStateOf<Reason?>(null) }
    var failed by remember(s.cells) { mutableStateOf(false) }
    var step by rememberSaveable { mutableIntStateOf(1) }
    LaunchedEffect(s.cells) {
        try {
            answer =
                withTimeout(6000) {
                    withContext(Dispatchers.Default) {
                        val token = currentCoroutineContext()
                        reason(s) { token.ensureActive() }
                    }
                }
        } catch (e: TimeoutCancellationException) {
            failed = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
    }
    val yes = str(R.string.yes)
    val no = str(R.string.no)
    fun value(v: Int) = if (p.kind.numbers) v.toString() else if (v == 1) yes else no
    val r = answer
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (r != null) {
                Text(
                    str(R.string.hintstart, step, r.i / p.n + 1, r.i % p.n + 1),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    when (step) {
                        1 -> names(R.array.tricks)[p.kind.ordinal]
                        2 ->
                            str(
                                if (r.repair) R.string.repair else R.string.hintfail,
                                r.eliminated.joinToString(", ") { value(it) },
                            )
                        else -> str(R.string.hintpass, value(r.value))
                    }
                )
                Rail {
                    Button(onClick = { if (step < 3) step++ else apply() }) {
                        Text(str(if (step < 3) R.string.moveon else R.string.apply))
                    }
                    Small(R.string.dismiss, close)
                }
            } else {
                if (failed) Text(str(R.string.unknown)) else LinearProgressIndicator()
                Small(R.string.cancel, close)
            }
        }
    }
}
