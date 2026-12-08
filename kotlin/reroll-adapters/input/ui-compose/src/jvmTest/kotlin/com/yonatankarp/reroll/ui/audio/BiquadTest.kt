package com.yonatankarp.reroll.ui.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

// What each kind of filter lets through of a steady tone: its level once the filter has settled, against the tone's
// own level of one. A low or high pass peaks at its frequency by its Q in decibels; a band pass is at full level there.
class BiquadTest {
    @Test
    fun `a low pass lets a tone well below its frequency through`() {
        // Given
        val filter = Biquad(Biquad.Kind.LowPass, 2_000f, q = 0f)
        val expected = 1f
        val tolerance = NEAR

        // When
        val actual = filter.levelOf(tone = 100f)

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a low pass holds back a tone well above its frequency`() {
        // Given
        val filter = Biquad(Biquad.Kind.LowPass, 200f, q = 0f)
        val expected = 0f
        val tolerance = NEAR

        // When
        val actual = filter.levelOf(tone = 4_000f)

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a low pass peaks at its frequency by its q in decibels`() {
        // Given
        val filter = Biquad(Biquad.Kind.LowPass, 1_000f, q = 6f)
        val expected = 1.9953f
        val tolerance = NEAR

        // When
        val actual = filter.levelOf(tone = 1_000f)

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a high pass lets a tone well above its frequency through`() {
        // Given
        val filter = Biquad(Biquad.Kind.HighPass, 200f, q = 0f)
        val expected = 1f
        val tolerance = NEAR

        // When
        val actual = filter.levelOf(tone = 4_000f)

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a high pass holds back a tone well below its frequency`() {
        // Given
        val filter = Biquad(Biquad.Kind.HighPass, 4_000f, q = 0f)
        val expected = 0f
        val tolerance = NEAR

        // When
        val actual = filter.levelOf(tone = 200f)

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a band pass lets its own frequency through at full level`() {
        // Given
        val filter = Biquad(Biquad.Kind.BandPass, 1_000f, q = 3f)
        val expected = 1f
        val tolerance = NEAR

        // When
        val actual = filter.levelOf(tone = 1_000f)

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a narrow band pass holds back a tone an octave off`() {
        // Given
        val filter = Biquad(Biquad.Kind.BandPass, 1_000f, q = 8f)
        val expected = 0f
        val tolerance = ROUGHLY

        // When
        val actual = filter.levelOf(tone = 2_000f)

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a low pass moved above a tone lets it through`() {
        // Given
        val filter = Biquad(Biquad.Kind.LowPass, 200f, q = 0f)
        val expected = 1f
        val tolerance = NEAR

        // When
        filter.frequency = 20_000f
        val actual = filter.levelOf(tone = 1_000f)

        // Then
        assertEquals(expected, actual, tolerance)
    }

    /** The highest level of a steady [tone] through the filter in its last tenth of a second, once it has settled. */
    private fun Biquad.levelOf(tone: Float): Float {
        val frames = RATE
        var level = 0f
        for (frame in 0 until frames) {
            val out = next(sin(2 * PI * tone * frame / RATE).toFloat())
            if (frame >= frames - RATE / 10) level = maxOf(level, abs(out))
        }
        return level
    }

    private companion object {
        /** A twentieth of the tone's level: the filters' second-order slopes leave less than this well past them. */
        const val NEAR = 0.05f

        /** A tenth of the tone's level: what a narrow band leaves an octave off. */
        const val ROUGHLY = 0.1f
    }
}
