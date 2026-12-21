package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's stat blocks read into monster entries.
class MonsterBlocksTest {
    @Test
    fun `a stat block's numbers kind abilities and saves are read`() {
        // Given
        val fields = listOf("id", "name", "size", "creatureType", "ac", "hp", "speed", "speeds", "abilities", "proficiency", "saves", "initiative", "multiattack", "text")
        val expected = Bestiary.expectedPart("ember-knight", fields)

        // When
        val actual = Bestiary.readPart("ember-knight", fields)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's defences traits and bonus tactics are its passives`() {
        // Given
        val fields = listOf("passives")
        val expected = Bestiary.expectedPart("ember-knight", fields)

        // When
        val actual = Bestiary.readPart("ember-knight", fields)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's actions and reactions are read with their costs and uses`() {
        // Given
        val fields = listOf("actions")
        val expected = Bestiary.expectedPart("ember-knight", fields)

        // When
        val actual = Bestiary.readPart("ember-knight", fields)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's legendary actions legendary resistance and lair actions are read`() {
        // Given
        val fields = listOf("legendaryResistance", "legendary", "lairActions")
        val expected = Bestiary.expectedPart("ember-knight", fields)

        // When
        val actual = Bestiary.readPart("ember-knight", fields)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a stat block holds that is not played is noted`() {
        // Given
        val fields = listOf("notes")
        val expected = Bestiary.expectedPart("ember-knight", fields)

        // When
        val actual = Bestiary.readPart("ember-knight", fields)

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
