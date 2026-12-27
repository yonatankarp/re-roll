package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.SQUARE_FEET
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round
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
     * Whether a straight line between two points on the [grid], where whole numbers are its lines, is stopped: it runs
     * along a grid line between two walls, or the map's edge and a wall, or passes, between its ends, through a corner
     * where two walls meet diagonally and that no one opened.
     */
    internal fun stops(grid: GridSize, ax: Double, ay: Double, bx: Double, by: Double): Boolean =
        alongWalls(grid, ax, ay, bx, by) || throughPinch(grid, ax, ay, bx, by)

    private fun alongWalls(grid: GridSize, ax: Double, ay: Double, bx: Double, by: Double): Boolean = when {
        ay == by && ay == floor(ay) -> squaresAlong(ax, bx).any { x -> at(grid, x, ay.toInt() - 1) && at(grid, x, ay.toInt()) }
        ax == bx && ax == floor(ax) -> squaresAlong(ay, by).any { y -> at(grid, ax.toInt() - 1, y) && at(grid, ax.toInt(), y) }
        else -> false
    }

    // The squares a stretch of a grid line from a to b runs beside, one on each side.
    private fun squaresAlong(a: Double, b: Double): IntRange = floor(minOf(a, b)).toInt() until ceil(maxOf(a, b)).toInt()

    private fun throughPinch(grid: GridSize, ax: Double, ay: Double, bx: Double, by: Double): Boolean {
        val dx = bx - ax
        val dy = by - ay
        if (dx == 0.0 || dy == 0.0) return false
        // Each whole x strictly between the ends where the line meets a whole y is a corner it passes through.
        return (ceil(minOf(ax, bx)).toInt()..floor(maxOf(ax, bx)).toInt()).any { px ->
            val t = (px - ax) / dx
            val y = ay + t * dy
            val py = round(y).toInt()
            // The line runs between the two squares it doesn't enter; both walls close it.
            val pinched = if (dx.sign == dy.sign) {
                at(grid, px, py - 1) && at(grid, px - 1, py)
            } else {
                at(grid, px - 1, py - 1) && at(grid, px, py)
            }
            t > 0 && t < 1 && abs(y - py) < ON_CORNER && pinched && Corner(px, py) !in openCorners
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

// How near a whole number a line's y must come for it to pass through a corner, well under any real offset.
private const val ON_CORNER = 1e-9
