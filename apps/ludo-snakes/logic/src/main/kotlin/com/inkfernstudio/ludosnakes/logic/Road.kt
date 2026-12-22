package com.inkfernstudio.ludosnakes.logic

/**
 * The hill road: eighteen houses from the river to the top. Each one plays by its own rules. Winning lights its lamp.
 * The first try at a house has the same dice for everybody. Another try has new ones.
 */
class Stop(
    val number: Int,
    val kind: Kind,
    val foes: List<Skill>,
    val ludo: LudoRules = LudoRules.CLASSIC,
    val snakes: SnakeRules = SnakeRules.CLASSIC,
    val hill: String = "",
    /** Pieces of each seat at the start, or null for the usual start. */
    val steps: List<List<Int>>? = null,
    val squares: List<Int>? = null,
) {
    fun box(tries: Int): DiceBox = DiceBox("tumblehill road $number", "try ${tries + 1}", open = true)

    fun table(id: Long, you: Player, rivals: List<Player>, tries: Int, now: Long): Table {
        require(rivals.size == foes.size) { "house $number has ${foes.size} rivals" }
        val players = listOf(you) + rivals.mapIndexed { i, p -> p.copy(skill = foes[i]) }
        val table = Table(id, players, box(tries), touched = now, stop = number)
        if (kind == Kind.SNAKES) {
            val game = Climb.new(snakes, hill, players.size)
            return table.copy(climb = squares?.let { game.copy(squares = it) } ?: game)
        }
        val game = Ludo.new(ludo, players.size)
        return table.copy(ludo = steps?.let { all -> game.copy(sides = game.sides.mapIndexed { i, side -> side.copy(steps = all[i]) }) } ?: game)
    }
}

object Road {
    private val G = Skill.GENTLE
    private val S = Skill.STEADY
    private val X = Skill.SHARP
    private val think = SnakeRules.THINKING

    val STOPS: List<Stop> = listOf(
        Stop(1, Kind.LUDO, listOf(G), LudoRules(pieces = 2, leave = Leave.ANY, startOut = 1, exactHome = false)),
        Stop(2, Kind.SNAKES, listOf(G), snakes = think.copy(finish = Finish.ANY, meet = Meet.SHARE), hill = "QUICK_HILL"),
        Stop(
            3, Kind.LUDO, listOf(G, S, G),
            steps = listOf(listOf(29, 11, 47, 53), listOf(8, 24, 44, -1), listOf(17, 34, 40, 0), listOf(3, 21, 48, 30)),
        ),
        Stop(4, Kind.SNAKES, listOf(S), snakes = think.copy(meet = Meet.SHARE), hill = "GARDEN"),
        Stop(5, Kind.LUDO, listOf(S), LudoRules(pieces = 2, startOut = 1, leave = Leave.SIX_OR_ONE, stars = false)),
        Stop(6, Kind.LUDO, listOf(S), LudoRules(blocks = true, startOut = 4)),
        Stop(7, Kind.SNAKES, listOf(S, S), snakes = think, hill = "OLD_ROAD"),
        Stop(8, Kind.LUDO, listOf(G, G, G), LudoRules(pieces = 1, startOut = 1)),
        Stop(9, Kind.LUDO, listOf(S, S, S), LudoRules(pieces = 2, startOut = 1, leave = Leave.SIX_OR_ONE)),
        Stop(10, Kind.SNAKES, listOf(X), snakes = think, hill = "MONSOON"),
        Stop(11, Kind.LUDO, listOf(X), LudoRules(pieces = 2, startOut = 2, captureFirst = true)),
        Stop(
            12, Kind.LUDO, listOf(S),
            steps = listOf(listOf(4, 9, 0, -1), listOf(56, 38, 12, 0)),
        ),
        Stop(13, Kind.LUDO, listOf(X), LudoRules()),
        Stop(14, Kind.SNAKES, listOf(X, X), snakes = think, hill = "MONSOON", squares = listOf(0, 12, 12)),
        Stop(15, Kind.LUDO, listOf(X, X), LudoRules(blocks = true, stars = false, startOut = 2)),
        Stop(
            16, Kind.LUDO, listOf(X, X, X),
            steps = listOf(listOf(56, 56, 56, 39), listOf(56, 56, 56, 41), listOf(56, 56, 56, 40), listOf(56, 56, 56, 38)),
        ),
        Stop(17, Kind.LUDO, listOf(X, X, X), LudoRules(pieces = 2, startOut = 1, leave = Leave.SIX_OR_ONE)),
        Stop(18, Kind.LUDO, listOf(X, X, X), LudoRules(blocks = true, captureFirst = true)),
    )

    fun of(number: Int): Stop = STOPS[(number - 1).coerceIn(STOPS.indices)]
}

/** One table a day, with the same dice for everybody. Missing a day costs nothing. */
object Daily {
    fun kind(day: String): Kind = if (whim("$day|kind", 2) == 0) Kind.LUDO else Kind.SNAKES

    fun table(id: Long, day: String, you: Player, rivals: List<Player>, now: Long): Table {
        val players = listOf(you) + rivals.take(2).map { it.copy(skill = Skill.STEADY) }
        val table = Table(id, players, DiceBox("tumblehill day $day", "", open = true), touched = now, day = day)
        return when (kind(day)) {
            Kind.LUDO -> table.copy(ludo = Ludo.new(LudoRules(pieces = 2, startOut = 1, leave = Leave.SIX_OR_ONE), players.size))
            Kind.SNAKES -> table.copy(
                climb = Climb.new(SnakeRules.THINKING, listOf("GARDEN", "OLD_ROAD", "MONSOON")[whim("$day|hill", 3)], players.size),
            )
        }
    }
}
