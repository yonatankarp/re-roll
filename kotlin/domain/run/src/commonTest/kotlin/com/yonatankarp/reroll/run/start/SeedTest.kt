package com.yonatankarp.reroll.run.start

import kotlin.test.Test
import kotlin.test.assertEquals

class SeedTest {
    // Only the empty seed is refused: a space, a tab or one letter is a seed like any other.
    @Test
    fun `a seed needs at least one character`() {
        // Given
        val expected = mapOf("" to "A seed needs at least one character", " " to null, "\t" to null, "w" to null)

        // When
        val actual = expected.keys.associateWith { text ->
            try {
                Seed(text)
                null
            } catch (refused: IllegalArgumentException) {
                refused.message
            }
        }

        // Then
        assertEquals(expected, actual)
    }
}
