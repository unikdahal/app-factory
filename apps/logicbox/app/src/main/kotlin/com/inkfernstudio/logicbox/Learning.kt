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
    fun visit(index: Int) {
        save(j.copy(lastStop = index))
        open(Request("J$index", Kind.entries[index % 20], 4, 0, index.toLong()))
    }
    val kinds = names(R.array.types)
    val solvedLabel = str(R.string.solved)
    val cell = maxOf(54.dp, 43.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale)
    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xff222750))
    ) {
        val column = maxOf(cell, (maxWidth - 16.dp) / 5)
        Box(Modifier.horizontalScroll(rememberScrollState()).padding(8.dp)) {
            Canvas(Modifier.size(column * 5, cell * 4)) {
                val dx = size.width / 5
                val dy = size.height / 4
                fun center(i: Int) =
                    Offset(
                        dx * (.5f + if (i / 5 % 2 == 0) i % 5 else 4 - i % 5),
                        dy * (i / 5 + .5f),
                    )
                for (i in 1..19) drawLine(Color(0xff757bae), center(i - 1), center(i), 3.dp.toPx())
            }
            repeat(20) { i ->
                val index = first + i
                val done = "J$index" in solved
                val active = index == j.lastStop
                val stop = str(R.string.stop, index + 1)
                val desc =
                    listOfNotNull(stop, kinds[i], solvedLabel.takeIf { done }).joinToString(", ")
                val col = if (i / 5 % 2 == 0) i % 5 else 4 - i % 5
                val face =
                    when {
                        done -> Color(0xff8bead0)
                        active -> Color(0xffffbf68)
                        else -> Color(0xff444e87)
                    }
                Box(
                    Modifier.offset(column * col, cell * (i / 5))
                        .size(column, cell)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) { visit(index) }
                        .semantics {
                            contentDescription = desc
                            selected = active
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val shape = RoundedCornerShape(35)
                    Box(
                        Modifier.size(cell * .78f)
                            .background(Color(0xff0f1435), shape)
                            .padding(bottom = 4.dp)
                            .background(face, shape)
                            .border(
                                if (active) 2.dp else 1.dp,
                                if (active) Color.White else Color(0xff8f9cdb),
                                shape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) Glyph(Symbol.Tick, 22.dp, Color(0xff181c44))
                        else
                            Text(
                                (index + 1).toString(),
                                Modifier.clearAndSetSemantics {},
                                color = if (active) Color(0xff181c44) else Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                    }
                }
            }
        }
    }
    repeat(20) { i ->
        val index = first + i
        Tile(Kind.entries[i], str(R.string.stop, index + 1), "J$index" in solved) { visit(index) }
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
