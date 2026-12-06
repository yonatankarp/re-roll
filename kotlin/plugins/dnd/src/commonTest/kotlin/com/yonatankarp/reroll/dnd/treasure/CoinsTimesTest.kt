package com.yonatankarp.reroll.dnd.treasure

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CoinsTimesTest {
    @Test
    fun `coins counted for each of several are that many times over`() {
        // Given
        val each = Coins.of(15000)
        val expected = Coins.of(45000)

        // When
        val actual = each * 3

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `coins counted for no one come to none`() {
        // Given
        val each = Coins.of(15000)
        val expected = Coins.None

        // When
        val actual = each * 0

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `coins counted fewer than no times fail`() {
        // Given
        val each = Coins.of(100)
        val expected = "Coins are counted no times or more, not -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { each * -1 }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `coins counted up to the largest amount are kept`() {
        // Given
        val each = Coins.of(2_147_483_647)
        val expected = Coins.of(2_147_483_647)

        // When
        val actual = each * 1

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `coins counted past the largest amount fail`() {
        // Given
        val each = Coins.of(1_073_741_824)
        val expected = "Coins can't go past ${Int.MAX_VALUE} copper"

        // When
        val actual = assertFailsWith<IllegalStateException> { each * 2 }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more coins are greater than fewer`() {
        // Given
        val purse = Coins.of(199)
        val expected = listOf(false, true, true)

        // When
        val actual = listOf(Coins.of(200) <= purse, Coins.of(199) <= purse, Coins.of(198) <= purse)

        // Then
        assertEquals(expected, actual)
    }
}
