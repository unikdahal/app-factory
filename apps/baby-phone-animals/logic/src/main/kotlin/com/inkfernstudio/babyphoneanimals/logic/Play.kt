package com.inkfernstudio.babyphoneanimals.logic

import com.inkfernstudio.babyphoneanimals.logic.sound.Phrase
import kotlin.math.pow
import kotlin.random.Random
import kotlinx.serialization.Serializable

/** The twelve keys: nine that count, then a star, a flower and a heart where a telephone has *, 0 and #. */
object Keypad {
    const val KEYS = 12

    /** Semitones from middle C. Five notes to an octave, so any mash of fingers sounds like music. */
    private val steps = intArrayOf(-3, 0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24)

    /** How much faster than [com.inkfernstudio.babyphoneanimals.logic.sound.Effects.LOW] this key rings. */
    fun pitch(key: Int): Double {
        require(key in 1..KEYS) { "no key $key" }
        return 2.0.pow(steps[key - 1] / 12.0)
    }

    fun friend(key: Int): Animal {
        require(key in 1..KEYS) { "no key $key" }
        return Animal.entries[key - 1]
    }

    /** What the little window counts out: 1 to 9 beads, none for the three pictures. */
    fun beads(key: Int): Int = if (key in 1..9) key else 0
}

/** A number always reaches the same friend. That is the secret a child finds out. */
object PhoneBook {
    const val LONGEST = 9

    fun dial(before: List<Int>, key: Int): List<Int> = (before + key).takeLast(LONGEST)

    fun friend(number: List<Int>): Animal? = when {
        number.isEmpty() -> null
        number.size == 1 -> Keypad.friend(number[0])
        else -> Animal.entries[number.fold(7) { sum, key -> (sum * 13 + key) % 100_003 } % Animal.entries.size]
    }

    /** Without a number everyone gets a turn before anyone rings twice. */
    fun surprise(callsSoFar: Int): Animal {
        val size = Animal.entries.size
        val calls = callsSoFar.coerceAtLeast(0)
        fun order(round: Int) = Animal.entries.shuffled(Random(round * 97 + 5))
        val round = calls / size
        val order = order(round).toMutableList()
        // The first of a round is never the last of the one before.
        if (round > 0 && order.first() == order(round - 1).last()) order += order.removeAt(0)
        return order[calls % size]
    }
}

/** One thing that happens during a pretend call. */
sealed interface Turn {
    data class Say(val phrase: Phrase, val seed: Int) : Turn
    data object Voice : Turn
    /** The animal is quiet, tilts its head and lets the child talk. Nothing is recorded, there is no microphone. */
    data class Listen(val millis: Long) : Turn
}

/** A call goes: hello, a few turns of chatting and listening, goodbye. It always ends well, whatever is pressed. */
class CallScript(val animal: Animal, val seed: Int) {
    val turns: List<Turn> = buildList {
        val random = Random(seed)
        fun say(phrase: Phrase) = add(Turn.Say(phrase, random.nextInt(1000)))
        fun listen(base: Long) = add(Turn.Listen(base + random.nextLong(900)))
        say(Phrase.HELLO)
        add(Turn.Voice)
        listen(1800)
        repeat(2 + random.nextInt(2)) { round ->
            say(if ((round + random.nextInt(2)) % 2 == 0) Phrase.STORY else Phrase.QUESTION)
            listen(2300)
            if (random.nextInt(3) > 0) say(Phrase.LAUGH)
        }
        add(Turn.Voice)
        say(Phrase.BYE)
    }

    companion object {
        /** Rings this often, then the friend simply picks up. A child who only watches misses nothing. */
        const val RINGS = 3
    }
}

/** Old tunes that belong to everyone. Bars are numbered 0 to 7 from low C to high C, lengths are in beats. */
enum class Song(val beat: Long, notes: String) {
    /** "Ah! vous dirai-je, maman", French, 18th century. */
    STAR(430, "0 0 4 4 5 5 4- 3 3 2 2 1 1 0- 4 4 3 3 2 2 1- 4 4 3 3 2 2 1- 0 0 4 4 5 5 4- 3 3 2 2 1 1 0-"),

    /** "Mary Had a Little Lamb", Lowell Mason, 1830s. */
    LAMB(400, "2 1 0 1 2 2 2- 1 1 1- 2 4 4- 2 1 0 1 2 2 2 2 1 1 2 1 0-"),

    /** "Row, Row, Row Your Boat", American, 1852, in even beats. */
    BOAT(420, "0- 0- 0 1 2- 2 1 2 3 4- 7 7 4 4 2 2 0 0 4 3 2 1 0-"),

    /** "Ode to Joy", Ludwig van Beethoven, 1824. */
    SUN(400, "2 2 3 4 4 3 2 1 0 0 1 2 2 1 1- 2 2 3 4 4 3 2 1 0 0 1 2 1 0 0-"),

    /** "London Bridge", English, 18th century. */
    BRIDGE(400, "4 5 4 3 2 3 4- 1 2 3- 2 3 4- 4 5 4 3 2 3 4- 1- 4- 2 0-"),
    ;

    val bars: List<Int> = notes.split(" ").map { it[0] - '0' }
    val beats: List<Int> = notes.split(" ").map { it.length }

    /** Where the ladybird sits after [struck]. A different bar is just as good: it sounds, and she waits. */
    fun next(at: Int, struck: Int): Int = if (struck == bars[at]) (at + 1) % bars.size else at

    fun isLast(at: Int, struck: Int) = at == bars.lastIndex && struck == bars[at]
}

/** Johannes Brahms' cradle song, 1868, for the music box at bedtime. Each note is a bar and a length in beats. */
object Lullaby {
    const val BEAT = 520L
    private const val TUNE = "2 2 4-- 2 2 4-- 2 4 7- 6 5- 5 4-- 1 2 3- 1 1- 2 3-- 1 3 6 5 4- 6 7--- " +
        "0 0 7--- 5 3 4--- 2 0 3- 4 5- 4--- 0 0 7--- 5 3 4--- 2 0 3- 2 1- 0-----"
    val notes: List<Pair<Int, Int>> = TUNE.split(" ").map { (it[0] - '0') to it.length }
}

object Xylophone {
    const val BARS = 8
    private val scale = intArrayOf(0, 2, 4, 5, 7, 9, 11, 12)

    /** Compared with the lowest bar. */
    fun pitch(bar: Int): Double {
        require(bar in 0 until BARS) { "no bar $bar" }
        return 2.0.pow(scale[bar] / 12.0)
    }

    /** Which bar is under a finger, or null between and beside them. [along] and the result count from the low end. */
    fun barAt(along: Float, length: Float): Int? =
        if (length <= 0f || along < 0f || along >= length) null else (along / length * BARS).toInt()
}

/** Six pockets, six friends. Opening one is always right. */
@Serializable
data class Peek(val round: Int = 0, val open: Set<Int> = emptySet()) {
    val hidden: List<Animal> get() = Animal.entries.shuffled(Random(round * 41 + 3)).take(POCKETS)
    val everyoneFound get() = open.size == POCKETS

    fun tap(pocket: Int): Peek = if (pocket in 0 until POCKETS) copy(open = open + pocket) else this
    fun again(): Peek = Peek(round + 1)

    companion object {
        const val POCKETS = 6
    }
}

/** Stops play gently after a time that a grown-up chose. Only time on the screen counts. */
data class NapClock(val limitMinutes: Int, val playedMillis: Long = 0) {
    val asleep get() = limitMinutes > 0 && playedMillis >= limitMinutes * 60_000L

    /** From 0 to 1 over the last two minutes, while the light goes down. */
    val dusk: Float
        get() {
            if (limitMinutes <= 0) return 0f
            val left = limitMinutes * 60_000L - playedMillis
            return (1f - left / 120_000f).coerceIn(0f, 1f)
        }

    /** A long gap means the phone slept, not that anyone played. */
    fun tick(millis: Long): NapClock = copy(playedMillis = playedMillis + millis.coerceIn(0, 2_000))
}

@Serializable
data class Settings(
    val sound: Int = 2,
    val touch: Boolean = true,
    val numerals: Boolean = false,
    val calm: Boolean = false,
    val napMinutes: Int = 0,
) {
    /** 0 is silent. Even the loudest stays below full. */
    val gain: Float get() = floatArrayOf(0f, 0.28f, 0.55f, 0.9f)[sound.coerceIn(0, 3)]
}

/** Everything that is kept, as one file on the phone. */
@Serializable
data class Home(
    val version: Int = 1,
    val cares: Map<String, Int> = emptyMap(),
    val calls: Int = 0,
    val notes: Int = 0,
    val number: List<Int> = emptyList(),
    val friend: String = Animal.COW.name,
    val faces: Boolean = false,
    val room: String = "PHONE",
    val song: Int = -1,
    val peek: Peek = Peek(),
    val settings: Settings = Settings(),
) {
    fun caresFor(animal: Animal) = cares[animal.name] ?: 0
    fun hasBaby(animal: Animal) = caresFor(animal) >= BABY_AFTER
    val babies get() = Animal.entries.filter(::hasBaby)
    val met get() = Animal.entries.count { caresFor(it) > 0 }

    /** A stroke, a snack or a call. After enough of them a baby moves in, and it never leaves again. */
    fun care(animal: Animal): Home = copy(cares = cares + (animal.name to (caresFor(animal) + 1).coerceAtMost(1_000_000)))

    /** True for the one care that brings the baby. */
    fun bringsBaby(animal: Animal) = caresFor(animal) == BABY_AFTER - 1

    fun dialled(key: Int) = copy(number = PhoneBook.dial(number, key), notes = notes + 1)

    fun called(animal: Animal) = care(animal).copy(calls = calls + 1, number = emptyList())

    /** A grown-up's fresh start: friends and counts go, choices stay. */
    fun startAgain() = Home(settings = settings)

    companion object {
        const val BABY_AFTER = 6
        fun animal(name: String) = Animal.entries.find { it.name == name } ?: Animal.COW
    }
}
