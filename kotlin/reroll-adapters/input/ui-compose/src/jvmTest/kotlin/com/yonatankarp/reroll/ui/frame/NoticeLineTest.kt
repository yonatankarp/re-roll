package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.DETAILS
import com.yonatankarp.reroll.ui.fixtures.NO_ATTIC
import com.yonatankarp.reroll.ui.fixtures.TRY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class NoticeLineTest {
    private val noAttic = Notice(CANNOT_BE_PLAYED, listOf(NO_ATTIC, NO_CELLAR))

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.toldOf(notice: Notice) = setContent { BookTheme { NoticeLine(notice) } }

    @Test
    fun `its words are told at once as an error`() = inADesktopWindow {
        // Given
        toldOf(noAttic)
        val expected = LiveRegionMode.Assertive

        // When
        val actual = onNodeWithText(CANNOT_BE_PLAYED).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its details are folded away at first`() = inADesktopWindow {
        // Given
        toldOf(noAttic)
        val expected = listOf(false, false)

        // When
        val actual = listOf(NO_ATTIC, NO_CELLAR).map { shows(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `details shows each of its details`() = inADesktopWindow {
        // Given
        toldOf(noAttic)
        val expected = listOf(true, true)

        // When
        onNodeWithText(DETAILS).performClick()
        val actual = listOf(NO_ATTIC, NO_CELLAR).map { shows(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `details pressed again folds them away`() = inADesktopWindow {
        // Given
        toldOf(noAttic)
        onNodeWithText(DETAILS).performClick()
        val expected = false

        // When
        onNodeWithText(DETAILS).performClick()
        val actual = shows(NO_ATTIC)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `details is read out as hidden and then as shown`() = inADesktopWindow {
        // Given
        toldOf(noAttic)
        val expected = listOf(HIDDEN, SHOWN)

        // When
        val hidden = onNodeWithText(DETAILS).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        onNodeWithText(DETAILS).performClick()
        val shown = onNodeWithText(DETAILS).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        val actual = listOf(hidden, shown)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a notice with no details has nothing to unfold`() = inADesktopWindow {
        // Given
        toldOf(Notice(CANNOT_BE_PLAYED))
        val expected = false

        // When
        val actual = shows(DETAILS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a notice keeps the details it was given whatever becomes of the list`() {
        // Given
        val details = mutableListOf(NO_ATTIC)
        val notice = Notice(CANNOT_BE_PLAYED, details)
        val expected = listOf(NO_ATTIC)

        // When
        details += NO_CELLAR
        val actual = notice.details

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val NO_CELLAR = "[the-old-road] scenes.yaml: unknown scene \"cellar\""
    }

    @Test
    fun `try again stands under the words and above details`() = inADesktopWindow {
        // Given
        setContent { BookTheme { NoticeLine(noAttic, onRetry = {}) } }
        val expected = listOf(CANNOT_BE_PLAYED, TRY_AGAIN, DETAILS)

        // When
        val actual = expected.sortedBy { onNodeWithText(it).getUnclippedBoundsInRoot().top.value }

        // Then
        assertEquals(expected, actual)
    }
}
