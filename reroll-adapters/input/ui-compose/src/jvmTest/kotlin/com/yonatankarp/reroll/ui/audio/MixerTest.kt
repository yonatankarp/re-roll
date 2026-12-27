package com.yonatankarp.reroll.ui.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The mixer's arithmetic: each sound's gain, its bus's level, the one volume, the fades and the ducking.
class MixerTest {
    private val second = RATE

    @Test
    fun `an effect at full volume is heard as it is`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(SteadySource(0.5f), Bus.Effects)
        val expected = 0.5f

        // When
        val actual = mixer.render(10)[0]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the volume scales everything`() {
        // Given
        val mixer = Mixer(volume = 0.7f)
        mixer.play(SteadySource(0.5f), Bus.Effects)
        val expected = 0.35f
        val tolerance = 1e-6f

        // When
        val actual = mixer.render(10)[1]

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a sound's own gain and its bus's level multiply`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(SteadySource(1f), Bus.Ambience, gain = 0.5f)
        val expected = 0.175f
        val tolerance = 1e-6f

        // When
        val actual = mixer.render(10)[0]

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a mixer no speakers ask of keeps only its newest asks, the oldest let go`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(SteadySource(1f), Bus.Effects)
        repeat(Mixer.ASKED_KEPT) { mixer.play(SteadySource(QUIET), Bus.Effects) }
        val expected = 0.256f
        val tolerance = 1e-4f

        // When
        val actual = mixer.render(10)[0]

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `two sounds add up, past one before the speaker clips them`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(SteadySource(0.8f), Bus.Effects)
        mixer.play(SteadySource(0.8f), Bus.Narration)
        val expected = 1.6f
        val tolerance = 1e-6f

        // When
        val actual = mixer.render(10)[0]

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a fade in is half way at half its length`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(SteadySource(1f), Bus.Effects, fadeIn = 1f)
        val expected = listOf(1f / second, 0.5f, 1f, 1f)

        // When
        val block = mixer.render(second + 1)
        val actual = listOf(block[0], block[(second / 2 - 1) * 2], block[(second - 1) * 2], block[second * 2])

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fade out comes down in a line and then the sound stops and says so`() {
        // Given
        val mixer = Mixer(volume = 1f)
        var ended = false
        val voice = mixer.play(SteadySource(1f), Bus.Effects, onEnd = { ended = true })
        mixer.render(10)
        mixer.fadeOut(voice, seconds = 0.5f)
        val expected = listOf(0.5f, 0f, 0f) to true

        // When
        val fading = mixer.render(second / 2)
        val after = mixer.render(10)
        val actual = listOf(fading[(second / 4 - 1) * 2], fading[(second / 2 - 1) * 2], after[0]) to ended

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ducked bus glides about two thirds of the way down in its time`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(SteadySource(1f), Bus.Ambience)
        mixer.duck(Bus.Ambience, ducked = true)
        val expected = 0.35f + (0.105f - 0.35f) * (1f - kotlin.math.exp(-1f))
        val tolerance = 1e-3f

        // When
        val actual = mixer.render(second * 3 / 10)[(second * 3 / 10 - 1) * 2]

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a ducked bus settles at its share`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(SteadySource(1f), Bus.Ambience)
        mixer.duck(Bus.Ambience, ducked = true)
        val expected = 0.105f
        val tolerance = 1e-4f

        // When
        val actual = mixer.render(second * 3)[(second * 3 - 1) * 2]

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `music ducks to its own share under narration`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(SteadySource(1f), Bus.Music)
        mixer.duck(Bus.Music, ducked = true)
        val expected = 0.3f * 0.35f
        val tolerance = 1e-4f

        // When
        val actual = mixer.render(second * 4)[(second * 4 - 1) * 2]

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a change of volume glides rather than jumps`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(SteadySource(1f), Bus.Effects)
        mixer.volume(0f)
        val expected = 1f - 1f / (0.05f * second)
        val tolerance = 1e-5f

        // When
        val actual = mixer.render(second)[0]

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a change of volume has come to the new volume within a second`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(SteadySource(1f), Bus.Effects)
        mixer.volume(0f)
        val expected = 0f
        val tolerance = 1e-5f

        // When
        val actual = mixer.render(second)[(second - 1) * 2]

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a paused sound is silent and goes on from where it was`() {
        // Given
        val mixer = Mixer(volume = 1f)
        val source = SteadySource(1f)
        val voice = mixer.play(source, Bus.Narration)
        mixer.render(100)
        mixer.pause(voice, paused = true)
        val expected = Triple(0f, 100, 1f)

        // When
        val paused = mixer.render(100)[0]
        val asked = source.asked
        mixer.pause(voice, paused = false)
        val going = mixer.render(100)[0]
        val actual = Triple(paused, asked, going)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound that ends says so and is heard no more`() {
        // Given
        val mixer = Mixer(volume = 1f)
        var ended = 0
        mixer.play(SteadySource(1f, frames = 50), Bus.Effects, onEnd = { ended += 1 })
        val expected = listOf(1f, 0f) to 1

        // When
        val block = mixer.render(100)
        mixer.render(100)
        val actual = listOf(block[49 * 2], block[50 * 2]) to ended

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound that cannot be played ends and the others play on`() {
        // Given
        val mixer = Mixer(volume = 1f)
        var ended = false
        mixer.play(SteadySource(1f, breaking = true), Bus.Effects, onEnd = { ended = true })
        mixer.play(SteadySource(0.25f), Bus.Narration)
        val expected = 0.25f to true

        // When
        val actual = mixer.render(10)[0] to ended

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound that fails one of its own checks ends and the others play on`() {
        // Given
        val mixer = Mixer(volume = 1f)
        var ended = false
        mixer.play(TrippingSource(), Bus.Narration, onEnd = { ended = true })
        mixer.play(SteadySource(0.25f), Bus.Effects)
        val expected = 0.25f to true

        // When
        val actual = mixer.render(10)[0] to ended

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound that throws what no sound should is passed on`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(UnfinishedSource(), Bus.Narration)
        val expected = UnfinishedSource.UNFINISHED

        // When
        val actual = assertFailsWith<NotImplementedError> { mixer.render(10) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound that throws what no sound should is ended first and the others play on`() {
        // Given
        val mixer = Mixer(volume = 1f)
        mixer.play(UnfinishedSource(), Bus.Narration)
        mixer.play(SteadySource(0.25f), Bus.Effects)
        val _ = runCatching { mixer.render(10) }
        val expected = 0.25f

        // When
        val actual = mixer.render(10)[0]

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** A sound so quiet that many of them together are still told apart from one at full level. */
        const val QUIET = 0.001f
    }
}
