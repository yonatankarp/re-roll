package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.ui.ReRoll
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.SMALLER
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.focusedLabel
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.pressByKeyboard
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.stepByKeyboard
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class FocusTest {
    @Test
    fun `the keyboard's first step lands on the step down even at the book's own size`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = listOf(SMALLER)

        // When
        stepByKeyboard()
        val actual = focusedLabel()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the step up keeps the keyboard's focus when it reaches the largest size`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        settled()
        stepByKeyboard()
        stepByKeyboard()
        val expected = listOf(LARGER)

        // When
        repeat(LARGEST_STEP) { pressByKeyboard() }
        val actual = focusedLabel()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a button with the keyboard's focus wears a ring it does not wear at rest`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val atRest = onNodeWithText(SMALLER).captureToImage().toPixelMap().buffer
        val expected = false

        // When
        stepByKeyboard()
        val focused = onNodeWithText(SMALLER).captureToImage().toPixelMap().buffer
        val actual = focused.contentEquals(atRest)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4
    }
}
