package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// A square to end a move on is the same reach as another only with the same cost and the same way there. Reaching 1,1
// from 0,0.

private val THE_SQUARE = Square(1, 1)

private val BY_THE_DIAGONAL = listOf(THE_SQUARE)

private val ROUND_BY_1_0 = listOf(Square(1, 0), THE_SQUARE)

class ReachSamenessTest {
    @Test
    fun `two reaches alike in square, cost and way are the same`() {
        // Given
        val expected = Terrain.Reach(THE_SQUARE, 5, BY_THE_DIAGONAL)
        val expectedHash = expected.hashCode()

        // When
        val actual = Terrain.Reach(THE_SQUARE, 5, BY_THE_DIAGONAL)
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `reaching the same square for the same feet another way is not the same reach`() {
        // Given
        val expected = Terrain.Reach(THE_SQUARE, 10, BY_THE_DIAGONAL)

        // When
        val actual = Terrain.Reach(THE_SQUARE, 10, ROUND_BY_1_0)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `reaching the same square the same way for more feet is not the same reach`() {
        // Given
        val expected = Terrain.Reach(THE_SQUARE, 5, BY_THE_DIAGONAL)

        // When
        val actual = Terrain.Reach(THE_SQUARE, 10, BY_THE_DIAGONAL)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a reach keeps its own copy of the way there`() {
        // Given
        val way = mutableListOf(Square(1, 0), THE_SQUARE)
        val reach = Terrain.Reach(THE_SQUARE, 10, way)
        val expected = ROUND_BY_1_0

        // When
        way += Square(2, 2)
        val actual = reach.path

        // Then
        assertEquals(expected, actual)
    }
}
