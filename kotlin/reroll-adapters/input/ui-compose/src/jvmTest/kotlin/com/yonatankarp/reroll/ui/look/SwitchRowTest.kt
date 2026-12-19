package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import kotlin.test.Test
import kotlin.test.assertEquals

// A switch tells whether it is on by a check on its knob, not by colour alone.
@OptIn(ExperimentalTestApi::class)
class SwitchRowTest {
    @Test
    fun `a switch that is on wears a check on its knob`() = inADesktopWindow {
        // Given
        setContent { BookTheme { SwitchRow(MUSIC, on = true, Glyph.Music, onChange = {}) } }
        val expected = 1

        // When
        val actual = onAllNodesWithTag(KNOB_CHECK, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a switch that is off has no check on its knob`() = inADesktopWindow {
        // Given
        setContent { BookTheme { SwitchRow(MUSIC, on = false, Glyph.Music, onChange = {}) } }
        val expected = 0

        // When
        val actual = onAllNodesWithTag(KNOB_CHECK, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val MUSIC = "Music"
    }
}
