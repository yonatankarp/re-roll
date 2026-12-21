package com.yonatankarp.reroll.ui.audio

import kotlin.test.Test
import kotlin.test.assertEquals

// The level of a short sound over its length: up to its peak at once, and gone by its end.
class SwellTest {
    @Test
    fun `a short sound rises to its peak`() {
        // Given
        val swell = Swell(peak = PEAK, attack = 0.003f, length = 0.1f)
        val expected = PEAK

        // When
        val actual = levels(swell).max()

        // Then
        assertEquals(expected, actual, PEAK / 100)
    }

    @Test
    fun `a short sound has faded to a whisper by its length`() {
        // Given
        val swell = Swell(peak = PEAK, attack = 0.003f, length = 0.1f)
        val end = (0.1f * RATE).toInt() - 1
        val expected = 0f

        // When
        val actual = levels(swell)[end]

        // Then
        assertEquals(expected, actual, PEAK / 1_000)
    }

    @Test
    fun `a short sound ends a moment after its length`() {
        // Given
        val swell = Swell(peak = PEAK, attack = 0.003f, length = 0.1f)
        val expected = ((0.1f + 0.05f) * RATE).toInt()

        // When
        val actual = levels(swell).size

        // Then
        assertEquals(expected, actual)
    }

    /** Every level of [swell] until it ends. */
    private fun levels(swell: Swell): List<Float> = buildList { while (!swell.ended) add(swell.next()) }

    private companion object {
        const val PEAK = 0.5f
    }
}
