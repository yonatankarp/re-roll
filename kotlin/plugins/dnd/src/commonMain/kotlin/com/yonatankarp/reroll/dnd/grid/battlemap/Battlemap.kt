package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.STEPS
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * A fight's map: the ground, the squares each side starts on, and the [picture] it is cropped from, which the fog of
 * war counts the party's sight on (null: a map with no picture, fought with nothing hidden). Built only by
 * [Battlemap.of].
 */
class Battlemap private constructor(
    val terrain: Terrain,
    private val partyStarts: List<Square>,
    internal val monsterStarts: List<Square>,
    val picture: Picture?,
) {
    enum class Side { Party, Monsters }

    /** Something wrong with a map as it was written. */
    sealed interface Finding {
        /** A map is 2 to 60 squares across. */
        data class ColumnsOutOfRange(val columns: Int) : Finding

        /** A map is 2 to 60 squares down. */
        data class RowsOutOfRange(val rows: Int) : Finding

        /** The row at [row], counted from 0, uses a code that is none of # . ~ h t d x w. */
        data class UnknownCode(val row: Int) : Finding

        data class NoStarts(val side: Side) : Finding

        data class WrongRowCount(val written: Int, val rows: Int) : Finding

        data class WrongRowLength(val row: Int, val written: Int, val columns: Int) : Finding

        /** A start square that is off the map or in a wall. */
        data class StartNotOpen(val side: Side, val square: Square) : Finding

        /** The party can't walk from its first start square to beside any monster's. */
        data object MonstersOutOfReach : Finding
    }

    sealed interface Result {
        class Built internal constructor(val battlemap: Battlemap) : Result

        /** Never without a finding. */
        class Refused internal constructor(val findings: List<Finding>) : Result
    }

    /** The party on its start squares, then the monsters on theirs, each on what the walls and the others leave. */
    fun place(party: List<ActorId>, monsters: List<ActorId>): Placement {
        val walls = terrain.walls.squares
        val placed = Placement.onMap(terrain.grid, party, partyStarts, walls)
        val others = Placement.onMap(terrain.grid, monsters, monsterStarts, walls + placed.values)
        return Placement(terrain.grid, placed + others)
    }

    companion object {
        /**
         * Reads a map from one string per row and one code per square: # a wall, ~ difficult terrain, h half cover,
         * t three-quarters cover, d Dim Light, x Darkness, and . w ground that is open as far as walking and cover go (d
         * and x too), cropped from [picture] if it has one. Gives the map, or everything wrong with it, in the order it is
         * checked. Whether the party can walk to the monsters is asked only of a map 2 to 60 squares each way.
         */
        fun of(
            columns: Int,
            rows: Int,
            codes: List<String>,
            party: List<Square>,
            monsters: List<Square>,
            picture: Picture? = null,
        ): Result {
            fun open(square: Square) =
                square.x < columns && square.y < rows && codes.getOrNull(square.y)?.getOrNull(square.x) != '#'
            val findings = buildList {
                if (columns !in SIZES) add(Finding.ColumnsOutOfRange(columns))
                if (rows !in SIZES) add(Finding.RowsOutOfRange(rows))
                codes.forEachIndexed { row, text -> if (!text.all { it in CODES }) add(Finding.UnknownCode(row)) }
                if (party.isEmpty()) add(Finding.NoStarts(Side.Party))
                if (monsters.isEmpty()) add(Finding.NoStarts(Side.Monsters))
                if (codes.size != rows) add(Finding.WrongRowCount(codes.size, rows))
                codes.forEachIndexed { row, text ->
                    if (text.length != columns) add(Finding.WrongRowLength(row, text.length, columns))
                }
                party.filterNot(::open).forEach { add(Finding.StartNotOpen(Side.Party, it)) }
                monsters.filterNot(::open).forEach { add(Finding.StartNotOpen(Side.Monsters, it)) }
                // A map of the wrong size is not walked: squares past the written rows count as open, so one far
                // too big would be walked for ever.
                val first = party.firstOrNull().takeIf { columns in SIZES && rows in SIZES }
                if (first != null && open(first) && !besideAny(walkable(first, ::open), monsters)) {
                    add(Finding.MonstersOutOfReach)
                }
            }
            if (findings.isNotEmpty()) return Result.Refused(findings)
            fun marked(code: Char) = codes.flatMapIndexed { y, text ->
                text.mapIndexedNotNull { x, cell -> if (cell == code) Square(x, y) else null }
            }.toSet()
            val terrain = Terrain(
                GridSize(columns, rows), Walls(marked('#'), emptySet()),
                difficult = marked('~'), half = marked('h'), threeQuarters = marked('t'), dim = marked('d'),
                dark = marked('x'),
            )
            return Result.Built(Battlemap(terrain, party.toList(), monsters.toList(), picture))
        }
    }
}

private val SIZES = 2..60
private const val CODES = "#.~htdxw"

/** Every square that can be walked to from [first] through open squares, corners and all. */
private fun walkable(first: Square, open: (Square) -> Boolean): Set<Square> {
    val reached = mutableSetOf(first)
    val queue = ArrayDeque(listOf(first))
    while (queue.isNotEmpty()) {
        val next = queue.removeFirst()
        for ((dx, dy) in STEPS) {
            val square = next.step(dx, dy) ?: continue
            if (open(square) && reached.add(square)) queue += square
        }
    }
    return reached
}

private fun besideAny(reached: Set<Square>, monsters: List<Square>): Boolean =
    monsters.any { monster -> STEPS.any { (dx, dy) -> monster.step(dx, dy) in reached } }
