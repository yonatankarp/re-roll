package com.yonatankarp.reroll.ui.dice

import kotlin.math.PI
import kotlin.math.sqrt

/**
 * A twenty-sided die as a solid: an icosahedron of twelve [corners], and its twenty [faces], each numbered so that
 * opposite faces add up to 21, as on a d20. It is turned to show a face to whoever looks at it, tipped a little back so
 * its sides show ([settledShowing]), and tumbles into that turn as it is thrown ([tumbling]).
 */
internal object D20Shape {
    /** One face of the die: its three [corners], by their places in [D20Shape.corners], and the [number] on it. */
    class Face(val corners: List<Int>, val number: Int) {
        /** The middle of the face, in the die's own space. */
        val middle: Vector get() = corners.map { D20Shape.corners[it] }.reduce(Vector::plus) * (1f / corners.size)
    }

    private val GOLDEN = (1 + sqrt(5f)) / 2

    /** The die's corners, each [RADIUS] from its middle and an edge of 2 from its neighbours. */
    val corners: List<Vector> = listOf(-1f, 1f).flatMap { one ->
        listOf(-GOLDEN, GOLDEN).flatMap { golden ->
            listOf(Vector(0f, one, golden), Vector(one, golden, 0f), Vector(golden, 0f, one))
        }
    }

    /** How far each corner lies from the die's middle. */
    val RADIUS: Float = corners.first().length

    /** Every face, numbered from 1 to 20. */
    val faces: List<Face> = numbered(
        corners.indices.flatMap { a ->
            (a + 1 until corners.size).flatMap { b ->
                (b + 1 until corners.size).map { c -> listOf(a, b, c) }
            }
        }.filter { (a, b, c) -> edge(a, b) && edge(b, c) && edge(a, c) },
    )

    /** The die at rest, the face numbered [number] turned to whoever looks at it, the die tipped back so its sides show. */
    fun settledShowing(number: Int): Turn = TIP * Turn.bringing(faceNumbered(number).middle, Vector.TOWARDS)

    /**
     * The die thrown to show [number], [thrown] of the way from its throw (0) to rest (1): it spins about a slant of its
     * own, slowing as it comes to rest, a different slant for each face.
     */
    fun tumbling(number: Int, thrown: Float): Turn {
        val left = 1 - thrown
        return settledShowing(number) * Turn.about(Vector(1f, number.toFloat() / FACES, 0.5f), SPIN * left * left)
    }

    /** The face turned most towards whoever looks at the die under [turn]. */
    fun showing(turn: Turn): Int = faces.maxBy { turn.of(it.middle).z }.number

    private fun faceNumbered(number: Int): Face = faces.first { it.number == number }

    private fun edge(a: Int, b: Int): Boolean = (corners[a] + corners[b] * -1f).length in EDGE_LOW..EDGE_HIGH

    // Each face takes the lowest number not yet given, and the face opposite it the number that makes 21 with it.
    private fun numbered(triangles: List<List<Int>>): List<Face> {
        val middles = triangles.map { it.map(corners::get).reduce(Vector::plus) }
        val numbers = IntArray(triangles.size)
        var next = 1
        triangles.indices.forEach { at ->
            if (numbers[at] == 0) {
                val opposite = middles.indices.minBy { (middles[it] + middles[at]).length }
                numbers[at] = next
                numbers[opposite] = FACES + 1 - next
                next += 1
            }
        }
        return triangles.mapIndexed { at, triangle -> Face(triangle, numbers[at]) }
    }

    /** The faces of a d20. */
    private const val FACES = 20

    private const val EDGE_LOW = 1.99f
    private const val EDGE_HIGH = 2.01f

    /** How far a die spins as it is thrown: three turns and a little. */
    private const val SPIN = (PI * 6.4).toFloat()

    /** The die at rest tipped back a little, less than half the angle between neighbouring faces, so the face shown stays the nearest. */
    private val TIP = Turn.about(Vector(1f, 0f, 0f), -0.22f)
}
