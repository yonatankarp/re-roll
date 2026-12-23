package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The book library's button on the shelf, where the game has a library, beside the content folder's or without one.
@OptIn(ExperimentalTestApi::class)
class ShelfLibraryButtonTest {
    private val said = "$BOOK_LIBRARY: read the rules and your books"

    @Test
    fun `the button sends up its press on a phone with no content folder`() = onAPhone {
        // Given
        var pressed = 0
        setContent { BookTheme { Shelf(ShelfScreen.Listed(listOf(cardOf(THE_OLD_ROAD))), WidthClass.Phone, {}, {}, {}, {}, onLibrary = { pressed++ }) } }
        val expected = 1

        // When
        onNodeWithContentDescription(said).performClick()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the button stands above the content folder's on a desktop`() = inADesktopWindow {
        // Given
        val listed = ShelfScreen.Listed(listOf(cardOf(THE_OLD_ROAD)), install = ShelfScreen.Install.Offered)
        setContent { BookTheme { Shelf(listed, WidthClass.Desktop, {}, {}, {}, {}, onLibrary = {}) } }
        val expected = true

        // When
        val library = onNodeWithContentDescription(said).fetchSemanticsNode().boundsInRoot
        val folder = onNodeWithContentDescription(OPEN_FOLDER, substring = true).fetchSemanticsNode().boundsInRoot
        val actual = library.bottom <= folder.top

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a game with no library offers no button`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Shelf(ShelfScreen.Listed(listOf(cardOf(THE_OLD_ROAD))), WidthClass.Desktop, {}, {}, {}, {}) } }

        // Then
        onNodeWithContentDescription(said).assertDoesNotExist()
    }
}
