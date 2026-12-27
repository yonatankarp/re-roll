package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.formula.SrdFormulas.fighter3
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.goblinScimitar
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.secondWind
import kotlin.test.Test
import kotlin.test.assertEquals

// Each amount is rolled on the seeds roll-0 to roll-19: the dice a roll draws, and the total on each seed in turn.
class AmountDiceTest {
    @Test
    fun `second wind heals a level 3 fighter 1d10 plus its fighter level`() {
        // Given
        val expected = OnSeeds(
            dice = 1,
            totals = listOf(
                4, 4, 7, 8, 13, 12, 13, 10, 6, 6,
                12, 10, 12, 6, 10, 11, 4, 9, 10, 9,
            ),
        )

        // When
        val actual = secondWind.onSeeds(fighter3, times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `second wind rolled twice over rolls two d10 and adds the level once`() {
        // Given
        val expected = OnSeeds(
            dice = 2,
            totals = listOf(
                6, 8, 10, 10, 23, 16, 15, 14, 8, 15,
                14, 16, 22, 11, 13, 21, 5, 19, 13, 16,
            ),
        )

        // When
        val actual = secondWind.onSeeds(fighter3, times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin scimitar deals 1d6 plus 2`() {
        // Given
        val expected = OnSeeds(
            dice = 1,
            totals = listOf(
                3, 5, 4, 7, 4, 5, 4, 5, 7, 5,
                7, 7, 7, 5, 5, 4, 3, 6, 5, 6,
            ),
        )

        // When
        val actual = goblinScimitar.onSeeds(fighter3, times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit with the scimitar rolls two d6 and adds the 2 once`() {
        // Given
        val expected = OnSeeds(
            dice = 2,
            totals = listOf(
                7, 11, 9, 9, 8, 7, 6, 11, 11, 6,
                13, 13, 11, 8, 8, 8, 4, 8, 10, 11,
            ),
        )

        // When
        val actual = goblinScimitar.onSeeds(fighter3, times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice without a bonus are their total alone`() {
        // Given
        val expected = OnSeeds(
            dice = 3,
            totals = listOf(
                6, 4, 8, 11, 10, 9, 7, 7, 11, 7,
                9, 9, 11, 3, 3, 6, 7, 10, 4, 4,
            ),
        )

        // When
        val actual = threeD4.onSeeds(fighter3, times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice without a bonus rolled twice over are twice as many dice`() {
        // Given
        val expected = OnSeeds(
            dice = 6,
            totals = listOf(
                10, 13, 13, 18, 17, 17, 11, 16, 17, 15,
                18, 19, 16, 11, 8, 11, 14, 19, 13, 15,
            ),
        )

        // When
        val actual = threeD4.onSeeds(fighter3, times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a negative strength modifier can bring 1d6 below nothing`() {
        // Given
        val expected = OnSeeds(
            dice = 1,
            totals = listOf(
                -3, -1, -2, 1, -2, -1, -2, -1, 1, -1,
                1, 1, 1, -1, -1, -2, -3, 0, -1, 0,
            ),
        )

        // When
        val actual = strengthDamage.onSeeds(feebleCreature, times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a negative strength modifier is taken once off two d6`() {
        // Given
        val expected = OnSeeds(
            dice = 2,
            totals = listOf(
                1, 5, 3, 3, 2, 1, 0, 5, 5, 0,
                7, 7, 5, 2, 2, 2, -2, 2, 4, 5,
            ),
        )

        // When
        val actual = strengthDamage.onSeeds(feebleCreature, times = 2)

        // Then
        assertEquals(expected, actual)
    }
}
