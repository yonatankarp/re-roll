package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's poisons, read from its saved page: a heading with a price whose first line names how it is delivered.
class PoisonsTest {
    @Test
    fun `a poison takes its price without its commas, its delivery and its first DC`() {
        // Given
        val slugs = listOf("grim-draught")
        val expected = TablesPage.expected("ember-dangers", "poisons", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "poisons", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a delivery in any case is read, and a poison with no DC has none`() {
        // Given
        val slugs = listOf("ash-kiss")
        val expected = TablesPage.expected("ember-dangers", "poisons", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "poisons", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second poison of one name is numbered`() {
        // Given
        val slugs = listOf("grim-draught-2")
        val expected = TablesPage.expected("ember-dangers", "poisons", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "poisons", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a price of commas alone is nothing`() {
        // Given
        val slugs = listOf("odd-price")
        val expected = TablesPage.expected("ember-dangers", "poisons", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "poisons", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no other heading is a poison, not one with no lines or a delivery the rules do not name`() {
        // Given
        val expected = TablesPage.expectedSlugs("ember-dangers", "poisons")

        // When
        val actual = TablesPage.slugs("ember-dangers", "poisons")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each poisons entry prints into its draft as recorded`() {
        // Given
        val expected = TablesPage.expectedYaml("ember-dangers", "poisons")

        // When
        val actual = TablesPage.yaml("ember-dangers", "poisons")

        // Then
        assertEquals(expected, actual)
    }
}
