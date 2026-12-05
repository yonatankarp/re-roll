package com.yonatankarp.reroll.dnd.dice

import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d2.ts (rollD20's two flags).
class EdgeTest {
    @Test
    fun advantageAndDisadvantageTogetherCancelOut() {
        // Given
        class Row(val advantage: Boolean, val disadvantage: Boolean, val expected: Edge)
        val table = listOf(
            Row(advantage = false, disadvantage = false, expected = Edge.None),
            Row(advantage = false, disadvantage = true, expected = Edge.Disadvantage),
            Row(advantage = true, disadvantage = false, expected = Edge.Advantage),
            Row(advantage = true, disadvantage = true, expected = Edge.None),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { Edge.of(it.advantage, it.disadvantage) }

        // Then
        assertEquals(expected, actual)
    }
}
