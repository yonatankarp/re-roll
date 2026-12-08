package com.yonatankarp.reroll.dnd.grid.area

import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.SQUARE_FEET
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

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
        /** Every square within [radius] of the point aimed at. */
        data class Sphere(val radius: Int) : Shape {
            init {
                requireSize(radius)
            }
        }

        /** A cube [side] feet across, centred on the point aimed at. */
        data class Cube(val side: Int) : Shape {
            init {
                requireSize(side)
            }
        }

        /** Every square within [radius] of where it comes from, wherever it is aimed. */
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

        /** A cone [length] long from where it comes from toward the aim, as wide as it is far from its point. */
        data class Cone(val length: Int) : Shape {
            init {
                requireSize(length)
            }
        }

        /** A line [length] long and [width] wide from where it comes from toward the aim. */
        data class Line(val length: Int, val width: Int) : Shape {
            init {
                requireSize(length)
                requireSize(width)
            }
        }
    }

    operator fun contains(point: Square): Boolean = when (shape) {
        is Shape.Sphere -> feetFromAim(point) <= shape.radius
        is Shape.Cube -> feetFromAim(point) * 2 <= maxOf(SQUARE_FEET * 2, shape.side)
        is Shape.Emanation -> origin.feetTo(point) <= shape.radius
        is Shape.Ring -> feetFromAim(point) == shape.radius
        is Shape.Wall -> onWall(point, shape)
        is Shape.Cone -> toward(point, shape.length) { along, across -> across <= along / 2 + 0.5 }
        is Shape.Line -> toward(point, shape.length) { _, across ->
            across <= 0.75 + (shape.width - SQUARE_FEET) / SQUARE_FEET.toDouble() / 2
        }
    }

    private fun feetFromAim(point: Square): Int = maxOf(abs(aimX - point.x), abs(aimY - point.y)) * SQUARE_FEET

    /** For a shape that points from the origin at the aim: how far along that way and across it [point] lies. */
    private fun toward(point: Square, length: Int, wide: (along: Double, across: Double) -> Boolean): Boolean {
        val ax = aimX - origin.x
        val ay = aimY - origin.y
        val px = point.x - origin.x
        val py = point.y - origin.y
        val aimed = hypot(ax.toDouble(), ay.toDouble())
        if (aimed == 0.0 || (px == 0 && py == 0)) return false
        val along = (px * ax + py * ay) / aimed
        val across = abs(px * ay - py * ax) / aimed
        if (along <= 0 || along * SQUARE_FEET > length + SQUARE_FEET / 2.0) return false
        return wide(along, across)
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
         * An area that starts at its caster, aimed [toward] one of its neighbours. A cube sits just past the caster
         * that way: its middle is one square out for each 10 feet of its side.
         */
        fun fromSelf(shape: Shape, origin: Square, toward: Direction): Area {
            val out = when (shape) {
                is Shape.Cube -> maxOf(1, (shape.side + 9) / 10)
                is Shape.Sphere, is Shape.Emanation, is Shape.Ring, is Shape.Wall, is Shape.Cone, is Shape.Line -> 1
            }
            return Area(shape, origin, origin.x + toward.dx * out, origin.y + toward.dy * out)
        }
    }
}

private fun requireSize(feet: Int) = require(feet >= SQUARE_FEET) { "An area is at least 5 feet each way, not $feet" }

/** To the nearest whole number, a half going up. */
private fun rounded(value: Double): Int = floor(value + 0.5).toInt()
