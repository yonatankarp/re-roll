package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.ui.print.Block
import com.yonatankarp.reroll.ui.print.Printout
import kotlin.test.Test
import kotlin.test.assertEquals

class DndPrintoutTest {
    @Test
    fun `the head names the class and level species background and experience`() {
        // Given
        val expected = listOf(
            Printout.Field("Class and level", "Fighter 2"),
            Printout.Field("Species", "Human"),
            Printout.Field("Background", "Soldier"),
            Printout.Field("Experience", "300 XP"),
        )

        // When
        val actual = dndPrintout(ashsSheet()).fields

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the abilities go down their column by their full names`() {
        // Given
        val expected = listOf("Strength" to "13", "Dexterity" to "15")

        // When
        val actual = dndPrintout(ashsSheet()).abilities.map { it.label to it.note }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the boxes keep the printed sheet's order with the hit points apart and the passive perception among them`() {
        // Given
        val expected = listOf(
            "Armor Class" to "16", "Initiative" to "+2", "Speed" to "30",
            "Current HP" to "14", "HP maximum" to "20", "Temporary HP" to "",
            "Hit Dice" to "2d10", "Proficiency" to "+2", "Passive Perception" to "13",
        )

        // When
        val actual = dndPrintout(ashsSheet()).boxes.map { it.label to it.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points get their own box`() {
        // Given
        val expected = listOf("Current HP" to "14", "HP maximum" to "20", "Temporary HP" to "3")

        // When
        val actual = dndPrintout(ashsSheet(hitPoints = "of 20, +3 temp")).boxes.drop(3).take(3).map { it.label to it.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the attacks that hit are a table of weapon bonus and damage`() {
        // Given
        val expected = listOf(
            listOf("Scimitar", "+4", "1d6+2 slashing"),
            listOf("Shortbow", "+4", "1d6+2 piercing"),
            listOf("Unarmed Strike", "+3", "2 bludgeoning"),
            listOf("Javelin", "+3", "1d6+1 piercing"),
        )

        // When
        val actual = dndPrintout(ashsSheet()).beside.filterIsInstance<Block.Table>().single().lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `features are printed by name and the other actions apart from the attacks`() {
        // Given
        val expected = listOf(
            "Features" to listOf("Second Wind" to "", "Weapon Mastery" to ""),
            "Equipment" to listOf("Gold" to "40 gp", "Scimitar" to "Equipped", "Potion of Healing" to ""),
            "Other actions" to listOf("Second Wind" to ""),
        )

        // When
        val actual = dndPrintout(ashsSheet()).rest.filterIsInstance<Block.Section>().map { block ->
            block.section.title to block.section.rows.map { it.label to it.value }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `how much is carried closes the equipment and is not listed as gear`() {
        // Given: the ready wizard sets out with its Arcane Focus between its gear and its tools (#238)
        val expected = listOf("Dagger", "Light Crossbow", "Arcane Focus", "Calligrapher’s Supplies", "8 of 120 lb carried")

        // When
        val actual = dndPrintout(aReadyWizardsSheet()).rest.filterIsInstance<Block.Section>()
            .single { it.section.title == "Equipment" }.section.rows.map { it.label }.filter { it != "Gold" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard as d&d shows them has every list of their sheet printed`() {
        // Given: a wizard's sheet lists the spells its book holds that it has not prepared, its Spellbook (#312 W2)
        val expected = listOf("Saving throws", "Attacks", "Skills", "Features", "Equipment", "Spellcasting", "Cantrips", "Spells", "Spellbook")

        // When
        val printout = dndPrintout(aReadyWizardsSheet())
        val actual = (printout.beside + printout.aside + printout.rest).map { block ->
            when (block) {
                is Block.Section -> block.section.title
                is Block.Table -> block.title
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard as d&d shows them has all six abilities and nine boxes`() {
        // Given
        val expected = 6 to 9

        // When
        val printout = dndPrintout(aReadyWizardsSheet())
        val actual = printout.abilities.size to printout.boxes.size

        // Then
        assertEquals(expected, actual)
    }
}
