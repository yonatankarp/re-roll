package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.formula.SrdFormulas.cleric3
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.divineSpark
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.fighter3
import kotlin.test.Test
import kotlin.test.assertEquals

// Each amount is rolled on the seeds roll-0 to roll-19: the dice a roll draws, and the total on each seed in turn.
class AmountScaledDiceTest {
    @Test
    fun `divine spark rolls the one d8 of a level 3 cleric and adds its wisdom modifier`() {
        // Given
        val expected = OnSeeds(
            dice = 1,
            totals = listOf(
                8, 8, 7, 10, 7, 10, 11, 4, 6, 10,
                4, 6, 10, 8, 8, 5, 6, 7, 8, 5,
            ),
        )

        // When
        val actual = divineSpark.onSeeds(cleric3, times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `divine spark rolled twice over rolls two d8 and adds the modifier once`() {
        // Given
        val expected = OnSeeds(
            dice = 2,
            totals = listOf(
                16, 14, 12, 14, 15, 12, 13, 8, 14, 15,
                12, 10, 18, 13, 9, 11, 7, 9, 9, 10,
            ),
        )

        // When
        val actual = divineSpark.onSeeds(cleric3, times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature without the scaling number rolls the one d8 written`() {
        // Given
        val expected = OnSeeds(
            dice = 1,
            totals = listOf(
                6, 6, 5, 8, 5, 8, 9, 2, 4, 8,
                2, 4, 8, 6, 6, 3, 4, 5, 6, 3,
            ),
        )

        // When
        val actual = divineSpark.onSeeds(fighter3, times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature without the scaling number rolls the dice written twice over`() {
        // Given
        val expected = OnSeeds(
            dice = 2,
            totals = listOf(
                14, 12, 10, 12, 13, 10, 11, 6, 12, 13,
                10, 8, 16, 11, 7, 9, 5, 7, 7, 8,
            ),
        )

        // When
        val actual = divineSpark.onSeeds(fighter3, times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scaling number of 2 rolls two d8`() {
        // Given
        val expected = OnSeeds(
            dice = 2,
            totals = listOf(
                16, 14, 12, 14, 15, 12, 13, 8, 14, 15,
                12, 10, 18, 13, 9, 11, 7, 9, 9, 10,
            ),
        )

        // When
        val actual = divineSpark.onSeeds(aClericWithSparkDice(2), times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scaling number of 2 rolled twice over rolls four d8`() {
        // Given
        val expected = OnSeeds(
            dice = 4,
            totals = listOf(
                23, 23, 16, 24, 23, 24, 24, 13, 24, 30,
                21, 19, 31, 20, 16, 15, 13, 23, 15, 15,
            ),
        )

        // When
        val actual = divineSpark.onSeeds(aClericWithSparkDice(2), times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scaling number of 3 rolls three d8`() {
        // Given
        val expected = OnSeeds(
            dice = 3,
            totals = listOf(
                21, 15, 15, 22, 17, 16, 18, 10, 18, 22,
                20, 12, 26, 14, 14, 13, 10, 17, 11, 11,
            ),
        )

        // When
        val actual = divineSpark.onSeeds(aClericWithSparkDice(3), times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scaling number of 3 rolled twice over rolls six d8`() {
        // Given
        val expected = OnSeeds(
            dice = 6,
            totals = listOf(
                25, 32, 24, 33, 32, 32, 34, 19, 36, 38,
                33, 34, 43, 30, 23, 26, 17, 30, 24, 26,
            ),
        )

        // When
        val actual = divineSpark.onSeeds(aClericWithSparkDice(3), times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scaling number of 0 rolls no dice and leaves the bonus`() {
        // Given
        val expected = OnSeeds(
            dice = 0,
            totals = List(20) { 3 },
        )

        // When
        val actual = divineSpark.onSeeds(aClericWithSparkDice(0), times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scaling number of 0 rolled twice over still rolls no dice`() {
        // Given
        val expected = OnSeeds(
            dice = 0,
            totals = List(20) { 3 },
        )

        // When
        val actual = divineSpark.onSeeds(aClericWithSparkDice(0), times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scaling number below 0 rolls no dice and leaves the bonus`() {
        // Given
        val expected = OnSeeds(
            dice = 0,
            totals = List(20) { 3 },
        )

        // When
        val actual = divineSpark.onSeeds(aClericWithSparkDice(-1), times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scaling number below 0 rolled twice over still rolls no dice`() {
        // Given
        val expected = OnSeeds(
            dice = 0,
            totals = List(20) { 3 },
        )

        // When
        val actual = divineSpark.onSeeds(aClericWithSparkDice(-1), times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sneak attack rolls as many d6 as the scaling number says and not the two written`() {
        // Given
        val expected = OnSeeds(
            dice = 4,
            totals = listOf(
                12, 18, 9, 11, 12, 15, 9, 18, 17, 13,
                16, 16, 18, 11, 15, 14, 8, 12, 16, 18,
            ),
        )

        // When
        val actual = sneakAttack.onSeeds(aRogueWithSneakAttackDice(4), times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sneak attack on a critical hit rolls twice the scaling number of d6`() {
        // Given
        val expected = OnSeeds(
            dice = 8,
            totals = listOf(
                27, 34, 27, 23, 30, 22, 28, 34, 35, 26,
                28, 29, 38, 26, 32, 25, 13, 22, 36, 31,
            ),
        )

        // When
        val actual = sneakAttack.onSeeds(aRogueWithSneakAttackDice(4), times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scaled dice are drawn one after another from the die written`() {
        // Given
        // Divine Spark with three dice, twice over: each draw as the sides of the die and the face it showed.
        val expected = listOf(8 to 7, 8 to 4, 8 to 8, 8 to 2, 8 to 2, 8 to 7)

        // When
        val actual = drawsOnSeed("roll-3") { dice -> divineSpark.roll(aClericWithSparkDice(3), dice, times = 2) }

        // Then
        assertEquals(expected, actual)
    }
}
