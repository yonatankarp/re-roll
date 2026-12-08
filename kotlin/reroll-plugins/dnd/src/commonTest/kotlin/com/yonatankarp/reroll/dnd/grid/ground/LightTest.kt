package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemapOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// The light on a square of a map: d marks Dim Light, x Darkness, and every other square is in Bright Light. A map of
// 4 by 3 with the party starting on 1 and a goblin on a.

private val A_MAP_WITH_A_SHADOWED_CORNER = battlemapOf(
    listOf(
        "1..d",
        "...x",
        "..ax",
    ),
)

class LightTest {
    @Test
    fun `a square the map leaves unmarked is in bright light`() {
        // Given
        val expected = Light.Bright

        // When
        val actual = A_MAP_WITH_A_SHADOWED_CORNER.terrain.light(Square(2, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square the map marks d is in dim light`() {
        // Given
        val expected = Light.Dim

        // When
        val actual = A_MAP_WITH_A_SHADOWED_CORNER.terrain.light(Square(3, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square the map marks x is in darkness`() {
        // Given
        val expected = Light.Dark

        // When
        val actual = A_MAP_WITH_A_SHADOWED_CORNER.terrain.light(Square(3, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party may start in darkness and a monster in dim light`() {
        // Given
        val hero = ActorId("hero")
        val goblin = ActorId("goblin")
        val expected = mapOf(hero to Square(0, 0), goblin to Square(1, 1))

        // When
        val actual = battlemapOf(listOf("x.", ".d"), listOf(Square(0, 0)), listOf(Square(1, 1)))
            .place(listOf(hero), listOf(goblin)).positions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ground with a square in darkness is not the same ground all lit`() {
        // Given
        val expected = Terrain(GridSize(2, 2), Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet())

        // When
        val actual = Terrain(
            GridSize(2, 2), Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet(),
            dark = setOf(Square(1, 1)),
        )

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `ground with a square in dim light is not the same ground all lit`() {
        // Given
        val expected = Terrain(GridSize(2, 2), Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet())

        // When
        val actual = Terrain(
            GridSize(2, 2), Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet(),
            dim = setOf(Square(1, 1)),
        )

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `opening the corners of a ground keeps its darkness`() {
        // Given
        val dark = Terrain(
            GridSize(4, 4), Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet(),
            dark = setOf(Square(3, 3)),
        )
        val expected = Light.Dark

        // When
        val actual = dark.opening(listOf(Square(0, 0)), listOf(Square(3, 0))).light(Square(3, 3))

        // Then
        assertEquals(expected, actual)
    }
}
