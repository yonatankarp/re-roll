package com.yonatankarp.reroll.ui.dice

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A die of [sides] faces as a solid: its [corners], and its [faces], found as the flat sides the corners bound, each
 * numbered so that opposite faces add up to one more than [sides], as on a d6, d8, d10, d12 or d20. It is turned to show
 * a face to whoever looks at it, tipped a little back so its sides show ([settledShowing]), and tumbles into that turn
 * as it is thrown ([tumbling]).
 */
internal class DieShape private constructor(val sides: Int, val corners: List<Vector>) {
    /**
     * One face of the die: its [corners], by their places in the die's corners and in order round its edge, the
     * direction it faces out ([normal]), and the [number] on it.
     */
    class Face(val corners: List<Int>, val normal: Vector, val number: Int, private val shape: DieShape) {
        /** The middle of the face, in the die's own space. */
        val middle: Vector get() = corners.map { shape.corners[it] }.reduce(Vector::plus) * (1f / corners.size)
    }

    /** How far the corner farthest from the die's middle lies from it. */
    val radius: Float = corners.maxOf { it.length }

    /** Every face, numbered from 1 to [sides]. */
    val faces: List<Face> = numbered(flatSides())

    init {
        check(faces.size == sides) { "A die of $sides sides has ${faces.size} faces" }
    }

    /** The die at rest, the face numbered [number] turned to whoever looks at it, the die tipped back so its sides show. */
    fun settledShowing(number: Int): Turn = TIP * Turn.bringing(faceNumbered(number).normal, Vector.TOWARDS)

    /**
     * The die thrown to show [number], [thrown] of the way from its throw (0) to rest (1): it spins about a slant of its
     * own, slowing as it comes to rest, a different slant for each face.
     */
    fun tumbling(number: Int, thrown: Float): Turn {
        val left = 1 - thrown
        return settledShowing(number) * Turn.about(Vector(1f, number.toFloat() / sides, 0.5f), SPIN * left * left)
    }

    /** The face turned most towards whoever looks at the die under [turn]. */
    fun showing(turn: Turn): Int = faces.maxBy { turn.of(it.normal).z }.number

    private fun faceNumbered(number: Int): Face = faces.first { it.number == number }

    /**
     * Each flat side of the solid, by the first three corners, in their order, that lie on it with every other corner
     * behind it: the corners on that side, in order round it, and the way it faces out.
     */
    private fun flatSides(): List<Pair<List<Int>, Vector>> {
        val found = mutableListOf<Pair<List<Int>, Vector>>()
        for (a in corners.indices) {
            for (b in a + 1 until corners.size) {
                for (c in b + 1 until corners.size) {
                    val across = (corners[b] + corners[a] * -1f) cross (corners[c] + corners[a] * -1f)
                    if (across.length < FLAT) continue
                    val out = across.unit.let { if (it dot corners[a] < 0) it * -1f else it }
                    val reach = out dot corners[a]
                    if (corners.any { (out dot it) > reach + FLAT }) continue
                    val on = corners.indices.filter { (out dot corners[it]) > reach - FLAT }
                    if (found.none { it.first.toSet() == on.toSet() }) found += round(on, out) to out
                }
            }
        }
        return found
    }

    /** The corners [on] a side facing [out], in order round its middle. */
    private fun round(on: List<Int>, out: Vector): List<Int> {
        val middle = on.map(corners::get).reduce(Vector::plus) * (1f / on.size)
        val across = (corners[on.first()] + middle * -1f).unit
        val along = out cross across
        return on.sortedBy {
            val to = corners[it] + middle * -1f
            atan2(to dot along, to dot across)
        }
    }

    // Each side takes the lowest number not yet given, and the side opposite it the number that makes one more than the sides with it.
    private fun numbered(found: List<Pair<List<Int>, Vector>>): List<Face> {
        val numbers = IntArray(found.size)
        var next = 1
        found.indices.forEach { at ->
            if (numbers[at] == 0) {
                val opposite = found.indices.minBy { (found[it].second + found[at].second).length }
                numbers[at] = next
                numbers[opposite] = found.size + 1 - next
                next += 1
            }
        }
        return found.mapIndexed { at, (on, out) -> Face(on, out, numbers[at], this) }
    }

    companion object {
        private val GOLDEN = (1 + sqrt(5f)) / 2

        /** A six-sided die: a cube. */
        val D6 = DieShape(6, listOf(-1f, 1f).flatMap { x -> listOf(-1f, 1f).flatMap { y -> listOf(-1f, 1f).map { z -> Vector(x, y, z) } } })

        /** An eight-sided die: an octahedron. */
        val D8 = DieShape(8, listOf(1f, -1f).flatMap { one -> listOf(Vector(one, 0f, 0f), Vector(0f, one, 0f), Vector(0f, 0f, one)) })

        /**
         * A ten-sided die: a pentagonal trapezohedron, two points and a zigzag of ten corners between them, raised and
         * lowered by as much as keeps each kite-shaped face flat.
         */
        val D10: DieShape = run {
            val step = (PI / 5).toFloat()
            val zig = (1 - cos(step)) / (1 + cos(step))
            DieShape(10, listOf(Vector(0f, 0f, 1f), Vector(0f, 0f, -1f)) + (0 until 10).map { Vector(cos(step * it), sin(step * it), if (it % 2 == 0) zig else -zig) })
        }

        /** A twelve-sided die: a dodecahedron. */
        val D12: DieShape = run {
            val cube = D6.corners
            val small = 1 / GOLDEN
            DieShape(
                12,
                cube + listOf(-1f, 1f).flatMap { one ->
                    listOf(-1f, 1f).flatMap { other -> listOf(Vector(0f, one * small, other * GOLDEN), Vector(one * small, other * GOLDEN, 0f), Vector(other * GOLDEN, 0f, one * small)) }
                },
            )
        }

        /** A twenty-sided die: an icosahedron. */
        val D20 = DieShape(
            20,
            listOf(-1f, 1f).flatMap { one ->
                listOf(-GOLDEN, GOLDEN).flatMap { golden -> listOf(Vector(0f, one, golden), Vector(one, golden, 0f), Vector(golden, 0f, one)) }
            },
        )

        /** The die of [sides] faces this game draws; none for a die it has no shape for. */
        fun of(sides: Int): DieShape? = listOf(D6, D8, D10, D12, D20).firstOrNull { it.sides == sides }

        /** How near a corner lies to a side, or how short a cross is, before it is taken as on it, or as none. */
        private const val FLAT = 1e-3f

        /** How far a die spins as it is thrown: three turns and a little. */
        private const val SPIN = (PI * 6.4).toFloat()

        /** The die at rest tipped back a little, less than half the angle between neighbouring faces, so the face shown stays the nearest. */
        private val TIP = Turn.about(Vector(1f, 0f, 0f), -0.22f)
    }
}
