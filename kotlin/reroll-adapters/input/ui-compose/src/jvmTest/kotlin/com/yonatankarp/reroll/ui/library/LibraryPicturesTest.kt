package com.yonatankarp.reroll.ui.library

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.library.LibraryBook
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.ui.fixtures.Cupboard
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.ON_PRONE
import com.yonatankarp.reroll.ui.fixtures.Opener
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PRONE
import com.yonatankarp.reroll.ui.fixtures.SRD
import com.yonatankarp.reroll.ui.fixtures.SRD_SECTIONS
import com.yonatankarp.reroll.ui.fixtures.SRD_TITLE
import com.yonatankarp.reroll.ui.fixtures.Shelving
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aHomebrewBook
import com.yonatankarp.reroll.ui.fixtures.aTornBook
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.coversDrawn
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theLibrary
import com.yonatankarp.reroll.ui.fixtures.theSrd
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.shelf.BOOK_LIBRARY
import com.yonatankarp.reroll.ui.shelf.ContentCases
import kotlin.test.Test

// The book library, and the shelf's way to it: the SRD open at Prone with a homebrew ruling on it, as the mocks draw.
@OptIn(ExperimentalTestApi::class)
class LibraryPicturesTest {
    private val reading = LibraryScreen.Reading(
        SRD, SRD_TITLE, PRONE, listOf(ON_PRONE), SectionText.Readable(SRD_SECTIONS.getValue("$SRD/${PRONE.file}")),
    )
    private val wolf = LibraryScreen.Reading(
        SRD, SRD_TITLE, LibraryBook.Section(listOf("Monsters", "Wolf"), "1761-wolf.md"), emptyList(), SectionText.Readable(WOLF),
    )
    private val searched = LibraryScreen.Listed(listOf(theSrd(), aHomebrewBook()), listOf(aTornBook()), query = "prone")

    @Test
    fun `a section read beside the search on a desktop`() = inADesktopWindow {
        // Given
        theLibraryShowing(searched.copy(reading = reading), WidthClass.Desktop)
        onNodeWithContentDescription("$RULINGS (1)").performClick()
        val expected = "library-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the books and a search of their headings on a phone`() = onAPhone {
        // Given
        theLibraryShowing(searched, WidthClass.Phone)
        val expected = "library-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a section read on a phone`() = onAPhone {
        // Given
        theLibraryShowing(searched.copy(reading = reading), WidthClass.Phone)
        val expected = "library-section-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a stat block's table of abilities read on a phone`() = onAPhone {
        // Given
        theLibraryShowing(searched.copy(reading = wolf), WidthClass.Phone)
        val expected = "library-table-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a library that cannot be listed on a desktop`() = inADesktopWindow {
        // Given
        theLibraryShowing(LibraryScreen.Failed(Notice(CANT_LIST, listOf("The shelf gave way"))), WidthClass.Desktop)
        val expected = "library-failed-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a library that cannot be listed on a phone`() = onAPhone {
        // Given
        theLibraryShowing(LibraryScreen.Failed(Notice(CANT_LIST, listOf("The shelf gave way"))), WidthClass.Phone)
        val expected = "library-failed-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a shelf offering the book library on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(Shelving(THE_OLD_ROAD, MERE_LANE), content = aFolder(), library = theLibrary()) }
        settled(2)
        val expected = "shelf-library-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a shelf offering the book library on a phone`() = onAPhone {
        // Given
        setContent { TheGame(Shelving(THE_OLD_ROAD, MERE_LANE), content = aFolder(), library = theLibrary()) }
        settled(2)
        val expected = "shelf-library-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    // The library showing [screen] at [width], as a desktop names its keys.
    private fun DesktopComposeUiTest.theLibraryShowing(screen: LibraryScreen, width: WidthClass) = setContent {
        CompositionLocalProvider(LocalKeyNames provides KeyNames(mac = false).takeIf { width == WidthClass.Desktop }) {
            BookTheme { Library(screen, width, {}, {}, {}, {}, { RulingText.Unreadable }, {}) }
        }
    }

    private fun aFolder() = ContentCases(Opener(), Cupboard(ZipInstalled.NonePicked))

    // The shelf listed with its buttons, and the [covers] of its adventures drawn.
    private fun ComposeUiTest.settled(covers: Int) {
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BOOK_LIBRARY).fetchSemanticsNodes().isNotEmpty() }
        coversDrawn(covers)
    }
}

// The SRD's wolf as the shipped library sets it: a stat block whose abilities are a table.
private val WOLF = """
    ### Wolf

    *Medium Beast, Unaligned*

    **AC** 12

    **HP** 11 (2d8 + 2)

    | Ability | Score | Modifier | Save |
    |---|---|---|---|
    | Str | 14 | +2 | +2 |
    | Dex | 15 | +2 | +2 |
    | Con | 12 | +1 | +1 |
    | Int | 3 | −4 | −4 |
    | Wis | 12 | +1 | +1 |
    | Cha | 6 | −2 | −2 |

    **Senses** Darkvision 60 ft.; Passive Perception 15

    #### Traits

    ***Pack Tactics.*** The wolf has Advantage on attack rolls against a creature if at least one of the wolf’s allies is within 5 feet of the creature and the ally doesn’t have the Incapacitated condition.
""".trimIndent()
