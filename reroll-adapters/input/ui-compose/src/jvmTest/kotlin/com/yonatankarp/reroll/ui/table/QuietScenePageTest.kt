package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkThroughTheQuietHouse
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.tagged
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// A scene that reads as nothing, with nothing told: its page shows its title and its choices, and keeps no room for lines.
@OptIn(ExperimentalTestApi::class)
class QuietScenePageTest {
    @Test
    fun `on a desktop a scene that reads as nothing keeps no room for its lines`() = inADesktopWindow {
        // Given
        onTheQuietPorch(WidthClass.Desktop)
        val expected = 0

        // When
        val actual = tagged(STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a scene that reads as nothing keeps no room for its lines`() = onAPhone {
        // Given
        onTheQuietPorch(WidthClass.Phone)
        val expected = 0

        // When
        val actual = tagged(STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene that reads as nothing gives a screen reader no empty text to stop at`() = inADesktopWindow {
        // Given
        onTheQuietPorch(WidthClass.Desktop)
        val expected = 0

        // When
        val actual = onAllNodes(hasText(""), useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene that reads as nothing still offers what its books mark to be read aloud`() = inADesktopWindow {
        // Given
        onTheQuietPorch(WidthClass.Desktop, fromTheBook = listOf("A lantern swings by the door."))
        val expected = 1

        // When
        val actual = onAllNodesWithText(FROM_THE_BOOK).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private fun ComposeUiTest.onTheQuietPorch(width: WidthClass, fromTheBook: List<String> = emptyList()) {
        setContent { aPlay(theOldRoadOn(Page.of(aWalkThroughTheQuietHouse())).copy(fromTheBook = fromTheBook), width, still = true) }
        settled()
    }
}
