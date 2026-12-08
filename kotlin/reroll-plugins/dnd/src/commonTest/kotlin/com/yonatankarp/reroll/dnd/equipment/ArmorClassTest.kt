package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.chainMail
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.halfPlateArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.hideArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.leatherArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.plateArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.ringMail
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.scaleMail
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.studdedLeatherArmor
import com.yonatankarp.reroll.dnd.equipment.SrdTraining.clericArmor
import com.yonatankarp.reroll.dnd.equipment.SrdTraining.fighterArmor
import com.yonatankarp.reroll.dnd.equipment.SrdTraining.rogueArmor
import com.yonatankarp.reroll.dnd.equipment.SrdTraining.wizardArmor
import kotlin.test.Test
import kotlin.test.assertEquals

// Each table is a creature's Dexterity score and the Armor Class it has at that score.
class ArmorClassTest {
    @Test
    fun `a creature without armour has 10 plus its dexterity modifier`() {
        // Given
        val table = listOf(8 to 9, 10 to 10, 14 to 12, 15 to 12, 16 to 13, 18 to 14)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), null, null, wizardArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter without its armour has 10 plus its dexterity modifier like anyone`() {
        // Given
        val table = listOf(8 to 9, 10 to 10, 14 to 12, 15 to 12, 16 to 13, 18 to 14)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), null, null, fighterArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue without armour has 10 plus its dexterity modifier`() {
        // Given
        val table = listOf(10 to 10, 12 to 11, 16 to 13, 17 to 13, 18 to 14, 20 to 15)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), null, null, rogueArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leather armor gives 11 plus the whole dexterity modifier`() {
        // Given
        val table = listOf(10 to 11, 12 to 12, 16 to 14, 17 to 14, 18 to 15, 20 to 16)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), leatherArmor, null, rogueArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `studded leather armor gives 12 plus the whole dexterity modifier`() {
        // Given
        val table = listOf(10 to 12, 12 to 13, 16 to 15, 17 to 15, 18 to 16, 20 to 17)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), studdedLeatherArmor, null, rogueArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scale mail gives 14 plus the dexterity modifier up to 2 and a penalty in full`() {
        // Given
        val table = listOf(8 to 13, 10 to 14, 14 to 16, 15 to 16, 16 to 16, 18 to 16)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), scaleMail, null, clericArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half plate gives 15 plus the dexterity modifier up to 2 and a penalty in full`() {
        // Given
        val table = listOf(8 to 14, 10 to 15, 14 to 17, 15 to 17, 16 to 17, 18 to 17)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), halfPlateArmor, null, fighterArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chain mail gives 16 whatever the dexterity`() {
        // Given
        val table = listOf(10 to 16, 12 to 16, 16 to 16, 17 to 16, 18 to 16, 20 to 16)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), chainMail, null, rogueArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `plate armor gives 18 whatever the dexterity`() {
        // Given
        val table = listOf(8 to 18, 10 to 18, 14 to 18, 15 to 18, 16 to 18, 18 to 18)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), plateArmor, null, fighterArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ring mail gives 14 though 10 plus the dexterity modifier would be more`() {
        // Given
        val table = listOf(10 to 14, 12 to 14, 16 to 14, 17 to 14, 18 to 14, 20 to 14)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), ringMail, null, rogueArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour gives its armor class to a wearer not trained with it`() {
        // Given
        val table = listOf(8 to 10, 10 to 11, 14 to 13, 15 to 13, 16 to 14, 18 to 15)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), leatherArmor, null, wizardArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `medium armour caps the dexterity of a wearer not trained with it`() {
        // Given
        val table = listOf(10 to 14, 12 to 15, 16 to 16, 17 to 16, 18 to 16, 20 to 16)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), scaleMail, null, rogueArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hide armor gives a nimble rogue less than no armour would`() {
        // Given
        val table = listOf(10 to 12, 12 to 13, 16 to 14, 17 to 14, 18 to 14, 20 to 14)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), hideArmor, null, rogueArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `light armour of base 1 gives 1 plus the dexterity modifier, down to nothing`() {
        // Given
        val thinnest = Armor(Armor.Type.Light, 1, Armor.Dexterity.Added, hampersStealth = false)
        val table = listOf(8 to 0, 14 to 3, 18 to 5)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), thinnest, null, clericArmor)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour that lets in no dexterity bonus still takes a penalty in full`() {
        // Given
        val stiff = Armor(Armor.Type.Medium, 12, Armor.Dexterity.AddedUpTo(0), hampersStealth = false)
        val table = listOf(8 to 11, 14 to 12, 18 to 12)
        val expected = table.map { (_, armorClass) -> armorClass }

        // When
        val actual = table.map { (dexterity, _) ->
            armorClass(abilityScores(dexterity = dexterity), stiff, null, clericArmor)
        }

        // Then
        assertEquals(expected, actual)
    }
}
