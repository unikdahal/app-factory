package com.inkfernstudio.mancala

import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource as names
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.unit.dp
import com.inkfernstudio.mancala.logic.*
import dev.factory.core.JsonStore
import dev.factory.ui.*
import kotlinx.coroutines.*

sealed class Screen(val key: String, val id: Int) {
    object Home : Screen("Home", R.string.app_name)

    object Rules : Screen("Rules", R.string.rules)

    object Play : Screen("Play", R.string.game)

    object Result : Screen("Result", R.string.result)

    object Replay : Screen("Replay", R.string.replay)

    object Map : Screen("Map", R.string.map)

    object Cup : Screen("Cup", R.string.cup)

    object Boards : Screen("Boards", R.string.boards)

    object Coach : Screen("Coach", R.string.coach)

    object Tactics : Screen("Tactics", R.string.puzzles)

    object Profile : Screen("Profile", R.string.profile)

    companion object {
        val all =
            listOf(Home, Rules, Play, Result, Replay, Map, Cup, Boards, Coach, Tactics, Profile)
    }
}

@Composable
fun Option(id: Int, click: () -> Unit) =
    OutlinedButton(onClick = click, modifier = Modifier.heightIn(min = 48.dp)) { Text(str(id)) }

@Composable
fun Lead(id: Int, click: () -> Unit) =
    Button(onClick = click, modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp)) {
        Text(str(id), style = MaterialTheme.typography.titleMedium)
    }

@Composable
fun Title(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary,
    )

@Composable
fun Line(content: @Composable RowScope.() -> Unit) =
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )

@Composable
fun Select(array: Int, value: Int, set: (Int) -> Unit) {
    Line {
        names(array).forEachIndexed { i, name ->
            FilterChip(
                i == value,
                { set(i) },
                { Text(name) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
fun Table(store: JsonStore<Club>) {
    val activity = LocalActivity.current
    val original = remember { runCatching { store.load() } }
    if (original.getOrNull()?.version != 1) {
        Text(str(R.string.error), Modifier.systemBarsPadding())
        return
    }
    var club by remember { mutableStateOf(original.getOrThrow()) }
    var issue by remember { mutableStateOf(false) }
    val page = Screen.all.firstOrNull { it.key == club.stack.lastOrNull() } ?: Screen.Home
    val m = club.match
    fun save(c: Club) {
        club = c
        runCatching { store.save(c) }.onFailure { issue = true }
    }
    fun go(s: Screen, c: Club = club) {
        val k = s.key
        save(c.copy(stack = if (s == Screen.Home) listOf(k) else c.stack.takeWhile { it != k } + k))
    }
    fun back() {
        save(club.copy(stack = club.stack.dropLast(1)))
    }
    fun begin(m: Match) {
        go(Screen.Play, club.copy(stack = listOf("Home"), match = m, serial = club.serial + 1))
    }
    fun start(solo: Boolean) {
        val match = Match(Board(club.rule), level = club.strength, solo = solo, seed = club.serial)
        go(Screen.Play, club.copy(stack = listOf("Home"), match = match, serial = club.serial + 1))
    }
    BackHandler(page != Screen.Home) { back() }
    AppFrame(
        str(page.id),
        str(R.string.privacy_url),
        if (page == Screen.Home) BuildConfig.BANNER_UNIT else "",
    ) { padding ->
        key(page) {
            Column(
                Modifier.padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (page != Screen.Home)
                    Line {
                        TextButton(onClick = { back() }) { Text(str(R.string.back)) }
                        TextButton(onClick = { go(Screen.Home) }) { Text(str(R.string.home)) }
                    }
                when (page) {
                    Screen.Home -> {
                        if (m != null && !m.board.over) {
                            Lead(R.string.resume) { go(Screen.Play) }
                            Text(str(R.string.prompt))
                        } else {
                            Lead(R.string.play) { start(true) }
                            Lead(R.string.pair) { start(false) }
                            if (m != null) Option(R.string.historic) { go(Screen.Result) }
                        }
                        Select(R.array.names, club.rule.ordinal) {
                            save(club.copy(rule = Rule.entries[it]))
                        }
                        Option(R.string.rules) { go(Screen.Rules) }
                        Title(str(R.string.strength))
                        Select(R.array.levels, club.strength) { save(club.copy(strength = it)) }
                        Text(str(R.string.won, club.wins[club.rule.name + club.strength] ?: 0))
                        Text(str(R.string.intro))
                        listOf(
                                Screen.Map,
                                Screen.Tactics,
                                Screen.Cup,
                                Screen.Boards,
                                Screen.Profile,
                            )
                            .forEach { s ->
                                OutlinedButton(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    onClick = { go(s) },
                                ) {
                                    Text(str(s.id))
                                }
                            }
                    }
                    Screen.Map -> Route(club) { begin(it) }
                    Screen.Tactics -> Tactics(club) { save(it) }
                    Screen.Cup -> Cup(club) { begin(it) }
                    Screen.Boards -> Workshop(club) { save(it) }
                    Screen.Profile -> Profile(club) { save(it) }
                    Screen.Coach -> if (m != null) Coach(m)
                    Screen.Rules ->
                        RuleBook(club, { save(it) }) {
                            if (m == null || m.board.over) start(false) else go(Screen.Play)
                        }
                    Screen.Play ->
                        if (m != null) {
                            Playing(
                                m,
                                club,
                                { save(it) },
                                { save(club.register(m, it)) },
                                { go(Screen.Result, club.copy(stack = listOf("Home"))) },
                                { go(Screen.Rules) },
                            )
                        }
                    Screen.Result ->
                        if (m != null) {
                            val b = m.board
                            val who =
                                str(
                                    if (b.winner == 0) R.string.you
                                    else if (m.solo) R.string.phone else R.string.them
                                )
                            Title(
                                if (b.winner < 0) str(R.string.tie) else str(R.string.winner, who)
                            )
                            Text(
                                str(R.string.score, b.score(0), b.score(1)),
                                style = MaterialTheme.typography.displayMedium,
                            )
                            PitBoard(b)
                            Line {
                                Option(R.string.replay) { go(Screen.Replay) }
                                Option(R.string.coach) { go(Screen.Coach) }
                            }
                            if (m.field.size == 1 && b.winner == 0) Title(str(R.string.champ))
                            Lead(R.string.next) {
                                if (activity != null && !m.acknowledged) Ads.onTaskFinished(activity)
                                if (m.field.isNotEmpty())
                                    go(Screen.Cup, club.copy(stack = listOf("Home"), match = m.copy(acknowledged = true)))
                                else
                                    begin(
                                        Match(
                                            Board(m.start.rule),
                                            level = m.level,
                                            solo = m.solo,
                                            seed = club.serial,
                                            country = m.country,
                                        )
                                    )
                            }
                        }
                    Screen.Replay -> if (m != null) Replay(m)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
    if (issue)
        AlertDialog(
            onDismissRequest = { issue = false },
            text = { Text(str(R.string.error)) },
            confirmButton = { Option(R.string.dismiss) { issue = false } },
        )
}
