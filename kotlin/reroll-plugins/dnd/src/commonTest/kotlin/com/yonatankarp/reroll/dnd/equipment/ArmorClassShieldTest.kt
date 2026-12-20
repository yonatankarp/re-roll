package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.chainMail
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.paddedArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.scaleMail
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.shield
import com.yonatankarp.reroll.dnd.equipment.SrdTraining.clericArmor
import com.yonatankarp.reroll.dnd.equipment.SrdTraining.fighterArmor
import com.yonatankarp.reroll.dnd.equipment.SrdTraining.rogueArmor
import com.yonatankarp.reroll.dnd.equipment.SrdTraining.wizardArmor
import kotlin.test.Test
import kotlin.test.assertEquals

// Each table is a creature's Dexterity score and the Armor Class it has at that score.
class ArmorClassShieldTest {
    @Test
    fun `a shield adds 2 for a creature trained with shields`() {
        // Given
        val table = listOf(8 to 11, 10 to 12, 14 to 14, 15 to 14, 16 to 15, 18 to 16)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), null, shield, clericArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield adds nothing for a rogue, who is not trained with shields`() {
        // Given
        val table = listOf(10 to 10, 12 to 11, 16 to 13, 17 to 13, 18 to 14, 20 to 15)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), null, shield, rogueArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield adds nothing for a wizard, who is not trained with shields`() {
        // Given
        val table = listOf(8 to 9, 10 to 10, 14 to 12, 15 to 12, 16 to 13, 18 to 14)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), null, shield, wizardArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chain mail and a shield give a fighter 18 whatever its dexterity`() {
        // Given
        val table = listOf(8 to 18, 10 to 18, 14 to 18, 15 to 18, 16 to 18, 18 to 18)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), chainMail, shield, fighterArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scale mail and a shield give a cleric 2 more than scale mail`() {
        // Given
        val table = listOf(8 to 15, 10 to 16, 14 to 18, 15 to 18, 16 to 18, 18 to 18)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), scaleMail, shield, clericArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `padded armor and a shield give a cleric 13 plus its dexterity modifier`() {
        // Given
        val table = listOf(8 to 12, 10 to 13, 14 to 15, 15 to 15, 16 to 16, 18 to 17)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), paddedArmor, shield, clericArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield still adds 2 over armour its holder is not trained with`() {
        // Given
        val table = listOf(8 to 18, 10 to 18, 14 to 18, 15 to 18, 16 to 18, 18 to 18)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), chainMail, shield, clericArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield of 1 adds 1`() {
        // Given
        val buckler = Shield(1)
        val table = listOf(8 to 10, 14 to 13, 18 to 15)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), null, buckler, clericArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield adds to armour that lets in no dexterity bonus`() {
        // Given
        val stiff = Armor(Armor.Type.Medium, 12, Armor.Dexterity.AddedUpTo(0), hampersStealth = false, strength = null)
        val buckler = Shield(1)
        val table = listOf(8 to 12, 14 to 13, 18 to 13)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), stiff, buckler, clericArmor)
        }

        // Then
        assertEquals(expected, actual)
    }
}
