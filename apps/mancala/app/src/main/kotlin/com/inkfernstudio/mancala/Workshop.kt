package com.inkfernstudio.mancala

import android.media.AudioAttributes
import android.media.SoundPool
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource as names
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.unit.*
import com.inkfernstudio.mancala.logic.*
import dev.factory.ui.*
import kotlinx.coroutines.*

@Composable
fun DropSound(type: Int, step: Int) {
    val ctx = LocalContext.current
    var pool by remember { mutableStateOf<SoundPool?>(null) }
    var id by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) { onDispose { pool?.release() } }
    LaunchedEffect(type) {
        withTimeoutOrNull(3000) {
            withContext(Dispatchers.IO) {
                val sound =
                    SoundPool.Builder()
                        .setMaxStreams(4)
                        .setAudioAttributes(
                            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()
                        )
                        .build()
                sound.setOnLoadCompleteListener { _, effect, status ->
                    if (status == 0) id = effect
                }
                pool = sound
                sound.load(ctx, listOf(R.raw.seed, R.raw.shell, R.raw.stone)[type], 1)
            }
        }
    }
    LaunchedEffect(step, id) {
        if (id > 0 && step > 0)
            withTimeoutOrNull(500) {
                withContext(Dispatchers.IO) { pool?.play(id, .5f, .5f, 0, 0, 1f) }
            }
    }
}

@Composable
fun Workshop(c: Club, save: (Club) -> Unit) {
    DisplayBoard(Board(c.rule), c.wood, c.seedType)
    Title(str(R.string.material))
    Select(R.array.materials, c.wood) { save(c.copy(wood = it)) }
    Title(str(R.string.pieces))
    Select(R.array.pieces, c.seedType) { save(c.copy(seedType = it)) }
    Line {
        Checkbox(c.sound, { save(c.copy(sound = it)) })
        Text(str(R.string.sound))
    }
    var count by remember(c.seedType) { mutableIntStateOf(0) }
    key(c.seedType) {
        if (c.sound) {
            DropSound(c.seedType, count)
            Option(R.string.soundtest) { count++ }
        }
    }
}

@Composable
fun Profile(c: Club, save: (Club) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(Color(0xff123f36), RoundedCornerShape(24.dp))
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier.size(68.dp).border(2.dp, Color(0xffeabe78), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Symbol.Cup, 36.dp, Color(0xffeabe78))
        }
        Column(Modifier.weight(1f)) {
            Text(
                str(R.string.level, c.level),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
            Text(str(R.string.status, c.wins.values.sum(), c.solved.size), color = Color.White)
            Text(str(R.string.cupcount, c.cups), color = Color(0xffffd39a))
            Text(str(R.string.passport, c.stamps.size), color = Color(0xffffd39a))
        }
    }
    Title(str(R.string.badges))
    names(R.array.badges).forEachIndexed { i, name ->
        val earned = i in c.badges
        Row(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Glyph(
                if (earned) Symbol.Tick else Symbol.Lock,
                20.dp,
                MaterialTheme.colorScheme.primary,
            )
            Text(str(if (earned) R.string.earned else R.string.locked, name))
        }
    }
    var rule by rememberSaveable { mutableIntStateOf(c.rule.ordinal) }
    Select(R.array.names, rule) { rule = it }
    names(R.array.levels).forEachIndexed { i, name ->
        Text(str(R.string.count, name, c.wins[Rule.entries[rule].name + i] ?: 0))
    }
    Title(str(R.string.notes))
    var note by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(note, { note = it }, label = { Text(str(R.string.note)) })
    if (note.isNotBlank())
        Option(R.string.keep) {
            save(c.copy(notes = c.notes.add(note, System.currentTimeMillis())))
            note = ""
        }
    c.notes.all.forEach { Text(it.text) }
}
