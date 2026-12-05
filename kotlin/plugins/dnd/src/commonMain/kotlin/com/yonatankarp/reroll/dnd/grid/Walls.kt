package com.yonatankarp.reroll.dnd.grid

/**
 * The walls of a fight's map, square by square, with the corners opened between them. Walls don't keep a creature out
 * of their squares by themselves: what a mover can't enter is told apart, since a flier's is not a walker's.
 */
class Walls(squares: Set<Square>, openCorners: Set<Corner>) {
    private val squares = squares.toSet()
    val openCorners: Set<Corner> = openCorners.toSet()

    /** The point where four squares meet: [x], [y] is the top left corner of the square at x, y. */
    data class Corner(val x: Int, val y: Int) {
        init {
            require(x >= 1 && y >= 1) { "Four squares don't meet at $x, $y" }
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
                val region = party.flatMap { start ->
                    val walked = reachable(
                        start, Int.MAX_VALUE, grid, current,
                        blocked = squares, occupied = emptySet(), difficult = emptySet(), squeeze = false,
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
