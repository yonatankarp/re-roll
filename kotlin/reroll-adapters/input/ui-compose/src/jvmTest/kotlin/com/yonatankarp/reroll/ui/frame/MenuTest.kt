package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.yonatankarp.reroll.ui.fixtures.turnToAbout
import com.yonatankarp.reroll.ui.fixtures.ABOUT
import com.yonatankarp.reroll.ui.fixtures.BACK_TO_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.MENU
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.RESTART
import com.yonatankarp.reroll.ui.fixtures.SMALLER
import com.yonatankarp.reroll.ui.fixtures.SOLBERA
import com.yonatankarp.reroll.ui.fixtures.StretchedWindow
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.UNDO
import com.yonatankarp.reroll.ui.fixtures.VOLUME
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.openTheMenu
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// The bar's Menu, the owner's choice for every width: the text size, the sound and About behind one button, and during
// a run taking back the last choice, starting again and leaving.
@OptIn(ExperimentalTestApi::class)
class MenuTest {
    @Test
    fun `off a run the menu holds the text size, the sound and about and nothing of a run`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = listOf(1, 1, 1, 1, 0, 0)

        // When
        openTheMenu()
        val actual = listOf(
            onAllNodesWithText(SMALLER).fetchSemanticsNodes().size,
            onAllNodesWithText(LARGER).fetchSemanticsNodes().size,
            onAllNodesWithContentDescription(VOLUME).fetchSemanticsNodes().size,
            onAllNodesWithText(ABOUT).fetchSemanticsNodes().size,
            onAllNodesWithText(UNDO).fetchSemanticsNodes().size,
            onAllNodesWithText(RESTART).fetchSemanticsNodes().size,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `during a run the menu holds undo, restart and the way back to the menu`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = listOf(1, 1, 1)

        // When
        openTheMenu()
        val actual = listOf(UNDO, RESTART, BACK_TO_THE_MENU).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the run's start undo is said to be unavailable`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = true

        // When
        openTheMenu()
        val actual = SemanticsProperties.Disabled in onNodeWithText(UNDO).fetchSemanticsNode().config

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu open is read as open on its button`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = OPEN

        // When
        openTheMenu()
        val actual = onNodeWithContentDescription(MENU).fetchSemanticsNode().config[SemanticsProperties.StateDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu pressed again is put away`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        openTheMenu()
        val expected = 0

        // When
        openTheMenu()
        val actual = menusOpen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu open on the shelf is put away as the next screen is shown`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        openTheMenu()
        val expected = 0

        // When
        // The folio covers the shelf's right page, so the card is pressed as a screen reader presses it.
        onNodeWithText(titleOf(THE_OLD_ROAD)).performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        val actual = menusOpen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu open on a phone stays open as the window is widened`() = inADesktopWindow {
        // Given
        val window = StretchedWindow(PHONE_WIDE, HIGH)
        setContent { CompositionLocalProvider(LocalWindowInfo provides window) { TheGame(aShelfOf(THE_OLD_ROAD)) } }
        settled()
        openTheMenu()
        val expected = 1

        // When
        window.width = DESKTOP_WIDE
        settled()
        val actual = menusOpen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the menu shows the volume with no further press`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = true

        // When
        openTheMenu()
        val actual = onNodeWithContentDescription(VOLUME).isDisplayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in the menu about is a ribbon of its own beside the sound`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = listOf(0, 1, 1, 0)

        // When
        openTheMenu()
        val beforeAbout = listOf(onAllNodesWithText(SOLBERA, substring = true), onAllNodesWithContentDescription(VOLUME)).map { it.fetchSemanticsNodes().size }
        turnToAbout()
        val afterAbout = listOf(onAllNodesWithText(SOLBERA, substring = true), onAllNodesWithContentDescription(VOLUME)).map { it.fetchSemanticsNodes().size }
        val actual = beforeAbout + afterAbout

        // Then
        assertEquals(expected, actual)
    }

    /** How many panes titled Menu are open. */
    private fun ComposeUiTest.menusOpen(): Int =
        onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, MENU)).fetchSemanticsNodes().size

    /** Begins a run on the old road from the shelf. */
    private fun ComposeUiTest.ontoTheRoad() {
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }
}

/** A phone's width and a desktop window's, in pixels at the tests' one pixel to a dp, and a height either fits. */
private const val PHONE_WIDE = 400
private const val DESKTOP_WIDE = 1280
private const val HIGH = 800
