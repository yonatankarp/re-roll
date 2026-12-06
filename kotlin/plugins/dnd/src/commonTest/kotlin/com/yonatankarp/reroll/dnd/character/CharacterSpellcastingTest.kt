package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterSpellcastingTest {
    private data class Casting(val ability: Ability?, val saveDc: Int, val attackBonus: Int, val fireBoltBonus: Int)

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
        val character = aWizardWith(listOf(wizardFirstLevel, level(CLERIC), level(CLERIC)))
        val expected = Triple(Ability.Wisdom, 11, 3)

        // When
        val actual = Triple(character.spellAbility, character.spellSaveDc, character.spellAttackBonus)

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
        val expected = Triple(null, 10, 2)

        // When
        val fighter = theFighter()
        val actual = Triple(fighter.spellAbility, fighter.spellSaveDc, fighter.spellAttackBonus)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character with no casting class casts what it knows with its best mental ability`() {
        // Given: the fighter answering Fire Bolt, Wisdom 12 its best of Intelligence 8, Wisdom 12 and Charisma 10
        val fighter = theFighterKnowing(FIRE_BOLT)
        val expected = Casting(Ability.Wisdom, saveDc = 11, attackBonus = 3, fireBoltBonus = 3)

        // When
        val actual = Casting(
            fighter.spellAbility, fighter.spellSaveDc, fighter.spellAttackBonus,
            actionOf(fighter, KnownAction.Id.Cast(FIRE_BOLT.id)).attack.bonus,
        )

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
