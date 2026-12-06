package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterSpellcastingTest {
    @Test
    fun `the cleric casts with wisdom, a save dc of thirteen and plus five to hit`() {
        // Given: Wisdom 17 and a proficiency bonus of 2
        val expected = Triple(Ability.Wisdom, 13, 5)

        // When
        val cleric = theCleric()
        val actual = Triple(cleric.spellAbility, cleric.spellSaveDc, cleric.spellAttackBonus)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard casts with intelligence`() {
        // Given
        val expected = Ability.Intelligence

        // When
        val actual = theWizard().spellAbility

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level five the proficiency bonus raises the save dc and the spell attack`() {
        // Given: the wizard at level 5, Intelligence 17
        val expected = 14 to 6

        // When
        val wizard = theWizard(level = 5)
        val actual = wizard.spellSaveDc to wizard.spellAttackBonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two casting classes the one with more levels gives the ability`() {
        // Given: one Wizard level, then two Cleric levels; Wisdom 12
        val character = Character(
            buildOf(wizardScores, SAGE, wizardIncrease, listOf(wizardFirstLevel, level(CLERIC), level(CLERIC))).built(),
            HUMAN,
            WIZARD_GEAR,
        )
        val expected = Triple(Ability.Wisdom, 11, 3)

        // When
        val actual = Triple(character.spellAbility, character.spellSaveDc, character.spellAttackBonus)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of casting classes with as many levels the first taken gives the ability`() {
        // Given: one Wizard level, then one Cleric level
        val character = Character(
            buildOf(wizardScores, SAGE, wizardIncrease, listOf(wizardFirstLevel, level(CLERIC))).built(),
            HUMAN,
            WIZARD_GEAR,
        )
        val expected = Ability.Intelligence

        // When
        val actual = character.spellAbility

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class that casts nothing gives no ability and leaves only the proficiency bonus`() {
        // Given
        val expected = Triple(null, 10, 2)

        // When
        val fighter = theFighter()
        val actual = Triple(fighter.spellAbility, fighter.spellSaveDc, fighter.spellAttackBonus)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class that casts nothing taken first leaves the ability to the one that does`() {
        // Given: one Fighter level, then the wizard pregen's level
        val character = Character(
            buildOf(wizardScores, SAGE, wizardIncrease, listOf(level(FIGHTER), wizardFirstLevel)).built(),
            HUMAN,
            WIZARD_GEAR,
        )
        val expected = Ability.Intelligence

        // When
        val actual = character.spellAbility

        // Then
        assertEquals(expected, actual)
    }
}
