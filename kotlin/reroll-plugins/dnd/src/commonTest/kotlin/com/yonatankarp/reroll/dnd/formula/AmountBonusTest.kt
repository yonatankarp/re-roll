package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.formula.SrdFormulas.cleric3
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.defense
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.divineOrder
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.fighter3
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.preserveLife
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.wizard3
import kotlin.test.Test
import kotlin.test.assertEquals

// Each amount is rolled on the seeds roll-0 to roll-19: the dice a roll draws, and the total on each seed in turn.
class AmountBonusTest {
    @Test
    fun `preserve life restores five times the cleric level and rolls nothing`() {
        // Given
        val expected = OnSeeds(
            dice = 0,
            totals = List(20) { 15 },
        )

        // When
        val actual = preserveLife.onSeeds(cleric3, times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus alone is not multiplied when rolled twice over`() {
        // Given
        val expected = OnSeeds(
            dice = 0,
            totals = List(20) { 15 },
        )

        // When
        val actual = preserveLife.onSeeds(cleric3, times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus with a minimum of 1 is 1 for a wizard with a wisdom of 12`() {
        // Given
        val expected = OnSeeds(
            dice = 0,
            totals = List(20) { 1 },
        )

        // When
        val actual = divineOrder.onSeeds(wizard3, times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus with a minimum is not multiplied when rolled twice over`() {
        // Given
        val expected = OnSeeds(
            dice = 0,
            totals = List(20) { 1 },
        )

        // When
        val actual = divineOrder.onSeeds(wizard3, times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flat bonus of 1 is 1`() {
        // Given
        val expected = OnSeeds(
            dice = 0,
            totals = List(20) { 1 },
        )

        // When
        val actual = defense.onSeeds(fighter3, times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flat bonus is not multiplied when rolled twice over`() {
        // Given
        val expected = OnSeeds(
            dice = 0,
            totals = List(20) { 1 },
        )

        // When
        val actual = defense.onSeeds(fighter3, times = 2)

        // Then
        assertEquals(expected, actual)
    }
}
