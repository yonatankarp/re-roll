package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterSpellcastingTest {
    @Test
    fun `the cleric casts with wisdom`() {
        // Given
        val character = theCleric()
        val expected = Ability.Wisdom

        // When
        val actual = character.spellAbility

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clerics spell save dc is eight and its proficiency bonus and wisdom modifier`() {
        // Given: Wisdom 17 and a proficiency bonus of 2
        val character = theCleric()
        val expected = 13

        // When
        val actual = character.spellSaveDc

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clerics spell attack bonus is its proficiency bonus and wisdom modifier`() {
        // Given: Wisdom 17 and a proficiency bonus of 2
        val character = theCleric()
        val expected = 5

        // When
        val actual = character.spellAttackBonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard casts with intelligence`() {
        // Given
        val character = theWizard()
        val expected = Ability.Intelligence

        // When
        val actual = character.spellAbility

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level five the proficiency bonus raises the spell save dc`() {
        // Given: the wizard at level 5, Intelligence 17
        val character = theWizard(level = 5)
        val expected = 14

        // When
        val actual = character.spellSaveDc

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level five the proficiency bonus raises the spell attack bonus`() {
        // Given: the wizard at level 5, Intelligence 17
        val character = theWizard(level = 5)
        val expected = 6

        // When
        val actual = character.spellAttackBonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two casting classes the one with more levels gives the ability`() {
        // Given: one Wizard level, then two Cleric levels
        val character = aWizardWith(listOf(wizardFirstLevel, level(CLERIC), level(CLERIC)))
        val expected = Ability.Wisdom

        // When
        val actual = character.spellAbility

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two casting classes the spell save dc is from the ability of the one with more levels`() {
        // Given: one Wizard level, then two Cleric levels; Wisdom 12
        val character = aWizardWith(listOf(wizardFirstLevel, level(CLERIC), level(CLERIC)))
        val expected = 11

        // When
        val actual = character.spellSaveDc

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of casting classes with as many levels the first taken gives the ability`() {
        // Given: one Wizard level, then one Cleric level
        val character = aWizardWith(listOf(wizardFirstLevel, level(CLERIC)))
        val expected = Ability.Intelligence

        // When
        val actual = character.spellAbility

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character who casts nothing and knows no spell has no ability`() {
        // Given
        val character = theFighter()
        val expected = null

        // When
        val actual = character.spellAbility

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character with no spellcasting ability has a spell save dc of eight and its proficiency bonus`() {
        // Given
        val character = theFighter()
        val expected = 10

        // When
        val actual = character.spellSaveDc

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character with no spellcasting ability has its proficiency bonus as its spell attack bonus`() {
        // Given
        val character = theFighter()
        val expected = 2

        // When
        val actual = character.spellAttackBonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character with no casting class casts what it knows with its best mental ability`() {
        // Given: the fighter answering Fire Bolt, Wisdom 12 its best of Intelligence 8, Wisdom 12 and Charisma 10
        val character = theFighterKnowing(FIRE_BOLT)
        val expected = Ability.Wisdom

        // When
        val actual = character.spellAbility

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character with no casting class hits with what it knows by its best mental ability`() {
        // Given: the fighter answering Fire Bolt, Wisdom 12 its best of Intelligence 8, Wisdom 12 and Charisma 10
        val character = theFighterKnowing(FIRE_BOLT)
        val expected = 3

        // When
        val actual = actionOf(character, KnownAction.Id.Cast(FIRE_BOLT.id)).attack.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class that casts nothing taken first leaves the ability to the one that does`() {
        // Given: one Fighter level, then the wizard pregen's level
        val character = aWizardWith(listOf(level(FIGHTER), wizardFirstLevel))
        val expected = Ability.Intelligence

        // When
        val actual = character.spellAbility

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a casting class gives the ability even behind a class with more levels that casts nothing`() {
        // Given: two Fighter levels, then one Cleric level, with the wizard's scores (Intelligence 17, Wisdom 12)
        val character = aWizardWith(listOf(level(FIGHTER), level(FIGHTER), level(CLERIC)))
        val expected = Ability.Wisdom

        // When
        val actual = character.spellAbility

        // Then
        assertEquals(expected, actual)
    }
}
