package com.yonatankarp.reroll.dnd.grid

import kotlin.math.abs

/** One 5-foot square of a fight's grid, counted from the top left corner's 0, 0. */
data class Square(val x: Int, val y: Int) {
    init {
        require(x >= 0 && y >= 0) { "A square can't be at $x, $y" }
    }

    /** The feet between two squares: 5 a square, diagonals too. */
    fun feetTo(other: Square): Int = maxOf(abs(x - other.x), abs(y - other.y)) * SQUARE_FEET

    /** The square so many columns and rows away, unless that is off the grid's top or left edge. */
    internal fun step(dx: Int, dy: Int): Square? = if (x + dx >= 0 && y + dy >= 0) Square(x + dx, y + dy) else null
}

internal const val SQUARE_FEET = 5

/** The eight steps to a neighbouring square (and the one that stays put), in the order the game tries them. */
internal val STEPS = (-1..1).flatMap { dx -> (-1..1).map { dy -> dx to dy } }
