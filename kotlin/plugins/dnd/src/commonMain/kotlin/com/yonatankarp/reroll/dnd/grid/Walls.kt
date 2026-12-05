package com.yonatankarp.reroll.dnd.grid

import kotlin.math.abs
import kotlin.math.sign

/**
 * The walls of a fight's map, square by square, with the corners opened between them. Walls don't keep a creature out
 * of their squares by themselves: what a mover can't enter is told apart, since a flier's is not a walker's.
 */
class Walls(squares: Set<Square>, openCorners: Set<Corner>) {
    internal val squares = squares.toSet()
    val openCorners: Set<Corner> = openCorners.toSet()

    /** The point where four squares meet: [x], [y] is the top left corner of the square at x, y. */
    data class Corner(val x: Int, val y: Int) {
        init {
            require(x >= 1 && y >= 1) { "Four squares don't meet at $x, $y" }
        }
    }

    /** Whether the square at x, y is a wall. Past the map's edge is not. */
    private fun at(x: Int, y: Int): Boolean = x >= 0 && y >= 0 && Square(x, y) in squares

    /**
     * Whether a straight line between two points where squares meet is stopped: it runs along a grid line between
     * two walls, or passes, between its ends, through a corner where two walls meet diagonally and that no one opened.
     */
    internal fun stops(ax: Int, ay: Int, bx: Int, by: Int): Boolean =
        alongWalls(ax, ay, bx, by) || throughPinch(ax, ay, bx, by)

    // shortcut: past the map's edge isn't wall, so a line along the outermost edge still passes; count it as wall
    // if a book map's edge ever gives a line it shouldn't.
    private fun alongWalls(ax: Int, ay: Int, bx: Int, by: Int): Boolean = when {
        ay == by -> (minOf(ax, bx) until maxOf(ax, bx)).any { x -> at(x, ay - 1) && at(x, ay) }
        ax == bx -> (minOf(ay, by) until maxOf(ay, by)).any { y -> at(ax - 1, y) && at(ax, y) }
        else -> false
    }

    private fun throughPinch(ax: Int, ay: Int, bx: Int, by: Int): Boolean {
        val dx = bx - ax
        val dy = by - ay
        if (dx == 0 || dy == 0) return false
        val steps = gcd(abs(dx), abs(dy))
        return (1 until steps).any { step ->
            val px = ax + dx / steps * step
            val py = ay + dy / steps * step
            // The line runs between the two squares it doesn't enter; both walls close it.
            val pinched = if (dx.sign == dy.sign) at(px, py - 1) && at(px - 1, py) else at(px - 1, py - 1) && at(px, py)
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

    companion object {
        /**
         * A map's walls with the corners opened that a fight needs so the [party] isn't boxed in on its start
         * squares: each round opens every corner leading out of where the party can walk, until it can walk to one
         * of the [foes]. A party shut in by whole walls stays shut in.
         */
        fun opening(squares: Set<Square>, grid: GridSize, party: List<Square>, foes: List<Square>): Walls {
            var walls = Walls(squares, emptySet())
            while (true) {
                val current = walls
                val ground = Terrain(grid, current, emptySet(), emptySet(), emptySet())
                val region = party.flatMap { start ->
                    val walked = ground.reachable(
                        start, Int.MAX_VALUE, blocked = squares, occupied = emptySet(), squeeze = false,
                    )
                    listOf(start) + walked.map { it.square }
                }.toSet()
                if (foes.isEmpty() || foes.any { it in region }) return walls
                // A pinch has walls on one diagonal and open squares on the other, one of them where the party walks.
                fun joins(p: Square, q: Square, w1: Square, w2: Square) =
                    w1 in squares && w2 in squares && p !in squares && q !in squares && (p in region) != (q in region)
                val out = (1 until grid.height).flatMap { y ->
                    (1 until grid.width).mapNotNull { x ->
                        val a = Square(x - 1, y - 1)
                        val b = Square(x, y - 1)
                        val c = Square(x - 1, y)
                        val d = Square(x, y)
                        if (joins(a, d, b, c) || joins(b, c, a, d)) Corner(x, y) else null
                    }
                }
                // No corner found, or (by a mistake here) none that is new: stop instead of going round for ever.
                val opened = walls.openCorners + out
                if (opened == walls.openCorners) return walls
                walls = Walls(squares, opened)
            }
        }
    }
}

private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
