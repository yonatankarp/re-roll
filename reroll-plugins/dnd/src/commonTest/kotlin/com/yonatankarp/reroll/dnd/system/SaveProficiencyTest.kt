package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.feature.Feature
import kotlin.test.Test
import kotlin.test.assertEquals

// Proficiency in saving throws from a feature, beside the class's. A level 1 ranger with a proficiency bonus of 2,
// proficient in Strength and Dexterity saves, of Strength 8, Dexterity 17, Constitution 14, Intelligence 10, Wisdom 14
// and Charisma 12.

private fun savesOfARangerKnowing(vararg features: Feature): List<Int> =
    Ability.entries.map { aRanger().knowing(*features).saveBonus(it, RANGER_RULEBOOK) }

class SaveProficiencyTest {
    @Test
    fun `slippery mind adds the proficiency bonus to wisdom and charisma saves`() {
        // Given: Wisdom 2 and 2, Charisma 1 and 2
        val expected = listOf(1, 5, 2, 0, 4, 3)

        // When
        val actual = savesOfARangerKnowing(SLIPPERY_MIND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `disciplined survivor adds it to every save, once to those of the class`() {
        // Given
        val expected = listOf(1, 5, 4, 2, 4, 3)

        // When
        val actual = savesOfARangerKnowing(DISCIPLINED_SURVIVOR)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without either feature only the class's saves add it`() {
        // Given
        val expected = listOf(1, 5, 2, 0, 2, 1)

        // When
        val actual = savesOfARangerKnowing()

        // Then
        assertEquals(expected, actual)
    }
}
