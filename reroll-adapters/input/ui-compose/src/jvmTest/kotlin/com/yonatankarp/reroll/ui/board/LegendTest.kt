package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theLightBesideDimAndWater
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theRoadWithTheGate
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The key to the marks on the road's board as recorded: the squares the wizard can walk to, difficult ground, half
// cover and the squares that give a foe an Opportunity Attack, and once the wizard has cast Light, its bright light
// too, named beside dim light.
@OptIn(ExperimentalTestApi::class)
class LegendTest {
    @Test
    fun `the legend names the road's shut gate a closed door and no other door`() = inADesktopWindow {
        // Given
        setContent { BookTheme(false) { Legend(requireNotNull(theRoadWithTheGate(Combat.Board.Ground.Kind.ClosedDoor).board), CORIN_VALE) } }
        val expected = listOf(1, 0, 0)

        // When
        val actual = DOORS.map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the legend names the road's open gate an open door and no other door`() = inADesktopWindow {
        // Given
        setContent { BookTheme(false) { Legend(requireNotNull(theRoadWithTheGate(Combat.Board.Ground.Kind.OpenDoor).board), CORIN_VALE) } }
        val expected = listOf(0, 1, 0)

        // When
        val actual = DOORS.map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the legend names the road's locked gate a locked door and no other door`() = inADesktopWindow {
        // Given
        setContent { BookTheme(false) { Legend(requireNotNull(theRoadWithTheGate(Combat.Board.Ground.Kind.LockedDoor).board), CORIN_VALE) } }
        val expected = listOf(0, 0, 1)

        // When
        val actual = DOORS.map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the legend names only the marks the road has`() = inADesktopWindow {
        // Given
        setContent { BookTheme(false) { Legend(requireNotNull(RecordedView.of("combat-first-turn").combat.board), CORIN_VALE) } }
        val expected = listOf(1, 1, 1, 0, 0, 0, 0, 0)

        // When
        val actual = EVERY_MARK.map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the wizards turn the legend names the squares corin vale can reach`() = inADesktopWindow {
        // Given
        setContent { BookTheme(false) { Legend(requireNotNull(RecordedView.of("combat-first-turn").combat.board), CORIN_VALE) } }
        val expected = 1

        // When
        val actual = onAllNodesWithText(CORIN_VALE_CAN_REACH).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while sleep is aimed the legend names no squares to reach as none is walked to`() = inADesktopWindow {
        // Given
        setContent { BookTheme(false) { Legend(requireNotNull(RecordedView.of("combat-aiming").combat.board), CORIN_VALE) } }
        val expected = 0

        // When
        val actual = onAllNodesWithText(CORIN_VALE_CAN_REACH).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board with no risky square names no opportunity attack`() = inADesktopWindow {
        // Given
        val road = requireNotNull(RecordedView.of("combat-first-turn").combat.board)
        val safe = Combat.Board(road.columns, road.rows, road.map, road.walls, road.ground, risky = emptySet())
        setContent { BookTheme(false) { Legend(safe, CORIN_VALE) } }
        val expected = 0

        // When
        val actual = onAllNodesWithText(RISKY).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once light is cast the legend names its lit squares as bright light`() = inADesktopWindow {
        // Given
        setContent { BookTheme(false) { Legend(requireNotNull(RecordedView.of("combat-lit").combat.board), CORIN_VALE) } }
        val expected = 1

        // When
        val actual = onAllNodesWithText(LIT).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `before light is cast the legend names no bright light`() = inADesktopWindow {
        // Given
        setContent { BookTheme(false) { Legend(requireNotNull(RecordedView.of("combat-first-turn").combat.board), CORIN_VALE) } }
        val expected = 0

        // When
        val actual = onAllNodesWithText(LIT).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the legend names bright light beside dim light, after the water`() = inADesktopWindow {
        // Given
        setContent { BookTheme(false) { Legend(requireNotNull(theLightBesideDimAndWater().board), null) } }
        val expected = listOf(RISKY, "Difficult terrain", "Half cover", "Water", LIT, "Dim light")

        // When
        val actual = EVERY_MARK.plus(LIT).filter { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
            .sortedWith(compareBy({ onNodeWithText(it).getBoundsInRoot().top }, { onNodeWithText(it).getBoundsInRoot().left }))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the sheet keeps its room for the actions with no legend`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight())), WidthClass.Phone) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(RISKY).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** What the legend calls a door: closed, open and locked. */
        val DOORS = listOf("Closed door", "Open door", "Locked door")

        const val CORIN_VALE = "Corin Vale"
        const val CORIN_VALE_CAN_REACH = "Corin Vale can reach"
        val EVERY_MARK = listOf(RISKY, "Difficult terrain", "Half cover", "Three-quarters cover", "Dim light", "Darkness", "Water", "Closed door")
    }
}
