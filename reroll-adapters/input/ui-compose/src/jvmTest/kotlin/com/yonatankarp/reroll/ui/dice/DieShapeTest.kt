package com.yonatankarp.reroll.ui.dice

import kotlin.test.Test
import kotlin.test.assertEquals

// Each die as a solid, the d6, d8, d10, d12 and d20: numbered as such a die is, its faces flat and of the corners a face
// of it has, and turned at rest to show the face rolled.
class DieShapeTest {
    private val shapes = listOf(DieShape.D6, DieShape.D8, DieShape.D10, DieShape.D12, DieShape.D20)

    @Test
    fun `each die at rest shows each face it is turned to show`() {
        // Given: each die's faces, each the face it should show.
        val expected = shapes.map { (1..it.sides).toList() }

        // When
        val actual = shapes.map { shape -> (1..shape.sides).map { face -> shape.showing(shape.settledShowing(face)) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die thrown all the way has come to rest on the face rolled`() {
        // Given
        val expected = shapes.map { (1..it.sides).toList() }

        // When
        val actual = shapes.map { shape -> (1..shape.sides).map { face -> shape.showing(shape.tumbling(face, thrown = 1f)) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each die has as many faces as sides, numbered once each`() {
        // Given
        val expected = shapes.map { (1..it.sides).toList() }

        // When
        val actual = shapes.map { shape -> shape.faces.map { it.number }.sorted() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each face has the corners of its die's faces, squares, triangles, kites, pentagons and triangles`() {
        // Given
        val expected = listOf(4, 3, 4, 5, 3)

        // When
        val actual = shapes.map { shape -> shape.faces.map { it.corners.size }.distinct().single() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opposite faces add up to one more than the sides`() {
        // Given
        val expected = shapes.map { shape -> List(shape.sides) { shape.sides + 1 } }

        // When
        val actual = shapes.map { shape ->
            shape.faces.map { face -> face.number + shape.faces.minBy { (it.normal + face.normal).length }.number }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each face's corners go round its edge, so it is drawn as one flat shape with no crossing`() {
        // Given: going round a face, each turn bends the same way, out of the die
        val expected = shapes.map { true }

        // When
        val actual = shapes.map { shape ->
            shape.faces.all { face ->
                val at = face.corners.map { shape.corners[it] }
                at.indices.all { i ->
                    val (a, b, c) = listOf(at[i], at[(i + 1) % at.size], at[(i + 2) % at.size])
                    ((b + a * -1f) cross (c + b * -1f)) dot face.normal > 0f
                }
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each regular die's edges are all one length, and the d10's zigzag lies all one way from its middle`() {
        // Given
        val expected = listOf(true, true, true, true, true)

        // When
        val regular = listOf(DieShape.D6, DieShape.D8, DieShape.D12, DieShape.D20).map { shape ->
            val edges = shape.faces.flatMap { face ->
                face.corners.zip(face.corners.drop(1) + face.corners.first()).map { (a, b) -> (shape.corners[a] + shape.corners[b] * -1f).length }
            }
            edges.max() - edges.min() < SAME
        }
        val zigzag = DieShape.D10.corners.drop(2).map { it.length }
        val actual = regular + (zigzag.max() - zigzag.min() < SAME)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the die of each number of sides is found by it, none for a die with no shape`() {
        // Given
        val expected = shapes + listOf(null, null)

        // When
        val actual = listOf(6, 8, 10, 12, 20, 4, 100).map { DieShape.of(it) }

        // Then
        assertEquals(expected, actual)
    }
}

/** How near two lengths are to count as one. */
private const val SAME = 1e-4f
