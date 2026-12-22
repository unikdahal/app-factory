package com.inkfernstudio.twoplayerpack.logic

import kotlinx.serialization.Serializable

/** The two seats. Ember sits at the near edge of the phone, Indigo at the far one. */
@Serializable
enum class Side {
    EMBER,
    INDIGO;

    val other: Side get() = if (this == EMBER) INDIGO else EMBER
}

@Serializable
enum class Game(val sizes: List<Int>) {
    /** Cells along one edge. */
    TICTACTOE(listOf(3, 4, 5)),

    /** Boxes along one edge. */
    DOTS(listOf(4, 5, 6)),

    /** Columns. There is always one row fewer. */
    FOUR(listOf(7, 8)),

    /** Points that win. */
    PONG(listOf(5, 7, 11)),
}

/** A turn-based game at one moment. It never changes: [play] returns the next one. */
sealed interface Position {
    val turn: Side
    val moves: List<Int>
    val over: Boolean

    /** Null while playing, and after a draw. */
    val winner: Side?

    /** The cells of the winning line, for games that have one. */
    val line: List<Int>

    fun legal(): List<Int>

    fun play(move: Int): Position
}

fun newPosition(game: Game, size: Int, first: Side): Position {
    require(size in game.sizes) { "$game has no size $size" }
    return when (game) {
        Game.TICTACTOE -> TicTacToe(size, first)
        Game.DOTS -> Dots(size, first)
        Game.FOUR -> Four(size, first)
        Game.PONG -> error("Pong isn't played in turns")
    }
}

fun replay(game: Game, size: Int, first: Side, moves: List<Int>): Position =
    moves.fold(newPosition(game, size, first)) { position, move -> position.play(move) }

/** Three in a row on 3x3, four in a row on the larger boards. A move is a cell, row by row from the top left. */
class TicTacToe private constructor(
    val size: Int,
    val cells: List<Side?>,
    override val turn: Side,
    override val moves: List<Int>,
) : Position {
    constructor(size: Int, first: Side) : this(size, List(size * size) { null }, first, emptyList())

    override val line: List<Int> =
        lines(size).firstOrNull { l -> cells[l[0]] != null && l.all { cells[it] == cells[l[0]] } }?.toList().orEmpty()
    override val winner: Side? = line.firstOrNull()?.let { cells[it] }
    override val over: Boolean = winner != null || cells.none { it == null }

    override fun legal(): List<Int> = if (over) emptyList() else cells.indices.filter { cells[it] == null }

    override fun play(move: Int): TicTacToe {
        require(!over && move in cells.indices && cells[move] == null) { "$move can't be played" }
        return TicTacToe(size, cells.toMutableList().also { it[move] = turn }, turn.other, moves + move)
    }

    companion object {
        fun need(size: Int): Int = minOf(size, 4)

        private val cache = (3..5).associateWith { buildLines(it) }

        internal fun lines(size: Int): List<IntArray> = cache.getValue(size)

        private fun buildLines(size: Int): List<IntArray> {
            val need = need(size)
            val found = mutableListOf<IntArray>()
            for (row in 0 until size) for (col in 0 until size) {
                for ((dr, dc) in listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)) {
                    val endRow = row + dr * (need - 1)
                    val endCol = col + dc * (need - 1)
                    if (endRow < size && endCol in 0 until size) {
                        found += IntArray(need) { (row + dr * it) * size + col + dc * it }
                    }
                }
            }
            return found
        }
    }
}

/**
 * Draw a line between two neighbouring dots. Whoever closes a box owns it and goes again.
 * A move is a line: first all horizontal ones, row by row, then all vertical ones, row by row.
 */
class Dots private constructor(
    val size: Int,
    val lines: List<Side?>,
    val boxes: List<Side?>,
    override val turn: Side,
    override val moves: List<Int>,
) : Position {
    constructor(size: Int, first: Side) :
        this(size, List(2 * size * (size + 1)) { null }, List(size * size) { null }, first, emptyList())

    override val over: Boolean = lines.none { it == null }
    override val line: List<Int> = emptyList()
    override val winner: Side? = when {
        !over -> null
        score(Side.EMBER) > score(Side.INDIGO) -> Side.EMBER
        score(Side.EMBER) < score(Side.INDIGO) -> Side.INDIGO
        else -> null
    }

    fun score(side: Side): Int = boxes.count { it == side }

    override fun legal(): List<Int> = lines.indices.filter { lines[it] == null }

    override fun play(move: Int): Dots {
        require(move in lines.indices && lines[move] == null) { "$move can't be played" }
        val drawn = lines.toMutableList().also { it[move] = turn }
        val closed = boxesOf(size, move).filter { box -> linesOf(size, box).all { drawn[it] != null } }
        val owners = boxes.toMutableList().also { owned -> closed.forEach { owned[it] = turn } }
        return Dots(size, drawn, owners, if (closed.isEmpty()) turn.other else turn, moves + move)
    }

    companion object {
        fun horizontal(size: Int): Int = size * (size + 1)

        /** The free line closest to a finger. One unit is the side of a box, and 0, 0 is the first dot. */
        fun nearest(board: Dots, x: Float, y: Float): Int? = board.legal().minByOrNull { line ->
            val across = horizontal(board.size)
            val flat = line < across
            val row = if (flat) line / board.size else (line - across) / (board.size + 1)
            val col = if (flat) line % board.size else (line - across) % (board.size + 1)
            val dx = x - col - if (flat) 0.5f else 0f
            val dy = y - row - if (flat) 0f else 0.5f
            dx * dx + dy * dy
        }

        /** Top, bottom, left, right. */
        fun linesOf(size: Int, box: Int): IntArray {
            val row = box / size
            val col = box % size
            val left = horizontal(size) + row * (size + 1) + col
            return intArrayOf(row * size + col, (row + 1) * size + col, left, left + 1)
        }

        /** The one or two boxes that touch a line. */
        fun boxesOf(size: Int, line: Int): List<Int> {
            val across = horizontal(size)
            return if (line < across) {
                val row = line / size
                val col = line % size
                listOfNotNull(((row - 1) * size + col).takeIf { row > 0 }, (row * size + col).takeIf { row < size })
            } else {
                val row = (line - across) / (size + 1)
                val col = (line - across) % (size + 1)
                listOfNotNull((row * size + col - 1).takeIf { col > 0 }, (row * size + col).takeIf { col < size })
            }
        }
    }
}

/** Drop a stone into a column. Four in a line wins. A move is a column. Cells count from the bottom left, row by row. */
class Four private constructor(
    val columns: Int,
    internal val ember: Long,
    internal val indigo: Long,
    override val turn: Side,
    override val moves: List<Int>,
) : Position {
    constructor(columns: Int, first: Side) : this(columns, 0L, 0L, first, emptyList())

    val rows: Int get() = columns - 1

    override val line: List<Int> = winningCells()
    override val winner: Side? = line.firstOrNull()?.let { at(it % columns, it / columns) }
    override val over: Boolean = winner != null || moves.size == columns * rows

    fun at(column: Int, row: Int): Side? {
        val bit = 1L shl (column * columns + row)
        return when {
            ember and bit != 0L -> Side.EMBER
            indigo and bit != 0L -> Side.INDIGO
            else -> null
        }
    }

    fun height(column: Int): Int = (0 until rows).count { at(column, it) != null }

    override fun legal(): List<Int> = if (over) emptyList() else (0 until columns).filter { height(it) < rows }

    override fun play(move: Int): Four {
        require(!over && move in 0 until columns && height(move) < rows) { "$move can't be played" }
        val bit = 1L shl (move * columns + height(move))
        return Four(
            columns,
            if (turn == Side.EMBER) ember or bit else ember,
            if (turn == Side.INDIGO) indigo or bit else indigo,
            turn.other,
            moves + move,
        )
    }

    private fun winningCells(): List<Int> {
        val mask = masks(columns).firstOrNull { ember and it == it || indigo and it == it } ?: return emptyList()
        return (0 until columns * rows).filter { mask and (1L shl ((it % columns) * columns + it / columns)) != 0L }
    }

    companion object {
        private val cache = Game.FOUR.sizes.associateWith { buildMasks(it) }

        /** Every line of four. Each column takes as many bits as there are columns, so its top bit is always empty. */
        internal fun masks(columns: Int): LongArray = cache.getValue(columns)

        private fun buildMasks(columns: Int): LongArray {
            val rows = columns - 1
            val found = mutableListOf<Long>()
            for (col in 0 until columns) for (row in 0 until rows) {
                for ((dc, dr) in listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)) {
                    if (col + dc * 3 < columns && row + dr * 3 in 0 until rows) {
                        found += (0..3).fold(0L) { m, i -> m or (1L shl ((col + dc * i) * columns + row + dr * i)) }
                    }
                }
            }
            return found.toLongArray()
        }
    }
}
