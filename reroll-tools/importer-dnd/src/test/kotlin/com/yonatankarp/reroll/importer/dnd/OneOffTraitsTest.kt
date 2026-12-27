package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// Traits one creature or a few have, read from their own wording.
class OneOffTraitsTest {
    private val entries = OneOffEntries("traits")

    @Test
    fun `a trait that heals it reads as regeneration`() {
        // Given
        val names = listOf("bloodied regeneration", "metabolism")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what it has while bloodied reads as passives that hold while bloodied`() {
        // Given
        val names = listOf(
            "bloodied save advantage",
            "bloodied condition immunities",
            "bloodied resistances",
            "bloodied but nothing known",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save against dropping to 0 hit points reads under another name only`() {
        // Given
        val names = listOf("fortitude", "fortitude by its own name")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defences against spells and charms read as immunities and save changes`() {
        // Given
        val names = listOf(
            "sleepless",
            "sleepless and charm resistant",
            "charm weakness",
            "dispel shutdown",
            "missile proof",
            "unhurt",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weakness when knocked prone reads with the save that ends it`() {
        // Given
        val names = listOf("prone deficiency", "prone deficiency of no ability")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `traits for the start of a fight and its own spells read as their passives`() {
        // Given
        val names = listOf(
            "initiative",
            "cast surge",
            "cast surge of an unknown spell",
            "sculptor",
            "sculptor with no count",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage of a type that slows it reads as a change to its speed`() {
        // Given
        val names = listOf("slowed", "slowed with disadvantage", "slowed by an unknown type")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `traits that change how it is fought read as their passives`() {
        // Given
        val names = listOf("ward", "berserk", "with a note")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area round it reads as an aura`() {
        // Given
        val names = listOf(
            "difficult ground",
            "barbs",
            "babble",
            "frightening appearance",
            "frightening appearance of an unknown condition",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what happens when it dies reads as a burst or a comeback`() {
        // Given
        val names = listOf(
            "death curse",
            "cursed escape",
            "succumbs",
            "revives with a boon",
            "revives with a boon as undead",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `heads that die and grow back read with what stops them`() {
        // Given
        val names = listOf("heads", "heads in digits")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trait played elsewhere or by another variant reads as a note`() {
        // Given
        val names = listOf(
            "no combat use",
            "played by another entry",
            "played by another entry with nothing left out",
            "another variant",
            "the variant played",
            "unknown",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readLabelled(names, ::oneOffTrait)

        // Then
        assertEquals(expected, actual)
    }
}
