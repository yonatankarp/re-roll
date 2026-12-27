package com.yonatankarp.reroll.ui.audio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.ui.fixtures.Recordings
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AccompaniedTest {
    @Test
    fun `the speakers are let go once the game is no longer shown`() = inADesktopWindow {
        // Given
        val speaker = ClosingSpeaker()
        var shown by mutableStateOf(true)
        setContent { if (shown) accompanied({ speaker }, Recordings(), SoundSettings(), Dispatchers.Default) }
        settled()
        val expected = 1

        // When
        shown = false
        settled()
        val actual = speaker.closed

        // Then
        assertEquals(expected, actual)
    }
}
