package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theRoadWithTheGate
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road on a phone with the roadside gate shut across the gap in the pines at the board's bottom right,
// where the zoom buttons would stand with no door there.
@OptIn(ExperimentalTestApi::class)
class DoorClearOfZoomsTest {
    @Test
    fun `on a phone the zoom buttons leave the gate in the board's corner in view`() = onAPhone {
        // Given
        val gated = theRoadWithTheGate(Combat.Board.Ground.Kind.ClosedDoor)
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = gated))), WidthClass.Phone) }
        fitted()
        val board = onNodeWithTag(BOARD).fetchSemanticsNode().boundsInRoot.topLeft
        val gate = THE_GATE.map { board + middleOf(requireNotNull(gated.board), it) }
        val expected = true

        // When
        val buttons = listOf(ZOOM_IN, ZOOM_OUT, FIT).map { onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot }
        val actual = gate.none { square -> buttons.any { it.contains(square) } }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_GATE = listOf(Combat.Square(11, 10), Combat.Square(12, 10))
    }
}
