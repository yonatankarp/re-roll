package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.WARLOCK
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A class is read as the rules are tested with it, where they read the same thing: its hit die, abilities, training,
// tools and slots, and the skills, Expertise and masteries its levels ask for.
class ClassesTest {
    private val armour = listOf(SrdEquipment.leatherArmor, SrdEquipment.scaleMail, SrdEquipment.plateArmor)

    @Test
    fun `a class keeps its hit die primary abilities and saving throws in the order written`() {
        // Given
        val expected = Triple(CharacterClass.HitDie.D10, listOf(Ability.Strength, Ability.Dexterity), listOf(Ability.Strength, Ability.Constitution))

        // When
        val fighter = shipped<ClassEntry>("srd52:class/fighter")
        val actual = Triple(fighter.hitDie, fighter.primaryAbilities, fighter.savingThrows)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter trains with the weapons armour and shields the rules are tested with`() {
        // Given
        val expected = SrdEquipment.weapons.values.map(FIGHTER.weaponTraining::covers) +
            armour.map(FIGHTER.armorTraining::covers) + FIGHTER.armorTraining.shields

        // When
        val fighter = shipped<ClassEntry>("srd52:class/fighter")
        val actual = SrdEquipment.weapons.values.map(fighter.weaponTraining::covers) +
            armour.map(fighter.armorTraining::covers) + fighter.armorTraining.shields

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue trains with martial weapons only when they are finesse or light as the rules are tested with`() {
        // Given
        val expected = SrdEquipment.weapons.values.map(ROGUE.weaponTraining::covers)

        // When
        val actual = SrdEquipment.weapons.values.map(shipped<ClassEntry>("srd52:class/rogue").weaponTraining::covers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric casts with wisdom and the fighter casts with nothing`() {
        // Given
        val expected = listOf(CLERIC.spellcastingAbility, FIGHTER.spellcastingAbility)

        // When
        val actual = listOf("cleric", "fighter").map { shipped<ClassEntry>("srd52:class/$it").spellcastingAbility }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue gives the tools the rules are tested with`() {
        // Given
        val expected = ROGUE.tools

        // When
        val actual = shipped<ClassEntry>("srd52:class/rogue").tools

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clerics slots at each level are the ones the rules are tested with`() {
        // Given
        val expected = CLERIC.levels

        // When
        val actual = shipped<ClassEntry>("srd52:class/cleric").levels.associate { it.level to it.slots }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warlocks slots are pact magic the rules are tested with and the clerics are not`() {
        // Given
        val expected = listOf(WARLOCK.pactMagic, WARLOCK.levels, CLERIC.pactMagic)

        // When
        val warlock = shipped<ClassEntry>("srd52:class/warlock")
        val actual = listOf(warlock.pactMagic, warlock.levels.associate { it.level to it.slots }, shipped<ClassEntry>("srd52:class/cleric").pactMagic)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level keeps the features it grants and its scaling numbers in the order written`() {
        // Given
        val expected = listOf("action-surge", "tactical-mind").map { ContentId.parse("srd52:feature/$it") } to
            mapOf("secondWind" to 2, "weaponMastery" to 3, "actionSurge" to 1).mapKeys { (key) -> ScalingKey.of(key) }

        // When
        val second = shipped<ClassEntry>("srd52:class/fighter").levels.single { it.level == Level.of(2) }
        val actual = second.grants to second.scaling

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of skills asks for proficiency as the rules are tested with`() {
        // Given
        val expected = FIGHTER.choicesAt(Level.of(1)).take(1)

        // When
        val actual = shipped<ClassEntry>("srd52:class/fighter").levels.first().choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of expertise in skills the character is proficient in asks for expertise as the rules are tested with`() {
        // Given
        val expected = ROGUE.choicesAt(Level.of(1)).take(2)

        // When
        val actual = shipped<ClassEntry>("srd52:class/rogue").levels.first().choices

        // Then
        assertEquals(expected, actual)
    }
}
