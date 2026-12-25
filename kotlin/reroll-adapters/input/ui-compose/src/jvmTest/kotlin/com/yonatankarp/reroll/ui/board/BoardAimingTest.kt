package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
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
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSleepAimedWithTheChiefAt
import com.yonatankarp.reroll.ui.frame.WidthClass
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
        onNodeWithTag(BOARD).performKeyInput {
            repeat(5) { pressKey(Key.DirectionRight) }
            repeat(3) { pressKey(Key.DirectionDown) }
            pressKey(Key.Enter)
        }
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

    @Test
    fun `pointing at the chiefs token shows where sleep aimed at his square lands`() = inADesktopWindow {
        // Given
        setContent { aPlay(aimingSleep) }
        val expected = 1

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(theBoard, THE_CHIEFS_SQUARE)) }
        waitForIdle()
        val actual = onAllNodesWithContentDescription(atTheChief.said).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square sleep would land on is shown while sleep is pointed at a square beside it and not while pointed far off`() = inADesktopWindow {
        // Given
        setContent { aPlay(aimingSleep) }
        val expected = true

        // When
        val inTheArea = middleOf(theBoard, BELOW_AND_LEFT)
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(theBoard, FAR_FROM_THE_CHIEF)) }
        waitForIdle()
        val away = onNodeWithTag(BOARD).captureToImage().toPixelMap()[inTheArea.x.toInt(), inTheArea.y.toInt()]
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(theBoard, BESIDE_TOBIN)) }
        waitForIdle()
        val there = onNodeWithTag(BOARD).captureToImage().toPixelMap()[inTheArea.x.toInt(), inTheArea.y.toInt()]
        val actual = away != there

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a square tapped once near the top keeps its slip clear of the zoom buttons`() = onAPhone {
        // Given
        val chiefInTheCorner = theOldRoadOn(Page.of(aWalkInTheFight("combat-aiming", theSleepAimedWithTheChiefAt(IN_THE_BOTTOM_RIGHT))))
        setContent { aPlay(chiefInTheCorner, WidthClass.Phone) }
        val nearTheTop = theBoard.spots.first { it.square == NEAR_THE_TOP_RIGHT }
        val expected = true

        // When
        fitted()
        onNodeWithTag(BOARD).performTouchInput { click(middleOf(theBoard, NEAR_THE_TOP_RIGHT)) }
        waitForIdle()
        val slip = onNodeWithContentDescription(nearTheTop.said).fetchSemanticsNode().boundsInRoot
        val buttons = listOf(ZOOM_IN, ZOOM_OUT, FIT).map { onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot }
        val actual = buttons.none { it.overlaps(slip) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a square tapped once in the top row keeps its slip drawn under it clear of the zoom buttons`() = onAPhone {
        // Given
        val chiefInTheCorner = theOldRoadOn(Page.of(aWalkInTheFight("combat-aiming", theSleepAimedWithTheChiefAt(IN_THE_BOTTOM_RIGHT))))
        setContent { aPlay(chiefInTheCorner, WidthClass.Phone) }
        val inTheTopRow = theBoard.spots.first { it.square == IN_THE_TOP_ROW }
        val expected = true

        // When
        fitted()
        onNodeWithTag(BOARD).performTouchInput { click(middleOf(theBoard, IN_THE_TOP_ROW)) }
        waitForIdle()
        val slip = onNodeWithContentDescription(inTheTopRow.said).fetchSemanticsNode().boundsInRoot
        val buttons = listOf(ZOOM_IN, ZOOM_OUT, FIT).map { onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot }
        val actual = buttons.none { it.overlaps(slip) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pointing at the chiefs square draws its slip under it clear of tobins token over it`() = inADesktopWindow {
        // Given
        setContent { aPlay(aimingSleep) }
        val expected = false

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(theBoard, THE_CHIEFS_SQUARE)) }
        waitForIdle()
        val slip = onNodeWithContentDescription(atTheChief.said).fetchSemanticsNode().boundsInRoot
        val tobin = onNode(hasContentDescription(TOBIN) and hasClickAction()).fetchSemanticsNode().boundsInRoot
        val actual = slip.overlaps(tobin)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val TOBIN = "Tobin"
        val IN_THE_TOP_ROW = Combat.Square(6, 0)
        val BESIDE_TOBIN = Combat.Square(8, 6)
        val BELOW_AND_LEFT = Combat.Square(7, 7)
        val FAR_FROM_THE_CHIEF = Combat.Square(2, 9)
        val NEAR_THE_TOP_RIGHT = Combat.Square(13, 1)
        val IN_THE_BOTTOM_RIGHT = Combat.Square(14, 10)
        const val STEPS = 10
        val THE_HEROS_SQUARE = Combat.Square(5, 4)
        val THE_CHIEFS_SQUARE = Combat.Square(10, 7)
    }
}
