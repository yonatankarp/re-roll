package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A monster's spells made actions with its own numbers.
class SpellBookTest {
    @Test
    fun `a spell is an action with the caster's own numbers written in`() {
        // Given
        val names = listOf(
            "an attack cantrip and a save at a higher level",
            "a save spell with no printed numbers",
            "an attack spell with only a modifier",
            "the and spell words around a name",
            "a cast with no cost of its own takes the spell's",
        )
        val expected = SpellCasts.expectedFor(names)

        // When
        val actual = SpellCasts.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction spell is cast only from a reaction`() {
        // Given
        val names = listOf("a reaction spell from an action", "a reaction spell from a reaction")
        val expected = SpellCasts.expectedFor(names)

        // When
        val actual = SpellCasts.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell is left out where it does nothing is cast before the fight or names a kind no type names`() {
        // Given
        val names = listOf(
            "a spell that does nothing in a fight",
            "a kind no creature type names",
            "a self only limit is kept",
            "a spell before combat or in the armour class",
            "a spell no content plays or holds",
        )
        val expected = SpellCasts.expectedFor(names)

        // When
        val actual = SpellCasts.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a higher level adds targets area or dice where the spell's data says how`() {
        // Given
        val names = listOf(
            "more targets and a wider area at higher levels",
            "healing dice and a slot-only step at higher levels",
            "a rider grows with the slot",
            "a level the data cannot reach",
        )
        val expected = SpellCasts.expectedFor(names)

        // When
        val actual = SpellCasts.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aside chooses a damage type or limits a shape`() {
        // Given
        val names = listOf(
            "a damage type chosen",
            "a shape limited to forms without hit points or concentration",
        )
        val expected = SpellCasts.expectedFor(names)

        // When
        val actual = SpellCasts.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spellcasting entry's lists share their uses as they say`() {
        // Given
        val names = listOf("lists with uses per day and slots")
        val expected = SpellCasts.expectedFor(names)

        // When
        val actual = SpellCasts.readAll(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry has nothing to cast where every spell it lists is one a fight never needs`() {
        // Given
        val names = listOf(
            "nothing to cast for spells out of combat",
            "something to cast among them",
            "an empty list",
        )
        val expected = SpellCasts.expectedFor(names)

        // When
        val actual = SpellCasts.readAll(names)

        // Then
        assertEquals(expected, actual)
    }
}
