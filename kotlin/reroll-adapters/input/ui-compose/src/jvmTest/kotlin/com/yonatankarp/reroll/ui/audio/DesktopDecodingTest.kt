package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.ui.fixtures.SHORT_TONE_FRAMES
import com.yonatankarp.reroll.ui.fixtures.STEREO_CHORD_FRAMES
import com.yonatankarp.reroll.ui.fixtures.aShortTone
import com.yonatankarp.reroll.ui.fixtures.aSound
import com.yonatankarp.reroll.ui.fixtures.aStereoChord
import com.yonatankarp.reroll.ui.fixtures.aTrippingPacket
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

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
        val expected = 0f
        val tolerance = A_HUNDREDTH

        // When
        val lefts = played(aShortTone()).filterIndexed { at, _ -> at % 2 == 0 }
        val actual = lefts.indices.maxOf { abs(lefts[it] - ffmpeg[it]) }

        // Then
        assertEquals(expected, actual, tolerance)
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
    fun `the stereo chord plays for as many frames as ffmpeg decodes in both its channels`() {
        // Given
        val expected = STEREO_CHORD_FRAMES.toInt() * 2

        // When
        val actual = played(aStereoChord()).size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stereo chord's two channels are ffmpeg's within a hundredth`() {
        // Given
        val ffmpeg = ffmpegs("a-stereo-chord.s16")
        val expected = 0f
        val tolerance = A_HUNDREDTH

        // When
        val samples = played(aStereoChord())
        val actual = samples.indices.maxOf { abs(samples[it] - ffmpeg[it]) }

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a packet that trips the decoder's own checks is decoded as damaged rather than thrown`() {
        // Given
        val stream = assertIs<OggOpus.Read>(readOggOpus(aTrippingPacket()))
        val decoder = assertNotNull(opusDecoder(stream.head.channels))
        val into = ShortArray(MOST_FRAMES_IN_A_PACKET * stream.head.channels)
        val expected = true

        // When
        val actual = stream.packets.map { decoder.decode(it, into) }.any { it < 0 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a packet that trips the decoder's own checks is passed over and the other sounds play on`() {
        // Given
        val mixer = Mixer(volume = 1f)
        val stream = assertIs<OggOpus.Read>(readOggOpus(aTrippingPacket()))
        mixer.play(OpusSource(stream, assertNotNull(opusDecoder(stream.head.channels))), Bus.Narration)
        val effect = SteadySource(0.5f)
        mixer.play(effect, Bus.Effects)
        val expected = BLOCK * 2

        // When
        repeat(2) { mixer.render(BLOCK) }
        val actual = effect.asked

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** A hundredth of full scale: the most a sample may differ from ffmpeg's, two decoders' rounding apart. */
        const val A_HUNDREDTH = 0.01f

        /** The frames the desktop's speakers ask for at a time. */
        const val BLOCK = 1024
    }
}
