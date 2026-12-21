package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.board.fitted
import com.yonatankarp.reroll.ui.board.middleOf
import com.yonatankarp.reroll.ui.fixtures.THE_FIGHT_READS
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSquareByThePines
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's turn once ten feet are walked, on a phone: the sheet let down below the board heads with whose
// turn it is, and keeps its room for the actions, the scene's words left to the journal's story.
@OptIn(ExperimentalTestApi::class)
class FightSheetTest {
    private val theWalkedTurn = theOldRoadOn(Page.of(aWalkInTheFight("combat-walked")))

    @Test
    fun `on a phone the lowered sheet shows the first two actions whole above the pinned end your turn`() = onAPhone {
        // Given
        setContent { aPlay(theWalkedTurn, WidthClass.Phone) }
        val firstTwo = theWalkedTurn.listed.flatMap { it.choices }.take(2).map { it.label }
        val expected = listOf(true, true)

        // When
        val endTurnTop = onNodeWithText(END_YOUR_TURN).fetchSemanticsNode().boundsInRoot.top
        val actual = firstTwo.map { label ->
            val row = onAllNodesWithText(label).onFirst().fetchSemanticsNode()
            row.boundsInRoot.height == row.size.height.toFloat() && row.boundsInRoot.bottom <= endTurnTop
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the lowered sheet in a fight leaves out the scene's words`() = onAPhone {
        // Given
        setContent { aPlay(theWalkedTurn, WidthClass.Phone) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(THE_FIGHT_READS, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the panel in a fight still tells the scene's words`() = inADesktopWindow {
        // Given
        setContent { aPlay(theWalkedTurn) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(THE_FIGHT_READS, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the movement left stands beside the name of whose turn it is`() = onAPhone {
        // Given
        setContent { aPlay(theWalkedTurn, WidthClass.Phone) }
        val expected = true

        // When
        val name = onNodeWithText(CORIN_VALES_TURN).fetchSemanticsNode().boundsInRoot
        val left = onNodeWithText(TWENTY_FEET_LEFT).fetchSemanticsNode().boundsInRoot
        val actual = left.top < name.bottom && left.bottom > name.top

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a square tapped once puts confirm in the place of end your turn`() = onAPhone {
        // Given
        val firstTurn = theOldRoadOn(Page.of(aWalkInTheFight()))
        setContent { aPlay(firstTurn, WidthClass.Phone) }
        fitted()
        val byThePines = theSquareByThePines()
        val expected = listOf(1, 0)

        // When
        onNodeWithTag(BOARD).performTouchInput { click(middleOf(requireNotNull(firstTurn.page?.combat?.board), byThePines.square)) }
        waitForIdle()
        val actual = listOf("$CONFIRM: ${byThePines.said}", END_YOUR_TURN).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone while darts are aimed the pick bar's back stands over whose turn it is`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-picking"))), WidthClass.Phone) }
        val expected = true

        // When
        val back = onNodeWithText(BACK).fetchSemanticsNode().boundsInRoot
        val head = onNodeWithText(CORIN_VALES_TURN).fetchSemanticsNode().boundsInRoot
        val actual = back.bottom <= head.top

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val END_YOUR_TURN = "End your turn"
        const val CORIN_VALES_TURN = "Corin Vale's turn"
        const val TWENTY_FEET_LEFT = "20 of 30 ft left"
    }
}
