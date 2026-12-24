package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's tables looked up by a printed key, read from its saved page.
class LookupsTest {
    @Test
    fun `a key under a spanning label with an empty cell takes its own heading and columns from the next row`() {
        // Given
        val slugs = listOf("moss-thresholds")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table keyed by level is a lookup only where a column counts XP, as a check total is`() {
        // Given
        val slugs = listOf("moss-thresholds-2", "moss-thresholds-3")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll with an open end that no die alone picks from is looked up`() {
        // Given
        val slugs = listOf("moss-thresholds-4")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table under a die that is no roll table is a lookup, halves apart`() {
        // Given
        val slugs = listOf("coal-shapes", "coal-shapes-2", "half-alone", "half-alone-2", "broken-tables", "broken-tables-2", "broken-tables-3")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table keyed by challenge rating is named by its caption, one by theme by its heading, rows with no key or the wrong length left out`() {
        // Given
        val slugs = listOf("random-moss-hoard", "moss-hoards")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table keyed by a size, a count, a colour or a game is a lookup, the key read in any case`() {
        // Given
        val slugs = listOf("moss-by-monster-size", "moss-by-average-civilian-deaths-group", "moss-by-pool-color", "moss-by-tithe-game")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name or item table is a lookup only by a column that tells it is one`() {
        // Given
        val slugs = listOf("high-moss", "moss-evolution", "moss-attunement")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll for each level band under a die label over every column is keyed by its first band`() {
        // Given
        val slugs = listOf("moss-rarities")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grouped table keeps its rows when its label row has fewer cells than its columns`() {
        // Given
        val slugs = listOf("moss-awarded")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key with its own heading under a spanning label takes its columns from the next row`() {
        // Given
        val slugs = listOf("moss-labelled")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a label row over a key row starting the table makes the next row the key's`() {
        // Given
        val slugs = listOf("encounter-xp-budget-per-character")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no other table is looked up, not a roll table, a roster, a price list, a table with no columns or no row with a key, or a roll label over a key of its own`() {
        // Given
        val expected = TablesPage.expectedSlugs("ember-tables", "lookups")

        // When
        val actual = TablesPage.slugs("ember-tables", "lookups")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each lookups entry prints into its draft as recorded`() {
        // Given
        val expected = TablesPage.expectedYaml("ember-tables", "lookups")

        // When
        val actual = TablesPage.yaml("ember-tables", "lookups")

        // Then
        assertEquals(expected, actual)
    }
}
