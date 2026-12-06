package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.chainMail
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.halfPlateArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.hideArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.leatherArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.paddedArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.plateArmor
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.ringMail
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.scaleMail
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.shield
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment.studdedLeatherArmor
import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d6.ts (deriveStats(...).ac and .untrainedArmor for
// the rogue, cleric and wizard pregens and the fighter with Archery for Defense, at several Dexterity scores and in
// several kinds of armour, some giving less than 10 plus Dexterity would; and the made-up smallest armour and shield).
class ArmorClassTest {
    private val fighter = SrdTraining.fighterArmor
    private val rogue = SrdTraining.rogueArmor
    private val cleric = SrdTraining.clericArmor
    private val wizard = SrdTraining.wizardArmor

    private class Worn(
        val training: ArmorTraining,
        val dexterity: Int,
        val armor: Armor?,
        val shield: Shield?,
        val ac: Int,
        val untrained: Boolean,
    )

    @Test
    fun armourShieldAndDexterityGiveTheArmorClassTheTypeScriptGameGives() {
        // Given: the training, the Dexterity score, what is worn, the Armor Class, whether the armour is untrained
        val table = listOf(
            Worn(rogue, 10, null, null, ac = 10, untrained = false),
            Worn(rogue, 10, leatherArmor, null, ac = 11, untrained = false),
            Worn(rogue, 10, studdedLeatherArmor, null, ac = 12, untrained = false),
            Worn(rogue, 10, scaleMail, null, ac = 14, untrained = true),
            Worn(rogue, 10, null, shield, ac = 10, untrained = false),
            Worn(rogue, 10, chainMail, null, ac = 16, untrained = true),
            Worn(rogue, 10, ringMail, null, ac = 14, untrained = true),
            Worn(rogue, 10, hideArmor, null, ac = 12, untrained = true),
            Worn(cleric, 8, scaleMail, null, ac = 13, untrained = false),
            Worn(cleric, 8, scaleMail, shield, ac = 15, untrained = false),
            Worn(cleric, 8, null, shield, ac = 11, untrained = false),
            Worn(cleric, 8, chainMail, shield, ac = 18, untrained = true),
            Worn(cleric, 8, paddedArmor, shield, ac = 12, untrained = false),
            Worn(wizard, 8, null, null, ac = 9, untrained = false),
            Worn(wizard, 8, null, shield, ac = 9, untrained = false),
            Worn(wizard, 8, leatherArmor, null, ac = 10, untrained = true),
            Worn(fighter, 8, chainMail, shield, ac = 18, untrained = false),
            Worn(fighter, 8, plateArmor, null, ac = 18, untrained = false),
            Worn(fighter, 8, halfPlateArmor, null, ac = 14, untrained = false),
            Worn(fighter, 8, null, null, ac = 9, untrained = false),
            Worn(rogue, 12, null, null, ac = 11, untrained = false),
            Worn(rogue, 12, leatherArmor, null, ac = 12, untrained = false),
            Worn(rogue, 12, studdedLeatherArmor, null, ac = 13, untrained = false),
            Worn(rogue, 12, scaleMail, null, ac = 15, untrained = true),
            Worn(rogue, 12, null, shield, ac = 11, untrained = false),
            Worn(rogue, 12, chainMail, null, ac = 16, untrained = true),
            Worn(rogue, 12, ringMail, null, ac = 14, untrained = true),
            Worn(rogue, 12, hideArmor, null, ac = 13, untrained = true),
            Worn(cleric, 10, scaleMail, null, ac = 14, untrained = false),
            Worn(cleric, 10, scaleMail, shield, ac = 16, untrained = false),
            Worn(cleric, 10, null, shield, ac = 12, untrained = false),
            Worn(cleric, 10, chainMail, shield, ac = 18, untrained = true),
            Worn(cleric, 10, paddedArmor, shield, ac = 13, untrained = false),
            Worn(wizard, 10, null, null, ac = 10, untrained = false),
            Worn(wizard, 10, null, shield, ac = 10, untrained = false),
            Worn(wizard, 10, leatherArmor, null, ac = 11, untrained = true),
            Worn(fighter, 10, chainMail, shield, ac = 18, untrained = false),
            Worn(fighter, 10, plateArmor, null, ac = 18, untrained = false),
            Worn(fighter, 10, halfPlateArmor, null, ac = 15, untrained = false),
            Worn(fighter, 10, null, null, ac = 10, untrained = false),
            Worn(rogue, 16, null, null, ac = 13, untrained = false),
            Worn(rogue, 16, leatherArmor, null, ac = 14, untrained = false),
            Worn(rogue, 16, studdedLeatherArmor, null, ac = 15, untrained = false),
            Worn(rogue, 16, scaleMail, null, ac = 16, untrained = true),
            Worn(rogue, 16, null, shield, ac = 13, untrained = false),
            Worn(rogue, 16, chainMail, null, ac = 16, untrained = true),
            Worn(rogue, 16, ringMail, null, ac = 14, untrained = true),
            Worn(rogue, 16, hideArmor, null, ac = 14, untrained = true),
            Worn(cleric, 14, scaleMail, null, ac = 16, untrained = false),
            Worn(cleric, 14, scaleMail, shield, ac = 18, untrained = false),
            Worn(cleric, 14, null, shield, ac = 14, untrained = false),
            Worn(cleric, 14, chainMail, shield, ac = 18, untrained = true),
            Worn(cleric, 14, paddedArmor, shield, ac = 15, untrained = false),
            Worn(wizard, 14, null, null, ac = 12, untrained = false),
            Worn(wizard, 14, null, shield, ac = 12, untrained = false),
            Worn(wizard, 14, leatherArmor, null, ac = 13, untrained = true),
            Worn(fighter, 14, chainMail, shield, ac = 18, untrained = false),
            Worn(fighter, 14, plateArmor, null, ac = 18, untrained = false),
            Worn(fighter, 14, halfPlateArmor, null, ac = 17, untrained = false),
            Worn(fighter, 14, null, null, ac = 12, untrained = false),
            Worn(rogue, 17, null, null, ac = 13, untrained = false),
            Worn(rogue, 17, leatherArmor, null, ac = 14, untrained = false),
            Worn(rogue, 17, studdedLeatherArmor, null, ac = 15, untrained = false),
            Worn(rogue, 17, scaleMail, null, ac = 16, untrained = true),
            Worn(rogue, 17, null, shield, ac = 13, untrained = false),
            Worn(rogue, 17, chainMail, null, ac = 16, untrained = true),
            Worn(rogue, 17, ringMail, null, ac = 14, untrained = true),
            Worn(rogue, 17, hideArmor, null, ac = 14, untrained = true),
            Worn(cleric, 15, scaleMail, null, ac = 16, untrained = false),
            Worn(cleric, 15, scaleMail, shield, ac = 18, untrained = false),
            Worn(cleric, 15, null, shield, ac = 14, untrained = false),
            Worn(cleric, 15, chainMail, shield, ac = 18, untrained = true),
            Worn(cleric, 15, paddedArmor, shield, ac = 15, untrained = false),
            Worn(wizard, 15, null, null, ac = 12, untrained = false),
            Worn(wizard, 15, null, shield, ac = 12, untrained = false),
            Worn(wizard, 15, leatherArmor, null, ac = 13, untrained = true),
            Worn(fighter, 15, chainMail, shield, ac = 18, untrained = false),
            Worn(fighter, 15, plateArmor, null, ac = 18, untrained = false),
            Worn(fighter, 15, halfPlateArmor, null, ac = 17, untrained = false),
            Worn(fighter, 15, null, null, ac = 12, untrained = false),
            Worn(rogue, 18, null, null, ac = 14, untrained = false),
            Worn(rogue, 18, leatherArmor, null, ac = 15, untrained = false),
            Worn(rogue, 18, studdedLeatherArmor, null, ac = 16, untrained = false),
            Worn(rogue, 18, scaleMail, null, ac = 16, untrained = true),
            Worn(rogue, 18, null, shield, ac = 14, untrained = false),
            Worn(rogue, 18, chainMail, null, ac = 16, untrained = true),
            Worn(rogue, 18, ringMail, null, ac = 14, untrained = true),
            Worn(rogue, 18, hideArmor, null, ac = 14, untrained = true),
            Worn(cleric, 16, scaleMail, null, ac = 16, untrained = false),
            Worn(cleric, 16, scaleMail, shield, ac = 18, untrained = false),
            Worn(cleric, 16, null, shield, ac = 15, untrained = false),
            Worn(cleric, 16, chainMail, shield, ac = 18, untrained = true),
            Worn(cleric, 16, paddedArmor, shield, ac = 16, untrained = false),
            Worn(wizard, 16, null, null, ac = 13, untrained = false),
            Worn(wizard, 16, null, shield, ac = 13, untrained = false),
            Worn(wizard, 16, leatherArmor, null, ac = 14, untrained = true),
            Worn(fighter, 16, chainMail, shield, ac = 18, untrained = false),
            Worn(fighter, 16, plateArmor, null, ac = 18, untrained = false),
            Worn(fighter, 16, halfPlateArmor, null, ac = 17, untrained = false),
            Worn(fighter, 16, null, null, ac = 13, untrained = false),
            Worn(rogue, 20, null, null, ac = 15, untrained = false),
            Worn(rogue, 20, leatherArmor, null, ac = 16, untrained = false),
            Worn(rogue, 20, studdedLeatherArmor, null, ac = 17, untrained = false),
            Worn(rogue, 20, scaleMail, null, ac = 16, untrained = true),
            Worn(rogue, 20, null, shield, ac = 15, untrained = false),
            Worn(rogue, 20, chainMail, null, ac = 16, untrained = true),
            Worn(rogue, 20, ringMail, null, ac = 14, untrained = true),
            Worn(rogue, 20, hideArmor, null, ac = 14, untrained = true),
            Worn(cleric, 18, scaleMail, null, ac = 16, untrained = false),
            Worn(cleric, 18, scaleMail, shield, ac = 18, untrained = false),
            Worn(cleric, 18, null, shield, ac = 16, untrained = false),
            Worn(cleric, 18, chainMail, shield, ac = 18, untrained = true),
            Worn(cleric, 18, paddedArmor, shield, ac = 17, untrained = false),
            Worn(wizard, 18, null, null, ac = 14, untrained = false),
            Worn(wizard, 18, null, shield, ac = 14, untrained = false),
            Worn(wizard, 18, leatherArmor, null, ac = 15, untrained = true),
            Worn(fighter, 18, chainMail, shield, ac = 18, untrained = false),
            Worn(fighter, 18, plateArmor, null, ac = 18, untrained = false),
            Worn(fighter, 18, halfPlateArmor, null, ac = 17, untrained = false),
            Worn(fighter, 18, null, null, ac = 14, untrained = false),
        )
        val expected = table.map { it.ac to it.untrained }

        // When
        val actual = table.map { row ->
            val ac = armorClass(abilityScores(dexterity = row.dexterity), row.armor, row.shield, row.training)
            ac to (row.armor != null && !row.training.covers(row.armor))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theTrainingKeepsTheTypesItWasGiven() {
        // Given: light armour only, the set changed after the training is made
        val types = mutableSetOf(Armor.Type.Light)
        val training = ArmorTraining(types, shields = false)
        types.add(Armor.Type.Heavy)
        val expected = listOf(true, false)

        // When
        val actual = listOf(training.covers(leatherArmor), training.covers(chainMail))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theSmallestArmourDexterityCapAndShieldWork() {
        // Given: a Cleric in made-up armour of base 1 (light), base 12 letting in no Dexterity (medium), and with a
        // shield of +1; the Dexterity score, then the Armor Class
        val thinnest = Armor(Armor.Type.Light, 1, Armor.Dexterity.Added)
        val stiff = Armor(Armor.Type.Medium, 12, Armor.Dexterity.AddedUpTo(0))
        val buckler = Shield(1)
        val table = listOf(
            Worn(cleric, 8, thinnest, null, ac = 0, untrained = false),
            Worn(cleric, 8, stiff, null, ac = 11, untrained = false),
            Worn(cleric, 8, null, buckler, ac = 10, untrained = false),
            Worn(cleric, 8, stiff, buckler, ac = 12, untrained = false),
            Worn(cleric, 14, thinnest, null, ac = 3, untrained = false),
            Worn(cleric, 14, stiff, null, ac = 12, untrained = false),
            Worn(cleric, 14, null, buckler, ac = 13, untrained = false),
            Worn(cleric, 14, stiff, buckler, ac = 13, untrained = false),
            Worn(cleric, 18, thinnest, null, ac = 5, untrained = false),
            Worn(cleric, 18, stiff, null, ac = 12, untrained = false),
            Worn(cleric, 18, null, buckler, ac = 15, untrained = false),
            Worn(cleric, 18, stiff, buckler, ac = 13, untrained = false),
        )
        val expected = table.map { it.ac to it.untrained }

        // When
        val actual = table.map { row ->
            val ac = armorClass(abilityScores(dexterity = row.dexterity), row.armor, row.shield, row.training)
            ac to (row.armor != null && !row.training.covers(row.armor))
        }

        // Then
        assertEquals(expected, actual)
    }
}
