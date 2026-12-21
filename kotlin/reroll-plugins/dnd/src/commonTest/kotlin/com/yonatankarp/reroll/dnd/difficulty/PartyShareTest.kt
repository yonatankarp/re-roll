package com.yonatankarp.reroll.dnd.difficulty

import kotlin.test.Test
import kotlin.test.assertEquals

// A share of the party's damage, as a fight weighs it: the share of each amount, rounded with a half going up, never
// under 1. The shares are those the shipped fights start with.

class PartyShareTest {
    private class Row(val fraction: Double, val expected: List<Int>)

    @Test
    fun `each share of 3 to 8 damage, rounded with a half going up and never under 1`() {
        // Given
        val amounts = (3..8).toList()
        val table = listOf(
            Row(0.15, listOf(1, 1, 1, 1, 1, 1)),
            Row(0.6, listOf(2, 2, 3, 4, 4, 5)),
            Row(0.75, listOf(2, 3, 4, 5, 5, 6)),
            Row(0.059090909090909104, listOf(1, 1, 1, 1, 1, 1)),
            Row(0.12000000000000002, listOf(1, 1, 1, 1, 1, 1)),
            Row(0.48, listOf(1, 2, 2, 3, 3, 4)),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row -> amounts.map { PartyShare.of(row.fraction).of(it) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a share landing exactly on a half goes up`() {
        // Given: 6 at three quarters is 4.5, and 10 at 0.15 is 1.5
        val expected = listOf(5, 2)

        // When
        val actual = listOf(PartyShare.of(0.75).of(6), PartyShare.of(0.15).of(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage, or less, is left as it is`() {
        // Given
        val amounts = listOf(0, -3)
        val expected = amounts

        // When
        val actual = amounts.map { PartyShare.of(0.15).of(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a share of nothing is no share`() {
        // Given
        val fraction = 0.0
        val expected: PartyShare? = null

        // When
        val actual = PartyShare.parse(fraction)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a share below nothing is no share`() {
        // Given
        val fraction = -0.5
        val expected: PartyShare? = null

        // When
        val actual = PartyShare.parse(fraction)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a share that is no number is no share`() {
        // Given
        val fractions = listOf(Double.NaN, Double.POSITIVE_INFINITY)
        val expected = listOf<PartyShare?>(null, null)

        // When
        val actual = fractions.map { PartyShare.parse(it) }

        // Then
        assertEquals(expected, actual)
    }
}
