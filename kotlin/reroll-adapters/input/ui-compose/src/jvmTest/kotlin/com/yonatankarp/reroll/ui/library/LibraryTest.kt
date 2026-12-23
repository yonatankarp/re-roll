package com.yonatankarp.reroll.ui.library

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.yonatankarp.reroll.ui.fixtures.GRAPPLED
import com.yonatankarp.reroll.ui.fixtures.HOMEBREW_TITLE
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.ON_PRONE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.PRONE
import com.yonatankarp.reroll.ui.fixtures.SRD_TITLE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theLibrary
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.shelf.BOOK_LIBRARY
import kotlin.test.Test
import kotlin.test.assertEquals

// The book library as the game opens it from the shelf, over the SRD and a book of the player's own.
@OptIn(ExperimentalTestApi::class)
class LibraryTest {
    private val opened = "$BOOK_LIBRARY: read the rules and your books"

    private fun ComposeUiTest.theLibraryOpened() {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE), library = theLibrary()) }
        waitForIdle()
        onNodeWithContentDescription(opened).performClick()
        waitForIdle()
    }

    @Test
    fun `the shelf opens the library with its first book's headings`() = inADesktopWindow {
        theLibraryOpened()
        onNodeWithText(TITLE).assertExists()
        onNodeWithText(PRONE.heading).assertExists()
        onNodeWithText(CHOOSE).assertExists()
    }

    @Test
    fun `back leaves the library for the shelf`() = inADesktopWindow {
        theLibraryOpened()
        onNodeWithContentDescription(BACK_SAID).performClick()
        waitForIdle()
        onNodeWithText(titleOf(THE_OLD_ROAD)).assertExists()
    }

    @Test
    fun `a heading chosen is read on the right page with the rulings on it`() = inADesktopWindow {
        theLibraryOpened()
        onNodeWithText(PRONE.heading).performClick()
        waitForIdle()
        onNodeWithText("Restricted Movement.", substring = true).assertExists()
        onNodeWithText("$SRD_TITLE · ${PRONE.path.first()}").assertExists()
        onNodeWithContentDescription("$RULINGS (1)").performClick()
        onNodeWithContentDescription(ON_PRONE.heading).performClick()
        waitForIdle()
        onNodeWithText("This made-up ruling says a crawl costs double.").assertExists()
    }

    @Test
    fun `a search keeps only the headings holding it`() = inADesktopWindow {
        theLibraryOpened()
        onNodeWithContentDescription("$SEARCH $SRD_TITLE").performTextInput("grap")
        waitForIdle()
        onNodeWithText(GRAPPLED.heading).assertExists()
        onNodeWithText(PRONE.heading).assertDoesNotExist()
        onNodeWithText("1 heading").assertExists()
    }

    @Test
    fun `a search nothing holds says so`() = inADesktopWindow {
        theLibraryOpened()
        onNodeWithContentDescription("$SEARCH $SRD_TITLE").performTextInput("owlbear")
        waitForIdle()
        onNodeWithText(NONE_FOUND).assertExists()
    }

    @Test
    fun `clearing the search lists every heading again`() = inADesktopWindow {
        theLibraryOpened()
        onNodeWithContentDescription("$SEARCH $SRD_TITLE").performTextInput("grap")
        waitForIdle()
        onNodeWithContentDescription(CLEAR).performClick()
        waitForIdle()
        onNodeWithText(PRONE.heading).assertExists()
    }

    @Test
    fun `another book opened lists its own headings`() = inADesktopWindow {
        theLibraryOpened()
        onNodeWithText(HOMEBREW_TITLE).performClick()
        waitForIdle()
        onNodeWithText("Crawling").assertExists()
        onNodeWithText(PRONE.heading).assertDoesNotExist()
    }

    @Test
    fun `on a phone a heading chosen takes the page and headings goes back`() = onAPhone {
        theLibraryOpened()
        onNodeWithText(PRONE.heading).performClick()
        waitForIdle()
        onNodeWithText(TITLE).assertDoesNotExist()
        onNodeWithText("Restricted Movement.", substring = true).assertExists()
        onNodeWithContentDescription(HEADINGS_SAID).performClick()
        waitForIdle()
        onNodeWithText(PRONE.heading).assertExists()
    }

    @Test
    fun `on a phone back from a section leaves the library`() = onAPhone {
        theLibraryOpened()
        onNodeWithText(PRONE.heading).performClick()
        waitForIdle()
        onNodeWithContentDescription(BACK_SAID).performClick()
        waitForIdle()
        onNodeWithText(titleOf(THE_OLD_ROAD)).assertExists()
    }

    @Test
    fun `on a phone the platform's back from a section goes back to the headings`() = onAPhone {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE), library = theLibrary()) } }
        waitForIdle()
        onNodeWithContentDescription(opened).performClick()
        waitForIdle()
        onNodeWithText(PRONE.heading).performClick()
        waitForIdle()
        val expected = 1

        // When
        with(back) { pressBack() }
        val actual = onAllNodesWithText(TITLE).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc leaves the library for the shelf on a desktop`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE), library = theLibrary()) } }
        waitForIdle()
        onNodeWithContentDescription(opened).performClick()
        waitForIdle()
        val expected = 1

        // When
        with(back) { pressEscInTheWindow() }
        val actual = onAllNodesWithText(titleOf(THE_OLD_ROAD)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }
}
