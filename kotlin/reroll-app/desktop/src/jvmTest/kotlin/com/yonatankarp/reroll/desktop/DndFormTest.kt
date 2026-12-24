package com.yonatankarp.reroll.desktop

import kotlin.test.Test
import kotlin.test.assertEquals

// D&D's form filled from Ash's sheet, field by field as the form names them.
class DndFormTest {
    private val filled = dndFormFields(ashsSheet())

    @Test
    fun `the hero's name heads both pages and the line under it fills class species background and experience`() {
        // Given
        val expected = listOf("Ash", "Ash", "Fighter 2", "Human", "Soldier", "300")

        // When
        val actual = listOf("CharacterName", "CharacterName 2", "ClassLevel", "Race ", "Background", "XP").map { filled.text[it] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the combat figures fill their boxes, the hit point maximum taken from under the hit points`() {
        // Given
        val expected = listOf("14", "20", "16", "30", "+2", "+2", "2d10", "13")

        // When
        val actual = listOf("HPCurrent", "HPMax", "AC", "Speed", "Initiative", "ProfBonus", "HDTotal", "Passive").map { filled.text[it] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points fill their own field apart from the maximum`() {
        // Given
        val expected = listOf("14", "20", "3")

        // When
        val actual = dndFormFields(ashsSheet(hitPoints = "of 20, +3 temp")).text.let { text -> listOf("HPCurrent", "HPMax", "HPTemp").map { text[it] } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each ability's score and modifier fill the form's fields, as the form spells them`() {
        // Given
        val expected = listOf("13", "+1", "15", "+2")

        // When
        val actual = listOf("STR", "STRmod", "DEX", "DEXmod ").map { filled.text[it] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each saving throw and skill fills its field`() {
        // Given
        val expected = listOf("+3", "+2", "+3", "+2")

        // When
        val actual = listOf("ST Strength", "ST Dexterity", "Athletics", "Stealth ").map { filled.text[it] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the proficient saving throws and skills are ticked`() {
        // Given
        val expected = setOf("Check Box 11", "Check Box 26")

        // When
        val actual = filled.ticked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first three attacks that hit fill the weapon rows, split into bonus and damage`() {
        // Given
        val expected = listOf("Scimitar", "+4", "1d6+2 slashing", "Shortbow", "+4", "1d6+2 piercing", "Unarmed Strike", "+3", "2 bludgeoning")

        // When
        val actual = listOf(
            "Wpn Name", "Wpn1 AtkBonus", "Wpn1 Damage", "Wpn Name 2", "Wpn2 AtkBonus ", "Wpn2 Damage ",
            "Wpn Name 3", "Wpn3 AtkBonus  ", "Wpn3 Damage ",
        ).map { filled.text[it] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the attacks the weapon rows cannot hold go in the box below them`() {
        // Given
        val expected = "Javelin: +3, 1d6+1 piercing"

        // When
        val actual = filled.text["AttacksSpellcasting"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the gear and the features are listed a line each`() {
        // Given
        val expected = listOf("Gold (40 gp)\nScimitar (Equipped)\nPotion of Healing", "Second Wind\nWeapon Mastery")

        // When
        val actual = listOf("Equipment", "Features and Traits").map { filled.text[it] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero who casts no spells leaves the spellcasting fields blank`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = filled.text.keys.filter { it.startsWith("Spell") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet as d&d shows it fills every part of the form the sheet holds`() {
        // Given
        val expected = setOf(
            "CharacterName", "ClassLevel", "Race ", "Background", "XP", "HPCurrent", "HPMax", "AC", "Initiative", "Speed",
            "ProfBonus", "HDTotal", "STR", "STRmod", "CHA", "CHamod", "ST Strength", "Acrobatics", "Survival", "Passive",
            "Wpn Name", "Wpn1 AtkBonus", "Wpn1 Damage", "Equipment", "Features and Traits", "SpellcastingAbility 2",
            "SpellSaveDC  2", "SpellAtkBonus 2",
        )

        // When
        val actual = dndFormFields(aReadyWizardsSheet()).text.keys.intersect(expected)

        // Then
        assertEquals(expected, actual)
    }
}
