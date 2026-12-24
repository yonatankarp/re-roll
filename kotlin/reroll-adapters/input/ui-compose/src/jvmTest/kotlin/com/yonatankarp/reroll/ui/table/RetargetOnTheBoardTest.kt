package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.onAllNodes
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.board.fitted
import com.yonatankarp.reroll.ui.board.middleOf
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aRetargetOnTheRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's ray on the road, its goblin down, asked where it goes now: the goblin warrior's square and the
// chief's each answer on the board, a click there sending the attack to whoever stands on it, while the list keeps both
// for the keyboard.
@OptIn(ExperimentalTestApi::class)
class RetargetOnTheBoardTest {
    private val asked = theOldRoadOn(Page.of(aRetargetOnTheRoad()))
    private val theBoard = requireNotNull(asked.page?.combat?.board)
    private val atTheWarrior = theBoard.spots.first { it.said.contains("Goblin Warrior") }

    @Test
    fun `a click on the goblin warrior sends the attack to its square and picks no one`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(asked, onWalk = { walked += it }, onPickFighter = { picks += it }) }
        val expected = listOf(atTheWarrior) to emptyList<ActorId?>()

        // When
        onNodeWithTag(BOARD).performMouseInput { click(middleOf(theBoard, atTheWarrior.square)) }
        waitForIdle()
        val actual = walked.toList() to picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a first tap on the goblin warrior only shows where the attack goes, with confirm`() = onAPhone {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(asked, WidthClass.Phone, onWalk = { walked += it }) }
        val expected = emptyList<Combat.Board.Spot>() to 1

        // When
        fitted()
        onNodeWithTag(BOARD).performTouchInput { click(middleOf(theBoard, atTheWarrior.square)) }
        waitForIdle()
        val actual = walked.toList() to onAllNodesWithText("$CONFIRM: ${atTheWarrior.said}").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a second tap on the goblin warrior sends the attack there`() = onAPhone {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(asked, WidthClass.Phone, onWalk = { walked += it }) }
        val expected = listOf(atTheWarrior)

        // When
        fitted()
        repeat(2) {
            onNodeWithTag(BOARD).performTouchInput { click(middleOf(theBoard, atTheWarrior.square)) }
            waitForIdle()
        }
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the list still offers every foe the attack may go to, in the order offered`() = inADesktopWindow {
        // Given
        setContent { aPlay(asked) }
        val expected = listOf(1, 1)

        // When
        val actual = asked.listed.flatMap { it.choices }.map { onAllNodesWithText(it.label).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the 1 key still sends the attack to the first foe listed`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(asked, onChoose = { chosen += it.option }) }
        val expected = listOf(asked.numbered.first().option)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }
}
