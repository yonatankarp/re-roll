package com.yonatankarp.reroll.dnd.grid

import com.yonatankarp.reroll.kernel.system.ActorId

/** How many squares a fight's grid is across and down: at least one each way. */
data class GridSize(val width: Int, val height: Int) {
    init {
        require(width >= 1 && height >= 1) { "A grid can't be $width by $height squares" }
    }

    operator fun contains(square: Square): Boolean = square.x < width && square.y < height

    /** The square nearest to [from] that is not [taken], [from] itself first; null when the grid has none left. */
    fun nearestOpen(from: Square, taken: Set<Square>): Square? {
        val seen = mutableSetOf(from)
        val queue = ArrayDeque(listOf(from))
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            if (next !in taken) return next
            for ((dx, dy) in STEPS) {
                val square = next.step(dx, dy) ?: continue
                if (square in this && seen.add(square)) queue += square
            }
        }
        return null
    }

    /**
     * Puts each creature on the start square listed for it, and one whose square is [taken] or that has none listed on
     * the open square nearest the last one listed. A creature the grid has no room left for gets no square.
     */
    fun place(ids: List<ActorId>, starts: List<Square>, taken: Set<Square>): Map<ActorId, Square> {
        val filled = taken.toMutableSet()
        val positions = mutableMapOf<ActorId, Square>()
        ids.forEachIndexed { index, id ->
            val listed = starts.getOrNull(index)?.takeIf { it !in filled }
            val square = listed ?: nearestOpen(starts.lastOrNull() ?: Square(0, 0), filled) ?: return@forEachIndexed
            positions[id] = square
            filled += square
        }
        return positions
    }
}
