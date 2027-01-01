package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.toSize
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.PAST_THE_CHIEF
import com.yonatankarp.reroll.ui.fixtures.THE_CHIEF_MAY_STRIKE
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theFightWithReachWarnings
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSquareByThePines
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard's first turn on the road, where the walk past the goblin chief leaves his reach: the slip over the square
// pointed at tells it under the walk's cost, clear of the square.
@OptIn(ExperimentalTestApi::class)
class ReachWarningShownTest {
    private val warned = theFightWithReachWarnings()
    private val board = requireNotNull(warned.board)
    private val theFight = theOldRoadOn(Page.of(aWalkInTheFight(combat = warned)))

    @Test
    fun `the slip over a square past the chief pointed at warns that he may strike`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = 1

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(board, PAST_THE_CHIEF)) }
        waitForIdle()
        val actual = onAllNodesWithText(THE_CHIEF_MAY_STRIKE).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the slip warning that the chief may strike stands clear of the square it tells of`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = true

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(board, PAST_THE_CHIEF)) }
        waitForIdle()
        val boardNode = onNodeWithTag(BOARD).fetchSemanticsNode()
        val side = Framing(Size(boardNode.size.width.toFloat(), boardNode.size.height.toFloat()), board.columns, board.rows, least = 0f).fit().side
        val middle = boardNode.boundsInRoot.topLeft + middleOf(board, PAST_THE_CHIEF)
        val slip = onNodeWithText(THE_CHIEF_MAY_STRIKE).fetchSemanticsNode().boundsInRoot
        val actual = slip.bottom <= middle.y - side / 2 || slip.top >= middle.y + side / 2

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the slip warning that the chief may strike covers no fighter's token`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = emptyList<Combat.Square>()

        // When
        val actual = tokensUnderTheSlipOf(PAST_THE_CHIEF, THE_CHIEF_MAY_STRIKE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the slip of a square with corin over it, bram under it and oren left of it stands right of it, covering no token`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = emptyList<Combat.Square>()

        // When
        val actual = tokensUnderTheSlipOf(AMONG_THE_PARTY, "5 ft")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slip past the chief too wide to stand over or under him clear of the zoom buttons stands beside the square`() = inADesktopWindow {
        // Given
        val two = theFightWithReachWarnings(TWO_MAY_STRIKE)
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = two)))) }
        val expected = emptyList<String>()

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(board, PAST_THE_CHIEF)) }
        waitForIdle()
        val slip = onNodeWithText(TWO_MAY_STRIKE).fetchSemanticsNode().boundsInRoot
        val actual = listOf(ZOOM_IN, ZOOM_OUT, FIT).filter { slip.overlaps(onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot) }

        // Then
        assertEquals(expected, actual)
    }

    /** The squares of the fighters whose tokens the slip saying [words] covers, with the mouse resting on [square]. */
    private fun ComposeUiTest.tokensUnderTheSlipOf(square: Combat.Square, words: String): List<Combat.Square> {
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(board, square)) }
        waitForIdle()
        val boardNode = onNodeWithTag(BOARD).fetchSemanticsNode()
        val side = Framing(Size(boardNode.size.width.toFloat(), boardNode.size.height.toFloat()), board.columns, board.rows, least = 0f).fit().side
        val slip = onAllNodesWithText(words).fetchSemanticsNodes().map { it.boundsInRoot }.single { boardNode.boundsInRoot.contains(it.center) }
        return warned.fighters.mapNotNull { it.square }.filter { fighter ->
            val middle = boardNode.boundsInRoot.topLeft + middleOf(board, fighter)
            slip.overlaps(Rect(middle - Offset(side / 2, side / 2), Size(side, side)))
        }
    }

    @Test
    fun `the slip over a square past the chief is read out as the walk and then the warning`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = listOf("30 ft, gives an Opportunity Attack. Leaving the reach of Goblin Chief: it may strike you")

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(board, PAST_THE_CHIEF)) }
        waitForIdle()
        val actual = onNodeWithText(THE_CHIEF_MAY_STRIKE).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the slip over a square in no foe's reach pointed at warns of nothing`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = 0

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(board, theSquareByThePines().square)) }
        waitForIdle()
        val actual = onAllNodesWithText(THE_CHIEF_MAY_STRIKE).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the slip of a walk that lets many strike tapped once on the map stays inside the board`() = onAPhone {
        // Given
        val many = theFightWithReachWarnings(MANY_MAY_STRIKE)
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = many))).copy(mapped = true), WidthClass.Phone) }
        fitted()
        val expected = true

        // When
        onNodeWithTag(BOARD).performTouchInput { click(middleOf(board, PAST_THE_CHIEF)) }
        waitForIdle()
        // Where each is drawn whole, not cut to the board, which would hide a slip running past its sides.
        val inside = onNodeWithTag(BOARD).fetchSemanticsNode().let { Rect(it.positionInRoot, it.size.toSize()) }
        val slip = onNodeWithText(MANY_MAY_STRIKE).fetchSemanticsNode().let { Rect(it.positionInRoot, it.size.toSize()) }
        val actual = slip.left >= inside.left && slip.right <= inside.right

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The square between Corin (over it), Bram (under it) and Oren (left of it), 5 ft from Corin. */
        val AMONG_THE_PARTY = Combat.Square(5, 5)

        const val TWO_MAY_STRIKE = "Leaving the reach of Goblin Chief and Goblin Warrior 1: they may strike you"
        const val MANY_MAY_STRIKE = "Leaving the reach of Goblin Chief, Goblin Warrior 1, Goblin Warrior 2 and Goblin Warrior 3: they may strike you"
    }
}
