package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterArmorTrainingTest {
    @Test
    fun `armour no class trains the character with still gives its armor class and is untrained`() {
        // Given: the rogue in chain mail, 16 without Dexterity
        val rogue = theRogue(gear = listOf(shortsword, worn(SrdEquipment.chainMail)))
        val expected = 16 to true

        // When
        val actual = rogue.armorClass to rogue.untrainedArmor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one untrained armour among several is enough to be untrained`() {
        // Given: the rogue in leather, which it is trained with, and chain mail, which it is not
        val rogue = theRogue(gear = listOf(worn(SrdEquipment.leatherArmor), worn(SrdEquipment.chainMail)))
        val expected = true

        // When
        val actual = rogue.untrainedArmor

        // Then
        assertEquals(expected, actual)
    }
}
