package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.ui.fixtures.LONG_TONE_FRAMES
import com.yonatankarp.reroll.ui.fixtures.SHORT_TONE_FRAMES
import com.yonatankarp.reroll.ui.fixtures.STEREO_CHORD_FRAMES
import com.yonatankarp.reroll.ui.fixtures.aLongTone
import com.yonatankarp.reroll.ui.fixtures.aRichChord
import com.yonatankarp.reroll.ui.fixtures.aShortTone
import com.yonatankarp.reroll.ui.fixtures.aStereoChord
import com.yonatankarp.reroll.ui.fixtures.withAudioRepaged
import com.yonatankarp.reroll.ui.fixtures.withTagsOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

// Reading whole Ogg Opus sounds as ffmpeg wrote them: their packets, and how many frames of them are heard.
class OggDemuxerTest {
    @Test
    fun `a short tone's six packets of audio follow its head and tags`() {
        // Given
        val expected = 6

        // When
        val actual = assertIs<OggOpus.Read>(readOggOpus(aShortTone())).packets.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short tone is heard for as many frames as ffmpeg hears its pre skip passed over and its end cut`() {
        // Given
        val expected = SHORT_TONE_FRAMES

        // When
        val actual = assertIs<OggOpus.Read>(readOggOpus(aShortTone())).frames

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stereo chord is read as two channels for as many frames as ffmpeg hears`() {
        // Given
        val expected = 2 to STEREO_CHORD_FRAMES

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(aStereoChord()))
        val actual = read.head.channels to read.frames

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long tone over sixteen pages of audio is read whole, its 151 packets with nothing passed over`() {
        // Given
        val expected = Triple(151, LONG_TONE_FRAMES, emptyList<OggFlaw>())

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(aLongTone()))
        val actual = Triple(read.packets.size, read.frames, read.skipped)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every page ffmpeg wrote checks out against its checksum`() {
        // Given
        val sounds = listOf(aShortTone(), aStereoChord(), aLongTone())
        val expected = List(sounds.size) { emptyList<OggFlaw>() }

        // When
        val actual = sounds.map { assertIs<OggOpus.Read>(readOggOpus(it)).skipped }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `packets that run on from one page to the next are read whole`() {
        // Given
        val expected = assertIs<OggOpus.Read>(readOggOpus(aRichChord())).packets.map { it.toList() }

        // When
        val actual = assertIs<OggOpus.Read>(readOggOpus(withAudioRepaged(aRichChord(), segments = 2))).packets.map { it.toList() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tags longer than any audio packet, as a cover picture makes them, are read past to the sound`() {
        // Given
        val tone = withTagsOf(aShortTone(), size = 100_000)
        val expected = Triple(6, SHORT_TONE_FRAMES, emptyList<OggFlaw>())

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(tone))
        val actual = Triple(read.packets.size, read.frames, read.skipped)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound of more than a mebibyte is read whole`() {
        // Given
        val tone = withTagsOf(aShortTone(), size = 1_200_000)
        val expected = Triple(6, SHORT_TONE_FRAMES, emptyList<OggFlaw>())

        // When
        val read = assertIs<OggOpus.Read>(readOggOpus(tone))
        val actual = Triple(read.packets.size, read.frames, read.skipped)

        // Then
        assertEquals(expected, actual)
    }
}
