package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

// The shelf telling the player their books folder is a link to a folder elsewhere, which the game does not read.
@OptIn(ExperimentalTestApi::class)
class BooksLinkedPicturesTest {
    @Test
    fun `a shelf whose books folder is linked from elsewhere on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, outside = listOf("books"))) }
        val expected = "shelf-books-linked-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a shelf whose books folder is linked from elsewhere on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, outside = listOf("books"))) }
        val expected = "shelf-books-linked-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
