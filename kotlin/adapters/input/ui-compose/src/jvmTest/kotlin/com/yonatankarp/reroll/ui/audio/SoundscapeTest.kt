package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.sound.Ambience
import kotlin.math.sqrt
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

// The sound of each place over its first seconds, its moments picked by a seeded random.
class SoundscapeTest {
    @Test
    fun `a place with no sound of its own has no soundscape`() {
        // Given
        val expected = null

        // When
        val actual = Soundscape.of(Ambience.None, Random(SEED))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every place with a sound of its own is heard`() {
        // Given
        val places = Ambience.entries - Ambience.None
        val expected = places.associateWith { true }

        // When
        val actual = places.associateWith { loudnessOf(it) > HEARD }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a soundscape and its echo are the same in both ears`() {
        // Given
        val soundscape = requireNotNull(Soundscape.of(Ambience.Cave, Random(SEED)))
        val frames = RATE * 5
        val samples = FloatArray(frames * 2)
        soundscape.read(samples, frames)
        val expected = (0 until frames).map { samples[it * 2] }

        // When
        val actual = (0 until frames).map { samples[it * 2 + 1] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a soundscape plays on for as long as it is asked`() {
        // Given
        val soundscape = requireNotNull(Soundscape.of(Ambience.Interior, Random(SEED)))
        val expected = RATE

        // When
        val actual = soundscape.read(FloatArray(RATE * 2), RATE)

        // Then
        assertEquals(expected, actual)
    }

    /** The root-mean-square level of [place]'s first three seconds. */
    private fun loudnessOf(place: Ambience): Double {
        val soundscape = requireNotNull(Soundscape.of(place, Random(SEED)))
        val frames = RATE * 3
        val samples = FloatArray(frames * 2)
        soundscape.read(samples, frames)
        return sqrt(samples.sumOf { it.toDouble() * it } / samples.size)
    }

    private companion object {
        const val SEED = 7

        /** A level well above silence and the quietest place's room tone alike. */
        const val HEARD = 0.005
    }
}
