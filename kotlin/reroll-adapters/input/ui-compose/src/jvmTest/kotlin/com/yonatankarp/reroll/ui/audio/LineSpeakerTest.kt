package com.yonatankarp.reroll.ui.audio

import org.junit.jupiter.api.Timeout
import kotlin.test.Test
import kotlin.test.assertEquals

// The desktop's speakers when the line under them fails without throwing, as when its device is unplugged. Each feed
// here ends by closing the speakers from a fake; one that never stops is failed from beside it, since it would not
// hear an interruption.
@Timeout(value = 5, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class LineSpeakerTest {
    @Test
    fun `a line that takes less than a whole block is fed no more and let go`() {
        // Given
        val line = ShortLine()
        var mixed = 0
        lateinit var speaker: LineSpeaker
        speaker = LineSpeaker(line, reopen = { null }, rest = { speaker.close() })
        val expected = listOf(1, 1, 1)

        // When
        speaker.feed { frames ->
            mixed += 1
            FloatArray(frames * 2)
        }
        val actual = listOf(mixed, line.given, line.released)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line that fails is let go and a new one is fed in its place`() {
        // Given
        val unplugged = ShortLine()
        lateinit var speaker: LineSpeaker
        val pluggedIn = WholeLine(blocks = 3) { speaker.close() }
        speaker = LineSpeaker(unplugged, reopen = { pluggedIn }, rest = {})
        val expected = listOf(1, 3, 1)

        // When
        speaker.feed { frames -> FloatArray(frames * 2) }
        val actual = listOf(unplugged.released, pluggedIn.given, pluggedIn.released)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while no line answers one is asked for again after each rest`() {
        // Given
        val unplugged = ShortLine()
        lateinit var speaker: LineSpeaker
        val pluggedIn = WholeLine(blocks = 1) { speaker.close() }
        val answers = mutableListOf(null, null, pluggedIn)
        var rests = 0
        speaker = LineSpeaker(unplugged, reopen = { answers.removeFirst() }, rest = { rests += 1 })
        val expected = listOf(3, 1)

        // When
        speaker.feed { frames -> FloatArray(frames * 2) }
        val actual = listOf(rests, pluggedIn.given)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `speakers closed while they rest open no other line`() {
        // Given
        val unplugged = ShortLine()
        var opened = 0
        lateinit var speaker: LineSpeaker
        speaker = LineSpeaker(
            unplugged,
            reopen = {
                opened += 1
                null
            },
            rest = { speaker.close() },
        )
        val expected = 0

        // When
        speaker.feed { frames -> FloatArray(frames * 2) }
        val actual = opened

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line opened as the speakers close is let go unfed`() {
        // Given
        val unplugged = ShortLine()
        val pluggedIn = WholeLine(blocks = 1) {}
        lateinit var speaker: LineSpeaker
        speaker = LineSpeaker(
            unplugged,
            reopen = {
                speaker.close()
                pluggedIn
            },
            rest = {},
        )
        val expected = listOf(1, 0)

        // When
        speaker.feed { frames -> FloatArray(frames * 2) }
        val actual = listOf(pluggedIn.released, pluggedIn.given)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a system that throws while asked for a line is asked again after the next rest`() {
        // Given
        val unplugged = ShortLine()
        lateinit var speaker: LineSpeaker
        val pluggedIn = WholeLine(blocks = 1) { speaker.close() }
        var asked = 0
        speaker = LineSpeaker(
            unplugged,
            reopen = {
                asked += 1
                if (asked == 1) throw IllegalStateException("The device is changing")
                pluggedIn
            },
            rest = {},
        )
        val expected = listOf(2, 1)

        // When
        speaker.feed { frames -> FloatArray(frames * 2) }
        val actual = listOf(asked, pluggedIn.given)

        // Then
        assertEquals(expected, actual)
    }
}
