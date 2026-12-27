package com.yonatankarp.reroll.dnd.grid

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

    /** Where an area that starts at a creature on [origin] can be aimed: its neighbours, clockwise from north. */
    fun aimsAround(origin: Square): List<Square> =
        Direction.entries.mapNotNull { origin.step(it.dx, it.dy) }.filter { it in this }

    /** Where an area cast up to [feet] away from [origin] can be aimed: row by row from the top. */
    fun aimsWithin(origin: Square, feet: Int): List<Square> =
        (0 until height).flatMap { y -> (0 until width).map { x -> Square(x, y) } }.filter { origin.feetTo(it) <= feet }
}
