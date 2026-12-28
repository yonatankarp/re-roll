package com.yonatankarp.reroll.ui.dice

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.board.FIT
import com.yonatankarp.reroll.ui.board.ZOOM_IN
import com.yonatankarp.reroll.ui.board.ZOOM_OUT
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The pill under the wizard's dagger, thrown in the fight on the road, as it stands on the board: clear of every token
// on a desktop, and clear of the zoom buttons on a phone.
@OptIn(ExperimentalTestApi::class)
class PillOnTheBoardTest {
    private val theWalk = Page.of(aWalkInTheFight())
    private val theDaggerThrown = theOldRoadOn(theWalk).copy(thrown = listOf(THE_DAGGER_THROWN))

    private fun ComposeUiTest.atRest() {
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(AT_REST)
    }

    private fun ComposeUiTest.pill(): Rect = onNodeWithTag(PILLS).fetchSemanticsNode().boundsInRoot

    private fun ComposeUiTest.zooms(): List<Rect> = listOf(ZOOM_IN, ZOOM_OUT, FIT).map { onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot }

    /** Every token on the board, found by its fighter's name within the board's bounds. */
    private fun ComposeUiTest.tokens(): List<Rect> {
        val board = onNodeWithTag(BOARD).fetchSemanticsNode().boundsInRoot
        val names = theWalk.combat?.fighters.orEmpty().map { it.name }
        return names.flatMap { name -> onAllNodes(hasContentDescription(name, substring = true)).fetchSemanticsNodes() }
            .map { it.boundsInRoot }.filter { board.overlaps(it) && it.top >= board.top }
    }

    @Test
    fun `on a desktop the pill covers no token nor zoom button`() = inADesktopWindow {
        // Given
        setContent { aPlay(theDaggerThrown) }
        atRest()
        val expected = emptyList<Rect>()

        // When
        val pill = pill()
        val actual = (tokens() + zooms()).filter(pill::overlaps)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the pill covers no zoom button`() = onAPhone {
        // Given
        setContent { aPlay(theDaggerThrown, WidthClass.Phone) }
        atRest()
        val expected = emptyList<Rect>()

        // When
        val pill = pill()
        val actual = zooms().filter(pill::overlaps)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `there are tokens on the desktop's board for the pill to keep clear of`() = inADesktopWindow {
        // Given
        setContent { aPlay(theDaggerThrown) }
        atRest()
        val expected = theWalk.combat?.fighters.orEmpty().count { it.square != null }

        // When
        val actual = tokens().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The dice come to rest and their total risen, the pill shown, before they are put away, in milliseconds. */
        const val AT_REST = 1_700L
    }
}
