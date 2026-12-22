package com.inkfernstudio.ludosnakes.logic

import java.security.MessageDigest
import kotlin.math.abs
import kotlinx.serialization.Serializable

/**
 * Dice that can be checked. Every roll of a game is settled before the first one is thrown: roll number n is worked
 * out from [secret], [word] and n, and from nothing else. Whose turn it is and what is on the board can't change it.
 *
 * The phone shows [seal], a fingerprint of the secret, before the players add their own [word]. So it can't pick a
 * secret that suits it, and nobody can work out the rolls. When the game is over the secret is shown, and any computer
 * can repeat the sum.
 */
@Serializable
data class DiceBox(val secret: String, val word: String = "", val open: Boolean = false) {
    /** [open] boxes have no secret: the daily table and the hill road give everybody the same dice on purpose. */
    val seal: String get() = sha256(secret)

    /** The face of roll [number], counted from 1. */
    fun face(number: Int): Int {
        require(number >= 1) { "rolls are counted from 1" }
        var round = 0
        while (true) {
            val hex = sha256(recipe(number) + if (round == 0) "" else "|$round")
            // 252 is the largest multiple of six in a byte. Larger ones are passed over, or low faces would come up more.
            for (at in hex.indices step 2) {
                val byte = hex.substring(at, at + 2).toInt(16)
                if (byte < 252) return byte % 6 + 1
            }
            round++
        }
    }

    /** What goes into the fingerprint for one roll, as a person would type it into another program. */
    fun recipe(number: Int): String = "$secret|$word|$number"

    companion object {
        fun sha256(text: String): String = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

        /** Players' words are kept short and in one case, so that they can be typed again later. */
        fun tidy(word: String): String = word.trim().lowercase().replace('|', ' ').replace(Regex("\\s+"), " ").take(24)
    }
}

/** One line of the dice book. [number] is null for a die that somebody rolled on the real table. */
@Serializable
data class Roll(val seat: Int, val value: Int, val number: Int? = null)

/** How often each face came up. */
@Serializable
data class Tally(val faces: List<Int> = List(6) { 0 }) {
    val total: Int get() = faces.sum()

    fun add(value: Int): Tally {
        require(value in 1..6) { "a die has faces 1 to 6, not $value" }
        return copy(faces = faces.mapIndexed { i, n -> if (i == value - 1) n + 1 else n })
    }

    operator fun plus(other: Tally): Tally = Tally(faces.zip(other.faces) { a, b -> a + b })

    fun share(value: Int): Float = if (total == 0) 0f else faces[value - 1].toFloat() / total

    /** Pearson's sum of squared distances from an even spread. */
    val spread: Double
        get() {
            if (total == 0) return 0.0
            val even = total / 6.0
            return faces.sumOf { (it - even) * (it - even) / even }
        }

    /**
     * With five degrees of freedom, fair dice stay under 9.24 nine times in ten and under 15.09 ninety-nine times in a
     * hundred. Under 30 rolls the sum says nothing, so we don't pretend.
     */
    val verdict: Verdict
        get() = when {
            total < 30 -> Verdict.TOO_FEW
            spread < 9.236 -> Verdict.EVEN
            spread < 15.086 -> Verdict.LUMPY
            else -> Verdict.RARE
        }

    companion object {
        fun of(rolls: Iterable<Roll>): Tally {
            val counts = IntArray(6)
            rolls.forEach { counts[it.value - 1]++ }
            return Tally(counts.toList())
        }

        /** A test run: the first [count] rolls of a box. */
        fun sample(box: DiceBox, count: Int): Tally {
            val counts = IntArray(6)
            for (n in 1..count) counts[box.face(n) - 1]++
            return Tally(counts.toList())
        }
    }
}

enum class Verdict { TOO_FEW, EVEN, LUMPY, RARE }

/** The rolls in [log] that don't match the box. Empty means every die was what the seal promised. */
fun DiceBox.mismatches(log: List<Roll>): List<Int> = log.mapNotNull { roll -> roll.number?.takeIf { face(it) != roll.value } }

/** Longest wait for a six by one seat, which is what people remember. */
fun droughts(log: List<Roll>, seat: Int): Int {
    var longest = 0
    var now = 0
    for (roll in log) if (roll.seat == seat) {
        now = if (roll.value == 6) 0 else now + 1
        longest = maxOf(longest, now)
    }
    return longest
}

/** A steady stream of small numbers from a text, for things that aren't dice, such as a phone player's whims. */
internal fun whim(key: String, below: Int): Int {
    require(below > 0)
    val hex = DiceBox.sha256(key).take(7)
    return abs(hex.toInt(16)) % below
}
