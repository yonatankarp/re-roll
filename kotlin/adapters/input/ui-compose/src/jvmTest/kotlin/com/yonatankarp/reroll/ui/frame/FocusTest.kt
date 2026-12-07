package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.ui.ReRoll
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class FocusTest {
    @Test
    fun `the keyboard's first step lands on the first button of the bar that can be pressed`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = listOf(LARGER)

        // When
        stepByKeyboard()
        val actual = onNode(isFocused()).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a button with the keyboard's focus wears a ring it does not wear at rest`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val atRest = onNodeWithText(LARGER).captureToImage().toPixelMap().buffer
        val expected = false

        // When
        stepByKeyboard()
        val focused = onNodeWithText(LARGER).captureToImage().toPixelMap().buffer
        val actual = focused.contentEquals(atRest)

        // Then
        assertEquals(expected, actual)
    }

    /** Presses Tab once, the keyboard's step to the next control. */
    private fun ComposeUiTest.stepByKeyboard() {
        onRoot().performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
    }
}
