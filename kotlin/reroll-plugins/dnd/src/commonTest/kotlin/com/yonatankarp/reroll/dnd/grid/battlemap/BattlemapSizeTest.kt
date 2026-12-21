package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.ColumnsOutOfRange
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.NoStarts
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.RowsOutOfRange
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.StartNotOpen
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Side
import com.yonatankarp.reroll.dnd.grid.findings
import com.yonatankarp.reroll.dnd.grid.marksOf
import kotlin.test.Test
import kotlin.test.assertEquals

private class Sized(val columns: Int, val rows: Int, val monsters: Square, val expected: List<Finding>)

class BattlemapSizeTest {
    @Test
    fun `a map is 2 to 60 squares across and 2 to 60 down`() {
        // Given: an open map of each size, the party starting in its first square and the monsters on another
        val table = listOf(
            Sized(2, 2, monsters = Square(1, 1), expected = emptyList()),
            Sized(60, 2, monsters = Square(59, 1), expected = emptyList()),
            Sized(2, 60, monsters = Square(1, 59), expected = emptyList()),
            Sized(1, 2, monsters = Square(0, 1), expected = listOf(ColumnsOutOfRange(1))),
            Sized(2, 1, monsters = Square(1, 0), expected = listOf(RowsOutOfRange(1))),
            Sized(61, 2, monsters = Square(1, 1), expected = listOf(ColumnsOutOfRange(61))),
            Sized(2, 61, monsters = Square(1, 1), expected = listOf(RowsOutOfRange(61))),
            Sized(1, 61, monsters = Square(0, 1), expected = listOf(ColumnsOutOfRange(1), RowsOutOfRange(61))),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { size ->
            val written = List(size.rows) { ".".repeat(size.columns) }
            Battlemap.of(size.columns, size.rows, marksOf(written), listOf(Square(0, 0)), listOf(size.monsters)).findings()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map of no squares is refused for its size and for starts that have no square`() {
        // Given
        val written = emptyList<String>()
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(0, 0))
        val expected = listOf<Finding>(
            ColumnsOutOfRange(0),
            RowsOutOfRange(0),
            StartNotOpen(Side.Party, Square(0, 0)),
            StartNotOpen(Side.Monsters, Square(0, 0)),
        )

        // When
        val actual = Battlemap.of(columns = 0, rows = 0, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a huge map with nothing marked is refused for its size without being walked`() {
        // Given
        val written = emptyList<String>()
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(1, 1))
        val expected = listOf<Finding>(
            ColumnsOutOfRange(30_000),
            RowsOutOfRange(30_000),
        )

        // When
        val actual = Battlemap.of(columns = 30_000, rows = 30_000, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map too wide is not also found to wall the party in`() {
        // Given
        val written = List(2) { ".#" + ".".repeat(59) }
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(60, 1))
        val expected = listOf<Finding>(ColumnsOutOfRange(61))

        // When
        val actual = Battlemap.of(columns = 61, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map too tall is not also found to wall the party in`() {
        // Given
        val written = listOf("..", "##") + List(59) { ".." }
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(1, 60))
        val expected = listOf<Finding>(RowsOutOfRange(61))

        // When
        val actual = Battlemap.of(columns = 2, rows = 61, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map too narrow is told so before a side with no start`() {
        // Given
        val written = listOf(".", ".")
        val party = emptyList<Square>()
        val monsters = listOf(Square(0, 1))
        val expected = listOf<Finding>(ColumnsOutOfRange(1), NoStarts(Side.Party))

        // When
        val actual = Battlemap.of(columns = 1, rows = 2, marksOf(written), party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }
}
