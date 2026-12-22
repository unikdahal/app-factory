package com.inkfernstudio.ludosnakes

import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import com.inkfernstudio.ludosnakes.logic.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Where one piece is drawn, in squares from the top left of the board. */
@Stable
class Pose {
    var x by mutableFloatStateOf(0f)
    var y by mutableFloatStateOf(0f)
    var lift by mutableFloatStateOf(0f)
    var squash by mutableFloatStateOf(0f)
    var grow by mutableFloatStateOf(1f)
    var tilt by mutableFloatStateOf(0f)

    /** The order of drawing: pieces lower on the board stand in front, a moving one in front of all. */
    var front by mutableFloatStateOf(0f)
}

/** The dish of one seat and the dice that lie in it. */
@Stable
class Dish {
    var values by mutableStateOf(emptyList<Int>())
    var spin by mutableFloatStateOf(0f)
    var lift by mutableFloatStateOf(0f)
}

/** Flower petals that fly up from a place on the board. */
class Shower(val x: Float, val y: Float, val side: Int) {
    var t by mutableFloatStateOf(0f)
}

/** What a person can ask for. */
sealed interface Act {
    data object Roll : Act
    data class Own(val values: List<Int>) : Act
    data class Choose(val option: Int) : Act
    data object Back : Act
}

/** The line of words under the board. */
sealed interface News {
    data class Turn(val seat: Int) : News
    data class Choose(val seat: Int, val value: Int) : News
    data class ChooseDie(val seat: Int) : News
    data class Thinks(val seat: Int) : News
    data class Stuck(val seat: Int, val value: Int) : News
    data class Sixes(val seat: Int) : News
    data class Again(val seat: Int, val why: Why) : News
    data class Caught(val seat: Int, val victim: Int, val toStart: Boolean) : News
    data class Home(val seat: Int) : News
    data class Up(val seat: Int, val to: Int) : News
    data class Down(val seat: Int, val to: Int) : News
    data class Need(val seat: Int, val need: Int) : News
    data class Bump(val seat: Int, val victim: Int) : News
    data class Done(val seat: Int, val place: Int) : News
    data class Tip(val reason: Reason) : News
}

/**
 * Runs one game on the screen. The rules decide everything first and the result is saved at once. Only then does the
 * screen act it out, so closing the app in the middle of a hop loses nothing.
 */
@Stable
class Stage(start: Table, private val feel: Feel, private val save: (Table) -> Unit) {
    var table by mutableStateOf(start)
        private set
    var manner by mutableStateOf(Manner())
    var news by mutableStateOf<News?>(null)
        private set
    var waiting by mutableStateOf(false)
        private set
    var tip by mutableStateOf<Int?>(null)
        private set
    val showers = mutableStateListOf<Shower>()
    val dishes = List(start.players.size) { Dish() }
    val poses: List<List<Pose>> = start.ludo?.sides?.map { side -> side.steps.map { Pose() } } ?: start.players.map { listOf(Pose()) }

    /** A tap on the board while things move plays the rest of the turn faster. */
    var hurry = false
    private val acts = Channel<Act>(Channel.RENDEZVOUS)
    private val hill = start.climb?.let { Hill.of(it.hill) }

    init {
        rest(start).forEachIndexed { side, all ->
            all.forEachIndexed { i, r ->
                poses[side][i].run {
                    x = r.x
                    y = r.y
                    grow = r.grow
                    front = r.y
                }
            }
        }
        // The last roll of every seat still lies in its dish.
        for (seat in start.players.indices) dishes[seat].values = start.log.filter { it.seat == seat }.takeLast(start.diceNeeded).map { it.value }
        news = idle(start)
    }

    /** Asks for something. It is dropped when the table isn't waiting for it, so a double tap does no harm. */
    fun ask(act: Act) {
        acts.trySend(act)
    }

    fun showTip() {
        val game = table
        if (game.next != Next.CHOOSE || !game.current.person) return
        val (option, reason) = game.climb?.let { Rival.hint(it) } ?: Rival.hint(game.ludo ?: return)
        tip = option
        news = News.Tip(reason)
    }

    private val pace: Float
        get() = (if (hurry) .3f else 1f) * when (manner.speed) {
            Speed.CALM -> 1.45f
            Speed.NORMAL -> 1f
            Speed.QUICK -> .55f
        }

    private suspend fun pause(millis: Int) = delay((millis * pace).toLong())

    suspend fun run() {
        while (!table.over) {
            val who = table.current
            val next = table.next
            news = when {
                next == Next.CHOOSE && news is News.Tip -> news
                next == Next.CHOOSE && table.climb != null -> if (who.person) News.ChooseDie(table.turn) else News.Thinks(table.turn)
                next == Next.CHOOSE -> if (who.person) News.Choose(table.turn, table.ludo?.die ?: 0) else News.Thinks(table.turn)
                news.isEvent() -> news
                else -> idle(table)
            }
            waiting = true
            hurry = hurry && !who.person
            val act: Act = when {
                who.person && next == Next.CHOOSE && manner.quickMoves && table.onlyOneWay() -> {
                    waiting = false
                    pause(240)
                    Act.Choose(table.options.first())
                }
                // A real die needs a hand, also when it rolls for a phone player.
                who.person || (table.ownDice && next == Next.ROLL) -> {
                    // What just happened stays readable for a moment, then the line says whose turn it is.
                    val quick = if (news.isEvent()) withTimeoutOrNull(1500) { acts.receive() } else null
                    if (quick == null && news.isEvent()) news = idle(table)
                    quick ?: acts.receive()
                }
                else -> {
                    val asked = withTimeoutOrNull((if (next == Next.ROLL) 900 * pace else 520 * pace).toLong()) { acts.receive() }
                    when {
                        asked == Act.Back -> asked
                        next == Next.ROLL -> Act.Roll
                        else -> Act.Choose(withContext(Dispatchers.Default) { table.phoneChoice() })
                    }
                }
            }
            waiting = false
            tip = null
            when (act) {
                is Act.Roll -> if (next == Next.ROLL && !table.ownDice) perform(table.roll())
                is Act.Own -> if (next == Next.ROLL && table.ownDice && act.values.size == table.diceNeeded) perform(table.roll(act.values))
                is Act.Choose -> if (next == Next.CHOOSE && act.option in table.options) perform(table.choose(act.option))
                is Act.Back -> if (table.mayTakeBack) {
                    table = table.takeBack()
                    save(table)
                    feel.nudge()
                    news = null
                    settle(260)
                }
            }
        }
    }

    /** One option, or several pieces that stand on the same place, such as four in their corner. */
    private fun Table.onlyOneWay(): Boolean = options.size == 1 || ludo?.let { g -> options.map { g.sides[g.turn].steps[it] }.distinct().size == 1 } == true

    private fun News?.isEvent() = this != null && this !is News.Turn && this !is News.Choose && this !is News.ChooseDie && this !is News.Thinks && this !is News.Tip

    private fun idle(t: Table): News? = when {
        t.over -> null
        t.next == Next.CHOOSE && t.climb != null -> News.ChooseDie(t.turn)
        t.next == Next.CHOOSE -> News.Choose(t.turn, t.ludo?.die ?: 0)
        else -> News.Turn(t.turn)
    }

    private suspend fun perform(result: Pair<Table, List<Event>>) {
        val (after, events) = result
        val before = table
        save(after)
        val rolled = events.firstOrNull() as? Event.Rolled
        if (rolled != null) toss(rolled)
        table = after
        for (event in events) act(before, event)
        settle(150)
    }

    private suspend fun toss(event: Event.Rolled) {
        val dish = dishes[event.side]
        dish.values = listOfNotNull(event.value, event.second)
        feel.rattle()
        glide(620, LinearEasing) { t ->
            dish.spin = (1f - t) * (1f - t)
            dish.lift = abs(sin(t * PI.toFloat() * 2.5f)) * (1f - t) * .9f
        }
        dish.spin = 0f
        dish.lift = 0f
        feel.settle()
        pause(200)
    }

    private suspend fun glide(millis: Int, easing: Easing = FastOutSlowInEasing, step: (Float) -> Unit) {
        animate(0f, 1f, animationSpec = tween((millis * pace).toInt().coerceAtLeast(1), easing = easing)) { t, _ -> step(t) }
        step(1f)
    }

    private suspend fun Pose.hop(to: Point, millis: Int, high: Float = .55f, turns: Float = 0f) {
        val fromX = x
        val fromY = y
        glide(millis, LinearEasing) { t ->
            x = fromX + (to.x - fromX) * t
            y = fromY + (to.y - fromY) * t
            lift = sin(t * PI.toFloat()) * high
            squash = if (t > .82f) (t - .82f) / .18f * .5f else 0f
            tilt = turns * 360f * t
        }
        lift = 0f
        tilt = 0f
        squash = 0f
    }

    private suspend fun shower(x: Float, y: Float, side: Int, millis: Int = 700) {
        val s = Shower(x, y, side)
        showers += s
        glide(millis, LinearOutSlowInEasing) { s.t = it }
        showers -= s
    }

    private suspend fun act(before: Table, event: Event) {
        val colour = table.colour(event.side)
        when (event) {
            is Event.Rolled -> Unit
            is Event.Stuck -> {
                news = News.Stuck(event.side, dishes[event.side].values.firstOrNull() ?: 0)
                feel.nudge()
                pause(780)
            }
            is Event.ThreeSixes -> {
                news = News.Sixes(event.side)
                feel.nudge()
                pause(1100)
            }
            is Event.Again -> if (news !is News.Caught && news !is News.Home) news = News.Again(event.side, event.why)
            is Event.Moved -> {
                val pose = poses[event.side][event.piece]
                pose.front = 100f
                pose.grow = 1f
                val out = event.from == Spot.YARD
                event.path.forEachIndexed { i, step ->
                    pose.hop(LudoLayout.place(colour, event.piece, step), if (out) 330 else 150, if (out) 1.1f else .5f)
                    feel.hop(i)
                }
                pause(50)
            }
            is Event.Caught -> {
                news = News.Caught(event.side, event.victim, event.to == Spot.START)
                feel.caught()
                val pose = poses[event.victim][event.piece]
                pose.front = 101f
                pose.hop(LudoLayout.place(table.colour(event.victim), event.piece, event.to), 620, 2.4f, 1f)
                feel.settle()
                pause(120)
            }
            is Event.Home -> {
                news = News.Home(event.side)
                feel.home()
                shower(7.5f, 7.5f, colour)
            }
            is Event.Finished -> {
                news = News.Done(event.side, event.place)
                feel.win()
                val place = if (before.climb != null) HillLayout.middle(checkNotNull(hill), checkNotNull(hill).last) else Point(7.5f, 7.5f)
                shower(place.x, place.y, colour, 1300)
            }
            is Event.Walked -> {
                val pose = poses[event.side][0]
                pose.front = 100f
                pose.grow = 1f
                event.path.forEachIndexed { i, square ->
                    pose.hop(HillLayout.middle(checkNotNull(hill), square), 190, .5f)
                    feel.hop(i)
                }
                pause(90)
            }
            is Event.Climbed -> {
                news = News.Up(event.side, event.to)
                val pose = poses[event.side][0]
                val a = HillLayout.middle(checkNotNull(hill), event.from)
                val b = HillLayout.middle(checkNotNull(hill), event.to)
                val rungs = ((a.y - b.y) * 1.6f).toInt().coerceIn(3, 11)
                for (i in 1..rungs) {
                    val t = i.toFloat() / rungs
                    feel.rung(i)
                    pose.hop(Point(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t), 125, .22f)
                }
                feel.home()
                shower(b.x, b.y, colour, 520)
            }
            is Event.Slid -> {
                news = News.Down(event.side, event.to)
                val pose = poses[event.side][0]
                val board = checkNotNull(hill)
                val tail = board.snakes.getValue(event.from)
                val part = if (tail == event.to) 1f else .5f
                val length = event.from - event.to
                feel.slide()
                glide(620 + length * 11, FastOutSlowInEasing) { t ->
                    val at = HillLayout.snake(board, event.from, tail, t * part)
                    val ahead = HillLayout.snake(board, event.from, tail, (t * part + .03f).coerceAtMost(1f))
                    pose.x = at.x
                    pose.y = at.y
                    pose.tilt = ((ahead.x - at.x) * 90f).coerceIn(-32f, 32f) * (1f - t)
                }
                pose.tilt = 0f
                pose.hop(HillLayout.middle(board, event.to), 160, .3f)
                feel.settle()
                pause(120)
            }
            is Event.Waited -> {
                news = News.Need(event.side, event.need)
                feel.nudge()
                pause(780)
            }
            is Event.Bumped -> {
                news = News.Bump(event.side, event.victim)
                feel.caught()
                poses[event.victim][0].hop(HillLayout.middle(checkNotNull(hill), event.to), 460, 1.2f)
                feel.settle()
            }
        }
    }

    private class Rest(val x: Float, val y: Float, val grow: Float)

    /** Where every piece stands when nothing moves. Pieces that share a square stand close and a little smaller. */
    private fun rest(t: Table): List<List<Rest>> {
        val spots: List<List<Point>> = t.ludo?.sides?.map { side -> side.steps.mapIndexed { i, step -> LudoLayout.place(side.colour, i, step) } }
            ?: t.climb!!.squares.mapIndexed { seat, square ->
                val middle = HillLayout.middle(Hill.of(t.climb!!.hill), square)
                listOf(if (square == 0) Point(middle.x + .45f + seat * .62f, middle.y + .62f) else middle)
            }
        val shared = spots.flatten().groupBy { it }
        val seen = HashMap<Point, Int>()
        return spots.mapIndexed { side, all ->
            all.mapIndexed { piece, p ->
                val n = shared.getValue(p).size
                val i = seen.merge(p, 1, Int::plus)!! - 1
                when {
                    n == 1 -> Rest(p.x, p.y, if (t.ludo?.sides?.get(side)?.steps?.get(piece) == Spot.YARD) 1.28f else 1f)
                    n == 2 -> Rest(p.x + (i - .5f) * .42f, p.y + (i - .5f) * .16f, .86f)
                    n <= 4 -> Rest(p.x + (i % 2 - .5f) * .46f, p.y + (i / 2 - .5f) * .34f, .74f)
                    else -> {
                        val at = i * 2 * PI.toFloat() / n
                        Rest(p.x + sin(at) * .36f, p.y - kotlin.math.cos(at) * .26f, .6f)
                    }
                }
            }
        }
    }

    private suspend fun settle(millis: Int) {
        val to = rest(table)
        val all = poses.flatMapIndexed { side, list -> list.mapIndexed { i, pose -> pose to to[side][i] } }
        val from = all.map { (p, _) -> Rest(p.x, p.y, p.grow) }
        if (all.withIndex().any { (i, it) -> abs(from[i].x - it.second.x) + abs(from[i].y - it.second.y) + abs(from[i].grow - it.second.grow) > .01f }) {
            glide(millis) { t ->
                all.forEachIndexed { i, (p, r) ->
                    p.x = from[i].x + (r.x - from[i].x) * t
                    p.y = from[i].y + (r.y - from[i].y) * t
                    p.grow = from[i].grow + (r.grow - from[i].grow) * t
                }
            }
        }
        for ((p, r) in all) p.front = r.y
    }
}
