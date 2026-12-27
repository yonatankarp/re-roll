package com.yonatankarp.reroll.dnd.dice

import kotlin.test.Test
import kotlin.test.assertEquals

// What the higher of two rolls of some dice comes to on average, as Savage Attacker keeps it: the fighter's hit over
// every pair of faces of its longsword's 1d8, and every four faces of a greatsword's 2d6, less its Strength.

private const val ROUNDING = 1e-12

class HigherOfTwoRollsTest {
    @Test
    fun `the higher of two rolls of a d8 comes to 5 and 13 sixteenths`() {
        // Given
        val expected = 5.8125

        // When
        val actual = DiceExpression.of("1d8").higherOfTwoAverage

        // Then
        assertEquals(expected, actual, ROUNDING)
    }

    @Test
    fun `the higher of two rolls of 2d6, each a sum of two dice, comes to their average over every four faces`() {
        // Given
        val expected = 8.371913580246913

        // When
        val actual = DiceExpression.of("2d6").higherOfTwoAverage

        // Then
        assertEquals(expected, actual, ROUNDING)
    }
}
