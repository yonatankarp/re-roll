package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.UnknownCode
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.WrongRowCount
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap.Finding.WrongRowLength
import com.yonatankarp.reroll.dnd.grid.findings
import kotlin.test.Test
import kotlin.test.assertEquals

class BattlemapWrittenRowsTest {
    @Test
    fun `a row with a code the rules do not know is refused`() {
        // Given
        val written = listOf(
            "..?",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(UnknownCode(row = 0))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each row with an unknown code is found and then the row too many`() {
        // Given
        val written = listOf(
            "A..",
            ".b.",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(
            UnknownCode(row = 0),
            UnknownCode(row = 1),
            WrongRowCount(written = 3, rows = 2),
        )

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map may use the codes for walls rough ground cover and dim light`() {
        // Given
        val written = listOf(
            "#.~",
            "htd",
        )
        val party = listOf(Square(1, 0))
        val monsters = listOf(Square(2, 1))
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map may use the codes x and w`() {
        // Given
        val written = listOf(
            "xw.",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = emptyList<Finding>()

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a space is no code`() {
        // Given
        val written = listOf(
            ".. ",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(UnknownCode(row = 0))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a capital letter is no code`() {
        // Given
        val written = listOf(
            "..H",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(UnknownCode(row = 0))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map with fewer rows written than it has is refused`() {
        // Given
        val written = listOf("...")
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 0))
        val expected = listOf<Finding>(WrongRowCount(written = 1, rows = 2))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map with more rows written than it has is refused`() {
        // Given
        val written = listOf(
            "...",
            "...",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(WrongRowCount(written = 3, rows = 2))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each row shorter or longer than the map is wide is found`() {
        // Given
        val written = listOf(
            "...",
            "..",
            "....",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 2))
        val expected = listOf<Finding>(
            WrongRowLength(row = 1, written = 2, columns = 3),
            WrongRowLength(row = 2, written = 4, columns = 3),
        )

        // When
        val actual = Battlemap.of(columns = 3, rows = 3, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a first row too short is found`() {
        // Given
        val written = listOf(
            "..",
            "...",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(WrongRowLength(row = 0, written = 2, columns = 3))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a last row too long is found`() {
        // Given
        val written = listOf(
            "...",
            "....",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(WrongRowLength(row = 1, written = 4, columns = 3))

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rows with nothing written are too short`() {
        // Given
        val written = listOf(
            "",
            "",
        )
        val party = listOf(Square(0, 0))
        val monsters = listOf(Square(2, 1))
        val expected = listOf<Finding>(
            WrongRowLength(row = 0, written = 0, columns = 3),
            WrongRowLength(row = 1, written = 0, columns = 3),
        )

        // When
        val actual = Battlemap.of(columns = 3, rows = 2, written, party, monsters).findings()

        // Then
        assertEquals(expected, actual)
    }
}
