package com.yonatankarp.reroll.dnd.treasure

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CoinsTest {
    @Test
    fun `coins are none or more copper pieces`() {
        // Given
        val amounts = listOf(-1, 0, 1, Int.MAX_VALUE, Int.MIN_VALUE)
        val expected = listOf(null, 0, 1, Int.MAX_VALUE, null)

        // When
        val actual = amounts.map { Coins.parse(it)?.copper }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking outright for fewer than no coins fails`() {
        // Given
        val expected = "Coins can't be -5 copper"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Coins.of(-5) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `coins added together are their sum`() {
        // Given
        val purse = Coins.of(1250)
        val expected = Coins.of(2250)

        // When
        val actual = purse + Coins.of(1000)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `coins up to the largest amount are kept`() {
        // Given
        val purse = Coins.of(Int.MAX_VALUE - 1)
        val expected = Coins.of(Int.MAX_VALUE)

        // When
        val actual = purse + Coins.of(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `coins past the largest amount fail`() {
        // Given
        val purse = Coins.of(Int.MAX_VALUE)
        val expected = "Coins can't go past ${Int.MAX_VALUE} copper"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { purse + Coins.of(1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `paying less than there is leaves the difference`() {
        // Given
        val purse = Coins.of(300)
        val expected = Coins.of(50)

        // When
        val actual = purse lessUpTo Coins.of(250)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `paying exactly what there is leaves none`() {
        // Given
        val purse = Coins.of(300)
        val expected = Coins.None

        // When
        val actual = purse lessUpTo Coins.of(300)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `paying more than there is leaves none`() {
        // Given
        val purse = Coins.of(300)
        val expected = Coins.None

        // When
        val actual = purse lessUpTo Coins.of(301)

        // Then
        assertEquals(expected, actual)
    }
}
