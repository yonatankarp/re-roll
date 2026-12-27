package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.chainMail
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.halfPlateArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.hideArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.leatherArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.paddedArmor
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

class ArmorTrainingTest {
    @Test
    fun `a rogue is trained with light armour alone`() {
        // Given
        val table = listOf(
            leatherArmor to true,
            studdedLeatherArmor to true,
            scaleMail to false,
            hideArmor to false,
            chainMail to false,
            ringMail to false,
        )
        val expected = table.map { (_, trained) -> trained }

        // When
        val actual = table.map { (armor, _) -> rogueArmor.covers(armor) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric is trained with light and medium armour and not with heavy`() {
        // Given
        val table = listOf(
            paddedArmor to true,
            scaleMail to true,
            chainMail to false,
        )
        val expected = table.map { (_, trained) -> trained }

        // When
        val actual = table.map { (armor, _) -> clericArmor.covers(armor) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard is trained with no armour`() {
        // Given
        val table = listOf(
            leatherArmor to false,
        )
        val expected = table.map { (_, trained) -> trained }

        // When
        val actual = table.map { (armor, _) -> wizardArmor.covers(armor) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter is trained with medium and heavy armour`() {
        // Given
        val table = listOf(
            halfPlateArmor to true,
            chainMail to true,
            plateArmor to true,
        )
        val expected = table.map { (_, trained) -> trained }

        // When
        val actual = table.map { (armor, _) -> fighterArmor.covers(armor) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the training keeps its types when the set it was given changes`() {
        // Given
        val types = mutableSetOf(Armor.Type.Light)
        val training = ArmorTraining(types, shields = false)
        val expected = listOf(true, false)

        // When
        types += Armor.Type.Heavy
        val actual = listOf(training.covers(leatherArmor), training.covers(chainMail))

        // Then
        assertEquals(expected, actual)
    }
}
