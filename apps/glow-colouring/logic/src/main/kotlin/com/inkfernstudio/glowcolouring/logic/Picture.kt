package com.inkfernstudio.glowcolouring.logic

import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

@Serializable
enum class Act { FILL, STROKE, CLEAR }

/**
 * One thing a child did. Everything on a picture is a list of these, so undo, the replay and the tune all come
 * from the same place. [path] holds x and y in quarter units.
 */
@Serializable
data class Mark(
    val act: Act,
    val light: Int = 0,
    val region: Int = -1,
    val weave: Weave = Weave.PLAIN,
    val brush: Brush = Brush.GLOW,
    val nib: Nib = Nib.MIDDLE,
    val mirror: Mirror = Mirror.ONE,
    val path: List<Int> = emptyList(),
    val seed: Int = 0,
    /** Where the finger was, so that light spreads from there again in the replay. */
    val x: Int = 500,
    val y: Int = 500,
) {
    val spots: List<Spot> get() = (0 until path.size / 2).map { Spot(path[it * 2] / STEP, path[it * 2 + 1] / STEP) }

    val length: Float
        get() {
            val all = spots
            return (1 until all.size).fold(0f) { sum, i -> sum + hypot(all[i].x - all[i - 1].x, all[i].y - all[i - 1].y) }
        }

    companion object {
        const val STEP = 4f

        fun pack(spots: List<Spot>): List<Int> =
            spots.flatMap { listOf((it.x * STEP).roundToInt(), (it.y * STEP).roundToInt()) }
    }
}

/** A drawing on an empty night page, or one page of the book. [page] is empty for a drawing. */
@Serializable
data class Picture(
    val id: String,
    val page: String = "",
    val marks: List<Mark> = emptyList(),
    val undone: List<Mark> = emptyList(),
    val changed: Long = 0,
    /** Shape of the screen a drawing was made on, height for a width of 1000. */
    val tall: Int = 1000,
    val version: Int = 1,
) {
    val canUndo get() = marks.isNotEmpty()
    val canRedo get() = undone.isNotEmpty()

    /** What can still be seen: everything after the last clearing. */
    val visible: List<Mark> get() = marks.drop(marks.indexOfLast { it.act == Act.CLEAR } + 1)

    val blank get() = visible.isEmpty()

    fun add(mark: Mark, now: Long): Picture = copy(marks = marks + mark, undone = emptyList(), changed = now)

    /** Filling a shape again with what it already has changes nothing, so undo never seems to do nothing. */
    fun fill(region: Int, light: Int, weave: Weave, x: Int, y: Int, now: Long): Picture {
        if (region < 0) return this
        val last = visible.lastOrNull { it.region == region }
        if (last != null && last.act == Act.FILL && last.light == light && last.weave == weave) return this
        return add(Mark(Act.FILL, light, region, weave, x = x, y = y), now)
    }

    /** Clearing is a mark as well, so one tap on undo brings everything back. */
    fun clear(now: Long): Picture = if (blank) this else add(Mark(Act.CLEAR), now)

    fun undo(now: Long): Picture =
        if (marks.isEmpty()) this else copy(marks = marks.dropLast(1), undone = undone + marks.last(), changed = now)

    fun redo(now: Long): Picture =
        if (undone.isEmpty()) this else copy(marks = marks + undone.last(), undone = undone.dropLast(1), changed = now)

    /** The fill each region has now. */
    val fills: Map<Int, Mark> get() = visible.filter { it.act == Act.FILL }.associateBy { it.region }

    /** Regions with any light in them. A line drawn with a brush counts as much as a fill. */
    val lit: Set<Int>
        get() = visible.filter { it.region >= 0 && (it.act == Act.FILL || it.brush != Brush.DARK) }.map { it.region }.toSet()

    fun finished(page: Page): Boolean = lit.size >= page.regions.size
}
