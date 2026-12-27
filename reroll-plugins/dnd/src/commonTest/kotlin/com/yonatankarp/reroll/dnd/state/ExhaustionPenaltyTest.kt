package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

// What Exhaustion takes off every D20 Test: 2 for each level.

class ExhaustionPenaltyTest {
    @Test
    fun `each level of exhaustion takes 2 off a d20 test`() {
        // Given
        val levelsToPenalty = listOf(0 to 0, 1 to 2, 5 to 10)
        val expected = levelsToPenalty.map { it.second }

        // When
        val actual = levelsToPenalty.map { (levels, _) -> Actor.Exhaustion.of(levels).d20Penalty }

        // Then
        assertEquals(expected, actual)
    }
}
