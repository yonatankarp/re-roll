package com.yonatankarp.reroll.ui.audio

import org.junit.jupiter.api.Timeout
import kotlin.test.Test
import kotlin.test.assertEquals

// The desktop's speakers when the line under them fails without throwing. A feed that never stops is failed from
// beside it, since it would not hear an interruption.
@Timeout(value = 5, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class LineSpeakerTest {
    @Test
    fun `a line that takes less than a whole block is fed no more and let go`() {
        // Given
        val line = ShortLine()
        var mixed = 0
        val speaker = LineSpeaker(line::write, line::release)
        val expected = listOf(1, 1, 1)

        // When
        speaker.feed { frames -> mixed += 1; FloatArray(frames * 2) }
        val actual = listOf(mixed, line.given, line.released)

        // Then
        assertEquals(expected, actual)
    }
}
