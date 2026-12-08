package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.ui.fixtures.SHORT_TONE_FRAMES
import com.yonatankarp.reroll.ui.fixtures.STEREO_CHORD_FRAMES
import com.yonatankarp.reroll.ui.fixtures.aShortTone
import com.yonatankarp.reroll.ui.fixtures.aSound
import com.yonatankarp.reroll.ui.fixtures.aStereoChord
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

// The desktop's decoder over sounds ffmpeg made, against what ffmpeg's own decoder made of them.
class DesktopDecodingTest {
    /** Every frame of [sound] as the desktop plays it, the channels side by side. */
    private fun played(sound: ByteArray): FloatArray {
        val stream = assertIs<OggOpus.Read>(readOggOpus(sound))
        val source = OpusSource(stream, assertNotNull(opusDecoder(stream.head.channels)))
        val into = FloatArray(stream.frames.toInt() * 2 + 2_000)
        val read = source.read(into, stream.frames.toInt() + 1_000)
        return into.copyOfRange(0, read * 2)
    }

    /** ffmpeg's decode of [name], its 16-bit samples as fractions of the whole. */
    private fun ffmpegs(name: String): FloatArray {
        val bytes = aSound(name)
        return FloatArray(bytes.size / 2) { ((bytes[it * 2].toInt() and 0xFF) or (bytes[it * 2 + 1].toInt() shl 8)).toShort() / 32768f }
    }

    @Test
    fun `the short tone plays for as many frames as ffmpeg decodes`() {
        // Given
        val expected = SHORT_TONE_FRAMES.toInt()

        // When
        val actual = played(aShortTone()).size / 2

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the short tone's samples are ffmpeg's within a hundredth`() {
        // Given
        val ffmpeg = ffmpegs("a-short-tone.s16")

        // When
        val lefts = played(aShortTone()).filterIndexed { at, _ -> at % 2 == 0 }
        val actual = lefts.indices.maxOf { abs(lefts[it] - ffmpeg[it]) }

        // Then
        assertTrue(actual < 0.01f, "the largest difference is $actual")
    }

    @Test
    fun `the short tone of one channel plays the same in both`() {
        // Given
        val samples = played(aShortTone())
        val expected = samples.filterIndexed { at, _ -> at % 2 == 0 }

        // When
        val actual = samples.filterIndexed { at, _ -> at % 2 == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stereo chord's two channels are ffmpeg's within a hundredth`() {
        // Given
        val ffmpeg = ffmpegs("a-stereo-chord.s16")
        val expected = STEREO_CHORD_FRAMES.toInt() * 2

        // When
        val samples = played(aStereoChord())
        val difference = samples.indices.maxOf { abs(samples[it] - ffmpeg[it]) }
        val actual = samples.size

        // Then
        assertEquals(expected, actual)
        assertTrue(difference < 0.01f, "the largest difference is $difference")
    }
}
