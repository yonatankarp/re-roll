package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale aiming Sleep on the road as the old game recorded it: every square in range answers, the goblin
// chief's among them, so a click, a tap or Enter on the chief's square aims there rather than picking the chief.
@OptIn(ExperimentalTestApi::class)
class BoardAimingTest {
    private val aimingSleep = theOldRoadOn(Page.of(aWalkInTheFight("combat-aiming")))
    private val theBoard = requireNotNull(aimingSleep.page?.combat?.board)
    private val atTheChief = theBoard.spots.first { it.square == THE_CHIEFS_SQUARE }

    @Test
    fun `a click on the chief aims sleep at the chiefs square and picks no one`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(aimingSleep, onWalk = { walked += it }, onPickFighter = { picks += it }) }
        val expected = listOf(atTheChief) to emptyList<ActorId?>()

        // When
        onNodeWithTag(BOARD).performMouseInput { click(middleOf(theBoard, THE_CHIEFS_SQUARE)) }
        waitForIdle()
        val actual = walked.toList() to picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `enter with the cursor on the chief aims sleep at the chiefs square`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(aimingSleep, onWalk = { walked += it }) }
        val expected = listOf(atTheChief)

        // When
        onNodeWithTag(BOARD).requestFocus()
        waitForIdle()
        onNodeWithTag(BOARD).performKeyInput { repeat(5) { pressKey(Key.DirectionRight) }; repeat(3) { pressKey(Key.DirectionDown) }; pressKey(Key.Enter) }
        waitForIdle()
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a first tap on the chief only shows where sleep lands`() = onAPhone {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(aimingSleep, WidthClass.Phone, onWalk = { walked += it }) }
        val expected = emptyList<Combat.Board.Spot>()

        // When
        fitted()
        onNodeWithTag(BOARD).performTouchInput { click(middleOf(theBoard, THE_CHIEFS_SQUARE)) }
        waitForIdle()
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a second tap on the chief aims sleep there`() = onAPhone {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(aimingSleep, WidthClass.Phone, onWalk = { walked += it }) }
        val expected = listOf(atTheChief)

        // When
        fitted()
        repeat(2) {
            onNodeWithTag(BOARD).performTouchInput { click(middleOf(theBoard, THE_CHIEFS_SQUARE)) }
            waitForIdle()
        }
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heros token dragged onto a square sleep could be aimed at casts nothing`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(aimingSleep, onWalk = { walked += it }) }
        val expected = emptyList<Combat.Board.Spot>()

        // When
        onNodeWithTag(BOARD).performMouseInput {
            val from = middleOf(theBoard, THE_HEROS_SQUARE)
            val to = middleOf(theBoard, Combat.Square(4, 0))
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

    private companion object {
        const val STEPS = 10
        val THE_HEROS_SQUARE = Combat.Square(5, 4)
        val THE_CHIEFS_SQUARE = Combat.Square(10, 7)
    }
}
