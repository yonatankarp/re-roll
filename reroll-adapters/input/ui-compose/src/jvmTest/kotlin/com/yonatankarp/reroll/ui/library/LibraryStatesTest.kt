package com.yonatankarp.reroll.ui.library

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import com.yonatankarp.reroll.application.port.input.library.LibraryBook
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.ui.fixtures.PRONE
import com.yonatankarp.reroll.ui.fixtures.SRD
import com.yonatankarp.reroll.ui.fixtures.SRD_TITLE
import com.yonatankarp.reroll.ui.fixtures.aHomebrewBook
import com.yonatankarp.reroll.ui.fixtures.aTornBook
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theSrd
import com.yonatankarp.reroll.ui.frame.ESC
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.TRY_AGAIN
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import kotlin.test.Test
import kotlin.test.assertEquals

// The library's screen in each of its states, drawn as the holder gives them.
@OptIn(ExperimentalTestApi::class)
class LibraryStatesTest {
    private fun ComposeUiTest.theLibraryShowing(
        screen: LibraryScreen,
        width: WidthClass,
        onRetry: () -> Unit = {},
        names: KeyNames? = null,
    ) = setContent {
        CompositionLocalProvider(LocalKeyNames provides names) {
            BookTheme { Library(screen, width, {}, {}, {}, {}, { RulingText.Unreadable }, {}, onRetry) }
        }
    }

    private fun ComposeUiTest.shows(text: String, substring: Boolean = false) = onAllNodesWithText(text, substring).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `a library that cannot be listed is tried again on a desktop`() = inADesktopWindow {
        // Given
        var tries = 0
        theLibraryShowing(LibraryScreen.Failed(Notice(CANT_LIST, listOf("The shelf gave way"))), WidthClass.Desktop, { tries++ })
        val expected = 1

        // When
        onNodeWithText(TRY_AGAIN).performClick()
        val actual = tries

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a library that cannot be listed is tried again at the foot of a phone`() = onAPhone {
        // Given
        var tries = 0
        theLibraryShowing(LibraryScreen.Failed(Notice(CANT_LIST, listOf("The shelf gave way"))), WidthClass.Phone, { tries++ })
        val expected = 1

        // When
        onNodeWithText(TRY_AGAIN).performClick()
        val actual = tries

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the books that cannot be opened are named`() = inADesktopWindow {
        theLibraryShowing(LibraryScreen.Listed(listOf(theSrd()), listOf(aTornBook())), WidthClass.Desktop)
        onNodeWithText("torn-tome couldn't be opened.", substring = true).assertExists()
    }

    @Test
    fun `a library with no book says so`() = inADesktopWindow {
        theLibraryShowing(LibraryScreen.Listed(emptyList()), WidthClass.Desktop)
        onNodeWithText(NO_BOOKS).assertExists()
    }

    @Test
    fun `a shipped book is told as rules under its licence and the player's as their own`() = inADesktopWindow {
        theLibraryShowing(LibraryScreen.Listed(listOf(theSrd(), aHomebrewBook())), WidthClass.Desktop)
        onNodeWithText("$RULES, CC BY 4.0").assertExists()
        onNodeWithText(YOURS).assertExists()
    }

    @Test
    fun `past the most listed at once the headings say how to find the rest`() = inADesktopWindow {
        // Given
        val many = LibraryBook(SRD, SRD_TITLE, null, (1..SHOWN + 1).map { LibraryBook.Section(listOf("Heading $it"), "$it.md") })
        val note = "The first $SHOWN of ${SHOWN + 1} headings. Search to find the rest."
        val pastTheLast = "Heading ${SHOWN + 1}"
        val expected = true to false
        theLibraryShowing(LibraryScreen.Listed(listOf(many)), WidthClass.Desktop)

        // When
        // One jump to the row past the last heading listed, not a walk down every row to it.
        onNode(hasScrollAction()).performScrollToIndex(SHOWN)
        val actual = shows(note) to shows(pastTheLast)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the most listed at once the headings say nothing of the rest`() = inADesktopWindow {
        // Given
        val all = LibraryBook(SRD, SRD_TITLE, null, (1..SHOWN).map { LibraryBook.Section(listOf("Heading $it"), "$it.md") })
        val last = "Heading $SHOWN"
        val note = "Search to find the rest"
        val expected = true to false
        theLibraryShowing(LibraryScreen.Listed(listOf(all)), WidthClass.Desktop)

        // When
        onNode(hasScrollAction()).performScrollToIndex(SHOWN - 1)
        val actual = shows(last) to shows(note, substring = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section that cannot be read says so`() = inADesktopWindow {
        val reading = LibraryScreen.Reading(SRD, SRD_TITLE, PRONE, text = SectionText.Unreadable)
        theLibraryShowing(LibraryScreen.Listed(listOf(theSrd()), reading = reading), WidthClass.Desktop)
        onNodeWithText(UNREADABLE_SECTION).assertExists()
    }

    @Test
    fun `back names its key where the platform names keys`() = inADesktopWindow {
        theLibraryShowing(LibraryScreen.Listed(listOf(theSrd())), WidthClass.Desktop, names = KeyNames(mac = false))
        onNodeWithText(ESC, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `back names no key where no key is named`() = inADesktopWindow {
        // A platform that names keys first, so the key's going is the platform's doing and not the layout's.
        var names by mutableStateOf<KeyNames?>(KeyNames(mac = false))
        setContent {
            CompositionLocalProvider(LocalKeyNames provides names) {
                BookTheme { Library(LibraryScreen.Listed(listOf(theSrd())), WidthClass.Desktop, {}, {}, {}, {}, { RulingText.Unreadable }, {}) }
            }
        }
        onNodeWithText(ESC, useUnmergedTree = true).assertExists()
        names = null
        waitForIdle()
        onNodeWithText(ESC, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithContentDescription(BACK_SAID).assertExists()
    }
}
