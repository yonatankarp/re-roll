package com.yonatankarp.reroll.ui.audio

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

// The stone's echo of a single click, and of silence.
class EchoTest {
    @Test
    fun `a click comes back from the stone a little under a quarter of a second later`() {
        // Given
        val echo = Echo()
        echo.next(CLICK)
        val expected = (0.23f * RATE).toInt()

        // When
        val actual = (1..RATE).first { echo.next(0f) != 0f }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each time a click comes back it is quieter than the time before`() {
        // Given
        val echo = Echo()
        echo.next(CLICK)
        val delay = (0.23f * RATE).toInt()
        val returns = (1 until delay * 4).map { abs(echo.next(0f)) }.chunked(delay).drop(1).map { it.max() }
        val expected = returns.sortedDescending()

        // When
        val actual = returns

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a click is heard at once as it is`() {
        // Given
        val echo = Echo()
        val expected = CLICK

        // When
        val actual = echo.next(CLICK)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val CLICK = 1f
    }
}
