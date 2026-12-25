package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.toSize
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theFightWithOnTheChiefsSquare
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSquareByThePines
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's first turn in the fight on the road as the old game recorded it, played on the board by the
// keyboard: the cursor starts on the wizard's own square (F5), the arrows move it, and Enter takes what is under it.
@OptIn(ExperimentalTestApi::class)
class BoardCursorTest {
    private val theFight = theOldRoadOn(Page.of(aWalkInTheFight()))

    @Test
    fun `enter with the cursor moved onto the chief picks the chief`() = inADesktopWindow {
        // Given
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(theFight, onPickFighter = { picks += it }) }
        val expected = listOf<ActorId?>(ActorId("rearguard:chief-1"))

        // When
        onTheBoard(Key.DirectionRight to 5, Key.DirectionDown to 3, Key.Enter to 1)
        val actual = picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `enter with the cursor moved onto the square by the pines walks there`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, onWalk = { walked += it }) }
        val expected = listOf(theSquareByThePines())

        // When
        onTheBoard(Key.DirectionLeft to 1, Key.DirectionUp to 4, Key.Enter to 1)
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cursor stops at the boards edge so a wall in its corner says there is nothing to do there`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = 1

        // When
        onTheBoard(Key.DirectionLeft to 9, Key.DirectionUp to 9)
        val actual = onAllNodes(hasStateDescription(NOTHING_THERE)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cursor held at the top and right edges comes back onto the chief by the squares counted from there`() = inADesktopWindow {
        // Given
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(theFight, onPickFighter = { picks += it }) }
        val expected = listOf<ActorId?>(ActorId("rearguard:chief-1"))

        // When
        onTheBoard(Key.DirectionUp to 9, Key.DirectionRight to 20, Key.DirectionDown to 7, Key.DirectionLeft to 5, Key.Enter to 1)
        val actual = picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cursor held at the bottom and left edges comes back onto the chief by the squares counted from there`() = inADesktopWindow {
        // Given
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(theFight, onPickFighter = { picks += it }) }
        val expected = listOf<ActorId?>(ActorId("rearguard:chief-1"))

        // When
        onTheBoard(Key.DirectionLeft to 20, Key.DirectionDown to 20, Key.DirectionRight to 10, Key.DirectionUp to 3, Key.Enter to 1)
        val actual = picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cursor on the chief says who stands there and how`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = 1

        // When
        onTheBoard(Key.DirectionRight to 5, Key.DirectionDown to 3)
        val actual = onAllNodes(hasStateDescription("Goblin Chief, Unhurt")).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `enter on the chiefs square with oren standing there and picked goes on to the chief`() = inADesktopWindow {
        // Given
        val picks = mutableListOf<ActorId?>()
        val shared = theOldRoadOn(Page.of(aWalkInTheFight(combat = theFightWithOnTheChiefsSquare("Oren"))))
        setContent { aPlay(shared.copy(picked = ActorId("companion-3")), onPickFighter = { picks += it }) }
        val expected = listOf<ActorId?>(ActorId("rearguard:chief-1"))

        // When
        onTheBoard(Key.DirectionRight to 5, Key.DirectionDown to 3, Key.Enter to 1)
        val actual = picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the board opened zoomed in follows the cursor moved onto the chief past its edge to show him whole`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val expected = false to true

        // When
        waitForIdle()
        val before = theChiefLiesWhollyOnTheBoard(THE_CHIEFS_NAME)
        onTheBoard(Key.DirectionRight to 5, Key.DirectionDown to 3)
        val after = theChiefLiesWhollyOnTheBoard("$THE_CHIEFS_NAME, $HALF_COVER")
        val actual = before to after

        // Then
        assertEquals(expected, actual)
    }

    /** Whether the chief's token, read out as [said], is drawn wholly within the board's frame. */
    private fun ComposeUiTest.theChiefLiesWhollyOnTheBoard(said: String): Boolean {
        val chief = onNodeWithContentDescription(said).fetchSemanticsNode().let { Rect(it.positionInRoot, it.size.toSize()) }
        val board = onNodeWithTag(BOARD).fetchSemanticsNode().boundsInRoot
        return chief.intersect(board) == chief
    }

    /** Gives the board the keyboard and presses each key the times given, in turn. */
    private fun ComposeUiTest.onTheBoard(vararg presses: Pair<Key, Int>) {
        onNodeWithTag(BOARD).requestFocus()
        waitForIdle()
        onNodeWithTag(BOARD).performKeyInput { presses.forEach { (key, times) -> repeat(times) { pressKey(key) } } }
        waitForIdle()
    }

    private companion object {
        const val THE_CHIEFS_NAME = "Goblin Chief"
        const val HALF_COVER = "Half cover: +2 to AC and Dexterity saves"
    }
}
