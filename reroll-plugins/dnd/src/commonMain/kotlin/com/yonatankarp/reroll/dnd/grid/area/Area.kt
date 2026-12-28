package com.yonatankarp.reroll.dnd.grid.area

import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.SQUARE_FEET
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/** A spell's or a breath's area as it lies on the grid: its shape, where it comes from and where it is aimed. */
class Area private constructor(
    private val shape: Shape,
    private val origin: Square,
    // Not a Square: a cube pushed out from its caster by the map's edge is centred off the grid.
    private val aimX: Int,
    private val aimY: Int,
) {
    /** What an area looks like, with its size in feet: 5 at least. */
    sealed interface Shape {
        /**
         * Every point within [radius] of a grid corner, the one south-east of the square aimed at, as an even cube
         * lies: so a sphere spans its whole diameter in squares, and always the square aimed at.
         */
        data class Sphere(val radius: Int) : Shape {
            init {
                requireSize(radius)
            }
        }

        /**
         * A cube [side] feet across, its [squares] each way, round the square aimed at: centred on it for an odd number
         * of squares, and for an even number with the square aimed at the north-west of its four middle squares.
         */
        data class Cube(val side: Int) : Shape {
            init {
                requireSize(side)
            }

            /** How many squares it spans each way. */
            val squares: Int get() = side / SQUARE_FEET

            /** The first of its squares along a row or a column through [aim]: its other squares follow it. */
            fun firstFrom(aim: Int): Int = aim - (squares - 1) / 2
        }

        /** Every point within [radius] of the square it comes from, that square too, wherever it is aimed. */
        data class Emanation(val radius: Int) : Shape {
            init {
                requireSize(radius)
            }
        }

        /** A ring wall's own squares: those exactly [radius] from the point aimed at. */
        data class Ring(val radius: Int) : Shape {
            init {
                requireSize(radius)
            }
        }

        /** A wall [length] long and [width] wide across the way to the point aimed at, centred there. */
        data class Wall(val length: Int, val width: Int) : Shape {
            init {
                requireSize(length)
                requireSize(width)
            }
        }

        /**
         * A cone [length] long toward the aim, as wide as it is far from its point, which lies where the way to the aim
         * leaves the square it comes from.
         */
        data class Cone(val length: Int) : Shape {
            init {
                requireSize(length)
            }
        }

        /**
         * A line [length] long and [width] wide toward the aim from where that way leaves the square it comes from,
         * centred on it, or for an even number of squares wide half a square to its right.
         */
        data class Line(val length: Int, val width: Int) : Shape {
            init {
                requireSize(length)
                requireSize(width)
            }
        }
    }

    /**
     * Whether [point] is in the area: at least half of its square lies within the area's printed shape (the common
     * "at least half a square" grid reading, owner ruling 2026-12-26). A ring or a wall keeps its own whole squares.
     */
    operator fun contains(point: Square): Boolean = when (shape) {
        // Round the corner south-east of the square aimed at, as an even cube is (the square aimed at is caught).
        is Shape.Sphere -> halfIn(point, round(aimX + HALF, aimY + HALF, squares(shape.radius)))
        is Shape.Cube -> point.x - shape.firstFrom(aimX) in 0 until shape.squares && point.y - shape.firstFrom(aimY) in 0 until shape.squares
        is Shape.Emanation -> halfIn(point, roundedSquare(origin, squares(shape.radius)))
        is Shape.Ring -> feetFromAim(point) == shape.radius
        is Shape.Wall -> onWall(point, shape)
        is Shape.Cone -> pointed { start, way, side ->
            val length = squares(shape.length)
            listOf(start, start + way * length + side * (length / 2), start + way * length - side * (length / 2))
        }?.let { halfIn(point, it) } == true
        is Shape.Line -> pointed { middle, way, side ->
            // A line an even number of squares wide runs half a square to its right, along the grid's lines when
            // straight, so no row it half covers on each side makes it a square wider than printed.
            val start = if (shape.width / SQUARE_FEET % 2 == 0) middle + side * HALF else middle
            val length = squares(shape.length)
            val half = side * (squares(shape.width) / 2)
            listOf(start - half, start + way * length - half, start + way * length + half, start + half)
        }?.let { halfIn(point, it) } == true
    }

    /**
     * The points lines to what the area catches may start from, its points of origin, one of them picked for the whole
     * cast, where whole numbers are the grid's lines (x, y the top left corner of square x, y): a sphere's corner
     * south-east of the square aimed at, a cone's or a line's where the way to the aim leaves the origin's square
     * ([pointed]). A cube's lie on its face toward the origin's square (owner ruling 2026-12-27): the corners of that
     * square the cube touches, one on a diagonal and two along a side, or for a cube aimed away from it the points of
     * that face nearest them, and for a cube round the origin's square the points of each of its four faces straight
     * across from that square's corners, some of which may lie off the map. None for another
     * shape, nor for a cone or a line aimed at the origin's own square.
     */
    val pointsOfOrigin: List<Pair<Double, Double>>
        get() = when (shape) {
            is Shape.Sphere -> listOf(aimX + 1.0 to aimY + 1.0)
            is Shape.Cone, is Shape.Line -> {
                // As [pointed]'s start, but in whole steps, so a straight or diagonal way leaves exactly at a side's middle or a corner.
                val dx = aimX - origin.x
                val dy = aimY - origin.y
                val far = maxOf(abs(dx), abs(dy)).toDouble()
                listOfNotNull((origin.x + HALF + dx * HALF / far to origin.y + HALF + dy * HALF / far).takeIf { far > 0 })
            }
            // shortcut: a cube spreads only from the points of its faces straight across from its caster's corners
            // (the face toward the caster, or each face for a cube round it), not any point of any face (weaker, a
            // few of the points the rules allow), upgrade when an aim weighs every point a cube's face offers.
            is Shape.Cube -> {
                val left = shape.firstFrom(aimX).toDouble()
                val top = shape.firstFrom(aimY).toDouble()
                val right = left + shape.squares
                val bottom = top + shape.squares
                val corners = listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1).map { (x, y) -> origin.x + x.toDouble() to origin.y + y.toDouble() }
                if (origin in this) {
                    // Inside the cube, each corner is carried straight across to each of the four faces.
                    corners.flatMap { (x, y) -> listOf(left to y, right to y, x to top, x to bottom) }.distinct()
                } else {
                    // Outside, each corner moves onto the face toward it.
                    corners.map { (x, y) -> x.coerceIn(left, right) to y.coerceIn(top, bottom) }.distinct()
                }
            }
            is Shape.Emanation, is Shape.Ring, is Shape.Wall -> emptyList()
        }

    private fun feetFromAim(point: Square): Int = maxOf(abs(aimX - point.x), abs(aimY - point.y)) * SQUARE_FEET

    /**
     * For a shape that points from the origin at the aim: its outline as [outline] draws it from where it starts, the
     * point where the way to the aim leaves the origin's square (the middle of a side, or a corner on a diagonal), a
     * unit step that [way] and one [side] across it. None when aimed at the origin's own square.
     */
    private fun pointed(outline: (start: Point, way: Point, side: Point) -> List<Point>): List<Point>? {
        val dx = (aimX - origin.x).toDouble()
        val dy = (aimY - origin.y).toDouble()
        val aimed = hypot(dx, dy)
        if (aimed == 0.0) return null
        val way = Point(dx / aimed, dy / aimed)
        val start = Point(origin.x.toDouble(), origin.y.toDouble()) + way * (HALF / maxOf(abs(way.x), abs(way.y)))
        return outline(start, way, Point(-way.y, way.x))
    }

    private fun onWall(point: Square, wall: Shape.Wall): Boolean {
        val dx = aimX - origin.x
        val dy = aimY - origin.y
        val aimed = hypot(dx.toDouble(), dy.toDouble())
        // Square to the way it's aimed, or east to west when aimed at the caster's own square.
        val acrossX = if (aimed == 0.0) 1.0 else -dy / aimed
        val acrossY = if (aimed == 0.0) 0.0 else dx / aimed
        val squares = wall.length / SQUARE_FEET.toDouble()
        val endX = aimX - rounded(acrossX * (squares - 1) / 2)
        val endY = aimY - rounded(acrossY * (squares - 1) / 2)
        val runX = rounded(acrossX * (squares - 1))
        val runY = rounded(acrossY * (squares - 1))
        // How far the point lies from the wall's middle line, which runs from its end for `run`.
        val px = point.x - endX
        val py = point.y - endY
        val run = runX * runX + runY * runY
        val along = if (run == 0) 0.0 else ((px * runX + py * runY) / run.toDouble()).coerceIn(0.0, 1.0)
        return hypot(px - along * runX, py - along * runY) <= 0.5 + (wall.width - SQUARE_FEET) / 10.0
    }

    companion object {
        /** An area aimed at a square within its range. */
        fun aimedAt(shape: Shape, origin: Square, aim: Square): Area = Area(shape, origin, aim.x, aim.y)

        /**
         * An area that starts at its caster, aimed [toward] one of its neighbours. A cube lies just past the caster that
         * way, touching it, and across the way it is aimed it is centred on the caster's row or column (for an even
         * number of squares, the caster's is the north-west of the two middle ones).
         */
        fun fromSelf(shape: Shape, origin: Square, toward: Direction): Area = when (shape) {
            is Shape.Cube -> Area(shape, origin, origin.x + shape.pastBy(toward.dx), origin.y + shape.pastBy(toward.dy))
            is Shape.Sphere, is Shape.Emanation, is Shape.Ring, is Shape.Wall, is Shape.Cone, is Shape.Line ->
                Area(shape, origin, origin.x + toward.dx, origin.y + toward.dy)
        }

        /**
         * How far from its caster, along one axis, the square a cube from it is aimed at lies, for a step of [step]
         * (-1, 0 or 1) that way: so far that its first or last square is the caster's neighbour, or none across.
         */
        private fun Shape.Cube.pastBy(step: Int): Int = when {
            step > 0 -> 1 + (squares - 1) / 2
            step < 0 -> -1 - squares / 2
            else -> 0
        }
    }
}

private fun requireSize(feet: Int) = require(feet >= SQUARE_FEET) { "An area is at least 5 feet each way, not $feet" }

/** To the nearest whole number, a half going up. */
private fun rounded(value: Double): Int = floor(value + 0.5).toInt()

/** A point on the grid, in squares, with each square's middle on whole numbers. */
private data class Point(val x: Double, val y: Double) {
    operator fun plus(other: Point) = Point(x + other.x, y + other.y)

    operator fun minus(other: Point) = Point(x - other.x, y - other.y)

    operator fun times(by: Double) = Point(x * by, y * by)
}

private const val HALF = 0.5

// The share of a square an area covers that is "half", less a hair so an exact half counts despite rounding.
private const val HALF_SQUARE = 0.5 - 1e-9

// shortcut: a round shape is drawn as a polygon of this many sides inside the circle, a hair smaller than printed
// (weaker); upgrade to an exact circle-square overlap if a square ever sits that close to half.
private const val ROUND_SIDES = 64

private fun squares(feet: Int): Double = feet / SQUARE_FEET.toDouble()

/** Whether at least half of [square] lies within the convex [outline]. */
private fun halfIn(square: Square, outline: List<Point>): Boolean {
    val left = square.x - HALF
    val top = square.y - HALF
    val inside = outline
        .clipped { it.x - left }
        .clipped { left + 1 - it.x }
        .clipped { it.y - top }
        .clipped { top + 1 - it.y }
    return areaOf(inside) >= HALF_SQUARE
}

/** The part of a convex outline where [keep] is not negative, [keep] being linear (one side of a straight edge). */
private fun List<Point>.clipped(keep: (Point) -> Double): List<Point> = indices.flatMap { i ->
    val from = this[i]
    val to = this[(i + 1) % size]
    val a = keep(from)
    val b = keep(to)
    listOfNotNull(from.takeIf { a >= 0 }, if ((a >= 0) != (b >= 0)) from + (to - from) * (a / (a - b)) else null)
}

private fun areaOf(outline: List<Point>): Double =
    abs(outline.indices.sumOf { i -> outline[i].x * outline[(i + 1) % outline.size].y - outline[(i + 1) % outline.size].x * outline[i].y }) / 2

/** A circle of [radius] squares round ([x], [y]). */
private fun round(x: Double, y: Double, radius: Double): List<Point> =
    (0 until ROUND_SIDES).map { k -> Point(x, y) + onCircle(k) * radius }

/** Every point within [radius] squares of [square]'s own square: its four corners' circles and what lies between. */
private fun roundedSquare(square: Square, radius: Double): List<Point> = (0 until 4).flatMap { quarter ->
    // The quarters run east to south to west to north, each round the corner on its side.
    val corner = Point(square.x + if (quarter == 0 || quarter == 3) HALF else -HALF, square.y + if (quarter < 2) HALF else -HALF)
    (0..ROUND_SIDES / 4).map { k -> corner + onCircle(quarter * ROUND_SIDES / 4 + k) * radius }
}

private fun onCircle(k: Int): Point = (2 * PI * k / ROUND_SIDES).let { Point(cos(it), sin(it)) }
