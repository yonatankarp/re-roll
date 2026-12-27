package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

// The ground a fight keeps, compared as the state compares it: walls by their squares and opened corners, the rest
// square by square.

private val PINES = setOf(Square(0, 0), Square(1, 1))
private val CORNER = Walls.Corner(1, 1)

private fun walls(squares: Set<Square> = PINES, corners: Set<Walls.Corner> = emptySet()) = Walls(squares, corners)

private fun ground(
    grid: GridSize = GridSize(4, 4),
    walls: Walls = walls(),
    difficult: Set<Square> = setOf(Square(2, 2)),
    half: Set<Square> = setOf(Square(3, 0)),
    threeQuarters: Set<Square> = setOf(Square(0, 3)),
    shallow: Set<Square> = setOf(Square(1, 3)),
    deep: Set<Square> = setOf(Square(2, 3)),
) = Terrain(grid, walls, difficult, half, threeQuarters, shallow = shallow, deep = deep)

class GroundSamenessTest {
    @Test
    fun `the same walls twice are the same and hash alike`() {
        // Given
        val expected = walls(corners = setOf(CORNER)).let { it to it.hashCode() }

        // When
        val actual = walls(corners = setOf(CORNER)).let { it to it.hashCode() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walls apart only in their opened corners are not the same`() {
        // Given
        val expected = walls()

        // When
        val actual = walls(corners = setOf(CORNER))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `walls apart only in their squares are not the same`() {
        // Given
        val expected = walls()

        // When
        val actual = walls(squares = setOf(Square(0, 0)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `the same ground twice is the same and hashes alike`() {
        // Given
        val expected = ground().let { it to it.hashCode() }

        // When
        val actual = ground().let { it to it.hashCode() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `grounds apart only in their grid are not the same`() {
        // Given
        val expected = ground()

        // When
        val actual = ground(grid = GridSize(5, 4))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `grounds apart only in their walls are not the same`() {
        // Given
        val expected = ground()

        // When
        val actual = ground(walls = walls(corners = setOf(CORNER)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `grounds apart only in their difficult terrain are not the same`() {
        // Given
        val expected = ground()

        // When
        val actual = ground(difficult = emptySet())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `grounds apart only in their half cover are not the same`() {
        // Given
        val expected = ground()

        // When
        val actual = ground(half = emptySet())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `grounds apart only in their three-quarters cover are not the same`() {
        // Given
        val expected = ground()

        // When
        val actual = ground(threeQuarters = emptySet())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `ground with more difficult squares keeps the rest as it was`() {
        // Given
        val expected = ground(difficult = setOf(Square(2, 2), Square(3, 3)))

        // When
        val actual = ground().withDifficult(setOf(Square(3, 3)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a jump is no feet or more`() {
        // Given
        val expected = "A jump is no feet or more"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { LongJump(-1, 10, 10) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ground apart only in being under the sky in daylight is not the same`() {
        // Given
        val expected = ground()

        // When
        val actual = ground().withSunlight(true)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `grounds apart only in their shallow water are not the same`() {
        // Given
        val expected = ground()

        // When
        val actual = ground(shallow = emptySet())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `grounds apart only in their deep water are not the same`() {
        // Given
        val expected = ground()

        // When
        val actual = ground(deep = emptySet())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `ground with more difficult squares keeps its water`() {
        // Given
        val expected = setOf(Square(1, 3)) to setOf(Square(2, 3))

        // When
        val actual = ground().withDifficult(setOf(Square(3, 3))).let { it.shallow to it.deep }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ground as a climber finds it keeps its water`() {
        // Given
        val expected = setOf(Square(1, 3)) to setOf(Square(2, 3))

        // When
        val actual = ground().withDifficultOnly(emptySet()).let { it.shallow to it.deep }

        // Then
        assertEquals(expected, actual)
    }
}
