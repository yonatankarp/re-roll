package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId

/** Where a fight begins: its grid and each creature's square on it. */
class Placement internal constructor(val grid: GridSize, val positions: Map<ActorId, Square>) {
    companion object {
        /** [grid] with each creature on its square of [positions], or none when a square lies off the grid. */
        fun parse(grid: GridSize, positions: Map<ActorId, Square>): Placement? =
            if (positions.values.all { it in grid }) Placement(grid, positions.toMap()) else null

        /**
         * Puts each creature on the start square listed for it, and one whose square is [taken] or that has none
         * listed on the open square nearest the last one listed. A creature the grid has no room left for gets no
         * square.
         */
        internal fun onMap(
            grid: GridSize,
            ids: List<ActorId>,
            starts: List<Square>,
            taken: Set<Square>,
        ): Map<ActorId, Square> {
            val filled = taken.toMutableSet()
            val positions = mutableMapOf<ActorId, Square>()
            ids.forEachIndexed { index, id ->
                val listed = starts.getOrNull(index)?.takeIf { it !in filled }
                val square = listed
                    ?: grid.nearestOpen(starts.lastOrNull() ?: Square(0, 0), filled)
                    ?: return@forEachIndexed
                positions[id] = square
                filled += square
            }
            return positions
        }

        /**
         * The enemies along the top and the party along the bottom, 30 feet apart, six to a row with a square between
         * neighbours, each row centred. A side's later rows go behind its first.
         */
        fun sides(party: List<ActorId>, enemies: List<ActorId>): Placement {
            val widest = minOf(PER_ROW, maxOf(party.size, enemies.size, 1))
            val width = maxOf(10, widest * 2 + 2)
            val enemyRows = rowsOf(enemies.size)
            val height = 1 + enemyRows + ROWS_APART - 1 + rowsOf(party.size) + 1
            fun place(ids: List<ActorId>, firstRow: Int, step: Int) = ids.mapIndexed { index, id ->
                val row = index / PER_ROW
                val inRow = minOf(PER_ROW, ids.size - row * PER_ROW)
                val left = (width - (inRow * 2 - 1)) / 2
                id to Square(left + index % PER_ROW * 2, firstRow + row * step)
            }
            val positions = place(enemies, enemyRows, -1) + place(party, enemyRows + ROWS_APART, 1)
            return Placement(GridSize(width, height), positions.toMap())
        }
    }
}

private const val PER_ROW = 6
private const val ROWS_APART = 6

private fun rowsOf(count: Int): Int = maxOf(1, (count + PER_ROW - 1) / PER_ROW)
