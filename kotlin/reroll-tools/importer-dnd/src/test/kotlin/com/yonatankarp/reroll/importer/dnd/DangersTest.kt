package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's traps and hazards, read from its saved page: a heading whose first line names its danger and levels.
class DangersTest {
    @Test
    fun `a trap takes its trigger, duration and DCs from its lines, and its scaling table's rows with their DC and damage, a row with no band left out`() {
        // Given
        val slugs = listOf("falling-rock")
        val expected = TablesPage.expected("ember-dangers", "traps", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "traps", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second trap of one name is numbered, its one level a band and its scaling with no DC or damage column`() {
        // Given
        val slugs = listOf("falling-rock-2")
        val expected = TablesPage.expected("ember-dangers", "traps", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "traps", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trap deadly at some levels and a nuisance at others keeps each band with its severity`() {
        // Given
        val slugs = listOf("split-snare")
        val expected = TablesPage.expected("ember-dangers", "traps", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "traps", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hazard counts every DC its lines print`() {
        // Given
        val slugs = listOf("bad-mold", "glow-fungus")
        val expected = TablesPage.expected("ember-dangers", "hazards", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "hazards", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table of effects under a hazard stays in its text and DCs`() {
        // Given
        val slugs = listOf("spark-squall")
        val expected = TablesPage.expected("ember-dangers", "hazards", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "hazards", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no other heading is a hazard, not plain prose`() {
        // Given
        val expected = TablesPage.expectedSlugs("ember-dangers", "hazards")

        // When
        val actual = TablesPage.slugs("ember-dangers", "hazards")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each hazards entry prints into its draft as recorded`() {
        // Given
        val expected = TablesPage.expectedYaml("ember-dangers", "hazards")

        // When
        val actual = TablesPage.yaml("ember-dangers", "hazards")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no other heading is a trap, not one with no lines, no band or its label not first`() {
        // Given
        val expected = TablesPage.expectedSlugs("ember-dangers", "traps")

        // When
        val actual = TablesPage.slugs("ember-dangers", "traps")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each traps entry prints into its draft as recorded`() {
        // Given
        val expected = TablesPage.expectedYaml("ember-dangers", "traps")

        // When
        val actual = TablesPage.yaml("ember-dangers", "traps")

        // Then
        assertEquals(expected, actual)
    }
}
