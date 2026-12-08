package com.yonatankarp.reroll.dnd.ability

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// Two sets of scores are the same when every score is, so two characters made alike compare equal.
class AbilityScoresSamenessTest {
    private val theRogues = abilityScores(8, 15, 14, 10, 13, 12)

    @Test
    fun `scores made apart with the same six values are the same`() {
        // Given
        val expected = theRogues
        val expectedHash = theRogues.hashCode()

        // When
        val actual = abilityScores(8, 15, 14, 10, 13, 12)
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `scores differing only in strength are not the same`() {
        // Given
        val expected = theRogues

        // When
        val actual = abilityScores(9, 15, 14, 10, 13, 12)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `scores differing only in intelligence are not the same`() {
        // Given
        val expected = theRogues

        // When
        val actual = abilityScores(8, 15, 14, 11, 13, 12)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `scores differing only in charisma are not the same`() {
        // Given
        val expected = theRogues

        // When
        val actual = abilityScores(8, 15, 14, 10, 13, 13)

        // Then
        assertNotEquals(expected, actual)
    }
}
