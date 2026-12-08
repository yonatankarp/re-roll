package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.ui.audio.CountingDecoder.Companion.PACKET
import com.yonatankarp.reroll.ui.fixtures.anOpusHead
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// Where a decoded stream begins and ends, read off a decoder that counts its frames.
class OpusSourceTest {
    private fun aStream(packets: Int = 6, frames: Long = 4_800, preSkip: Int = 312, gain: Int = 0, channels: Int = 1) =
        OggOpus.Read(
            assertNotNull(OpusHead.parse(anOpusHead(channels = channels, preSkip = preSkip, gain = gain))),
            List(packets) { ByteArray(1) },
            frames,
            emptyList(),
        )

    /** Every frame [source] plays, read in blocks of [block], its left samples in the counting decoder's units. */
    private fun heard(source: Source, block: Int = 1_000, most: Int = 100_000): List<Int> {
        val into = FloatArray(block * 2)
        val lefts = mutableListOf<Int>()
        while (lefts.size < most) {
            val read = source.read(into, block)
            (0 until read).mapTo(lefts) { Math.round(into[it * 2] * 32768) }
            if (read < block) break
        }
        return lefts
    }

    @Test
    fun `the first frame heard is the one after the pre skip`() {
        // Given
        val expected = 312

        // When
        val actual = heard(OpusSource(aStream(), CountingDecoder())).first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sound ends where the stream says though its last packet decodes further`() {
        // Given
        val expected = 4_800 to 312 + 4_799

        // When
        val frames = heard(OpusSource(aStream(), CountingDecoder()))
        val actual = frames.size to frames.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pre skip longer than a packet passes over whole packets`() {
        // Given
        val expected = PACKET + 40

        // When
        val actual = heard(OpusSource(aStream(preSkip = PACKET + 40, frames = 3_000), CountingDecoder())).first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damaged packet ends the sound with the frames before it`() {
        // Given
        val expected = 2 * PACKET - 312

        // When
        val actual = heard(OpusSource(aStream(), CountingDecoder(damaged = setOf(2)))).size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stream that says it is longer than its packets ends with its last packet`() {
        // Given
        val expected = 6 * PACKET - 312

        // When
        val actual = heard(OpusSource(aStream(frames = 99_999), CountingDecoder())).size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the head's gain is applied to every sample`() {
        // Given
        val minusSixDecibels = -1541
        val expected = 156

        // When
        val actual = heard(OpusSource(aStream(gain = minusSixDecibels), CountingDecoder())).first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a looping sound starts again from after its pre skip when it ends`() {
        // Given
        val expected = listOf(312 + 4_799, 312)

        // When
        val frames = heard(OpusSource(aStream(), CountingDecoder(), looping = true), most = 6_000)
        val actual = listOf(frames[4_799], frames[4_800])

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a looping sound with nothing to hear ends rather than loops for ever`() {
        // Given
        val expected = 0

        // When
        val actual = heard(OpusSource(aStream(frames = 0), CountingDecoder(), looping = true)).size

        // Then
        assertEquals(expected, actual)
    }
}
