package com.inkfernstudio.logicbox

import androidx.activity.compose.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringArrayResource as names
import androidx.compose.ui.res.stringResource as str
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
    Header(if (p.mix) str(R.string.mix) else names(R.array.types)[k.ordinal])
    val progress by
        animateFloatAsState(
            s.cells.count { it != 0 }.toFloat() / s.cells.size,
            label = "completion",
        )
    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
    if (s.complete) {
        Header(str(if (test) R.string.congrats else R.string.solved))
        Text(str(R.string.track, s.seconds, s.misses))
        Big(R.string.next, done)
    } else {
        Rail {
            Small(R.string.undo) {
                save(s.undo())
                checked = false
                marked = -1
                explain = false
            }
            Small(R.string.check) {
                checked = true
                save(s.checked())
            }
            if (!test)
                Small(R.string.hint) {
                    marked = s.target()
                    explain = true
                    checked = false
                }
        }
        if (checked) Text(str(R.string.wrong, s.errors))
        if (k.numbers) Inputs(p, input) { input = it }
        if (explain)
            Explain(s, { explain = false }) {
                save(s.hint())
                explain = false
            }
    }
    BoardView(p, s.cells, marked, arrow = explain) { i ->
        save(s.set(i, if (k.numbers) input else (s.cells[i] + 1) % 3))
        marked = i
        checked = false
        explain = false
    }
    if (!s.complete) {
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
                Text(str(R.string.hintstart, r.i / p.n + 1, r.i % p.n + 1))
                Text(names(R.array.tricks)[p.kind.ordinal])
                if (step >= 2)
                    Text(
                        str(
                            if (r.repair) R.string.repair else R.string.hintfail,
                            r.eliminated.joinToString(", ") { value(it) },
                        )
                    )
                if (step >= 3) Text(str(R.string.hintpass, value(r.value)))
                Rail {
                    if (step < 3) Small(R.string.moveon) { step++ }
                    else Small(R.string.apply, apply)
                    Small(R.string.dismiss, close)
                }
            } else {
                if (failed) Text(str(R.string.unknown)) else LinearProgressIndicator()
                Small(R.string.cancel, close)
            }
        }
    }
}
