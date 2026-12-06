package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterArmorClassTest {
    @Test
    fun `the fighter in chain mail with a shield and the defense style has armor class nineteen`() {
        // Given: chain mail 16, a shield 2, Defense 1
        val expected = 19

        // When
        val actual = theFighter().armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defense adds to light armour as to heavy`() {
        // Given: leather 11 plus a Dexterity modifier of 1, and Defense 1
        val fighter = theFighter(gear = listOf(worn(SrdEquipment.leatherArmor)))
        val expected = 13

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defense adds nothing to a shield without armour`() {
        // Given: 10 plus a Dexterity modifier of 1, and a shield 2
        val fighter = theFighter(gear = listOf(longsword, held(SrdEquipment.shield)))
        val expected = 13

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with nothing on a character has ten plus its dexterity modifier`() {
        // Given
        val fighter = theFighter(gear = emptyList())
        val expected = 11

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter level trains the rogue with heavy armour and shields`() {
        // Given: chain mail 16 and a shield 2, the rogue's Dexterity left out
        val rogue = theRogueWithAFighterLevel(
            listOf(longsword, worn(SrdEquipment.chainMail), held(SrdEquipment.shield)),
        )
        val expected = 18 to false

        // When
        val actual = rogue.armorClass to rogue.untrainedArmor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two armours worn the better counts`() {
        // Given: leather 13 with Dexterity and Defense, chain mail 17 with Defense
        val fighter = theFighter(gear = listOf(worn(SrdEquipment.leatherArmor), worn(SrdEquipment.chainMail)))
        val expected = 17

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two shields held the better counts`() {
        // Given: chain mail 16, Defense 1, and a shield 2 beside a made-up buckler of 1
        val fighter = theFighter(
            gear = listOf(worn(SrdEquipment.chainMail), held(SrdEquipment.shield), held(Shield(1))),
        )
        val expected = 19

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }
}
