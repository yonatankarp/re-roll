package com.yonatankarp.reroll.dnd.grid

/** A square a creature can end its move on: what getting there costs, and the squares walked through, ending on it. */
class Reach internal constructor(val square: Square, val feet: Int, val path: List<Square>)

/**
 * Every square a creature at [start] can end a move of [feet] on, each at its cheapest and in the order found. It
 * can't enter [blocked] squares nor stop on [occupied] ones, entering a [difficult] square costs double, and it can't
 * cut a corner of the [walls] unless it can [squeeze].
 */
fun reachable(
    start: Square,
    feet: Int,
    grid: GridSize,
    walls: Walls,
    blocked: Set<Square>,
    occupied: Set<Square>,
    difficult: Set<Square>,
    squeeze: Boolean,
): List<Reach> {
    val cost = linkedMapOf(start to 0)
    val from = mutableMapOf<Square, Square>()
    // Cheapest first, from one bucket per 5 feet spent, since a square costs a multiple of 5 feet.
    val buckets = mutableListOf(mutableListOf(start))
    var bucket = 0
    while (bucket < buckets.size) {
        val spent = bucket * SQUARE_FEET
        for (at in buckets[bucket]) {
            for ((dx, dy) in STEPS) {
                val square = at.step(dx, dy) ?: continue
                if (square !in grid || square in blocked || (!squeeze && walls.cutsCorner(at, square))) continue
                val total = spent + if (square in difficult) SQUARE_FEET * 2 else SQUARE_FEET
                if (total > feet || total >= (cost[square] ?: Int.MAX_VALUE)) continue
                cost[square] = total
                from[square] = at
                while (buckets.size <= total / SQUARE_FEET) buckets += mutableListOf<Square>()
                buckets[total / SQUARE_FEET] += square
            }
        }
        bucket += 1
    }
    return cost.entries
        .filter { (square, spent) -> spent > 0 && square !in occupied }
        .map { (square, spent) ->
            Reach(square, spent, generateSequence(square) { from[it] }.toList().asReversed().drop(1))
        }
}
