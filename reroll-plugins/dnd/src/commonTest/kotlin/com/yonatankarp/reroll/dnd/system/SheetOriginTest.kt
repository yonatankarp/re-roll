package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill.Acrobatics
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Persuasion
import com.yonatankarp.reroll.dnd.ability.Skill.Stealth
import com.yonatankarp.reroll.dnd.ability.Skill.Survival
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.DROW
import com.yonatankarp.reroll.dnd.character.DWARF
import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.HUMAN
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.lineage
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spellAbility
import com.yonatankarp.reroll.dnd.character.weaponMastery
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// The sheet with every species: each class's own species, and the picks a species and its origin feats ask.
class SheetOriginTest {
    private val everySpecies = THE_RULES_WITH_EVERY_SPECIES

    @Test
    fun `a ready fighter is a dwarf, whose species asks nothing`() {
        // Given
        val expected = DWARF to emptyMap<String, List<String>>()

        // When
        val actual = theSheetAfter(readyHero(FIGHTER), rules = everySpecies).hero.let { it.species to it.originPicks }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready rogue is a drow elf with the keen senses skill left to it, casting with its best mental ability`() {
        // Given
        val expected = ELF to mapOf(
            "elf-lineage" to listOf("srd52:feature/elf-drow-lineage"),
            "elf-skills" to listOf("survival"),
            "elf-spellcasting" to listOf("wis"),
        )

        // When
        val actual = theSheetAfter(readyHero(ROGUE), rules = everySpecies).hero.let { it.species to it.originPicks }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready cleric is an elf whose keen senses take perception, insight being its class's`() {
        // Given
        val expected = mapOf(
            "elf-lineage" to listOf("srd52:feature/elf-drow-lineage"),
            "elf-skills" to listOf("perception"),
            "elf-spellcasting" to listOf("wis"),
        )

        // When
        val actual = theSheetAfter(readyHero(CLERIC), rules = everySpecies).hero.originPicks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready wizard is a human taking the intelligence skill left and Alert`() {
        // Given
        val expected = HUMAN to mapOf("human-skills" to listOf("nature"), "human-feat" to listOf("srd52:feat/alert"))

        // When
        val actual = theSheetAfter(readyHero(WIZARD), rules = everySpecies).hero.let { it.species to it.originPicks }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a human whose background gives Alert takes Skilled and its three skills`() {
        // Given
        val expected = mapOf(
            "human-skills" to listOf("survival"),
            "human-feat" to listOf("srd52:feat/skilled"),
            "skilled-skills" to listOf("medicine", "animalHandling", "deception"),
        )

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "species:${HUMAN.id}", rules = everySpecies).hero.originPicks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a human wizard who takes Skilled in place of Alert is asked its three skills`() {
        // Given
        val expected = listOf("stealth", "acrobatics", "sleightOfHand")

        // When
        val actual = theSheetAfter(readyHero(WIZARD), "pick:human-feat=srd52:feat/skilled", rules = everySpecies)
            .hero.originPicks["skilled-skills"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the species still on the old class's recommendation follows the new class`() {
        // Given
        val expected = HUMAN

        // When
        val actual = theSheetAfter(BUILD_YOURSELF, "class:${WIZARD.id}", rules = everySpecies).species

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue's elven origin stays when it becomes a cleric, its keen senses kept`() {
        // Given
        val expected = mapOf(
            "elf-lineage" to listOf("srd52:feature/elf-drow-lineage"),
            "elf-skills" to listOf("survival"),
            "elf-spellcasting" to listOf("wis"),
        )

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "class:${CLERIC.id}", rules = everySpecies).hero.originPicks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each origin pick may be swapped for another its choice offers, after the class's`() {
        // Given
        val expected = listOf(
            "pick:elf-lineage=srd52:feature/elf-high-elf-lineage", "pick:elf-lineage=srd52:feature/elf-wood-elf-lineage",
            "pick:elf-spellcasting=int", "pick:elf-spellcasting=cha",
        )

        // When
        val actual = theSheetOptionsAfter(readyHero(ROGUE), rules = everySpecies).takeLast(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an elf may cast its lineage's spells with another ability`() {
        // Given
        val expected = listOf("int")

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "pick:elf-spellcasting=int", rules = everySpecies)
            .hero.originPicks["elf-spellcasting"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready elf rogue begins with its lineage, its keen senses and its spellcasting ability`() {
        // Given
        val expected = buildOf(
            scoresOf("8/15/14/10/13/12"), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1),
            listOf(
                level(
                    ROGUE, skills(Acrobatics), skills(Perception), skills(Insight), skills(Persuasion),
                    expertise(Stealth), expertise(Acrobatics), weaponMastery("rapier"), weaponMastery("light-crossbow"),
                    lineage(DROW), skills(Survival), spellAbility(Wisdom),
                ),
            ),
            species = ELF,
        ).built()

        // When
        val actual = theHeroMadeBy(readyHero(ROGUE), rules = everySpecies).build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a human's skill that a new class's background gives is picked again`() {
        // Given
        val expected = listOf("survival")

        // When
        val actual = theSheetAfter(BUILD_YOURSELF, "species:${HUMAN.id}", "class:${ROGUE.id}", rules = everySpecies)
            .hero.originPicks["human-skills"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sheets that differ only in an origin pick are not the same`() {
        // Given
        val expected = theSheetAfter(readyHero(ROGUE), rules = everySpecies)

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "pick:elf-spellcasting=int", rules = everySpecies)

        // Then
        assertNotEquals(expected, actual)
    }
}
