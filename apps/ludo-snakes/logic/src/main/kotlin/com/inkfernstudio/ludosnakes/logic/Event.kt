package com.inkfernstudio.ludosnakes.logic

/** What happened, in order. The screen plays these one after another, so a piece always travels and never jumps. */
sealed interface Event {
    val side: Int

    data class Rolled(override val side: Int, val value: Int, val second: Int? = null) : Event
    data class Stuck(override val side: Int) : Event
    data class ThreeSixes(override val side: Int) : Event
    data class Again(override val side: Int, val why: Why) : Event
    data class Finished(override val side: Int, val place: Int) : Event

    // Ludo
    data class Moved(override val side: Int, val piece: Int, val from: Int, val path: List<Int>) : Event
    data class Caught(override val side: Int, val victim: Int, val piece: Int, val from: Int, val to: Int) : Event
    data class Home(override val side: Int, val piece: Int) : Event

    // Snakes and ladders
    data class Walked(override val side: Int, val path: List<Int>) : Event
    data class Climbed(override val side: Int, val from: Int, val to: Int) : Event
    data class Slid(override val side: Int, val from: Int, val to: Int) : Event
    data class Waited(override val side: Int, val need: Int) : Event
    data class Bumped(override val side: Int, val victim: Int, val from: Int, val to: Int) : Event
}
