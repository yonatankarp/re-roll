package com.yonatankarp.reroll.ui.table

import kotlin.test.Test
import kotlin.test.assertEquals

// Where each of the party sits: the player's own seat in the middle, the companions round it in their order, the
// earlier half, rounded up, to its left; and the short form a seat names each by.
class SeatingTest {
    @Test
    fun `a party of none has no seats`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = seated(emptyList<String>())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero travelling with one companion sits on the right`() {
        // Given
        val expected = listOf("Wren", "Ash")

        // When
        val actual = seated(listOf("Ash", "Wren"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero travelling with two companions sits between them`() {
        // Given
        val expected = listOf("Bram", "Corin", "Tobin")

        // When
        val actual = seated(listOf("Corin", "Bram", "Tobin"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero travelling with three companions sits third, the first two on the left in their order`() {
        // Given
        val expected = listOf("Bram", "Tobin", "Corin", "Oren")

        // When
        val actual = seated(listOf("Corin", "Bram", "Tobin", "Oren"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a seat names a hero by the first word of their name`() {
        // Given
        val expected = "Corin"

        // When
        val actual = shortForm("Corin Vale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a seat names a hero of one name by it whole`() {
        // Given
        val expected = "Ash"

        // When
        val actual = shortForm("Ash")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name written with a space before it is still named by its first word`() {
        // Given
        val expected = "Corin"

        // When
        val actual = shortForm(" Corin Vale")

        // Then
        assertEquals(expected, actual)
    }
}
