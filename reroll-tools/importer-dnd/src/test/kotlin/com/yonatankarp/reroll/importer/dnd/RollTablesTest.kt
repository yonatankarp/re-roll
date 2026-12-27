package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's tables rolled on, read from its saved page: a die in the first column, every result covered once.
class RollTablesTest {
    @Test
    fun `a die heading is read in any case`() {
        // Given
        val slugs = listOf("upper-dice")
        val expected = TablesPage.expected("ember-tables", "tables", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "tables", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page with no title is its own book in a table's source`() {
        // Given
        val slugs = listOf("loose-sparks")
        val expected = TablesPage.expected("ember-untitled", "tables", slugs)

        // When
        val actual = TablesPage.actual("ember-untitled", "tables", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table before any heading is named Table, its source the book's title alone`() {
        // Given
        val slugs = listOf("table")
        val expected = TablesPage.expected("ember-tables", "tables", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "tables", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a d100 table is named by its caption, a roll of 00 read as 100`() {
        // Given
        val slugs = listOf("cinder-finds")
        val expected = TablesPage.expected("ember-tables", "tables", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "tables", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two tables under one heading take its name, the second numbered`() {
        // Given
        val slugs = listOf("market", "market-2")
        val expected = TablesPage.expected("ember-tables", "tables", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "tables", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table printed in halves under the same heading row is read as one`() {
        // Given
        val slugs = listOf("coal-shapes")
        val expected = TablesPage.expected("ember-tables", "tables", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "tables", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll of two dice starts at two, dashes and spaces in a range read alike, a footnote row left out and an unnamed column numbered`() {
        // Given
        val slugs = listOf("paired-sparks")
        val expected = TablesPage.expected("ember-tables", "tables", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "tables", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die heading with a space in it is read, and a short row with no roll under the last is a footnote`() {
        // Given
        val slugs = listOf("broken-tables", "broken-tables-2")
        val expected = TablesPage.expected("ember-tables", "tables", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "tables", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no other table is rolled on, not a half under another heading row, one ragged, with a row that is no roll, a gap or overlap, short of the die's top, or under no die`() {
        // Given
        val expected = TablesPage.expectedSlugs("ember-tables", "tables")

        // When
        val actual = TablesPage.slugs("ember-tables", "tables")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a footnote row with a cell spanning the row, or with nothing past its first cell, is left out`() {
        // Given
        fun page(footnote: String) = "<html><body><h4>Ember Omens</h4><table><thead><tr><th>1d2</th><th>Omen</th></tr></thead>" +
            "<tbody><tr><td>1</td><td>Smoke*</td></tr><tr><td>2</td><td>Ash</td></tr></tbody><tfoot>$footnote</tfoot></table></body></html>"
        val footnotes = listOf("<tr><td colspan=\"2\">*Made-up note.</td></tr>", "<tr><td>*Made-up note.</td><td></td></tr>")
        val expected = listOf(2, 2)

        // When
        val actual = footnotes.map { footnote ->
            ((parseTablesFromHtml(page(footnote), "ember").single().entry as Value.Mapping)["rows"] as Value.Sequence).items.size
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each tables entry prints into its draft as recorded`() {
        // Given
        val expected = TablesPage.expectedYaml("ember-tables", "tables")

        // When
        val actual = TablesPage.yaml("ember-tables", "tables")

        // Then
        assertEquals(expected, actual)
    }
}
