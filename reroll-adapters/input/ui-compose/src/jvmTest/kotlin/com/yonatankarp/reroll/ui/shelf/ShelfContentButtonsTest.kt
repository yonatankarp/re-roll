package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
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

// The content folder's two buttons on the shelf, each pressed by touch or click and named for a screen reader.
@OptIn(ExperimentalTestApi::class)
class ShelfContentButtonsTest {
    private val offered = ShelfScreen.Listed(listOf(cardOf(THE_OLD_ROAD)), install = ShelfScreen.Install.Offered)

    @Test
    fun `each button sends up its own press on a phone`() = onAPhone {
        // Given
        val pressed = mutableListOf<String>()
        setContent {
            BookTheme { Shelf(offered, WidthClass.Phone, {}, {}, {}, {}, onOpenFolder = { pressed += OPEN_FOLDER }, onInstallZip = { pressed += INSTALL_ZIP }) }
        }
        val expected = listOf(INSTALL_ZIP, OPEN_FOLDER)

        // When
        onNodeWithContentDescription(INSTALL_ZIP, substring = true).performClick()
        onNodeWithContentDescription(OPEN_FOLDER, substring = true).performClick()
        val actual = pressed.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each button tells a screen reader what it is for`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Shelf(offered, WidthClass.Desktop, {}, {}, {}, {}) } }
        val expected = listOf(
            "Open content folder: add your own adventures and rules there",
            "Install from a zip: one plugin, or a book laid out like the content folder",
        )

        // When
        val actual = expected.map { onNodeWithContentDescription(it).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)?.single() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while a zip is installed neither button takes a press`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        val working = offered.copy(install = ShelfScreen.Install.Working)
        setContent {
            BookTheme { Shelf(working, WidthClass.Desktop, {}, {}, {}, {}, onOpenFolder = { pressed += OPEN_FOLDER }, onInstallZip = { pressed += INSTALL_ZIP }) }
        }
        val expected = emptyList<String>()

        // When
        onNodeWithContentDescription(INSTALL_ZIP, substring = true).performClick()
        onNodeWithContentDescription(OPEN_FOLDER, substring = true).performClick()
        val actual = pressed.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shelf with no content folder shows neither button`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Shelf(offered.copy(install = null), WidthClass.Desktop, {}, {}, {}, {}) } }
        val expected = 0

        // When
        val actual = listOf(OPEN_FOLDER, INSTALL_ZIP).sumOf { onAllNodesWithContentDescription(it, substring = true).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }
}
