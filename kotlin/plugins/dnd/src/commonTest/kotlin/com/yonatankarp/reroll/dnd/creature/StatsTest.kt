package com.yonatankarp.reroll.dnd.creature

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d8.ts (spellSaveDc, classLevels and scaling of a
// monster's deriveStats).
class StatsTest {
    private fun stats(proficiency: Int) = Stats(abilityScores(), proficiency, 10, 12, emptyList(), 1, null)

    @Test
    fun theSpellSaveDcIsEightPlusTheProficiencyBonus() {
        // Given: the bonuses of Apparatus of the Crab, the goblin, Avatar of Death and the made-up +9 monster
        val table = listOf(0 to 8, 2 to 10, 3 to 11, 9 to 17)
        val expected = table.map { (_, dc) -> dc }

        // When
        val actual = table.map { (proficiency, _) -> stats(proficiency).spellSaveDc }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aMonstersNumbersHaveNoClassLevelsAndNoScaling() {
        // Given
        val classes = listOf("srd52:class/fighter", "srd52:class/cleric").map { requireNotNull(ContentId.parse(it)) }
        val keys = listOf("secondWind", "divineSpark").map(ScalingKey::of)
        val expected = listOf(0, 0) to listOf<Int?>(null, null)

        // When
        val numbers = stats(2)
        val actual = classes.map(numbers::classLevel) to keys.map(numbers::scaling)

        // Then
        assertEquals(expected, actual)
    }
}
