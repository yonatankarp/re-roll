package com.yonatankarp.reroll.ui.frame

import kotlinx.coroutines.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// What a screen's work throws: a failure told as one, and a cancel, as when the player leaves the screen while it
// reads, let through so the work stops and nothing is told.
class ToldTest {
    @Test
    fun `a failure is told in what was thrown`() {
        // Given
        val expected = "told: The disk could not be read"

        // When
        val actual = told({ said -> "told: $said" }) { throw IllegalStateException("The disk could not be read") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cancel is never told as a failure`() {
        // Given
        val expected = "The screen was left"

        // When
        val actual = assertFailsWith<CancellationException> {
            told({ said -> "told: $said" }) { throw CancellationException("The screen was left") }
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
