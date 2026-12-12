package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import com.yonatankarp.reroll.ui.fixtures.BACK
import com.yonatankarp.reroll.ui.fixtures.BACK_TO_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CLOSE
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.MENU
import com.yonatankarp.reroll.ui.fixtures.OMENS
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.REST
import com.yonatankarp.reroll.ui.fixtures.RESTART
import com.yonatankarp.reroll.ui.fixtures.SAVE_THE_GAME
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TURNING_HOME
import com.yonatankarp.reroll.ui.fixtures.UNDO
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.focusedLabel
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.openTheMenu
import com.yonatankarp.reroll.ui.fixtures.pressByKeyboard
import com.yonatankarp.reroll.ui.fixtures.pressOnTheBar
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.stepBackByKeyboard
import com.yonatankarp.reroll.ui.fixtures.stepByKeyboard
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.table.ENDS_HERE
import com.yonatankarp.reroll.ui.table.NOT_NOW
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class FocusTest {
    private fun ComposeUiTest.ontoTheOldRoad() {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `once the camp is put away with not now, the keyboard's first step lands on the first choice again`() = inADesktopWindow {
        // Given
        ontoTheOldRoad()
        pressOnTheBar(REST)
        onNodeWithText(NOT_NOW).performClick()
        settled()
        val expected = listOf(TAKE_THE_HILL)

        // When
        stepByKeyboard()
        val actual = listOf(focusedLabel().joinToString())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the journal's sheet, drawn apart from the frame, takes the bar's keys, ctrl with j putting it away`() = onAPhone {
        // Given
        ontoTheOldRoad()
        pressOnTheBar(JOURNAL)
        settled()
        val expected = 0

        // When
        onNodeWithContentDescription(CLOSE).performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.J) } }
        settled()
        val actual = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, JOURNAL)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc puts the camp away, and a number key then takes the page's choice`() = inADesktopWindow {
        // Given
        ontoTheOldRoad()
        pressOnTheBar(REST)
        settled()
        val expected = listOf(false, true)

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.Escape) }
        settled()
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        settled()
        val actual = listOf(NOT_NOW, THE_AMBUSH_READS).map { onAllNodesWithText(it, substring = true).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the shelf the keyboard's first step lands on the bar's menu`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = listOf(MENU)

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
        openTheMenu()
        onNodeWithText(LARGER).requestFocus()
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
        val atRest = onNodeWithContentDescription(MENU).captureToImage().toPixelMap().buffer
        val expected = false

        // When
        stepByKeyboard()
        val focused = onNodeWithContentDescription(MENU).captureToImage().toPixelMap().buffer
        val actual = focused.contentEquals(atRest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the setup the keyboard steps through the bar's menu then each option then back and begin`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(PACE, OMENS)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        val expected = listOf(MENU, "Slow, 1", "Steady, 2", "Swift, 3", "None, 4", "Some, 5", BACK, BEGIN)

        // When
        val actual = expected.map {
            stepByKeyboard()
            focusedLabel().joinToString()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the game screen the keyboard steps from the page to each choice, then the bar's vitals, rest, party, journal, save and menu`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        val expected = listOf(TAKE_THE_HILL, "2, $TURNING_HOME, $ENDS_HERE", ASHS_VITALS, REST, PARTY, JOURNAL, SAVE_THE_GAME, MENU)

        // When
        val actual = expected.map {
            stepByKeyboard()
            focusedLabel().joinToString()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the menu open during a run the keyboard steps through the choices, then the menu's close, load a game, undo, restart and back to the menu`() = inADesktopWindow {
        // Given
        ontoTheOldRoad()
        openTheMenu()
        val expected = listOf(TAKE_THE_HILL, "2, $TURNING_HOME, $ENDS_HERE", CLOSE, LOAD_A_GAME, UNDO, RESTART, BACK_TO_THE_MENU)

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
    fun `on the game screen the keyboard's step back from the first choice lands on the bar's menu, never on the page`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        stepByKeyboard()
        val expected = listOf(MENU)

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
        /** Ash's vitals on the bar as read out: her name, then each figure her sheet keeps in view by its label. */
        const val ASHS_VITALS = "Ash, Hit points 9 of 12, Armour class 16"

        /** The steps from nothing focused to the shelf's first card: the bar's Menu, then the card. */
        const val STEPS_TO_THE_FIRST_CARD = 2

        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4

        /** The road's first choice as read out: its number key, then its words. */
        const val TAKE_THE_HILL = "1, Take the hill path"
    }
}
