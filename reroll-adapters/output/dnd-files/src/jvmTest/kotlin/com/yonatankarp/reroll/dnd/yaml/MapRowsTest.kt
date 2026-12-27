package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.yaml.MapRows.Finding
import com.yonatankarp.reroll.dnd.yaml.MapRows.Finding.UnknownCode
import com.yonatankarp.reroll.dnd.yaml.MapRows.Finding.WrongRowCount
import com.yonatankarp.reroll.dnd.yaml.MapRows.Finding.WrongRowLength
import kotlin.test.Test
import kotlin.test.assertEquals

// A map's rows as its file writes them: one code a square, of those the rules know, a row for each row and a code for
// each column.
class MapRowsTest {
    @Test
    fun `a row with a code the rules do not know is refused`() {
        // Given
        val written = listOf(
            "..?",
            "...",
        )
        val expected = listOf<Finding>(UnknownCode(row = 0))

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each row with an unknown code is found and then the row too many`() {
        // Given
        val written = listOf(
            "A..",
            ".q.",
            "...",
        )
        val expected = listOf<Finding>(
            UnknownCode(row = 0),
            UnknownCode(row = 1),
            WrongRowCount(written = 3, rows = 2),
        )

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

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
        val expected = emptyList<Finding>()

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map may use the code x`() {
        // Given
        val written = listOf(
            "x..",
            "...",
        )
        val expected = emptyList<Finding>()

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map may use the codes for shallow and deep water`() {
        // Given
        val written = listOf(
            ".w.",
            "W..",
        )
        val expected = emptyList<Finding>()

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `w marks shallow water and W deep water`() {
        // Given
        val written = listOf(
            ".wW",
            "Ww.",
        )
        val expected = setOf(Square(1, 0), Square(1, 1)) to setOf(Square(2, 0), Square(0, 1))

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).marks.let { it.shallow to it.deep }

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
        val expected = listOf<Finding>(UnknownCode(row = 0))

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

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
        val expected = listOf<Finding>(UnknownCode(row = 0))

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map with fewer rows written than it has is refused`() {
        // Given
        val written = listOf("...")
        val expected = listOf<Finding>(WrongRowCount(written = 1, rows = 2))

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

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
        val expected = listOf<Finding>(WrongRowCount(written = 3, rows = 2))

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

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
        val expected = listOf<Finding>(
            WrongRowLength(row = 1, written = 2, columns = 3),
            WrongRowLength(row = 2, written = 4, columns = 3),
        )

        // When
        val actual = MapRows.of(written, columns = 3, rows = 3).findings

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
        val expected = listOf<Finding>(WrongRowLength(row = 0, written = 2, columns = 3))

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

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
        val expected = listOf<Finding>(WrongRowLength(row = 1, written = 4, columns = 3))

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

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
        val expected = listOf<Finding>(
            WrongRowLength(row = 0, written = 0, columns = 3),
            WrongRowLength(row = 1, written = 0, columns = 3),
        )

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a row too many is found before a row of the wrong length`() {
        // Given
        val written = listOf(
            "...",
            "..",
            "...",
        )
        val expected = listOf<Finding>(
            WrongRowCount(written = 3, rows = 2),
            WrongRowLength(row = 1, written = 2, columns = 3),
        )

        // When
        val actual = MapRows.of(written, columns = 3, rows = 2).findings

        // Then
        assertEquals(expected, actual)
    }
}
