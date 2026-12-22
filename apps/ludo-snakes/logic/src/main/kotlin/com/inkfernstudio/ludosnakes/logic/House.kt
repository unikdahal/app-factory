package com.inkfernstudio.ludosnakes.logic

import kotlinx.serialization.Serializable

/** How a table was laid last time, so that the next one takes one tap. */
@Serializable
data class Laid(
    val players: List<Player>,
    val ludo: LudoRules = LudoRules.CLASSIC,
    val snakes: SnakeRules = SnakeRules.CLASSIC,
    val hill: String = "OLD_ROAD",
    val ownDice: Boolean = false,
)

/**
 * A finished game in the family book. The dice are kept as two short texts, one digit per roll, so that a hundred games
 * stay small. They can still be checked against the seal.
 */
@Serializable
data class Chapter(
    val id: Long,
    val at: Long,
    val kind: Kind,
    val players: List<Player>,
    val ranking: List<Int>,
    val marks: List<Marks>,
    val box: DiceBox,
    val faces: String,
    val seats: String,
    val ownDice: Boolean = false,
    val takenBack: Int = 0,
    val stop: Int? = null,
    val day: String? = null,
) {
    val log: List<Roll>
        get() = faces.indices.map { Roll(seats[it] - '0', faces[it] - '0', if (ownDice) null else it + 1) }
    val winner: Player get() = players[ranking.first()]

    companion object {
        fun of(table: Table, at: Long): Chapter {
            check(table.over) { "the game isn't over" }
            return Chapter(
                table.id, at, table.kind, table.players, table.ranking(), table.marks, table.box,
                table.log.joinToString("") { it.value.toString() }, table.log.joinToString("") { it.seat.toString() },
                table.ownDice, table.takenBack, table.stop, table.day,
            )
        }
    }
}

enum class Speed { CALM, NORMAL, QUICK }
enum class Night { PHONE, DAY, NIGHT }

/** Board paintings. Each asks for lamps on the hill road, never for an ad. */
enum class Paint(val lamps: Int) { COURTYARD(0), MONSOON(3), MARIGOLD(7), WINTER(12) }

@Serializable
data class Manner(
    val sound: Boolean = true,
    val touch: Boolean = true,
    val speed: Speed = Speed.NORMAL,
    val night: Night = Night.PHONE,
    val paint: Paint = Paint.COURTYARD,
    /** Turns the upper players' trays round, for people who sit opposite each other. */
    val facing: Boolean = false,
    /** Plays the only possible move without asking. */
    val quickMoves: Boolean = true,
)

/** How one person has done. People are told apart by name, whatever the case. */
data class Standing(val name: String, val face: Int, val games: Int, val wins: Int, val catches: Int, val sixes: Int, val rolls: Int, val longestSlide: Int)

/** Everything the app remembers. One file, one version, no account. */
@Serializable
data class House(
    val version: Int = 1,
    val tables: List<Table> = emptyList(),
    val book: List<Chapter> = emptyList(),
    val lamps: Set<Int> = emptySet(),
    val tries: Map<Int, Int> = emptyMap(),
    /** Days played, and the place that the player took. */
    val days: Map<String, Int> = emptyMap(),
    val ludo: Laid? = null,
    val snakes: Laid? = null,
    val dice: Tally = Tally(),
    val ownDice: Tally = Tally(),
    val manner: Manner = Manner(),
    val lastId: Long = 0,
) {
    fun table(id: Long): Table? = tables.firstOrNull { it.id == id }

    /** Puts a table back in front, as it is now. */
    fun put(table: Table, now: Long): House =
        copy(tables = (listOf(table.copy(touched = now)) + tables.filterNot { it.id == table.id }).take(KEEP_TABLES), lastId = maxOf(lastId, table.id))

    fun clear(id: Long): House = copy(tables = tables.filterNot { it.id == id })

    /** Writes a finished table into the book, counts its dice and lights a lamp. Doing it twice changes nothing. */
    fun finish(table: Table, now: Long): House {
        if (book.any { it.id == table.id }) return clear(table.id)
        val chapter = Chapter.of(table, now)
        val tally = Tally.of(table.log)
        val won = table.winner == 0
        val place = chapter.ranking.indexOf(0) + 1
        return clear(table.id).copy(
            book = (listOf(chapter) + book).take(KEEP_CHAPTERS),
            dice = if (table.ownDice) dice else dice + tally,
            ownDice = if (table.ownDice) ownDice + tally else ownDice,
            lamps = if (table.stop != null && won) lamps + table.stop else lamps,
            tries = if (table.stop != null) tries + (table.stop to (tries[table.stop] ?: 0) + 1) else tries,
            days = if (table.day != null && table.day !in days) days + (table.day to place) else days,
        )
    }

    /** Three levels are open from the start. Another opens when the one before it is lit, or after two tries there. */
    fun opened(stop: Int): Boolean = stop <= 3 || (stop - 1) in lamps || (tries[stop - 1] ?: 0) >= 2 || stop in lamps

    /** The first open house whose lamp is dark, or null at the top. */
    val nextStop: Int? get() = Road.STOPS.firstOrNull { it.number !in lamps && opened(it.number) }?.number

    fun owns(paint: Paint): Boolean = lamps.size >= paint.lamps

    fun standings(): List<Standing> {
        val people = LinkedHashMap<String, MutableList<Pair<Chapter, Int>>>()
        for (chapter in book) chapter.players.forEachIndexed { seat, player ->
            if (player.person) people.getOrPut(player.name.trim().lowercase()) { mutableListOf() } += chapter to seat
        }
        return people.values.map { games ->
            val (latest, at) = games.first()
            Standing(
                latest.players[at].name, latest.players[at].face, games.size,
                games.count { (chapter, seat) -> chapter.ranking.first() == seat },
                games.sumOf { (chapter, seat) -> chapter.marks[seat].caught },
                games.sumOf { (chapter, seat) -> chapter.seats.indices.count { chapter.seats[it] - '0' == seat && chapter.faces[it] == '6' } },
                games.sumOf { (chapter, seat) -> chapter.seats.count { it - '0' == seat } },
                games.maxOf { (chapter, seat) -> chapter.marks[seat].longestSlide },
            )
        }.sortedWith(compareByDescending<Standing> { it.wins }.thenByDescending { it.games }.thenBy { it.name })
    }

    companion object {
        const val KEEP_TABLES = 6
        const val KEEP_CHAPTERS = 100
    }
}
