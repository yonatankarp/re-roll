package com.yonatankarp.reroll.dnd.creature

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

class StatsTest {
    private fun numbersWithProficiency(proficiency: Int) =
        Stats(abilityScores(), proficiency, 10, 12, emptyList(), 1, null)

    @Test
    fun `the spell save dc is eight plus the proficiency bonus`() {
        // Given: a proficiency bonus of -1, 0 and 9
        val table = listOf(-1 to 7, 0 to 8, 9 to 17)
        val expected = table.map { (_, dc) -> dc }

        // When
        val actual = table.map { (proficiency, _) -> numbersWithProficiency(proficiency).spellSaveDc }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monsters numbers have no class levels`() {
        // Given
        val classes = listOf("srd52:class/fighter", "srd52:class/cleric").map { requireNotNull(ContentId.parse(it)) }
        val expected = listOf(0, 0)

        // When
        val numbers = numbersWithProficiency(2)
        val actual = classes.map(numbers::classLevel)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monsters numbers have no scaling`() {
        // Given
        val keys = listOf("secondWind", "divineSpark").map(ScalingKey::of)
        val expected = listOf<Int?>(null, null)

        // When
        val numbers = numbersWithProficiency(2)
        val actual = keys.map(numbers::scaling)

        // Then
        assertEquals(expected, actual)
    }
}
