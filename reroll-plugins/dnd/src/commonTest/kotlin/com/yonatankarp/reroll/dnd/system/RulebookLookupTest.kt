package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.TIEFLING
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.classId
import com.yonatankarp.reroll.dnd.character.srdBackground
import com.yonatankarp.reroll.dnd.character.srdSpecies
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

// The classes, species and backgrounds a rulebook holds, found by their ids, as a save names them.

class RulebookLookupTest {
    @Test
    fun `the cleric, first of the classes, is found by its id`() {
        // Given
        val expected = CLERIC

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.characterClass(CLERIC.id)

        // Then
        assertSame(expected, actual)
    }

    @Test
    fun `the rogue, among the classes, is found by its id`() {
        // Given
        val expected = ROGUE

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.characterClass(ROGUE.id)

        // Then
        assertSame(expected, actual)
    }

    @Test
    fun `the wizard, last of the classes, is found by its id`() {
        // Given
        val expected = WIZARD

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.characterClass(WIZARD.id)

        // Then
        assertSame(expected, actual)
    }

    @Test
    fun `a class the content does not hold is not found`() {
        // Given
        val bard = classId("srd52:class/bard")

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.characterClass(bard)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a rulebook with only pregens finds no class`() {
        // Given
        val cleric = CLERIC.id

        // When
        val actual = SRD_RULEBOOK.characterClass(cleric)

        // Then
        assertNull(actual)
    }

    @Test
    fun `the halfling, first of the species, is found by its id`() {
        // Given
        val expected = HALFLING

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.species(HALFLING.id)

        // Then
        assertSame(expected, actual)
    }

    @Test
    fun `the tiefling, last of every species, is found by its id`() {
        // Given
        val expected = TIEFLING

        // When
        val actual = THE_RULEBOOK_WITH_EVERY_SPECIES.species(TIEFLING.id)

        // Then
        assertSame(expected, actual)
    }

    @Test
    fun `a species the content does not hold is not found`() {
        // Given
        val elf = srdSpecies("elf")

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.species(elf)

        // Then
        assertNull(actual)
    }

    @Test
    fun `the acolyte, first of the backgrounds, is found by its id`() {
        // Given
        val expected = ACOLYTE

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.background(ACOLYTE.id)

        // Then
        assertSame(expected, actual)
    }

    @Test
    fun `the criminal, among the backgrounds, is found by its id`() {
        // Given
        val expected = CRIMINAL

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.background(CRIMINAL.id)

        // Then
        assertSame(expected, actual)
    }

    @Test
    fun `the soldier, last of the backgrounds, is found by its id`() {
        // Given
        val expected = SOLDIER

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.background(SOLDIER.id)

        // Then
        assertSame(expected, actual)
    }

    @Test
    fun `a background the content does not hold is not found`() {
        // Given
        val noble = srdBackground("noble")

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.background(noble)

        // Then
        assertNull(actual)
    }
}
