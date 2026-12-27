package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A least on an amount's whole total, as srd52 writes Wholeness of Body and Tireless: the die plus the Wisdom modifier,
// "minimum of 1" in all (SRD 5.2.1, 03-classes.txt). A least on the bonus alone, as Thaumaturge's, still floors the
// bonus before the dice are added.
class AmountLeastTest {
    private val wisdom = Formula(0, listOf(Formula.Term.AbilityMod(Ability.Wisdom)), null)

    /** Wholeness of Body's heal as srd52 writes it: 1d6 plus the Wisdom modifier, at least 1 in all. */
    private val wholenessOfBody = Amount(Amount.Rolled(DiceExpression.of("1d6"), null), wisdom, 1)

    /** Tireless's Temporary Hit Points as srd52 writes them: 1d8 plus the Wisdom modifier, at least 1 in all. */
    private val tireless = Amount(Amount.Rolled(DiceExpression.of("1d8"), null), wisdom, 1)

    /** A die plus the Wisdom modifier where the modifier alone is at least 1, the shape the data had before. */
    private val bonusAtLeastOne = Amount(
        Amount.Rolled(DiceExpression.of("1d8"), null),
        Formula(0, listOf(Formula.Term.AbilityMod(Ability.Wisdom)), 1),
    )

    private fun wisdomOf(score: Int) = FakeNumbers(abilities = abilityScores(wisdom = score))

    @Test
    fun `wholeness of body rolling a 1 at wisdom 8 heals 1 not 2`() {
        // Given
        val expected = WithFaces(total = 1, facesLeft = emptyList())

        // When
        val actual = wholenessOfBody.withFaces(1, numbers = wisdomOf(8), times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `wholeness of body at wisdom 16 heals the die and 3`() {
        // Given
        val expected = listOf(4, 9)

        // When
        val actual = listOf(1, 6).map { wholenessOfBody.withFaces(it, numbers = wisdomOf(16), times = 1).total }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `wholeness of body above its least at wisdom 8 is the die less 1`() {
        // Given
        val expected = 4

        // When
        val actual = wholenessOfBody.withFaces(5, numbers = wisdomOf(8), times = 1).total

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tireless rolling a 1 at wisdom 8 gives 1 not 2`() {
        // Given
        val expected = WithFaces(total = 1, facesLeft = emptyList())

        // When
        val actual = tireless.withFaces(1, numbers = wisdomOf(8), times = 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tireless at wisdom 16 gives the die and 3`() {
        // Given
        val expected = listOf(4, 11)

        // When
        val actual = listOf(1, 8).map { tireless.withFaces(it, numbers = wisdomOf(16), times = 1).total }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus at least 1 adds 1 to a die of 1 at wisdom 8`() {
        // Given
        val expected = 2

        // When
        val actual = bonusAtLeastOne.withFaces(1, numbers = wisdomOf(8), times = 1).total

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the least holds after doubled dice`() {
        // Given
        val expected = WithFaces(total = 1, facesLeft = emptyList())

        // When
        val actual = wholenessOfBody.withFaces(1, 1, numbers = wisdomOf(3), times = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an amount with a least keeps it and its own bonus when a bonus is added`() {
        // Given
        val expected = listOf(1, 4)

        // When
        val added = wholenessOfBody.adding(Formula(-5, emptyList(), null))
        val actual = listOf(1, 6).map { added.withFaces(it, numbers = wisdomOf(16), times = 1).total }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an amount below its least on average is worth its least`() {
        // Given
        val expected = 2 to 1.0

        // When
        val numbers = wisdomOf(1)
        val actual = wholenessOfBody.doubledAverage(numbers) to wholenessOfBody.averageAt(numbers, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an amount above its least on average is its average`() {
        // Given
        val expected = 13 to 6.5

        // When
        val numbers = wisdomOf(16)
        val actual = wholenessOfBody.doubledAverage(numbers) to wholenessOfBody.averageAt(numbers, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an amount below its least on average with doubled dice is worth its least`() {
        // Given
        val expected = 1.0

        // When
        val actual = Amount(Amount.Rolled(DiceExpression.of("1d6"), null), Formula(-10, emptyList(), null), 1).averageAt(wisdomOf(10), 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an amount cannot be at least a negative number`() {
        assertFailsWith<IllegalArgumentException> { Amount(null, wisdom, -1) }
    }
}
