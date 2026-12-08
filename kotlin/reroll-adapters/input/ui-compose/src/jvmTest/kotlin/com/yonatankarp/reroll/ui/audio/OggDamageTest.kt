package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.ui.fixtures.SHORT_TONE_FRAMES
import com.yonatankarp.reroll.ui.fixtures.aLongTone
import com.yonatankarp.reroll.ui.fixtures.aRichChord
import com.yonatankarp.reroll.ui.fixtures.aShortTone
import com.yonatankarp.reroll.ui.fixtures.flipped
import com.yonatankarp.reroll.ui.fixtures.pageStarts
import com.yonatankarp.reroll.ui.fixtures.withAudioRepaged
import com.yonatankarp.reroll.ui.fixtures.withAnOversizedPacket
import com.yonatankarp.reroll.ui.fixtures.withFalsePages
import com.yonatankarp.reroll.ui.fixtures.withFalsePagesBeforeTheAudio
import com.yonatankarp.reroll.ui.fixtures.withLastGranule
import com.yonatankarp.reroll.ui.fixtures.withNoise
import org.junit.jupiter.api.Timeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

// Damaged and cut-short sounds: each is read as far as it can be, or refused, never thrown or left reading.
@Timeout(5)
class OggDamageTest {
    @Test
    fun `a page with one byte changed is passed over with its packets and the pages after it are read`() {
        // Given
        val tone = aLongTone()
        val fifth = pageStarts(tone)[4]
        val expected = Pair(141, listOf(OggFlaw.Damaged))

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(flipped(tone, fifth + 60)))
        val actual = read.packets.size to read.skipped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound cut off inside a page keeps the pages before it and ends where the last of them says`() {
        // Given
        val tone = aLongTone()
        val eleventh = pageStarts(tone)[10]
        val expected = Triple(80, 9600L * 8 - 312, listOf(OggFlaw.Truncated))

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(tone.copyOfRange(0, eleventh + 40)))
        val actual = Triple(read.packets.size, read.frames, read.skipped)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound cut off inside a page's header keeps the pages before it`() {
        // Given
        val tone = aLongTone()
        val last = pageStarts(tone).last()
        val expected = 150 to listOf(OggFlaw.Truncated)

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(tone.copyOfRange(0, last + 10)))
        val actual = read.packets.size to read.skipped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page whose lacing runs past the end of the bytes is cut off`() {
        // Given
        val tone = aShortTone()
        val last = pageStarts(tone).last()
        val overrun = tone.copyOf().also { it[last + 27] = 0xFF.toByte() }
        val expected = Pair(0, listOf(OggFlaw.Truncated))

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(overrun))
        val actual = read.packets.size to read.skipped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `noise between two pages is passed over and every packet is read`() {
        // Given
        val tone = aShortTone()
        val third = pageStarts(tone)[2]
        val expected = Triple(6, SHORT_TONE_FRAMES, listOf(OggFlaw.Damaged))

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(withNoise(tone, third, 40)))
        val actual = Triple(read.packets.size, read.frames, read.skipped)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the packets running on into and out of a damaged page are dropped and the next whole ones kept`() {
        // Given
        val chord = withAudioRepaged(aRichChord(), segments = 2)
        val fourth = pageStarts(chord)[3]
        val expected = Pair(4, listOf(OggFlaw.Damaged))

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(flipped(chord, fourth + 40)))
        val actual = read.packets.size to read.skipped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second stream chained after the first is not read`() {
        // Given
        val expected = Triple(6, SHORT_TONE_FRAMES, listOf(OggFlaw.OtherStream))

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(aShortTone() + aLongTone()))
        val actual = Triple(read.packets.size, read.frames, read.skipped)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bytes with a broken first page are refused as no ogg stream`() {
        // Given
        val expected = OggOpus.Refused(OggFlaw.NotOgg)

        // When
        val actual = readOggOpus(flipped(aShortTone(), 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no bytes at all are refused as no ogg stream`() {
        // Given
        val expected = OggOpus.Refused(OggFlaw.NotOgg)

        // When
        val actual = readOggOpus(ByteArray(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bytes that only ever begin a page are refused without being read for ever`() {
        // Given
        val expected = OggOpus.Refused(OggFlaw.NotOgg)

        // When
        val actual = readOggOpus("OggS".repeat(1_000).encodeToByteArray())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stream whose tags page is damaged is refused as not opus`() {
        // Given
        val tone = aShortTone()
        val second = pageStarts(tone)[1]
        val expected = OggOpus.Refused(OggFlaw.NotOpus)

        // When
        val actual = readOggOpus(flipped(tone, second + 30))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a packet longer than any opus packet is passed over as damage and the packets after it are read`() {
        // Given
        val tone = withAnOversizedPacket(aShortTone())
        val expected = 6 to listOf(OggFlaw.Damaged)

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(tone))
        val actual = read.packets.size to read.skipped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long run of false page starts is given up on before each is checked`() {
        // Given
        val falseStarts = 1_000
        val bytes = withFalsePages(falseStarts)
        val expected = true

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(bytes))
        val actual = read.skipped.size < falseStarts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound read past a run of false page starts claiming more than its own length is read whole after them`() {
        // Given
        // Each false start claims a page of 65,307 bytes, so 25 claim over twenty times the whole sound they sit in.
        val falseStarts = 25
        val expected = Triple(6, SHORT_TONE_FRAMES, List(falseStarts) { OggFlaw.Damaged })

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(withFalsePagesBeforeTheAudio(falseStarts)))
        val actual = Triple(read.packets.size, read.frames, read.skipped)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a granule position as far before the start as can be is heard as nothing`() {
        // Given
        val tone = withLastGranule(aShortTone(), Long.MIN_VALUE)
        val expected = 0L

        // When
        val actual = assertIs<OggOpus.Read>(readOggOpus(tone)).frames

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a granule position inside the pre skip is heard as nothing`() {
        // Given
        val tone = withLastGranule(aShortTone(), granule = 100)
        val expected = 0L

        // When
        val actual = assertIs<OggOpus.Read>(readOggOpus(tone)).frames

        // Then
        assertEquals(expected, actual)
    }
}
