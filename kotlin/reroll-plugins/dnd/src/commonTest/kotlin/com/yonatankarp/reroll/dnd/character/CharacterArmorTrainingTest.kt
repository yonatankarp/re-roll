package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.action.KnownAction
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterArmorTrainingTest {
    @Test
    fun `armour no class trains the character with is untrained`() {
        // Given: the rogue in chain mail
        val rogue = theRogue(gear = listOf(shortsword, chainMail))
        val expected = true

        // When
        val actual = rogue.untrainedArmor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `untrained armour still gives its armor class`() {
        // Given: the rogue in chain mail, 16 without Dexterity
        val rogue = theRogue(gear = listOf(shortsword, chainMail))
        val expected = 16

        // When
        val actual = rogue.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter level after a rogue level trains it with heavy armour`() {
        // Given
        val rogue = theRogueWithAFighterLevel(listOf(chainMail))
        val expected = false

        // When
        val actual = rogue.untrainedArmor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue level after a fighter level leaves it trained with heavy armour`() {
        // Given
        val character = theFighterThenRogue(listOf(chainMail))
        val expected = false

        // When
        val actual = character.untrainedArmor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue in chain mail it is not trained with keeps its shortsword and unarmed strike`() {
        // Given
        val rogue = theRogue(gear = listOf(chainMail, shortsword))
        val expected = listOf(swing("shortsword"), KnownAction.Id.UnarmedStrike)

        // When
        val actual = rogue.actions.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric in chain mail it is not trained with keeps only its unarmed strike`() {
        // Given: Guiding Bolt is the spell it cannot cast
        val cleric = theCleric(gear = listOf(chainMail))
        val expected = listOf(KnownAction.Id.UnarmedStrike)

        // When
        val actual = cleric.actions.map { it.id }

        // Then
        assertEquals(expected, actual)
    }
}
