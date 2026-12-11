package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.ABOUT
import com.yonatankarp.reroll.ui.fixtures.BACK
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.MENU
import com.yonatankarp.reroll.ui.fixtures.OMENS
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.RESTART
import com.yonatankarp.reroll.ui.fixtures.SAVE
import com.yonatankarp.reroll.ui.fixtures.SMALLER
import com.yonatankarp.reroll.ui.fixtures.SOUND
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TURNING_HOME
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.focusedLabel
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.pressByKeyboard
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.stepBackByKeyboard
import com.yonatankarp.reroll.ui.fixtures.stepByKeyboard
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.table.ENDS_HERE
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class FocusTest {
    @Test
    fun `the keyboard's first step lands on the step down even at the book's own size`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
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
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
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
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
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

    @Test
    fun `on the setup the keyboard steps through the bar then each option then back and begin`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(PACE, OMENS)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        val expected = listOf(SMALLER, LARGER, SOUND, ABOUT, "Slow, 1", "Steady, 2", "Swift, 3", "None, 4", "Some, 5", BACK, BEGIN)

        // When
        val actual = expected.map {
            stepByKeyboard()
            focusedLabel().joinToString()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the game screen the keyboard steps from the page to the party journal menu save and restart then each choice`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        val expected = listOf(PARTY, JOURNAL, MENU, SAVE, RESTART, "1, Take the hill path", "2, $TURNING_HOME, $ENDS_HERE")

        // When
        val actual = expected.map {
            stepByKeyboard()
            focusedLabel().joinToString()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the shelf the keyboard's step back from the bar's first button lands on the last card, never on the frame`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        stepByKeyboard()
        val expected = listOf(titleOf(THE_OLD_ROAD))

        // When
        stepBackByKeyboard()
        val actual = focusedLabel().filter { it == titleOf(THE_OLD_ROAD) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the game screen the keyboard's step back from the party lands on the bar, never on the page`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        stepByKeyboard()
        val expected = listOf(ABOUT)

        // When
        stepBackByKeyboard()
        val actual = focusedLabel()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card with the keyboard's focus wears a ring it does not wear at rest`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val card = onNode(hasClickAction() and hasText(titleOf(THE_OLD_ROAD)))
        val atRest = card.captureToImage().toPixelMap().buffer
        val expected = false

        // When
        repeat(STEPS_TO_THE_FIRST_CARD) { stepByKeyboard() }
        val focused = card.captureToImage().toPixelMap().buffer
        val actual = focused.contentEquals(atRest)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The steps from nothing focused to the shelf's first card: the bar's four buttons, then the card. */
        const val STEPS_TO_THE_FIRST_CARD = 5

        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4
    }
}
