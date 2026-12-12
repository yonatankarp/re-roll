package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSquareByThePines
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.table.Page
import androidx.compose.ui.test.click
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's first turn in the fight on the road as the old game recorded it, acted on the board: walking
// by a click on a desktop, by two taps on a phone, and by the hero's token dragged.
@OptIn(ExperimentalTestApi::class)
class BoardActingTest {
    private val theFight = theOldRoadOn(Page.of(aWalkInTheFight()))

    private val theHerosSquare = Combat.Square(5, 4)

    @Test
    fun `a click on a square of the board walks there at once on a desktop`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, onWalk = { walked += it }) }
        val expected = listOf(theSquareByThePines())

        // When
        onNodeWithTag(BOARD).performMouseInput { click(middleOf(expected.single().square)) }
        waitForIdle()
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a click on a wall walks nowhere`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, onWalk = { walked += it }) }
        val expected = emptyList<Combat.Board.Spot>()

        // When
        onNodeWithTag(BOARD).performMouseInput { click(middleOf(Combat.Square(0, 0))) }
        waitForIdle()
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heros token dropped on a square walks there`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, onWalk = { walked += it }) }
        val expected = listOf(theSquareByThePines())

        // When
        onNodeWithTag(BOARD).performMouseInput {
            val from = middleOf(theHerosSquare)
            val to = middleOf(expected.single().square)
            moveTo(from)
            press()
            (1..STEPS).forEach { moveTo(from + (to - from) * (it / STEPS.toFloat())) }
            release()
        }
        waitForIdle()
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heros token dropped on a square of a board zoomed in walks there`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, onWalk = { walked += it }) }
        onNodeWithContentDescription(ZOOM_IN).performClick()
        waitForIdle()
        val expected = listOf(theSquareByThePines())

        // When
        onNodeWithTag(BOARD).performMouseInput {
            val from = middleOf(theHerosSquare, zoomedIn = true)
            val to = middleOf(expected.single().square, zoomedIn = true)
            moveTo(from)
            press()
            (1..STEPS).forEach { moveTo(from + (to - from) * (it / STEPS.toFloat())) }
            release()
        }
        waitForIdle()
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a first tap shows what walking there costs and walks nowhere`() = onAPhone {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, WidthClass.Phone, onWalk = { walked += it }) }
        fitted()
        val expected = listOf<Any>(1, emptyList<Combat.Board.Spot>())

        // When
        onNodeWithTag(BOARD).performTouchInput { click(middleOf(theSquareByThePines().square)) }
        waitForIdle()
        val actual = listOf(onAllNodesWithText(TWENTY_FEET).fetchSemanticsNodes().size, walked.toList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a second tap on the same square walks there`() = onAPhone {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, WidthClass.Phone, onWalk = { walked += it }) }
        fitted()
        val expected = listOf(theSquareByThePines())

        // When
        repeat(2) {
            onNodeWithTag(BOARD).performTouchInput { click(middleOf(expected.single().square)) }
            waitForIdle()
        }
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief pointed at reads out the cover it has against the wizard`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = 1

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(THE_CHIEFS_SQUARE)) }
        waitForIdle()
        val actual = onAllNodesWithContentDescription(HALF_COVER).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tobin pointed at shows no shield since nothing is aimed at him`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = 0

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(TOBINS_SQUARE)) }
        waitForIdle()
        val actual = onAllNodesWithContentDescription(HALF_COVER).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a tap on the chiefs square beside its disc looks at the chief`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        fitted()
        val expected = 1

        // When
        onNodeWithTag(BOARD).performTouchInput { click(cornerOf(THE_CHIEFS_SQUARE)) }
        waitForIdle()
        val actual = onAllNodesWithContentDescription(HALF_COVER).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    /** Fits the whole board in view, as a phone opens it zoomed in. */
    private fun ComposeUiTest.fitted() {
        onNodeWithContentDescription(FIT).performClick()
        waitForIdle()
    }

    /** Where [square]'s middle is drawn on the fight's board fitted whole, or [zoomedIn] a notch, in the board's own pixels. */
    private fun ComposeUiTest.middleOf(square: Combat.Square, zoomedIn: Boolean = false): Offset {
        val board = requireNotNull(theFight.page?.combat?.board)
        val size = onNodeWithTag(BOARD).fetchSemanticsNode().size
        val framing = Framing(Size(size.width.toFloat(), size.height.toFloat()), board.columns, board.rows, least = 0f)
        val view = if (zoomedIn) framing.zoomedIn(framing.fit()) else framing.fit()
        return view.offset + Offset((square.x + 0.5f) * view.side, (square.y + 0.5f) * view.side)
    }

    /** A point just inside [square]'s top left corner on the fight's board fitted whole, off the token standing there. */
    private fun ComposeUiTest.cornerOf(square: Combat.Square): Offset {
        val board = requireNotNull(theFight.page?.combat?.board)
        val size = onNodeWithTag(BOARD).fetchSemanticsNode().size
        val view = Framing(Size(size.width.toFloat(), size.height.toFloat()), board.columns, board.rows, least = 0f).fit()
        return view.offset + Offset((square.x + 0.03f) * view.side, (square.y + 0.03f) * view.side)
    }

    private companion object {
        const val STEPS = 10
        const val TWENTY_FEET = "20 ft"
        const val HALF_COVER = "Half cover: +2 to AC and Dexterity saves"
        val THE_CHIEFS_SQUARE = Combat.Square(10, 7)
        val TOBINS_SQUARE = Combat.Square(9, 6)
    }
}
