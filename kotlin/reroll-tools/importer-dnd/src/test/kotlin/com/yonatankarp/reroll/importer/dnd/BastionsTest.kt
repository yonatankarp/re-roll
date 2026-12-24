package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's Bastion facilities and events, read from its saved page.
class BastionsTest {
    @Test
    fun `a facility described in a Bastion chapter takes its level, prerequisite and order from the chapter's table, its own lines kept as its text`() {
        // Given
        val slugs = listOf("ember-room", "ember-hall")
        val expected = TablesPage.expected("ember-dangers", "bastions", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "bastions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level that is no number, a prerequisite of a dash and an empty order are left out`() {
        // Given
        val slugs = listOf("ember-nook")
        val expected = TablesPage.expected("ember-dangers", "bastions", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "bastions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a facility printed alone takes its level, prerequisite and order from its first lines`() {
        // Given
        val slugs = listOf("ash-den")
        val expected = TablesPage.expected("ember-dangers", "bastions", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "bastions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a facility printed alone leaves out a prerequisite of None and an empty one or an empty order`() {
        // Given
        val slugs = listOf("soot-den", "coal-den")
        val expected = TablesPage.expected("ember-dangers", "bastions", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "bastions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each event described under Event Descriptions is an event, a heading below one part of its text`() {
        // Given
        val slugs = listOf("ember-rain", "cinder-guest")
        val expected = TablesPage.expected("ember-dangers", "bastions", slugs)

        // When
        val actual = TablesPage.actual("ember-dangers", "bastions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no other heading is a Bastion entry, not a facility the table does not list, one printed in another chapter, or a listed one printed with its level line drafted again as one alone`() {
        // Given
        val expected = TablesPage.expectedSlugs("ember-dangers", "bastions")

        // When
        val actual = TablesPage.slugs("ember-dangers", "bastions")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each bastions entry prints into its draft as recorded`() {
        // Given
        val expected = TablesPage.expectedYaml("ember-dangers", "bastions")

        // When
        val actual = TablesPage.yaml("ember-dangers", "bastions")

        // Then
        assertEquals(expected, actual)
    }
}
