package com.yonatankarp.reroll.dnd.dice

import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d6.ts (largerDie).
class DieTest {
    @Test
    fun aLargerDieIsTheNextSizeUpToTheD12() {
        // Given
        val table = listOf(
            Die.D4 to Die.D6,
            Die.D6 to Die.D8,
            Die.D8 to Die.D10,
            Die.D10 to Die.D12,
            Die.D12 to Die.D12,
            Die.D20 to Die.D20,
            Die.D100 to Die.D100,
        )
        val expected = table.map { (_, larger) -> larger }

        // When
        val actual = table.map { (die, _) -> die.larger }

        // Then
        assertEquals(expected, actual)
    }
}
