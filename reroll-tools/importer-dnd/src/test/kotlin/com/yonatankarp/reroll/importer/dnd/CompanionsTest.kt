package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's companions read from its saved page: the stat blocks whose numbers come from whoever brings the creature.
class CompanionsTest {
    @Test
    fun `a stat block whose armour class and hit points are worded after its keeper is a companion, its scores read from its tables`() {
        // Given
        val slugs = listOf(
            "cinder-hound",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature whose attack bonus is its keeper's is a companion, each ability read from a row naming it beside a score, the later of two`() {
        // Given
        val slugs = listOf(
            "soot-doll",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit points worded after the spell's level make a companion with a printed armour class, its size the first word of its type line`() {
        // Given
        val slugs = listOf(
            "ember-wisp",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a type line that starts with no size gives the companion none`() {
        // Given
        val slugs = listOf(
            "flicker-moth",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older block is named by its title paragraph and reads its scores from their divs over its tables, the later of two`() {
        // Given
        val slugs = listOf(
            "hearth-spirit",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older plain frame holding a stat block title is read as a companion`() {
        // Given
        val slugs = listOf(
            "grate-imp",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's lines are read from paragraphs that carry attributes, as saved pages print them`() {
        // Given
        val slugs = listOf(
            "chunk-lantern",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit points worded after the summoner alone make a companion`() {
        // Given
        val slugs = listOf(
            "summoner-s-shade",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `caster words in capitals make a companion, while a speed label in lower case is not read`() {
        // Given
        val slugs = listOf(
            "shouting-spirit",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first of two headings names a companion, and an ability cell's markup is read as plain text`() {
        // Given
        val slugs = listOf(
            "gutter-hound",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the size comes from the first line only, not a later one starting with a size`() {
        // Given
        val slugs = listOf(
            "lantern-swarm",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older block is named by its first title paragraph, a later one kept among its lines`() {
        // Given
        val slugs = listOf(
            "flue-spirit",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older block's title paragraph is named by its plain text`() {
        // Given
        val slugs = listOf(
            "bellows-imp",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a title paragraph printed twice is taken out of the lines once, the second read as the first line`() {
        // Given
        val slugs = listOf(
            "small-echo",
        )
        val expected = CompanionsPage.expected("ember-kennel", "companions", slugs)

        // When
        val actual = CompanionsPage.actual("ember-kennel", "companions", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no other stat block is a companion, not one with printed numbers, no hit points, no title or an empty heading, a label run into its number, an attack whose bonus is printed with a minus sign, a heading worded like a caster's attack, a sidebar or the example`() {
        // Given
        val expected = CompanionsPage.expectedSlugs("ember-kennel", "companions")

        // When
        val actual = CompanionsPage.slugs("ember-kennel", "companions")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each companion prints into its draft as recorded`() {
        // Given
        val expected = CompanionsPage.expectedYaml("ember-kennel", "companions")

        // When
        val actual = CompanionsPage.yaml("ember-kennel", "companions")

        // Then
        assertEquals(expected, actual)
    }
}
