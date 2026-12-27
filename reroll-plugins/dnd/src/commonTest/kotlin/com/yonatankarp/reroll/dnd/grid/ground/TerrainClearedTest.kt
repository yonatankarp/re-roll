package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals

// Ground cleared where a barricade stood: squares 1 and 2 of a row of 5 cleared, square 3 left as it was.

class TerrainClearedTest {
    @Test
    fun `clearing squares takes their walls, difficult terrain and cover away and keeps their light and the rest`() {
        // Given
        val one = Square(1, 0)
        val two = Square(2, 0)
        val three = Square(3, 0)
        val terrain = Terrain(
            GridSize(5, 1), Walls(setOf(one, three), emptySet()), setOf(one, three), setOf(one, three), setOf(two, three),
            dim = setOf(one), dark = setOf(two),
        )
        val expected = Terrain(
            GridSize(5, 1), Walls(setOf(three), emptySet()), setOf(three), setOf(three), setOf(three),
            dim = setOf(one), dark = setOf(two),
        )

        // When
        val actual = terrain.cleared(setOf(one, two))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sunlit square stays sunlit once the barricade on it is cleared`() {
        // Given
        val barricade = Square(1, 0)
        val terrain = Terrain(GridSize(3, 1), Walls(setOf(barricade), emptySet()), emptySet(), emptySet(), emptySet(), sunlit = true)
        val expected = true

        // When
        val actual = terrain.cleared(setOf(barricade)).inSunlight(barricade)

        // Then
        assertEquals(expected, actual)
    }
}
