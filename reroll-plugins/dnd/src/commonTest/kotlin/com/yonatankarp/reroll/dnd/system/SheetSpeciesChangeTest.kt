package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.GNOME
import com.yonatankarp.reroll.dnd.character.HUMAN
import com.yonatankarp.reroll.dnd.character.WIZARD
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero changing species on the sheet: a pick for a choice the new species asks under the same
// name, as the ability its spells are cast with, stays; one for a choice of the same kind under another name does not.
class SheetSpeciesChangeTest {
    private val everySpecies = THE_RULES_WITH_EVERY_SPECIES

    @Test
    fun `a gnome wizard casting with wisdom still casts with wisdom as an elf, not with intelligence`() {
        // Given
        val answers = arrayOf(readyHero(WIZARD), "species:${GNOME.id}", "pick:gnome-spellcasting=wis", "species:${ELF.id}")
        val expected = listOf("wis")

        // When
        val actual = theSheetAfter(*answers, rules = everySpecies).hero.originPicks["elf-spellcasting"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gnome casting with charisma still casts with charisma as an elf`() {
        // Given
        val answers = arrayOf(BUILD_YOURSELF, "species:${GNOME.id}", "pick:gnome-spellcasting=cha", "species:${ELF.id}")
        val expected = listOf("cha")

        // When
        val actual = theSheetAfter(*answers, rules = everySpecies).hero.originPicks["elf-spellcasting"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an elf's keen senses taken as survival leave a human's skillful skill to the recommendation`() {
        // Given
        val answers = arrayOf(BUILD_YOURSELF, "species:${ELF.id}", "pick:elf-skills=survival", "species:${HUMAN.id}")
        val expected = listOf("stealth")

        // When
        val actual = theSheetAfter(*answers, rules = everySpecies).hero.originPicks["human-skills"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an elf built from nothing as a fighter casts with wisdom`() {
        // Given
        val expected = listOf("wis")

        // When
        val actual = theSheetAfter(BUILD_YOURSELF, "species:${ELF.id}", rules = everySpecies).hero.originPicks["elf-spellcasting"]

        // Then
        assertEquals(expected, actual)
    }
}
