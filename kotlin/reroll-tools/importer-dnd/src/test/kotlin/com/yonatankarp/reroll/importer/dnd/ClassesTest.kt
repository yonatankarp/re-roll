package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's classes read from its saved page, each level's features found through the heading its table links to.
class ClassesTest {
    @Test
    fun `a class's core traits give its hit die, abilities, saves, weapons with the properties they are limited to, armour and skill choice`() {
        // Given
        val slugs = listOf(
            "ashwarden",
            "kilnguard",
        )
        val expected = ClassesPage.expected("ember-classes", "classes", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "classes", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level table's dice keep the part that grows, its numbers and slots by level, and an options list is offered as its column grows`() {
        // Given
        val slugs = listOf(
            "ashwarden",
        )
        val expected = ClassesPage.expected("ember-classes", "classes-no-ids", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "classes-no-ids", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature's text gives the weapon mastery count where the table has no column for it, or two where it names none`() {
        // Given
        val slugs = listOf(
            "kilnguard",
            "hexweaver",
        )
        val expected = ClassesPage.expected("ember-classes", "classes-no-ids", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "classes-no-ids", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class with a chapter of its own lists its spells by the page's own and the known ids, noting those not found, and stores pact slots below their level`() {
        // Given
        val slugs = listOf(
            "hexweaver",
        )
        val expected = ClassesPage.expected("ember-classes", "classes", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "classes", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page with a class read with no known ids lists none of its spells`() {
        // Given
        val slugs = listOf(
            "flintguard",
        )
        val expected = ClassesPage.expected("ember-guards", "classes-no-ids", slugs)

        // When
        val actual = ClassesPage.actual("ember-guards", "classes-no-ids", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class reads only what its own core table and table of levels give`() {
        // Given
        val slugs = listOf(
            "flintguard",
        )
        val expected = ClassesPage.expected("ember-guards", "classes", slugs)

        // When
        val actual = ClassesPage.actual("ember-guards", "classes", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading with no core traits or no table of levels is no class`() {
        // Given
        val reads = listOf(
            "ember-classes" to "classes",
            "ember-handbook" to "classes",
            "ember-options" to "classes",
            "ember-guards" to "classes",
        )
        val expected = reads.map { (page, parser) -> ClassesPage.expectedSlugs(page, parser) }

        // When
        val actual = reads.map { (page, parser) -> ClassesPage.slugs(page, parser) }

        // Then
        assertEquals(expected, actual)
    }
}
