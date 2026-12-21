package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's stat blocks read into monster entries.
class MonsterBlocksTest {
    @Test
    fun `a stat block's numbers defences traits actions reactions and legendary actions are read`() {
        // Given
        val expected = Bestiary.expected("ember-knight")

        // When
        val actual = Bestiary.read("ember-knight")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shapechanger's actions and passives are limited to the shapes their labels name`() {
        // Given
        val expected = Bestiary.expected("ember-wolf")

        // When
        val actual = Bestiary.read("ember-wolf")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older stat block's abilities saves attacks and guard are read`() {
        // Given
        val expected = Bestiary.expected("ember-brute")

        // When
        val actual = Bestiary.read("ember-brute")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `options folded under an entry and a variant's effects are read as the entry's options`() {
        // Given
        val expected = Bestiary.expected("ember-satyr")

        // When
        val actual = Bestiary.read("ember-satyr")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of damage types is read as the first when nothing else reads`() {
        // Given
        val expected = Bestiary.expected("ember-husk")

        // When
        val actual = Bestiary.read("ember-husk")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a block with no action read is kept on the second pass with a note`() {
        // Given
        val expected = Bestiary.expected("ember-mote")

        // When
        val actual = Bestiary.read("ember-mote")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older spellcaster's lists slots and caster numbers are read`() {
        // Given
        val expected = Bestiary.expected("ember-adept")

        // When
        val actual = Bestiary.read("ember-adept")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spellcaster with nothing to cast in a fight has no combat use`() {
        // Given
        val expected = Bestiary.expected("ember-lamp")

        // When
        val actual = Bestiary.read("ember-lamp")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack that counts heads takes them from a trait`() {
        // Given
        val expected = Bestiary.expected("ember-hydra")

        // When
        val actual = Bestiary.read("ember-hydra")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a block with no armour class or worded after its caster is no monster`() {
        // Given
        val expected = Bestiary.expectedSlugs

        // When
        val actual = Bestiary.slugs(Bestiary.monsters)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a value an entry places twice is printed once and referred back to`() {
        // Given
        val expected = Bestiary.expectedYaml

        // When
        val actual = Bestiary.yaml()

        // Then
        assertEquals(expected, actual)
    }
}
