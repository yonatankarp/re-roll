package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.ui.fixtures.aShortToneWithHead
import com.yonatankarp.reroll.ui.fixtures.anOpusHead
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// The head an Opus stream opens with, as the Ogg Opus format lays it out.
class OpusHeadTest {
    @Test
    fun `a head gives its channels and its pre skip`() {
        // Given
        val expected = 2 to 3840

        // When
        val head = assertNotNull(OpusHead.parse(anOpusHead(channels = 2, preSkip = 3840)))
        val actual = head.channels to head.preSkip

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gain of minus six decibels halves every sample`() {
        // Given
        val minusSixDecibels = -1541
        val expected = 0.5f
        val tolerance = 0.001f

        // When
        val actual = assertNotNull(OpusHead.parse(anOpusHead(gain = minusSixDecibels))).loudness

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a head's minor version is read as the first`() {
        // Given
        val expected = 1

        // When
        val actual = OpusHead.parse(anOpusHead(version = 15))?.channels

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `heads this game does not play are refused`() {
        // Given
        val heads = listOf(
            "a later major version" to anOpusHead(version = 16),
            "no channel" to anOpusHead(channels = 0),
            "three channels in the first family" to anOpusHead(channels = 3),
            "the surround family" to anOpusHead(channels = 2, family = 1),
            "cut short" to anOpusHead().copyOfRange(0, 18),
            "another codec's head" to "OpusTags".encodeToByteArray() + anOpusHead().copyOfRange(8, 19),
        )
        val expected = heads.map { (name, _) -> name to null }

        // When
        val actual = heads.map { (name, head) -> name to OpusHead.parse(head) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stream whose head has three channels is refused as not opus`() {
        // Given
        val expected = OggOpus.Refused(OggFlaw.NotOpus)

        // When
        val actual = readOggOpus(aShortToneWithHead(anOpusHead(channels = 3)))

        // Then
        assertEquals(expected, actual)
    }
}
