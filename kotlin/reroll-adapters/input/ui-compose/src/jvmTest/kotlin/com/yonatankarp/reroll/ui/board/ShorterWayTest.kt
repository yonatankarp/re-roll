package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.TWO_WAYS_TO
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theFightWithTwoWays
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSquareByThePines
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard's first turn on the road from u8a, where K10 has two ways (#416): 30 ft round the goblin chief by default,
// and 25 ft on the diagonal past him, which gives him an Opportunity Attack. A click, a second tap or a drag along the
// default way takes it; the shorter way's button beside the square, or a drag across a square only it crosses, the other.
@OptIn(ExperimentalTestApi::class)
class ShorterWayTest {
    private val twoWays = theFightWithTwoWays()
    private val theFight = theOldRoadOn(Page.of(aWalkInTheFight(combat = twoWays)))

    // On a phone the board fitted whole under the sheet has its zooms over K10 until a square is tapped, so the taps
    // are made on the board shown alone, which stands K10 clear of them.
    private val theBoardAlone = theFight.copy(mapped = true)
    private val board = requireNotNull(twoWays.board)
    private val k10 = board.spots.first { it.square == TWO_WAYS_TO }
    private val shorter = requireNotNull(k10.shorterWay)
    private val theHerosSquare = Combat.Square(5, 4)

    @Test
    fun `a click on a square with two ways walks the safer way on a desktop`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, onWalk = { walked += it }) }
        val expected = listOf(k10)

        // When
        onNodeWithTag(BOARD).performMouseInput {
            moveTo(middleOf(board, TWO_WAYS_TO))
            click(middleOf(board, TWO_WAYS_TO))
        }
        waitForIdle()
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a second tap on a square with two ways walks the safer way`() = onAPhone {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theBoardAlone, WidthClass.Phone, onWalk = { walked += it }) }
        fitted()
        val expected = listOf(k10)

        // When
        repeat(2) {
            onNodeWithTag(BOARD).performTouchInput { click(middleOf(board, TWO_WAYS_TO)) }
            waitForIdle()
        }
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the button beside a square pointed at walks the shorter way on a desktop`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, onWalk = { walked += it }) }
        pointedAtK10()
        val expected = listOf(shorter.answers)

        // When
        onNodeWithTag(SHORTER_WAY).performClick()
        waitForIdle()
        val actual = walked.map { it.answers }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the button beside a square tapped once walks the shorter way`() = onAPhone {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theBoardAlone, WidthClass.Phone, onWalk = { walked += it }) }
        fitted()
        onNodeWithTag(BOARD).performTouchInput { click(middleOf(board, TWO_WAYS_TO)) }
        waitForIdle()
        val expected = listOf(shorter.answers)

        // When
        onNodeWithTag(SHORTER_WAY).performTouchInput { click() }
        waitForIdle()
        val actual = walked.map { it.answers }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way's button is read out as the way is said`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = listOf(requireNotNull(k10.shorter).said)

        // When
        pointedAtK10()
        val actual = onNodeWithTag(SHORTER_WAY).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way's button is a fingertip at least either way`() = onAPhone {
        // Given
        setContent { aPlay(theBoardAlone, WidthClass.Phone) }
        fitted()
        val expected = true to true

        // When
        onNodeWithTag(BOARD).performTouchInput { click(middleOf(board, TWO_WAYS_TO)) }
        waitForIdle()
        val size = onNodeWithTag(SHORTER_WAY).fetchSemanticsNode().size
        val least = with(density) { Sizes.fingertip.roundToPx() }
        val actual = (size.width >= least) to (size.height >= least)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the shorter way's button stands inside the board, clear of the sheet`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        fitted()
        val expected = true

        // When
        // The cursor, from the hero's square, moved onto K10, since a tap there lands on the zooms.
        onNodeWithTag(BOARD).requestFocus()
        waitForIdle()
        onNodeWithTag(BOARD).performKeyInput {
            repeat(5) {
                pressKey(Key.DirectionRight)
                pressKey(Key.DirectionDown)
            }
        }
        waitForIdle()
        val inside = onNodeWithTag(BOARD).fetchSemanticsNode().boundsInRoot
        val button = onNodeWithTag(SHORTER_WAY).fetchSemanticsNode().boundsInRoot
        val actual = inside.contains(button.topLeft) && inside.contains(button.bottomRight - Offset(1f, 1f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the shorter way's button is read out as the way is said, naming no key`() = onAPhone {
        // Given
        setContent { aPlay(theBoardAlone, WidthClass.Phone) }
        fitted()
        val expected = listOf(requireNotNull(k10.shorter).said)

        // When
        onNodeWithTag(BOARD).performTouchInput { click(middleOf(board, TWO_WAYS_TO)) }
        waitForIdle()
        val actual = onNodeWithTag(SHORTER_WAY).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square with one way shows no shorter way's button`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = 0

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(board, theSquareByThePines().square)) }
        waitForIdle()
        val actual = onAllNodesWithTag(SHORTER_WAY).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pointing at another square with one way puts the shorter way's button away`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        pointedAtK10()
        val expected = 0

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(board, theSquareByThePines().square)) }
        waitForIdle()
        val actual = onAllNodesWithTag(SHORTER_WAY).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero's token dragged across a square only the shorter way crosses walks it`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, onWalk = { walked += it }) }
        val expected = listOf(shorter.answers)

        // When
        dragged(listOf(theHerosSquare) + requireNotNull(k10.shorter).route)
        val actual = walked.map { it.answers }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero's token dragged along the safer way walks it`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, onWalk = { walked += it }) }
        val expected = listOf(k10.answers)

        // When
        dragged(listOf(theHerosSquare) + k10.route)
        val actual = walked.map { it.answers }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the legend names the shorter way's line where a square has one`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Legend(board, "Corin Vale") } }
        val expected = 1

        // When
        val actual = onAllNodesWithText(SHORTER).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the legend leaves the shorter way's line out where no square has one`() = inADesktopWindow {
        // Given
        val oneWay = requireNotNull(RecordedView.of("combat-first-turn").combat.board)
        setContent { BookTheme { Legend(oneWay, "Corin Vale") } }
        val expected = 0

        // When
        val actual = onAllNodesWithText(SHORTER).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way's button stands after its square where there is room`() {
        // Given
        val expected = Offset(110f, 105f)

        // When
        val actual = shorterWayAt(Offset(60f, 100f), 50f, Size(80f, 40f), Size(400f, 300f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way's button stands before its square where after it would run off the board`() {
        // Given
        val expected = Offset(270f, 105f)

        // When
        val actual = shorterWayAt(Offset(350f, 100f), 50f, Size(80f, 40f), Size(400f, 300f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way's button is kept inside the board at its top and bottom`() {
        // Given
        val expected = listOf(Offset(110f, 0f), Offset(110f, 260f))

        // When
        val actual = listOf(
            shorterWayAt(Offset(60f, -30f), 50f, Size(80f, 40f), Size(400f, 300f)),
            shorterWayAt(Offset(60f, 280f), 50f, Size(80f, 40f), Size(400f, 300f)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way's button is kept inside the board at its left`() {
        // Given
        val expected = Offset(0f, 105f)

        // When
        val actual = shorterWayAt(Offset(10f, 100f), 50f, Size(380f, 40f), Size(400f, 300f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way's button stands after its square where it just fits before the board's edge`() {
        // Given
        val expected = Offset(270f, 105f)

        // When
        val actual = shorterWayAt(Offset(220f, 100f), 50f, Size(130f, 40f), Size(400f, 300f))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way's button stands past the cost's slip where the slip reaches beside the square`() {
        // Given
        val slip = Rect(50f, 90f, 130f, 115f)
        val expected = Offset(130f, 105f)

        // When
        val actual = shorterWayAt(Offset(60f, 100f), 50f, Size(80f, 40f), Size(400f, 300f), slip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way's button stands before the cost's slip where after it there is no room`() {
        // Given
        val slip = Rect(340f, 90f, 410f, 115f)
        val expected = Offset(260f, 105f)

        // When
        val actual = shorterWayAt(Offset(350f, 100f), 50f, Size(80f, 40f), Size(400f, 300f), slip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slip above the button's reach leaves it beside the square`() {
        // Given
        val slip = Rect(50f, 60f, 130f, 100f)
        val expected = Offset(110f, 105f)

        // When
        val actual = shorterWayAt(Offset(60f, 100f), 50f, Size(80f, 40f), Size(400f, 300f), slip)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a way that gives two Opportunity Attacks tells how many on its button`() {
        // Given
        val two = requireNotNull(k10.shorter).let { Combat.Board.Spot.Way(it.answers, it.said, it.cost, it.route, spends = it.spends, provokes = 2) }
        val expected = "×2"

        // When
        val actual = two.times

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a way that gives one Opportunity Attack tells no count on its button`() {
        // Given
        val one = requireNotNull(k10.shorter)
        val expected: String? = null

        // When
        val actual = one.times

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero's token dragged over a square with two ways shows no shorter way's button before it is let go`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = 0

        // When
        onNodeWithTag(BOARD).performMouseInput {
            val middles = (listOf(theHerosSquare) + k10.route).map { middleOf(board, it) }
            moveTo(middles.first())
            press()
            middles.zipWithNext().forEach { (from, to) -> (1..STEPS).forEach { moveTo(from + (to - from) * (it / STEPS.toFloat())) } }
        }
        waitForIdle()
        val actual = onAllNodesWithTag(SHORTER_WAY).fetchSemanticsNodes().size
        onNodeWithTag(BOARD).performMouseInput { release() }

        // Then
        assertEquals(expected, actual)
    }

    private fun ComposeUiTest.pointedAtK10() {
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(board, TWO_WAYS_TO)) }
        waitForIdle()
    }

    /** The hero's token pressed on its square and dragged through the middles of [squares] in turn, then let go. */
    private fun ComposeUiTest.dragged(squares: List<Combat.Square>) {
        onNodeWithTag(BOARD).performMouseInput {
            val middles = squares.map { middleOf(board, it) }
            moveTo(middles.first())
            press()
            middles.zipWithNext().forEach { (from, to) -> (1..STEPS).forEach { moveTo(from + (to - from) * (it / STEPS.toFloat())) } }
            release()
        }
        waitForIdle()
    }

    private companion object {
        // Odd, so no step lands on the corner two diagonal squares share.
        const val STEPS = 5
    }
}
