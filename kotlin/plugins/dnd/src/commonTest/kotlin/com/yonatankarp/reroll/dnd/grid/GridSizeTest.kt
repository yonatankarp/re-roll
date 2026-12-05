package com.yonatankarp.reroll.dnd.grid

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d4a.ts (nearestOpen), which printed the table.
class GridSizeTest {
    private class Near(
        val rows: List<String>,
        val from: Square,
        val expected: Square?,
        val alsoTaken: Set<Square> = emptySet(),
    )

    @Test
    fun aGridWithNoSquaresCannotBeBuilt() {
        // Given
        val refused = listOf(0 to 1, 1 to 0, -1 to 5)
        val expected = listOf(
            "A grid can't be 0 by 1 squares", "A grid can't be 1 by 0 squares", "A grid can't be -1 by 5 squares",
        )

        // When
        val actual = refused.map { (width, height) ->
            assertFailsWith<IllegalArgumentException> { GridSize(width, height) }.message
        }

        // Then
        assertEquals<List<String?>>(expected, actual)
    }

    @Test
    fun theNearestOpenSquareIsTheFirstFoundRingByRing() {
        // Given: o and O are taken squares, and the search starts from `from`
        val table = listOf(
            Near(listOf("s.."), from = Square(0, 0), expected = Square(0, 0)),
            Near(listOf("O.."), from = Square(0, 0), expected = Square(1, 0)),
            Near(listOf("Oo.", "..."), from = Square(0, 0), expected = Square(0, 1)),
            Near(listOf("Oo.", "o.."), from = Square(0, 0), expected = Square(1, 1)),
            Near(listOf("Oo.", "oo."), from = Square(0, 0), expected = Square(2, 0)),
            Near(listOf("ooo", "oOo", "oo."), from = Square(1, 1), expected = Square(2, 2)),
            Near(listOf("ooo", "oOo", "ooo"), from = Square(1, 1), expected = null),
            Near(listOf("o.o", "oOo", "ooo"), from = Square(1, 1), expected = Square(1, 0)),
            Near(listOf("ooo", ".Oo", "ooo"), from = Square(1, 1), expected = Square(0, 1)),
            Near(listOf("ooo", "oO.", "ooo"), from = Square(1, 1), expected = Square(2, 1)),
            Near(listOf("ooo", "oOo", "o.o"), from = Square(1, 1), expected = Square(1, 2)),
            Near(listOf("ooo", "oOo", ".o."), from = Square(1, 1), expected = Square(0, 2)),
            Near(listOf(".oo", "oOo", "oo."), from = Square(1, 1), expected = Square(0, 0)),
            Near(listOf("oo.", "oOo", ".oo"), from = Square(1, 1), expected = Square(0, 2)),
            Near(listOf("ooooo", "ooooo", "ooOoo", "ooooo", ".ooo."), from = Square(2, 2), expected = Square(0, 4)),
            Near(listOf("oooo.", "ooooo", "ooOoo", "ooooo", ".oooo"), from = Square(2, 2), expected = Square(0, 4)),
            Near(listOf("o...."), from = Square(0, 0), expected = Square(1, 0)),
            Near(listOf("oooo."), from = Square(0, 0), expected = Square(4, 0)),
            Near(listOf("O"), from = Square(0, 0), expected = null),
            Near(listOf("oo", "oo"), from = Square(5, 5), alsoTaken = setOf(Square(5, 5)), expected = null),
            Near(listOf("o.", "oo"), from = Square(5, 5), alsoTaken = setOf(Square(5, 5)), expected = null),
            Near(listOf("oo", "oo"), from = Square(2, 2), alsoTaken = setOf(Square(2, 2)), expected = null),
            Near(listOf("oo", "oo"), from = Square(2, 0), alsoTaken = setOf(Square(2, 0)), expected = null),
            Near(listOf("oo", "oo"), from = Square(5, 5), expected = Square(5, 5)),
            Near(listOf("..", ".."), from = Square(2, 2), expected = Square(2, 2)),
            Near(listOf("oo", "oo"), from = Square(2, 1), expected = Square(2, 1)),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            gridOf(row.rows).nearestOpen(row.from, squaresOf(row.rows, "oO").toSet() + row.alsoTaken)
        }

        // Then
        assertEquals(expected, actual)
    }

}
