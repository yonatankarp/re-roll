package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.height
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.CLOSE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.SMALLER
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.largerBy
import com.yonatankarp.reroll.ui.fixtures.openTheMenu
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers

// The text size from the keyboard, as a browser's or a reader's keys set it, in a run on the old road.
@OptIn(ExperimentalTestApi::class)
class TextSizeKeysTest {
    @Test
    fun `ctrl with plus makes the text a step larger`() = inADesktopWindow {
        // Given
        onTheRoad()
        val expected = largerHeight()

        // When
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.Equals) } }
        val actual = choiceHeight()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `command with plus makes the text a step larger as on a mac`() = inADesktopWindow {
        // Given
        onTheRoad()
        val expected = largerHeight()

        // When
        keys { withKeyDown(Key.MetaLeft) { pressKey(Key.Equals) } }
        val actual = choiceHeight()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with minus makes the text a step smaller`() = inADesktopWindow {
        // Given
        onTheRoad()
        val expected = largerHeight()
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.Equals) } }
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.Equals) } }

        // When
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.Minus) } }
        val actual = choiceHeight()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with zero brings the text back to the book's own size`() = inADesktopWindow {
        // Given
        val expected = onTheRoad()
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.Equals) } }
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.Equals) } }

        // When
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.Zero) } }
        val actual = choiceHeight()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `plus alone leaves the text as it is`() = inADesktopWindow {
        // Given
        val expected = onTheRoad()

        // When
        keys { pressKey(Key.Equals) }
        val actual = choiceHeight()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with plus on the shelf just opened makes the text larger with nothing clicked first`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), worker = Dispatchers.Default) }
        settled()
        val ownSize = shelfHeight()
        val expected = true

        // When
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.Equals) } }
        val actual = shelfHeight() > ownSize

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with plus on the shelf already listed makes the text larger, the twelfth seal's key left to it`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(titleOf(THE_OLD_ROAD), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        settled()
        val ownSize = shelfHeight()
        val expected = true

        // When
        keys { withKeyDown(Key.CtrlLeft) { pressKey(Key.Equals) } }
        val actual = shelfHeight() > ownSize

        // Then
        assertEquals(expected, actual)
    }

    /** How tall the shelf's heading stands, in dp, which grows with its text. */
    private fun ComposeUiTest.shelfHeight(): Float =
        onNodeWithText(CHOOSE_AN_ADVENTURE, useUnmergedTree = true).getUnclippedBoundsInRoot().height.value

    /** Begins a run on the old road from the shelf, and gives how tall its first choice stands at the book's own size. */
    private fun ComposeUiTest.onTheRoad(): Float {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        settled()
        return choiceHeight()
    }

    /** How tall the first choice stands a step larger, as the Menu's A+ sets it; A− puts the text back after. */
    private fun ComposeUiTest.largerHeight(): Float {
        largerBy(1)
        settled()
        val height = choiceHeight()
        openTheMenu()
        onNodeWithText(SMALLER).performClick()
        onNodeWithContentDescription(CLOSE).performClick()
        settled()
        return height
    }

    private fun ComposeUiTest.keys(press: KeyInjectionScope.() -> Unit) {
        onAllNodes(isRoot()).onFirst().performKeyInput(press)
        settled()
    }

    /** How tall the first choice's label stands, in dp, which grows with its text. */
    private fun ComposeUiTest.choiceHeight(): Float =
        onNodeWithText(HILL_PATH, useUnmergedTree = true).getUnclippedBoundsInRoot().height.value


    private companion object {
        const val HILL_PATH = "Take the hill path"
    }
}
