package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// The tables, lookups and encounter budgets the rules do not read are held to their shape.
class UnreadTablesTest {
    @Test
    fun `a table whose rows cover its die with a cell under each column is whole`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = flawsOf("tables", aTable("[{ min: 1, max: 3, cells: [Gold] }, { min: 4, max: 6, cells: [Gems] }]", die = "2d6"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table's row whose results run backwards does not fit it`() {
        // Given
        val expected = listOf("rows: row 2 doesn't fit the table")

        // When
        val actual = flawsOf("tables", aTable("[{ min: 1, max: 3, cells: [Gold] }, { min: 6, max: 4, cells: [Gems] }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table's row with a cell more than its columns does not fit it`() {
        // Given
        val expected = listOf("rows: row 1 doesn't fit the table")

        // When
        val actual = flawsOf("tables", aTable("[{ min: 1, max: 6, cells: [Gold, Gems] }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table rolled on no die is refused`() {
        // Given
        val expected = listOf("die: must be a die, such as d100 or 2d6")

        // When
        val actual = flawsOf("tables", aTable(die = "d"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table of no rows is refused`() {
        // Given
        val expected = listOf("rows: must list at least 1 item")

        // When
        val actual = flawsOf("tables", aTable("[]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table's row that gives what an item gains gives something`() {
        // Given
        val expected = listOf("rows.0.passives: must list at least 1 item")

        // When
        val actual = flawsOf("tables", aTable("[{ min: 1, max: 6, cells: [Gold], passives: [] }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lookup's row whose picture is none of the books' is refused`() {
        // Given
        val expected = listOf("rows.0.art: must be a book's picture, such as books/assets/<book>/<file>.webp")

        // When
        val actual = flawsOf(
            "lookups",
            "{ id: 'a:lookup/deck', name: Deck, keyedBy: Card, columns: [Meaning], rows: [{ key: Fool, cells: [Folly], art: assets/fool.webp }], " +
                "back: books/assets/a/back.webp, source: A Book }",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lookup keeps the notes printed under it beside the marks in its cells`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = flawsOf("lookups", aLookup("['*Only by day.', '†Only by night.']"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lookup's footnotes are a list of one note or more, each with words in it`() {
        // Given
        val expected = listOf(
            listOf("footnotes: must list at least 1 item"),
            listOf("footnotes.1: must not be blank"),
            listOf("footnotes: expected a list, found text"),
        )

        // When
        val actual = listOf("[]", "['*Only by day.', ' ']", "'*Only by day.'").map { flawsOf("lookups", aLookup(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table's row that starts below 1 is refused`() {
        // Given
        val expected = listOf("rows.0.min: must be at least 1")

        // When
        val actual = flawsOf("tables", aTable("[{ min: 0, max: 6, cells: [Gold] }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lookup's picture under a book's folder written in capitals is none of the books'`() {
        // Given
        val expected = listOf("rows.0.art: must be a book's picture, such as books/assets/<book>/<file>.webp")

        // When
        val actual = flawsOf(
            "lookups",
            "{ id: 'a:lookup/deck', name: Deck, keyedBy: Card, columns: [Meaning], rows: [{ key: Fool, cells: [Folly], art: books/assets/Deck/fool.webp }], " +
                "source: A Book }",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lookup that names no key column is refused`() {
        // Given
        val expected = listOf("keyedBy: missing, expected text")

        // When
        val actual = flawsOf("lookups", "{ id: 'a:lookup/deck', name: Deck, columns: [Meaning], rows: [{ key: Fool, cells: [Folly] }], source: A Book }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter budget for a level past 20 is refused`() {
        // Given
        val expected = listOf("rows.0.level: must be at most 20")

        // When
        val actual = flawsOf("budgets", "{ id: 'a:budget/xp', name: XP, source: A Book, rows: [{ level: 21, low: 50, moderate: 75, high: 100 }] }")

        // Then
        assertEquals(expected, actual)
    }
}
