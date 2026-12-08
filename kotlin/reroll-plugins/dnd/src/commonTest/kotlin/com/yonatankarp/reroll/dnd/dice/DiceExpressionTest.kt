package com.yonatankarp.reroll.dnd.dice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DiceExpressionTest {
    @Test
    fun `reads a count of dice and which die they are`() {
        // Given
        val table = listOf(
            "1d4" to DiceExpression(1, Die.D4),
            "1d6" to DiceExpression(1, Die.D6),
            "1d8" to DiceExpression(1, Die.D8),
            "1d10" to DiceExpression(1, Die.D10),
            "1d12" to DiceExpression(1, Die.D12),
            "1d20" to DiceExpression(1, Die.D20),
            "1d100" to DiceExpression(1, Die.D100),
            "2d6" to DiceExpression(2, Die.D6),
            "10d10" to DiceExpression(10, Die.D10),
            "100d100" to DiceExpression(100, Die.D100),
            "3d8" to DiceExpression(3, Die.D8),
            "12d12" to DiceExpression(12, Die.D12),
            "2147483647d4" to DiceExpression(2147483647, Die.D4),
        )
        val expected = table.map { (_, expression) -> expression }

        // When
        val actual = table.map { (text, _) -> DiceExpression.parse(text) }

        // Then
        assertEquals<List<DiceExpression?>>(expected, actual)
    }

    @Test
    fun `refuses anything else`() {
        // Given
        val refused = listOf(
            "0d6", "1d0", "d6", "1d", "01d6", "1d06", "1d6+1", "1D6", " 1d6", "1d6 ", "1d6\n", "", "d", "1d6d6",
            "-1d6", "1.5d6", "١d6", "1١d6", "1d6١", "2 d6",
        )
        val expected = refused.map<String, DiceExpression?> { null }

        // When
        val actual = refused.map(DiceExpression::parse)

        // Then
        assertEquals(expected, actual)
    }

    // A count or sides is an Int.
    @Test
    fun `refuses more dice or sides than an int holds`() {
        // Given
        val refused = listOf("2147483648d6", "1d2147483648")
        val expected = refused.map<String, DiceExpression?> { null }

        // When
        val actual = refused.map(DiceExpression::parse)

        // Then
        assertEquals(expected, actual)
    }

    // A die is one of the seven the rules roll.
    @Test
    fun `refuses a die the rules do not roll`() {
        // Given: below the smallest die, between two, above the largest
        val refused = listOf(
            "1d1", "1d2", "1d3", "1d5", "1d7", "1d9", "1d11", "1d13", "1d19", "1d21", "1d40", "1d60", "1d99", "1d101",
            "1d377", "1d1000", "1d2147483647",
        )
        val expected = refused.map<String, DiceExpression?> { null }

        // When
        val actual = refused.map(DiceExpression::parse)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking outright for dice that cannot be read or rolled fails`() {
        // Given
        val texts = listOf("1d3", "d6", "1d7", "1d377")
        val expected = listOf(
            "\"1d3\" must look like 2d6, with a die the rules roll",
            "\"d6\" must look like 2d6, with a die the rules roll",
            "\"1d7\" must look like 2d6, with a die the rules roll",
            "\"1d377\" must look like 2d6, with a die the rules roll",
        )

        // When
        val actual = texts.map { text -> assertFailsWith<IllegalArgumentException> { DiceExpression.of(text) }.message }

        // Then
        assertEquals<List<String?>>(expected, actual)
    }

    @Test
    fun `no dice at all cannot be built`() {
        // Given
        val expected = "Dice come at least one at a time, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DiceExpression(0, Die.D6) }.message

        // Then
        assertEquals(expected, actual)
    }
}
