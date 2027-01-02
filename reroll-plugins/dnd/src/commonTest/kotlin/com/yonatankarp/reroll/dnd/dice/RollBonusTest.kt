package com.yonatankarp.reroll.dnd.dice

import com.yonatankarp.reroll.dnd.ability.Skill
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// What a bonus of dice may be added to: every attack roll or saving throw, or the checks with one skill.

private val A_D4 = DiceExpression.of("1d4")

class RollBonusTest {
    @Test
    fun `a bonus to checks with no skill is refused`() {
        // Given
        val expected = "A bonus to checks names its skill, and no other does"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { RollBonus(RollBonus.Roll.Checks, A_D4) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to saving throws with a skill is refused`() {
        // Given
        val expected = "A bonus to checks names its skill, and no other does"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            RollBonus(RollBonus.Roll.SavingThrows, A_D4, skill = Skill.Stealth)
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
