package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.SQUARE_FEET
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.math.abs
import kotlin.math.sign

/**
 * The walls of a fight's map, square by square, with the corners opened between them. Walls don't keep a creature out
 * of their squares by themselves: what a mover can't enter is told apart, since a flier's is not a walker's.
 */
class Walls(squares: Set<Square>, openCorners: Set<Corner>) {
    /** The squares that are wall. */
    val squares: Set<Square> = squares.toSet()
    val openCorners: Set<Corner> = openCorners.toSet()

    /** The point where four squares meet: [x], [y] is the top left corner of the square at x, y. */
    data class Corner(val x: Int, val y: Int) {
        init {
            require(x >= 1 && y >= 1) { "Four squares don't meet at $x, $y" }
        }
    }

    /**
     * Whether the square at x, y is a wall. Past the [grid]'s edge counts as wall, since a map's rooms are drawn to its
     * crop: a line along the edge is stopped where the square inside it is wall. Only lines ask this: where
     * a creature can stand or move is told by the [squares] alone.
     */
    private fun at(grid: GridSize, x: Int, y: Int): Boolean =
        x < 0 || y < 0 || x >= grid.width || y >= grid.height || Square(x, y) in squares

    /**
     * Whether a straight line between two points where squares of the [grid] meet is stopped: it runs along a grid
     * line between two walls, or the map's edge and a wall, or passes, between its ends, through a corner where two
     * walls meet diagonally and that no one opened.
     */
    internal fun stops(grid: GridSize, ax: Int, ay: Int, bx: Int, by: Int): Boolean =
        alongWalls(grid, ax, ay, bx, by) || throughPinch(grid, ax, ay, bx, by)

    private fun alongWalls(grid: GridSize, ax: Int, ay: Int, bx: Int, by: Int): Boolean = when {
        ay == by -> (minOf(ax, bx) until maxOf(ax, bx)).any { x -> at(grid, x, ay - 1) && at(grid, x, ay) }
        ax == bx -> (minOf(ay, by) until maxOf(ay, by)).any { y -> at(grid, ax - 1, y) && at(grid, ax, y) }
        else -> false
    }

    private fun throughPinch(grid: GridSize, ax: Int, ay: Int, bx: Int, by: Int): Boolean {
        val dx = bx - ax
        val dy = by - ay
        if (dx == 0 || dy == 0) return false
        val steps = gcd(abs(dx), abs(dy))
        return (1 until steps).any { step ->
            val px = ax + dx / steps * step
            val py = ay + dy / steps * step
            // The line runs between the two squares it doesn't enter; both walls close it.
            val pinched = if (dx.sign == dy.sign) {
                at(grid, px, py - 1) && at(grid, px - 1, py)
            } else {
                at(grid, px - 1, py - 1) && at(grid, px, py)
            }
            pinched && Corner(px, py) !in openCorners
        }
    }

    /**
     * Whether the step from a square to its neighbour [to] is a diagonal between two walls that meet at a corner,
     * which would slip through a wall drawn as a diagonal line of squares. An opened corner lets it through.
     */
    internal fun cutsCorner(from: Square, to: Square): Boolean {
        require(from.feetTo(to) <= SQUARE_FEET) { "A step goes to a neighbouring square, not from $from to $to" }
        return from.x != to.x &&
            from.y != to.y &&
            Square(to.x, from.y) in squares &&
            Square(from.x, to.y) in squares &&
            Corner(maxOf(from.x, to.x), maxOf(from.y, to.y)) !in openCorners
    }

    override fun equals(other: Any?): Boolean =
        other is Walls && other.squares == squares && other.openCorners == openCorners

    override fun hashCode(): Int = listOf(squares, openCorners).hashCode()

    override fun toString(): String = "Walls(squares=$squares, openCorners=$openCorners)"
}

private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
