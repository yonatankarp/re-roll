package com.yonatankarp.reroll.dnd.condition

import kotlin.test.Test
import kotlin.test.assertEquals

class ConditionTest {
    @Test
    fun `incapacitated paralyzed petrified stunned and unconscious incapacitate and no other condition does`() {
        // Given
        val expected = setOf(
            Condition.Incapacitated,
            Condition.Paralyzed,
            Condition.Petrified,
            Condition.Stunned,
            Condition.Unconscious,
        )

        // When
        val actual = Condition.entries.filter { it.incapacitates }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `grappled restrained and every incapacitating condition leave no speed and no other condition does`() {
        // Given
        val expected = setOf(
            Condition.Grappled,
            Condition.Incapacitated,
            Condition.Paralyzed,
            Condition.Petrified,
            Condition.Restrained,
            Condition.Stunned,
            Condition.Unconscious,
        )

        // When
        val actual = Condition.entries.filter { it.holdsInPlace }.toSet()

        // Then
        assertEquals(expected, actual)
    }
}
