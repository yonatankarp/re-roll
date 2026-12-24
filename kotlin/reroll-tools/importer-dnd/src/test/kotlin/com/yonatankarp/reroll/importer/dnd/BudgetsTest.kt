package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's encounter XP budgets per character, read from its saved page.
class BudgetsTest {
    @Test
    fun `a budget's rows are those of four whole numbers, commas left out and an empty cell zero`() {
        // Given
        val slugs = listOf("xp-budget-per-character")
        val expected = TablesPage.expected("ember-tables", "budgets", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "budgets", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a budget's heading row may follow a label row`() {
        // Given
        val slugs = listOf("encounter-xp-budget-per-character")
        val expected = TablesPage.expected("ember-tables", "budgets", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "budgets", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no other table is a budget, not one whose heading row is not level and low`() {
        // Given
        val expected = TablesPage.expectedSlugs("ember-tables", "budgets")

        // When
        val actual = TablesPage.slugs("ember-tables", "budgets")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each budgets entry prints into its draft as recorded`() {
        // Given
        val expected = TablesPage.expectedYaml("ember-tables", "budgets")

        // When
        val actual = TablesPage.yaml("ember-tables", "budgets")

        // Then
        assertEquals(expected, actual)
    }
}
