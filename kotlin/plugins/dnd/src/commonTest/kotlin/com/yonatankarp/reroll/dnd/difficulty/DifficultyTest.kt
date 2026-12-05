package com.yonatankarp.reroll.dnd.difficulty

import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d3.ts (DIFFICULTIES, damageToParty and the rounding
// of scaledForParty, which combat/effects/damage.ts keeps to itself: the oracle repeats that one line).
class DifficultyTest {
    private class Row(val difficulty: Difficulty, val expected: List<Int>)

    @Test
    fun theThreeDifficultiesFromEasiestToHardest() {
        // Given
        val expected = listOf("Story", "Normal", "Hard")

        // When
        val actual = Difficulty.entries.map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun thePartyTakesAThirdOnStoryAndHalfAgainOnHardRoundedAndNeverLessThanOne() {
        // Given: the share of each amount of damage, in the order of `amounts`
        val amounts = (1..40) + listOf(0, -1, 99, 100, 101, 1000, 1001)
        val table = listOf(
            Row(
                Difficulty.Story,
                expected = listOf(
                    1, 1, 1, 1, 2, 2, 2, 3, 3, 3, 4, 4, 4, 5, 5, 5, 6, 6, 6, 7, 7, 7, 8, 8, 8, 9, 9, 9, 10, 10, 10, 11,
                    11, 11, 12, 12, 12, 13, 13, 13, 0, -1, 33, 33, 34, 333, 334,
                ),
            ),
            Row(
                Difficulty.Normal,
                expected = listOf(
                    1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27,
                    28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 40, 0, -1, 99, 100, 101, 1000, 1001,
                ),
            ),
            Row(
                Difficulty.Hard,
                expected = listOf(
                    2, 3, 5, 6, 8, 9, 11, 12, 14, 15, 17, 18, 20, 21, 23, 24, 26, 27, 29, 30, 32, 33, 35, 36, 38, 39,
                    41, 42, 44, 45, 47, 48, 50, 51, 53, 54, 56, 57, 59, 60, 0, -1, 149, 150, 152, 1500, 1502,
                ),
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row -> amounts.map(row.difficulty::partyShare) }

        // Then
        assertEquals(expected, actual)
    }
}
