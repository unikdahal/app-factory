package com.inkfernstudio.logicbox

import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
fun PickType(j: Journal, save: (Journal) -> Unit) {
    val labels = names(R.array.types)
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text(str(R.string.title, labels[j.kind.ordinal], str(R.string.opentype)))
        }
        DropdownMenu(expanded, { expanded = false }) {
            Kind.entries.forEach { k ->
                DropdownMenuItem(
                    text = { Text(labels[k.ordinal]) },
                    onClick = {
                        expanded = false
                        save(j.copy(kind = k, n = 4))
                    },
                )
            }
        }
    }
    Text(names(R.array.rules)[j.kind.ordinal])
}

data class Record(val type: String, val count: Int, val seconds: Int, val errors: Int)

@Composable
fun Stats(db: Archive, practice: (Kind) -> Unit) {
    val stats = remember { db.records() }
    if (stats.isEmpty()) Text(str(R.string.statempty))
    stats.forEachIndexed { i, r ->
        val k = Kind.valueOf(r.type)
        if (i == 0) {
            Header(str(R.string.weak))
            Text(names(R.array.tricks)[k.ordinal])
        }
        Tile(k, str(R.string.record, r.count, r.seconds, r.errors)) { practice(k) }
    }
}

@Composable
fun Journey(j: Journal, db: Archive, save: (Journal) -> Unit, open: (Request) -> Unit) {
    val solved = remember { db.route() }
    val first = j.lastStop / 20 * 20
    Header(str(R.string.solvedcount, solved.size))
    Text(str(R.string.spark))
    LineNav(first, { save(j.copy(lastStop = it)) })
    val label = str(R.string.journey)
    Canvas(
        Modifier.fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xff222750))
            .semantics { contentDescription = label }
    ) {
        val unit = size.width / 6
        val vert = size.height / 5
        var previous = Offset.Zero
        repeat(20) { i ->
            val pos =
                Offset(unit * (1 + if (i / 5 % 2 == 0) i % 5 else 4 - i % 5), vert * (i / 5 + 1))
            if (i > 0) drawLine(Color(0xff7795bc), previous, pos, 6f)
            previous = pos
            val radius = vert * .35f
            drawCircle(
                if (first + i == j.lastStop) Color(0xfff4aa64) else Color(0xff415285),
                radius,
                pos,
            )
            if ("J" + (first + i) in solved) {
                val bottom = pos + Offset(0f, radius * .48f)
                drawLine(Color.White, pos - Offset(radius * .55f, 0f), bottom, 4f)
                drawLine(Color.White, bottom, pos + Offset(radius * .55f, -radius * .6f), 4f)
            }
        }
    }
    repeat(20) { i ->
        val index = first + i
        val k = Kind.entries[i]
        val id = "J$index"
        Tile(k, str(R.string.stop, index + 1), id in solved) {
            save(j.copy(lastStop = index))
            open(Request(id, k, 4, 0, index.toLong()))
        }
    }
    LineNav(first, { save(j.copy(lastStop = it)) })
}

@Composable
private fun LineNav(first: Int, move: (Int) -> Unit) {
    Rail {
        if (first > 0) Small(R.string.previous) { move(first - 20) }
        Text(str(R.string.page, first + 1, first + 20))
        if (first < 380) Small(R.string.nextpage) { move(first + 20) }
    }
}

@Composable
fun Editor(j: Journal, save: (Journal) -> Unit, play: (Puzzle) -> Unit) {
    PickType(j, save)
    Settings(j, save)
    Text(str(R.string.editguide))
    val p = j.editor
    var result by rememberSaveable(p?.fixed) { mutableIntStateOf(-2) }
    var work by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    fun calculate(action: suspend () -> Unit) {
        work =
            scope.launch {
                try {
                    withTimeout(12000) { action() }
                } catch (e: TimeoutCancellationException) {
                    result = -1
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    result = -1
                } finally {
                    work = null
                }
            }
    }
    if (work != null) {
        LinearProgressIndicator()
        Small(R.string.canceljob) { work?.cancel() }
        return
    }
    Big(R.string.make) {
        calculate {
            val next =
                withContext(Dispatchers.Default) {
                    val token = currentCoroutineContext()
                    generate(j.kind, j.n, j.level, 100 + j.serial) { token.ensureActive() }
                }
            save(j.copy(editor = next, previous = j.editor, serial = j.serial + 1))
        }
    }
    val previous = j.previous
    if (previous != null) Small(R.string.undoedit) { save(j.copy(editor = previous, previous = p)) }
    if (p == null) return
    Header(names(R.array.types)[p.kind.ordinal])
    var entry by rememberSaveable(p.kind.name) { mutableIntStateOf(1) }
    if (p.kind.numbers) Inputs(p, entry) { entry = it }
    BoardView(p, p.fixed, edit = true) { i ->
        val v = if (p.kind.numbers) entry else (p.fixed[i] + 1) % 3
        save(j.copy(previous = p, editor = p.edit(i, v)))
    }
    Small(R.string.clearall) {
        save(j.copy(previous = p, editor = p.fixed.indices.fold(p) { q, i -> q.edit(i, 0) }))
    }
    if (0 !in p.fixed) Text(str(R.string.noanswer))
    else {
        Big(R.string.proof) {
            calculate {
                result =
                    withContext(Dispatchers.Default) {
                        val token = currentCoroutineContext()
                        solve(p, 40000) { token.ensureActive() }.count
                    }
            }
        }
        if (result != -2)
            Text(
                str(
                    when (result) {
                        1 -> R.string.count1
                        2 -> R.string.count2
                        0 -> R.string.count0
                        else -> R.string.unknown
                    }
                )
            )
        if (result == 1) Big(R.string.tryit) { play(p) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Inputs(p: Puzzle, input: Int, select: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (i in (1..p.max).toList() + 0) {
            val chosen = input == i
            val label =
                if (i == 0) str(R.string.clear)
                else if (p.kind == Kind.DOMINO) names(R.array.arrows)[i - 1] else i.toString()
            Box(
                Modifier.sizeIn(minWidth = 48.dp, minHeight = 50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (chosen) scheme.primary else scheme.primaryContainer)
                    .clickable(role = Role.RadioButton) { select(i) }
                    .semantics { selected = chosen }
                    .padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (chosen) scheme.onPrimary else scheme.onPrimaryContainer,
                )
            }
        }
    }
}
