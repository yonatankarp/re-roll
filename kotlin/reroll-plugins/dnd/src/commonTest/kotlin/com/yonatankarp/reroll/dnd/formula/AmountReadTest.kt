package com.yonatankarp.reroll.dnd.formula

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.cleric3
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.divineSpark
import com.yonatankarp.reroll.dnd.formula.SrdFormulas.preserveLife
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What an amount comes to for one creature without rolling it: the dice it would roll and the bonus it would add.
class AmountReadTest {
    @Test
    fun `divine spark for a level 3 cleric rolls the one d8 its scaling number counts`() {
        // Given
        val expected = DiceExpression.of("1d8")

        // When
        val actual = divineSpark.diceFor(cleric3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `divine spark for a cleric whose scaling number counts two rolls two d8`() {
        // Given
        val cleric = FakeNumbers(scaling = mapOf(ScalingKey.of("divineSpark") to 2))
        val expected = DiceExpression.of("2d8")

        // When
        val actual = divineSpark.diceFor(cleric)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scaling number of 0 leaves no dice to roll`() {
        // Given
        val cleric = FakeNumbers(scaling = mapOf(ScalingKey.of("divineSpark") to 0))

        // When
        val actual = divineSpark.diceFor(cleric)

        // Then
        assertNull(actual)
    }

    @Test
    fun `an amount of only a bonus rolls no dice`() {
        // When
        val actual = preserveLife.diceFor(cleric3)

        // Then
        assertNull(actual)
    }

    @Test
    fun `divine spark adds the clerics wisdom modifier`() {
        // Given
        val expected = 3

        // When
        val actual = divineSpark.bonusFor(cleric3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an amount of only dice adds nothing`() {
        // Given
        val dagger = Amount(Amount.Rolled(DiceExpression.of("1d4"), null), null)
        val expected = 0

        // When
        val actual = dagger.bonusFor(cleric3)

        // Then
        assertEquals(expected, actual)
    }
}
