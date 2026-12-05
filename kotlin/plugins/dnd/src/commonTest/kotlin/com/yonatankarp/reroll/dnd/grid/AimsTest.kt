package com.yonatankarp.reroll.dnd.grid

import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d4b.ts (aimSquares).
class AimsTest {
    private class Around(val grid: GridSize, val origin: Square, val expected: List<Square>)

    private class Within(val grid: GridSize, val origin: Square, val feet: Int, val expected: List<Square>)

    @Test
    fun anAreaFromItsCasterIsAimedAtANeighbourOnTheGridClockwiseFromNorth() {
        // Given
        val table = listOf(
            Around(
                GridSize(5, 5), origin = Square(2, 2),
                expected = listOf(
                    Square(2, 1), Square(3, 1), Square(3, 2), Square(3, 3), Square(2, 3), Square(1, 3), Square(1, 2),
                    Square(1, 1),
                ),
            ),
            Around(
                GridSize(5, 5), origin = Square(0, 0),
                expected = listOf(Square(1, 0), Square(1, 1), Square(0, 1)),
            ),
            Around(
                GridSize(5, 5), origin = Square(4, 4),
                expected = listOf(Square(4, 3), Square(3, 4), Square(3, 3)),
            ),
            Around(
                GridSize(5, 5), origin = Square(0, 2),
                expected = listOf(Square(0, 1), Square(1, 1), Square(1, 2), Square(1, 3), Square(0, 3)),
            ),
            Around(
                GridSize(5, 5), origin = Square(2, 0),
                expected = listOf(Square(3, 0), Square(3, 1), Square(2, 1), Square(1, 1), Square(1, 0)),
            ),
            Around(
                GridSize(5, 5), origin = Square(4, 2),
                expected = listOf(Square(4, 1), Square(4, 3), Square(3, 3), Square(3, 2), Square(3, 1)),
            ),
            Around(
                GridSize(5, 5), origin = Square(2, 4),
                expected = listOf(Square(2, 3), Square(3, 3), Square(3, 4), Square(1, 4), Square(1, 3)),
            ),
            Around(
                GridSize(1, 1), origin = Square(0, 0),
                expected = emptyList(),
            ),
            Around(
                GridSize(2, 1), origin = Square(0, 0),
                expected = listOf(Square(1, 0)),
            ),
            Around(
                GridSize(5, 5), origin = Square(5, 2),
                expected = listOf(Square(4, 3), Square(4, 2), Square(4, 1)),
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { it.grid.aimsAround(it.origin) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun anAreaCastAtRangeIsAimedAtAnySquareThatCloseRowByRow() {
        // Given
        val table = listOf(
            Within(
                GridSize(5, 4), origin = Square(2, 2), feet = 0,
                expected = listOf(Square(2, 2)),
            ),
            Within(
                GridSize(5, 4), origin = Square(2, 2), feet = 5,
                expected = listOf(
                    Square(1, 1), Square(2, 1), Square(3, 1), Square(1, 2), Square(2, 2), Square(3, 2), Square(1, 3),
                    Square(2, 3), Square(3, 3),
                ),
            ),
            Within(
                GridSize(5, 4), origin = Square(2, 2), feet = 9,
                expected = listOf(
                    Square(1, 1), Square(2, 1), Square(3, 1), Square(1, 2), Square(2, 2), Square(3, 2), Square(1, 3),
                    Square(2, 3), Square(3, 3),
                ),
            ),
            Within(
                GridSize(5, 4), origin = Square(2, 2), feet = 10,
                expected = listOf(
                    Square(0, 0), Square(1, 0), Square(2, 0), Square(3, 0), Square(4, 0), Square(0, 1), Square(1, 1),
                    Square(2, 1), Square(3, 1), Square(4, 1), Square(0, 2), Square(1, 2), Square(2, 2), Square(3, 2),
                    Square(4, 2), Square(0, 3), Square(1, 3), Square(2, 3), Square(3, 3), Square(4, 3),
                ),
            ),
            Within(
                GridSize(5, 4), origin = Square(0, 0), feet = 10,
                expected = listOf(
                    Square(0, 0), Square(1, 0), Square(2, 0), Square(0, 1), Square(1, 1), Square(2, 1), Square(0, 2),
                    Square(1, 2), Square(2, 2),
                ),
            ),
            Within(
                GridSize(5, 4), origin = Square(4, 3), feet = 5,
                expected = listOf(Square(3, 2), Square(4, 2), Square(3, 3), Square(4, 3)),
            ),
            Within(
                GridSize(3, 3), origin = Square(1, 1), feet = 60,
                expected = listOf(
                    Square(0, 0), Square(1, 0), Square(2, 0), Square(0, 1), Square(1, 1), Square(2, 1), Square(0, 2),
                    Square(1, 2), Square(2, 2),
                ),
            ),
            Within(
                GridSize(5, 4), origin = Square(6, 1), feet = 10,
                expected = listOf(Square(4, 0), Square(4, 1), Square(4, 2), Square(4, 3)),
            ),
            Within(
                GridSize(5, 4), origin = Square(2, 2), feet = -5,
                expected = emptyList(),
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { it.grid.aimsWithin(it.origin, it.feet) }

        // Then
        assertEquals(expected, actual)
    }
}
