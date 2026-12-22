package com.inkfernstudio.ludosnakes.logic

import kotlinx.serialization.Serializable

enum class Kind { LUDO, SNAKES }

/** Somebody at the table. [skill] is null for a person. [face] is one of the painted faces. */
@Serializable
data class Player(val name: String, val face: Int, val skill: Skill? = null) {
    val person: Boolean get() = skill == null
}

/** What a seat did in one game, for the story at the end. */
@Serializable
data class Marks(val caught: Int = 0, val lost: Int = 0, val climbs: Int = 0, val slides: Int = 0, val longestSlide: Int = 0)

/** A position to go back to. */
@Serializable
data class Moment(val ludo: Ludo? = null, val climb: Climb? = null, val marks: List<Marks> = emptyList())

enum class Next { ROLL, CHOOSE, OVER }

/**
 * One game with its people, its dice and its whole dice book. It is saved after every roll and every move, so closing
 * the app at any moment leaves the table exactly as it was.
 */
@Serializable
data class Table(
    val id: Long,
    val players: List<Player>,
    val box: DiceBox,
    val ludo: Ludo? = null,
    val climb: Climb? = null,
    val ownDice: Boolean = false,
    val touched: Long = 0,
    val log: List<Roll> = emptyList(),
    val marks: List<Marks> = players.map { Marks() },
    val before: Moment? = null,
    val takenBack: Int = 0,
    val stop: Int? = null,
    val day: String? = null,
) {
    val kind: Kind get() = if (climb != null) Kind.SNAKES else Kind.LUDO
    val turn: Int get() = climb?.turn ?: ludo?.turn ?: 0
    val current: Player get() = players[turn]
    val over: Boolean get() = climb?.over ?: ludo?.over ?: true
    val started: Boolean get() = log.isNotEmpty()

    val next: Next
        get() = when {
            over -> Next.OVER
            climb?.dice?.isNotEmpty() == true || ludo?.die != null -> Next.CHOOSE
            else -> Next.ROLL
        }

    /** Two dice on a table that plays "roll two, pick one". */
    val diceNeeded: Int get() = if (climb?.rules?.pickOne == true) 2 else 1

    /** Pieces that may move for ludo, dice that may be picked for snakes. */
    val options: List<Int> get() = climb?.dice ?: ludo?.choices.orEmpty()

    /** The number the next phone die will have in the dice book. */
    val nextNumber: Int get() = log.count { it.number != null } + 1

    fun ranking(): List<Int> = climb?.ranking() ?: ludo?.ranking().orEmpty()

    /** The colour of a seat, 0 to 3. Two players sit opposite each other in both games. */
    fun colour(seat: Int): Int = ludo?.sides?.get(seat)?.colour ?: Ludo.corners(players.size)[seat]

    /** The winner's seat, once there is one. */
    val winner: Int? get() = (climb?.places ?: ludo?.places)?.firstOrNull()

    /**
     * Rolls for whoever's turn it is. [own] carries the faces of a real die that somebody typed in, and is only allowed
     * on a table that plays with its own dice.
     */
    fun roll(own: List<Int>? = null): Pair<Table, List<Event>> {
        check(next == Next.ROLL) { "it isn't time to roll" }
        require((own != null) == ownDice) { if (ownDice) "this table rolls its own dice" else "this table uses the phone's dice" }
        val first = nextNumber
        val values = own ?: List(diceNeeded) { box.face(first + it) }
        require(values.size == diceNeeded && values.all { it in 1..6 }) { "needs $diceNeeded faces from 1 to 6" }
        val book = log + values.mapIndexed { i, value -> Roll(turn, value, if (own == null) first + i else null) }
        // Once a person has rolled again, the last choice stands. Otherwise somebody could look at a roll and go back.
        val keep = if (current.person) null else before
        climb?.let { game ->
            val (after, events) = game.roll(values[0], values.getOrNull(1))
            return copy(climb = after, log = book, before = keep).marked(events) to events
        }
        val (after, events) = checkNotNull(ludo).roll(values[0])
        return copy(ludo = after, log = book, before = keep).marked(events) to events
    }

    /** Moves a piece in ludo, or takes one of the two dice in snakes and ladders. */
    fun choose(option: Int): Pair<Table, List<Event>> {
        check(next == Next.CHOOSE) { "there is nothing to choose" }
        require(option in options) { "$option isn't one of $options" }
        val moment = if (current.person && options.size > 1) Moment(ludo, climb, marks) else before
        climb?.let { game ->
            val (after, events) = game.pick(option)
            return copy(climb = after, before = moment).marked(events) to events
        }
        val (after, events) = checkNotNull(ludo).move(option)
        return copy(ludo = after, before = moment).marked(events) to events
    }

    /** What a phone player does with the roll in front of it. */
    fun phoneChoice(): Int {
        val skill = checkNotNull(current.skill) { "${current.name} chooses alone" }
        val key = "$id|${log.size}"
        return climb?.let { Rival.pick(it, skill, key) } ?: Rival.choose(checkNotNull(ludo), skill, key)
    }

    val mayTakeBack: Boolean get() = before != null && !over

    /**
     * Back to the last real choice a person made, with the same roll still waiting. Rolls that phone players made since
     * stay in the dice book and aren't used twice, so going back can't fish for a better die.
     */
    fun takeBack(): Table {
        val to = checkNotNull(before) { "nothing to take back" }
        return copy(ludo = to.ludo, climb = to.climb, marks = to.marks, before = null, takenBack = takenBack + 1)
    }

    private fun marked(events: List<Event>): Table {
        val now = marks.toMutableList()
        for (event in events) when (event) {
            is Event.Caught -> {
                now[event.side] = now[event.side].let { it.copy(caught = it.caught + 1) }
                now[event.victim] = now[event.victim].let { it.copy(lost = it.lost + 1) }
            }
            is Event.Bumped -> {
                now[event.side] = now[event.side].let { it.copy(caught = it.caught + 1) }
                now[event.victim] = now[event.victim].let { it.copy(lost = it.lost + 1) }
            }
            is Event.Climbed -> now[event.side] = now[event.side].let { it.copy(climbs = it.climbs + 1) }
            is Event.Slid -> now[event.side] = now[event.side].let {
                it.copy(slides = it.slides + 1, longestSlide = maxOf(it.longestSlide, event.from - event.to))
            }
            else -> Unit
        }
        return copy(marks = now)
    }
}
