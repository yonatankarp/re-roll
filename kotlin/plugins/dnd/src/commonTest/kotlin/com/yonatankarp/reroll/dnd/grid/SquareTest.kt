package com.yonatankarp.reroll.dnd.grid

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d4a.ts (distanceFeet).
class SquareTest {
    private class Row(val from: Square, val to: Square, val expected: Int)

    @Test
    fun squaresAreFiveFeetApartDiagonallyToo() {
        // Given
        val table = listOf(
            Row(Square(0, 0), Square(0, 0), expected = 0),
            Row(Square(0, 0), Square(1, 0), expected = 5),
            Row(Square(0, 0), Square(0, 1), expected = 5),
            Row(Square(0, 0), Square(1, 1), expected = 5),
            Row(Square(0, 0), Square(3, 1), expected = 15),
            Row(Square(0, 0), Square(1, 3), expected = 15),
            Row(Square(3, 1), Square(0, 0), expected = 15),
            Row(Square(1, 3), Square(0, 0), expected = 15),
            Row(Square(2, 7), Square(9, 4), expected = 35),
            Row(Square(9, 4), Square(2, 7), expected = 35),
            Row(Square(5, 5), Square(5, 0), expected = 25),
            Row(Square(0, 5), Square(6, 5), expected = 30),
            Row(Square(4, 4), Square(0, 8), expected = 20),
            Row(Square(0, 0), Square(100, 99), expected = 500),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { it.from.feetTo(it.to) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aSquareLeftOfOrAboveTheGridCannotBeBuilt() {
        // Given
        val refused = listOf(-1 to 0, 0 to -1, -1 to -1)
        val expected = listOf("A square can't be at -1, 0", "A square can't be at 0, -1", "A square can't be at -1, -1")

        // When
        val actual = refused.map { (x, y) -> assertFailsWith<IllegalArgumentException> { Square(x, y) }.message }

        // Then
        assertEquals<List<String?>>(expected, actual)
    }
}
