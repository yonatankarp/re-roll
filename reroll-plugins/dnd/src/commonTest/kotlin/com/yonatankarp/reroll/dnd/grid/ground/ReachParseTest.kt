package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// A square a creature can reach, read back from what a save holds: what it costs and the way there, or none.

private val THE_WAY = listOf(Square(2, 6), Square(3, 6))

class ReachParseTest {
    @Test
    fun `a reach two squares along keeps its square, its cost and its way`() {
        // Given
        val expected = Triple(Square(3, 6), 10, THE_WAY)

        // When
        val reach = Terrain.Reach.parse(Square(3, 6), 10, THE_WAY)
        val actual = reach?.let { Triple(it.square, it.feet, it.path) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reach of the square a creature stands on costs no feet`() {
        // Given
        val expected = 0

        // When
        val actual = Terrain.Reach.parse(Square(2, 6), 0, emptyList())?.feet

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reach that costs less than nothing is refused`() {
        // Given
        val feet = -5

        // When
        val actual = Terrain.Reach.parse(Square(3, 6), feet, THE_WAY)

        // Then
        assertNull(actual)
    }
}
