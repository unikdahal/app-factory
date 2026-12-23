package com.inkfernstudio.balloonbubblepop.logic

import kotlinx.serialization.Serializable

enum class Page { GARDEN, WATER, SKY, NIGHT }

/** Forty stickers. Every letter of the alphabet belongs to one of them, so the letters sky has a picture for each. */
enum class Sticker(val page: Page, val letter: Char? = null) {
    APPLE(Page.GARDEN, 'A'), BUTTERFLY(Page.GARDEN, 'B'), LADYBIRD(Page.GARDEN, 'L'), SNAIL(Page.GARDEN, 'S'), MUSHROOM(Page.GARDEN, 'M'),
    VIOLET(Page.GARDEN, 'V'), QUEEN_BEE(Page.GARDEN, 'Q'), HEDGEHOG(Page.GARDEN, 'H'), RABBIT(Page.GARDEN), EGG(Page.GARDEN, 'E'),
    CRAB(Page.WATER, 'C'), FISH(Page.WATER, 'F'), JELLYFISH(Page.WATER, 'J'), OCTOPUS(Page.WATER, 'O'), TURTLE(Page.WATER, 'T'),
    WHALE(Page.WATER, 'W'), DUCK(Page.WATER, 'D'), SHELL(Page.WATER), STARFISH(Page.WATER), FROG(Page.WATER),
    RAINBOW(Page.SKY, 'R'), KITE(Page.SKY, 'K'), UMBRELLA(Page.SKY, 'U'), NEST(Page.SKY, 'N'), BIRD(Page.SKY),
    SUN(Page.SKY), CLOUD(Page.SKY), AIR_BALLOON(Page.SKY), ICE_CREAM(Page.SKY, 'I'), GRAPES(Page.SKY, 'G'),
    MOON(Page.NIGHT), STAR(Page.NIGHT), PLANET(Page.NIGHT, 'P'), OWL(Page.NIGHT), ROCKET(Page.NIGHT),
    LANTERN(Page.NIGHT), CAT(Page.NIGHT), FOX(Page.NIGHT, 'X'), YARN(Page.NIGHT, 'Y'), ZEBRA(Page.NIGHT, 'Z'),
    ;

    companion object {
        /** The picture for a letter, 0 for A. */
        fun forLetter(index: Int): Sticker = entries.first { it.letter == 'A' + index }
        fun on(page: Page): List<Sticker> = entries.filter { it.page == page }
    }
}

enum class Loudness(val gain: Float) { OFF(0f), SOFT(0.45f), FULL(1f) }

enum class Letters { CAPITAL, SMALL, BOTH }

@Serializable
data class Settings(
    val sound: Loudness = Loudness.SOFT,
    val voice: Boolean = true,
    val overMusic: Boolean = false,
    val buzz: Boolean = true,
    val calm: Boolean = false,
    val pace: Pace = Pace.NORMAL,
    val letters: Letters = Letters.CAPITAL,
    val upTo: Int = 10,
    /** Minutes of play until the sun has set. 0 lets the days go round. */
    val sunset: Int = 0,
) {
    val rules: Rules get() = Rules(pace, upTo)
}

/** A sticker on a page. The place is a share of the page, so it fits any phone. */
@Serializable
data class Stuck(val sticker: Sticker, val x: Float, val y: Float, val flipped: Boolean = false)

/** One page of the book, and the way back. */
@Serializable
data class Sheet(val stuck: List<Stuck> = emptyList(), val past: List<List<Stuck>> = emptyList()) {
    private fun next(items: List<Stuck>) = Sheet(items, (past + listOf(stuck)).takeLast(UNDO_STEPS))

    private fun Stuck.at(x: Float, y: Float) = copy(x = x.coerceIn(0f, 1f), y = y.coerceIn(0f, 1f))

    /** The page holds forty. After that the oldest one makes room, and undo brings it back. */
    fun put(sticker: Sticker, x: Float, y: Float): Sheet = next((stuck + Stuck(sticker, 0f, 0f).at(x, y)).takeLast(MOST))

    /** The one that is moved comes to the front. */
    fun move(index: Int, x: Float, y: Float): Sheet {
        val item = stuck.getOrNull(index) ?: return this
        return next(stuck.filterIndexed { i, _ -> i != index } + item.at(x, y))
    }

    fun flip(index: Int): Sheet {
        val item = stuck.getOrNull(index) ?: return this
        return next(stuck.mapIndexed { i, s -> if (i == index) item.copy(flipped = !item.flipped) else s })
    }

    fun take(index: Int): Sheet = if (index in stuck.indices) next(stuck.filterIndexed { i, _ -> i != index }) else this

    fun undo(): Sheet = if (past.isEmpty()) this else Sheet(past.last(), past.dropLast(1))

    companion object {
        const val MOST = 40
        const val UNDO_STEPS = 24
    }
}

/** Everything that is kept. Progress comes only from playing. */
@Serializable
data class Journey(
    val version: Int = 1,
    val seed: Long = 20261222,
    val pops: Int = 0,
    val sinceGift: Int = 0,
    val earned: List<Sticker> = emptyList(),
    val sheets: Map<Page, Sheet> = emptyMap(),
    val settings: Settings = Settings(),
    val skies: Map<Place, Sky> = emptyMap(),
) {
    /** How many whole days, morning to night, have been played. */
    val days: Int get() = pops / Light.POPS_A_DAY

    /** Pops until the next sticker comes: 8 for the first, then a little longer each time. */
    val giftAfter: Int get() = 8 + 4 * earned.size

    val giftReady: Boolean get() = sinceGift >= giftAfter && earned.size < Sticker.entries.size

    /** The sticker that comes next. It changes page each time, so every page starts early. */
    fun nextSticker(): Sticker? {
        val left = Sticker.entries.filter { it !in earned }
        val d = Dice(seed * 31 + earned.size)
        val pages = Page.entries.indices.map { Page.entries[(earned.size + it) % Page.entries.size] }
        val here = pages.map { page -> left.filter { it.page == page } }.firstOrNull { it.isNotEmpty() } ?: return null
        return here[d.below(here.size)]
    }

    fun popped(drifter: Drifter): Journey {
        val counted = copy(pops = pops + 1, sinceGift = sinceGift + 1)
        val sticker = drifter.sticker ?: return counted
        return counted.copy(earned = if (sticker in earned) earned else earned + sticker, sinceGift = 0)
    }

    fun sheet(page: Page): Sheet = sheets[page] ?: Sheet()
    fun with(page: Page, sheet: Sheet): Journey = copy(sheets = sheets + (page to sheet))

    /** Start again keeps what a grown-up has set. */
    fun fresh(): Journey = Journey(seed = seed + 1, settings = settings)
}

/** The time of day. 0 is dawn, then morning, noon, late afternoon, sunset, dusk and night at 6. At 7 it's dawn again. */
object Light {
    const val KEYS = 7
    const val NIGHT = 6f
    const val POPS_A_DAY = 84

    fun ofPops(pops: Int): Float = (pops % POPS_A_DAY) * KEYS.toFloat() / POPS_A_DAY

    /** With a sunset set by a grown-up, the light follows the clock: dawn at first, night when the time is up. */
    fun ofClock(played: Long, minutes: Int): Float = if (minutes <= 0) 0f else (NIGHT * played / (minutes * 60_000f)).coerceIn(0f, NIGHT)

    fun isBedtime(played: Long, minutes: Int): Boolean = minutes > 0 && played >= minutes * 60_000L

    /** In the phone's dark mode the day keeps to its softer half, from sunset to night. */
    fun dimmed(light: Float): Float = 4f + 2f * (if (light <= NIGHT) light / NIGHT else (KEYS - light) / (KEYS - NIGHT))
}
