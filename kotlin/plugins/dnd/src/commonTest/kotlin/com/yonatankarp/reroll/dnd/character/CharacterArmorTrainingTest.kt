package com.yonatankarp.reroll.dnd.character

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
}
