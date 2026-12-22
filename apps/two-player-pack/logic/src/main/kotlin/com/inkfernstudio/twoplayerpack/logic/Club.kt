package com.inkfernstudio.twoplayerpack.logic

import kotlinx.serialization.Serializable

@Serializable
data class Setup(
    val game: Game,
    val size: Int = game.sizes.first(),
    val bestOf: Int = 1,
    val level: Int = 1,
    val arena: Int = 0,
) {
    init {
        require(size in game.sizes && bestOf in LENGTHS && level in 0 until Rival.LEVELS && arena in Pong.ARENAS.indices)
    }

    companion object {
        val LENGTHS = listOf(1, 3, 5)
    }
}

/** One match at the table: a setup, the round being played and the rounds won so far. */
@Serializable
data class Table(
    val setup: Setup,
    val solo: Boolean,
    val first: Side = Side.EMBER,
    val seed: Long = 0,
    val moves: List<Int> = emptyList(),
    val pong: Pong? = null,
    val ember: Int = 0,
    val indigo: Int = 0,
    val draws: Int = 0,
    val counted: Boolean = false,
    val evening: Boolean = false,
) {
    fun position(): Position = replay(setup.game, setup.size, first, moves)

    val rounds: Int get() = ember + indigo + draws

    /** Someone has won more than half, or two draws too many have been played. A single game ends after one round. */
    val matchOver: Boolean
        get() = counted && (maxOf(ember, indigo) > setup.bestOf / 2 || setup.bestOf == 1 || rounds >= setup.bestOf + 2)

    val matchWinner: Side?
        get() = if (!matchOver || ember == indigo) null else if (ember > indigo) Side.EMBER else Side.INDIGO

    fun wins(side: Side): Int = if (side == Side.EMBER) ember else indigo
}

/** A finished round, small enough to keep and complete enough to replay. */
@Serializable
data class Past(
    val game: Game,
    val size: Int,
    val solo: Boolean,
    val level: Int,
    val first: Side,
    val moves: List<Int>,
    val winner: Side?,
    val ember: Int,
    val indigo: Int,
    val at: Long,
)

/** All four games in a row. A win is two points, a draw one each. */
@Serializable
data class Evening(val solo: Boolean, val results: List<Side?> = emptyList(), val order: List<Game> = Game.entries) {
    val over: Boolean get() = results.size == order.size
    val next: Game? get() = order.getOrNull(results.size)

    fun points(side: Side): Int = results.fold(0) { sum, it -> sum + if (it == side) 2 else if (it == null) 1 else 0 }

    val winner: Side?
        get() = when {
            !over || points(Side.EMBER) == points(Side.INDIGO) -> null
            points(Side.EMBER) > points(Side.INDIGO) -> Side.EMBER
            else -> Side.INDIGO
        }
}

/** Keepsakes for playing. None can be bought, and none can be lost. */
@Serializable
enum class Feather {
    FIRST, ALL_FOUR, CALM, WIDE, CHAIN, KEEPER, FOUR_OWL, SWIFT, RALLY, CLEAN, EVENING, PUZZLER, FIFTY
}

/** Everything the app remembers. */
@Serializable
data class Club(
    val version: Int = 1,
    val emberName: String = "",
    val indigoName: String = "",
    val look: Int = 0,
    val sound: Boolean = true,
    val touch: Boolean = true,
    val facing: Boolean = true,
    val solo: Boolean = false,
    val setups: Map<Game, Setup> = emptyMap(),
    val tables: Map<String, Table> = emptyMap(),
    val past: List<Past> = emptyList(),
    val tally: Map<String, Int> = emptyMap(),
    val evening: Evening? = null,
    val feathers: Set<Feather> = emptySet(),
    val solved: Set<Int> = emptySet(),
    val serial: Long = 0,
) {
    fun setup(game: Game): Setup = setups[game] ?: Setup(game)

    fun table(game: Game, solo: Boolean = this.solo): Table? = tables[key(game, solo)]

    fun waiting(game: Game, solo: Boolean = this.solo): Boolean = table(game, solo)?.let {
        !it.matchOver && (it.moves.isNotEmpty() || it.rounds > 0 || (it.pong != null && it.pong.emberScore + it.pong.indigoScore > 0))
    } ?: false

    fun configure(setup: Setup): Club = copy(setups = setups + (setup.game to setup))

    fun rename(side: Side, name: String): Club {
        val clean = name.filter { !it.isISOControl() }.take(NAME)
        return if (side == Side.EMBER) copy(emberName = clean) else copy(indigoName = clean)
    }

    /** A fresh match. The other seat starts each time. */
    fun sit(game: Game, solo: Boolean = this.solo, evening: Boolean = false): Club {
        val setup = setup(game).let { if (evening) it.copy(bestOf = 1) else it }
        val first = if (serial % 2 == 0L) Side.EMBER else Side.INDIGO
        return put(deal(Table(setup, solo, first, serial + 1, evening = evening))).copy(serial = serial + 1)
    }

    /** The next round of a match, or the same match again when it's over. */
    fun next(table: Table): Club {
        if (!table.counted) return this
        val base = if (table.matchOver) table.copy(ember = 0, indigo = 0, draws = 0) else table
        val dealt = deal(base.copy(first = table.first.other, seed = serial + 1, moves = emptyList(), counted = false, evening = false))
        return put(dealt).copy(serial = serial + 1)
    }

    fun play(table: Table, move: Int, now: Long): Club {
        if (table.counted) return this
        val moved = table.copy(moves = table.moves + move)
        val position = moved.position()
        return if (position.over) finish(moved, position.winner, now) else put(moved)
    }

    /** Takes back one move, or both the phone's and the player's when playing the phone. */
    fun undo(table: Table): Club {
        if (table.counted || table.moves.isEmpty()) return this
        var moves = table.moves.dropLast(1)
        if (table.solo) {
            while (moves.isNotEmpty() && table.copy(moves = moves).position().turn != Side.EMBER) moves = moves.dropLast(1)
            if (table.copy(moves = moves).position().turn != Side.EMBER) return this
        }
        return put(table.copy(moves = moves))
    }

    fun keep(table: Table, pong: Pong, now: Long): Club {
        if (table.counted) return this
        val moved = table.copy(pong = pong.copy(event = null))
        return if (pong.over) finish(moved, pong.winner, now) else put(moved)
    }

    fun startEvening(): Club = copy(evening = Evening(solo)).sit(Game.entries.first(), solo, evening = true)

    /** Sits down for the next game of the evening. */
    fun continueEvening(): Club {
        val now = evening ?: return this
        val game = now.next ?: return this
        val open = table(game, now.solo)
        return if (open != null && open.evening && !open.counted) this else sit(game, now.solo, evening = true)
    }

    fun solve(puzzle: Int): Club {
        val done = solved + puzzle
        return copy(solved = done, feathers = if (done.size >= 10) feathers + Feather.PUZZLER else feathers)
    }

    /** Wins of a seat over a game, or over all of them. Only games between two people, or only against the phone. */
    fun won(side: Side?, solo: Boolean, game: Game? = null): Int =
        tally.entries.filter { (key, _) ->
            val (g, mode, result) = key.split(":")
            (game == null || g == game.name) && (mode != DUO) == solo && result == (side?.name ?: DRAW)
        }.sumOf { it.value }

    val played: Int get() = tally.values.sum()

    private fun deal(table: Table): Table =
        if (table.setup.game != Game.PONG) table.copy(pong = null)
        else table.copy(pong = Pong(table.setup.size, table.setup.arena, table.seed, serveTo = table.first))

    private fun put(table: Table): Club = copy(tables = tables + (key(table.setup.game, table.solo) to table))

    private fun finish(table: Table, winner: Side?, now: Long): Club {
        val ended = table.copy(
            counted = true,
            ember = table.ember + if (winner == Side.EMBER) 1 else 0,
            indigo = table.indigo + if (winner == Side.INDIGO) 1 else 0,
            draws = table.draws + if (winner == null) 1 else 0,
        )
        val setup = table.setup
        val position = if (setup.game == Game.PONG) null else table.position()
        val points = Side.entries.map { side ->
            when {
                table.pong != null -> table.pong.score(side)
                position is Dots -> position.score(side)
                else -> if (winner == side) 1 else 0
            }
        }
        val record = Past(
            setup.game, setup.size, table.solo, setup.level, table.first, table.moves, winner, points[0], points[1], now,
        )
        val mode = if (table.solo) "phone${setup.level}" else DUO
        val key = "${setup.game.name}:$mode:${winner?.name ?: DRAW}"
        val evening = if (table.evening) this.evening?.let { it.copy(results = it.results + winner) } else this.evening
        val after = put(ended).copy(
            past = (listOf(record) + past).take(KEPT),
            tally = tally + (key to (tally[key] ?: 0) + 1),
            evening = evening,
        )
        return after.copy(feathers = after.feathers + earned(after, record, table, position))
    }

    private fun earned(after: Club, r: Past, table: Table, position: Position?): Set<Feather> = buildSet {
        val mine = r.winner != null && (!r.solo || r.winner == Side.EMBER)
        val owl = r.solo && r.level == 2
        add(Feather.FIRST)
        if (Game.entries.all { game -> after.tally.keys.any { it.startsWith("${game.name}:") } }) add(Feather.ALL_FOUR)
        if (r.game == Game.TICTACTOE && r.size == 3 && owl && r.winner == null) add(Feather.CALM)
        if (r.game == Game.TICTACTOE && r.size == 5 && mine) add(Feather.WIDE)
        if (position is Dots && longestTurn(position, table.first, if (r.solo) Side.EMBER else null) >= 5) add(Feather.CHAIN)
        if (r.game == Game.DOTS && owl && mine) add(Feather.KEEPER)
        if (r.game == Game.FOUR && owl && mine) add(Feather.FOUR_OWL)
        if (r.game == Game.FOUR && mine && r.moves.size <= 15) add(Feather.SWIFT)
        if ((table.pong?.longest ?: 0) >= 20) add(Feather.RALLY)
        if (r.game == Game.PONG && mine && minOf(r.ember, r.indigo) == 0) add(Feather.CLEAN)
        if (after.evening?.over == true && table.evening) add(Feather.EVENING)
        if (after.played >= 50) add(Feather.FIFTY)
    }

    companion object {
        const val NAME = 12
        const val KEPT = 60
        private const val DUO = "duo"
        private const val DRAW = "DRAW"

        fun key(game: Game, solo: Boolean): String = "${game.name}:${if (solo) "phone" else DUO}"

        /** The most boxes one side closed without giving up the turn. */
        internal fun longestTurn(end: Dots, first: Side, only: Side?): Int {
            var at = Dots(end.size, first)
            var run = 0
            var best = 0
            for (move in end.moves) {
                val mover = at.turn
                val next = at.play(move)
                val gained = next.score(mover) - at.score(mover)
                run = if (gained > 0) run + gained else 0
                if (only == null || only == mover) best = maxOf(best, run)
                at = next
            }
            return best
        }
    }
}
