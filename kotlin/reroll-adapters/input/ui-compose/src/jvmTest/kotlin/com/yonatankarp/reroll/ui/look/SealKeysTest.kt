package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import kotlin.test.Test
import kotlin.test.assertEquals

// The keys a seal strikes at the end of the number row: 0, − and = for the tenth to the twelfth, and none past them.
@OptIn(ExperimentalTestApi::class)
class SealKeysTest {
    @Test
    fun `the tenth to the thirteenth are struck as 0, minus, equals and nothing`() {
        // Given
        val expected = listOf(Key.Typed("0"), Key.Drawn(Glyph.Minus, "−"), Key.Drawn(Glyph.Equals, "="), null)

        // When
        val actual = (10..13).map(::keyOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a seal numbered thirteen draws no key`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Seal(13) } }
        val expected = 0

        // When
        val actual = onAllNodesWithText("13").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }
}
