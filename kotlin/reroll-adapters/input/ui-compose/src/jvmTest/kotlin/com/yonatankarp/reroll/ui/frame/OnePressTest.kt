package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.LOAD_THIS_GAME
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.WatchedStarts
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// Begin and Load this game pressed twice before a frame is drawn, as a double click or a key held down might: the
// run is begun or loaded once, since the screen leaves the tree as soon as it is left.
@OptIn(ExperimentalTestApi::class)
class OnePressTest {
    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    /** Presses [button] twice with no frame drawn between, then lets the screens settle. */
    private fun ComposeUiTest.pressTwice(button: () -> SemanticsNodeInteraction) {
        mainClock.autoAdvance = false
        button().performClick()
        button().performClick()
        mainClock.autoAdvance = true
        waitForIdle()
    }

    @Test
    fun `begin pressed twice begins the run once`() = inADesktopWindow {
        // Given
        val starts = WatchedStarts()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = starts) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        val expected = 1

        // When
        pressTwice { onAllNodes(hasText(BEGIN) and hasClickAction()).onFirst() }
        val actual = starts.asked.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `load this game pressed twice loads the save once`() = inADesktopWindow {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = chest) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_THIS_GAME) }
        val expected = 1

        // When
        pressTwice { onAllNodes(hasText(LOAD_THIS_GAME) and hasClickAction()).onFirst() }
        val actual = chest.loaded.size

        // Then
        assertEquals(expected, actual)
    }

}
