package com.yonatankarp.reroll.dnd.grid

import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d4b.ts (directionName).
class DirectionTest {
    private class Row(val origin: Square, val aim: Square, val expected: Direction?)

    @Test
    fun aNeighbourLiesInOneOfEightDirectionsAndNoOtherSquareInAny() {
        // Given
        val table = listOf(
            Row(Square(2, 2), Square(2, 1), expected = Direction.North),
            Row(Square(2, 2), Square(3, 1), expected = Direction.NorthEast),
            Row(Square(2, 2), Square(3, 2), expected = Direction.East),
            Row(Square(2, 2), Square(3, 3), expected = Direction.SouthEast),
            Row(Square(2, 2), Square(2, 3), expected = Direction.South),
            Row(Square(2, 2), Square(1, 3), expected = Direction.SouthWest),
            Row(Square(2, 2), Square(1, 2), expected = Direction.West),
            Row(Square(2, 2), Square(1, 1), expected = Direction.NorthWest),
            Row(Square(2, 2), Square(2, 2), expected = null),
            Row(Square(2, 2), Square(4, 2), expected = null),
            Row(Square(2, 2), Square(2, 0), expected = null),
            Row(Square(2, 2), Square(4, 4), expected = null),
            Row(Square(0, 0), Square(1, 1), expected = Direction.SouthEast),
            Row(Square(0, 0), Square(0, 2), expected = null),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { Direction.between(it.origin, it.aim) }

        // Then
        assertEquals(expected, actual)
    }
}
