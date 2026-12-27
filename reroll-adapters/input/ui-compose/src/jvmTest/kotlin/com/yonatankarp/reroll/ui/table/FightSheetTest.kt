package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.board.fitted
import com.yonatankarp.reroll.ui.board.middleOf
import com.yonatankarp.reroll.ui.fixtures.THE_ATTACK_IS_LOST
import com.yonatankarp.reroll.ui.fixtures.THE_FIGHT_READS
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.shownAs
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSquareByThePines
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's turn once ten feet are walked, on a phone: the sheet let down below the board heads with whose
// turn it is, then tells what happened since the last answer, as the story column of a desktop does, the scene's own
// words left to the journal's story, and keeps its room for the actions.
@OptIn(ExperimentalTestApi::class)
class FightSheetTest {
    private val theWalkedTurn = theOldRoadOn(Page.of(aWalkInTheFight("combat-walked")))
    private val theTurnWithALostAttack = theOldRoadOn(Page.of(aWalkInTheFight("combat-walked", told = listOf(THE_ATTACK_IS_LOST))))

    @Test
    fun `on a phone the lowered sheet shows the first two actions whole above the pinned end your turn`() = onAPhone {
        // Given
        setContent { aPlay(theWalkedTurn, WidthClass.Phone) }
        val firstTwo = theWalkedTurn.listed.flatMap { it.choices }.take(2).map { it.shownAs }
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
    fun `on a phone the lowered sheet in a fight leaves the scene's words to the journal`() = onAPhone {
        // Given
        setContent { aPlay(theTurnWithALostAttack, WidthClass.Phone) }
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

    @Test
    fun `on a phone the lowered sheet in a fight tells a lost attack's line, not only the journal`() = onAPhone {
        // Given
        setContent { aPlay(theTurnWithALostAttack, WidthClass.Phone) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(THE_ATTACK_IS_LOST).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the lines told stand under whose turn it is and above the actions`() = onAPhone {
        // Given
        setContent { aPlay(theTurnWithALostAttack, WidthClass.Phone) }
        val firstAction = theTurnWithALostAttack.listed.flatMap { it.choices }.first().shownAs
        val expected = true

        // When
        val head = onNodeWithText(CORIN_VALES_TURN).fetchSemanticsNode().boundsInRoot
        val line = onNodeWithText(THE_ATTACK_IS_LOST).fetchSemanticsNode().boundsInRoot
        val action = onAllNodesWithText(firstAction).onFirst().fetchSemanticsNode().boundsInRoot
        val actual = head.bottom <= line.top && line.bottom <= action.top

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone with a lost attack told the lowered sheet still shows the first action whole above end your turn`() = onAPhone {
        // Given
        setContent { aPlay(theTurnWithALostAttack, WidthClass.Phone) }
        val first = theTurnWithALostAttack.listed.flatMap { it.choices }.take(1).map { it.shownAs }
        val expected = listOf(true)

        // When
        val endTurnTop = onNodeWithText(END_YOUR_TURN).fetchSemanticsNode().boundsInRoot.top
        val actual = first.map { label ->
            val row = onAllNodesWithText(label).onFirst().fetchSemanticsNode()
            row.boundsInRoot.height == row.size.height.toFloat() && row.boundsInRoot.bottom <= endTurnTop
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone with nothing told what is asked stands a near space under the turn's marks, as it did before lines were told there`() = onAPhone {
        // Given
        setContent { aPlay(theWalkedTurn, WidthClass.Phone) }
        val expected = with(onRoot().fetchSemanticsNode().layoutInfo.density) { Sizes.near.toPx() }

        // When
        val marks = onNodeWithContentDescription(REACTION).fetchSemanticsNode().boundsInRoot
        val asked = onNodeWithText(requireNotNull(theWalkedTurn.prompt)).fetchSemanticsNode().boundsInRoot
        val actual = asked.top - marks.bottom

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val END_YOUR_TURN = "End your turn"
        const val CORIN_VALES_TURN = "Corin Vale's turn"
        const val TWENTY_FEET_LEFT = "20 of 30 ft left"
        const val REACTION = "Reaction"
    }
}
