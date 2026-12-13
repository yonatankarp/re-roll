package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.toSize
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theFightWithTheChiefAt
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's first turn in the fight on the road as the old game recorded it: a fighter picked on the board
// by a click or a tap, and the pick put away by the same again or by the board anywhere else.
@OptIn(ExperimentalTestApi::class)
class BoardPickingTest {
    private val theFight = theOldRoadOn(Page.of(aWalkInTheFight()))

    private val theBoard = requireNotNull(theFight.page?.combat?.board)

    @Test
    fun `a click on the chief picks the chief`() = inADesktopWindow {
        // Given
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(theFight, onPickFighter = { picks += it }) }
        val expected = listOf<ActorId?>(THE_CHIEF)

        // When
        onNodeWithTag(BOARD).performMouseInput { click(middleOf(theBoard, THE_CHIEFS_SQUARE)) }
        waitForIdle()
        val actual = picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a click on the chief already picked puts the pick away`() = inADesktopWindow {
        // Given
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(theFight.copy(picked = THE_CHIEF), onPickFighter = { picks += it }) }
        val expected = listOf<ActorId?>(null)

        // When
        onNodeWithTag(BOARD).performMouseInput { click(middleOf(theBoard, THE_CHIEFS_SQUARE)) }
        waitForIdle()
        val actual = picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a click on a wall while the chief is picked puts the pick away`() = inADesktopWindow {
        // Given
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(theFight.copy(picked = THE_CHIEF), onPickFighter = { picks += it }) }
        val expected = listOf<ActorId?>(null)

        // When
        onNodeWithTag(BOARD).performMouseInput { click(middleOf(theBoard, Combat.Square(0, 0))) }
        waitForIdle()
        val actual = picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief pointed at and clicked keeps its shield on a desktop`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = 1

        // When
        onNodeWithTag(BOARD).performMouseInput {
            moveTo(middleOf(theBoard, THE_CHIEFS_SQUARE))
            click(middleOf(theBoard, THE_CHIEFS_SQUARE))
        }
        waitForIdle()
        val actual = onAllNodesWithContentDescription(HALF_COVER, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief picked shows its shield with no pointer over it`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight.copy(picked = THE_CHIEF)) }
        val expected = 1

        // When
        val actual = onAllNodesWithContentDescription(HALF_COVER, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a tap on the chiefs square beside its disc picks the chief`() = onAPhone {
        // Given
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(theFight, WidthClass.Phone, onPickFighter = { picks += it }) }
        fitted()
        val expected = listOf<ActorId?>(THE_CHIEF)

        // When
        onNodeWithTag(BOARD).performTouchInput { click(cornerOf(theBoard, THE_CHIEFS_SQUARE)) }
        waitForIdle()
        val actual = picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the chief picked stands on the board clear of its zoom buttons with the sheet pulled up`() = onAPhone {
        // Given
        setContent { aPlay(theFight.copy(picked = THE_CHIEF), WidthClass.Phone) }
        val expected = true

        // When
        waitForIdle()
        // Where the token is drawn, whether or not the board's edge cuts it off.
        val chief = onNodeWithContentDescription("$THE_CHIEFS_NAME, $HALF_COVER").fetchSemanticsNode().let { Rect(it.positionInRoot, it.size.toSize()) }
        val board = onNodeWithTag(BOARD).fetchSemanticsNode().boundsInRoot
        val buttons = listOf(ZOOM_IN, ZOOM_OUT, FIT).map { onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot }
        val actual = chief.intersect(board) == chief && buttons.none { it.overlaps(chief) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the zoom buttons stand in one row so a short board keeps its room`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val expected = 1

        // When
        val actual = listOf(ZOOM_IN, ZOOM_OUT, FIT).map { onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot.top }.distinct().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the chief picked at the roads foot stands clear of its zoom buttons drawn at the boards head`() = onAPhone {
        // Given
        val atTheFoot = theOldRoadOn(Page.of(aWalkInTheFight(combat = theFightWithTheChiefAt(AT_THE_ROADS_FOOT))))
        setContent { aPlay(atTheFoot.copy(picked = THE_CHIEF), WidthClass.Phone) }
        val expected = true

        // When
        waitForIdle()
        val chief = onNodeWithContentDescription("$THE_CHIEFS_NAME, $HALF_COVER").fetchSemanticsNode().let { Rect(it.positionInRoot, it.size.toSize()) }
        val board = onNodeWithTag(BOARD).fetchSemanticsNode().boundsInRoot
        val buttons = listOf(ZOOM_IN, ZOOM_OUT, FIT).map { onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot }
        val actual = chief.intersect(board) == chief && buttons.all { it.bottom < chief.top } && chief.center.y > board.center.y

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the zoom buttons stand in a column`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight.copy(picked = THE_CHIEF)) }
        val expected = 3

        // When
        val actual = listOf(ZOOM_IN, ZOOM_OUT, FIT).map { onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot.top }.distinct().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val THE_CHIEFS_SQUARE = Combat.Square(10, 7)
        val AT_THE_ROADS_FOOT = Combat.Square(12, 10)
        const val THE_CHIEFS_NAME = "Goblin Chief"
        const val HALF_COVER = "Half cover: +2 to AC and Dexterity saves"
    }
}
