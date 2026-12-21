package com.yonatankarp.reroll.dnd.ability

import kotlin.test.Test
import kotlin.test.assertEquals

class SkillTest {
    @Test
    fun `each of the eighteen skills uses its ability`() {
        // Given
        val expected = listOf(
            "Acrobatics" to Ability.Dexterity,
            "AnimalHandling" to Ability.Wisdom,
            "Arcana" to Ability.Intelligence,
            "Athletics" to Ability.Strength,
            "Deception" to Ability.Charisma,
            "History" to Ability.Intelligence,
            "Insight" to Ability.Wisdom,
            "Intimidation" to Ability.Charisma,
            "Investigation" to Ability.Intelligence,
            "Medicine" to Ability.Wisdom,
            "Nature" to Ability.Intelligence,
            "Perception" to Ability.Wisdom,
            "Performance" to Ability.Charisma,
            "Persuasion" to Ability.Charisma,
            "Religion" to Ability.Intelligence,
            "SleightOfHand" to Ability.Dexterity,
            "Stealth" to Ability.Dexterity,
            "Survival" to Ability.Wisdom,
        )

        // When
        val actual = Skill.entries.map { it.name to it.ability }

        // Then
        assertEquals(expected, actual)
    }
}
