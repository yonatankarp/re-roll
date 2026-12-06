package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterSpeedTest {
    @Test
    fun `armour asking more strength than the wearer has costs ten feet`() {
        // Given: Strength 12 in chain mail, which asks 13
        val fighter = theFighterWithStrength(10, listOf(worn(SrdEquipment.chainMail)))
        val expected = 20

        // When
        val actual = fighter.speed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour asking just the strength the wearer has costs nothing`() {
        // Given: Strength 13 in chain mail
        val fighter = theFighterWithStrength(11, listOf(worn(SrdEquipment.chainMail)))
        val expected = 30

        // When
        val actual = fighter.speed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `speed never falls below zero`() {
        // Given: a made-up species walking 5 feet, Strength 12 in chain mail
        val fighter = theFighterWithStrength(10, listOf(worn(SrdEquipment.chainMail)), species = Species(5))
        val expected = 0

        // When
        val actual = fighter.speed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one armour too heavy among several is enough to slow`() {
        // Given: Strength 12 in leather and chain mail, which asks 13
        val fighter = theFighterWithStrength(10, listOf(worn(SrdEquipment.leatherArmor), worn(SrdEquipment.chainMail)))
        val expected = 20

        // When
        val actual = fighter.speed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour asking no strength never slows`() {
        // Given: the rogue, Strength 8, in leather
        val expected = 30

        // When
        val actual = theRogue().speed

        // Then
        assertEquals(expected, actual)
    }
}
