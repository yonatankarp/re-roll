package com.yonatankarp.reroll.ui.audio

import kotlin.test.Test
import kotlin.test.assertEquals

// The mix as a speaker takes it: 16-bit samples, low byte first, clipped rather than wrapped.
class Pcm16Test {
    @Test
    fun `each sample becomes a sixteen bit whole number cut at full scale`() {
        // Given
        val samples = floatArrayOf(0f, 0.5f, 1f, 1.6f, -1f, -2f, Float.NaN)
        val expected = listOf(0, 16384, 32767, 32767, -32767, -32767, 0)

        // When
        val bytes = toPcm16(samples)
        val actual = samples.indices.map { ((bytes[it * 2].toInt() and 0xFF) or (bytes[it * 2 + 1].toInt() shl 8)).toShort().toInt() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sample is written low byte first`() {
        // Given
        val expected = listOf(0xFF.toByte(), 0x7F.toByte())

        // When
        val actual = toPcm16(floatArrayOf(1f)).toList()

        // Then
        assertEquals(expected, actual)
    }
}
