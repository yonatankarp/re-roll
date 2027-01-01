package com.yonatankarp.reroll.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.board.ZOOM_IN
import com.yonatankarp.reroll.ui.board.middleOf
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.PAST_THE_CHIEF
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_ATTACK_IS_LOST
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aRetargetOnTheRoad
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theFightOnABareGrid
import com.yonatankarp.reroll.ui.fixtures.theFightWithAWarband
import com.yonatankarp.reroll.ui.fixtures.theFightWithReachWarnings
import com.yonatankarp.reroll.ui.fixtures.theLightBesideDimAndWater
import com.yonatankarp.reroll.ui.fixtures.theRoadInAFog
import com.yonatankarp.reroll.ui.fixtures.theRoadWithTheGate
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.table.MORE_ABOUT
import kotlin.test.Test

/**
 * The goblin ambush's fight on the road as recorded, begun from the shelf so the game is drawn whole,
 * as pictures at a desktop's 1280 by 800 and a phone's 400 by 860: the board on the road's battle map with the squares
 * that give the chief an Opportunity Attack, the same fight on a bare grid with its walls, the wizard's Light making
 * its squares lit, and on a bare grid beside a strip of dim light and a pool of shallow water, rippled and stippled
 * apart (fitted whole on a phone), the roadside map's gate shut and open (fitted whole on a phone, where the board
 * opens zoomed on the hero), a warband making the turn order longer than the page, and the board zoomed in two
 * notches and, on a phone, which opens zoomed, fitted whole; the route and its cost to a square pointed at or tapped
 * once, red where it gives the chief an Opportunity Attack, and there the warning that he
 * may strike on the slip; the chief pointed at or tapped, its reach and its cover
 * shown; and the squares offered once Move asks where to; the chief clicked or tapped, the actions narrowed to those
 * aimed at it; the goblin warrior out of reach, and the goblins once no attack is left; the keyboard's cursor on the
 * chief; and the phone's sheet of actions pulled up; and Move asking where to in a fog, the road behind remembered and
 * the goblins' end never seen; a lost attack asked where it goes, the foes it may go to washed, one pointed at or
 * tapped once; and a lost attack's line on the phone's sheet; and a row's detail opened on its disclosure. Each is
 * compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class FightPicturesTest {
    @Test
    fun `the fight on the road map on a desktop`() = inADesktopWindow { pictured("fight-map-desktop", aWalkInTheFight()) }

    @Test
    fun `the fight on the road map on a phone`() = onAPhone { pictured("fight-map-phone", aWalkInTheFight()) }

    @Test
    fun `the fight on a bare grid on a desktop`() = inADesktopWindow { pictured("fight-bare-grid-desktop", aWalkInTheFight(combat = theFightOnABareGrid())) }

    @Test
    fun `the fight on a bare grid on a phone`() = onAPhone { pictured("fight-bare-grid-phone", aWalkInTheFight(combat = theFightOnABareGrid())) }

    @Test
    fun `the road's gate shut on a desktop`() = inADesktopWindow { pictured("fight-gate-shut-desktop", aWalkInTheFight(combat = theRoadWithTheGate(Combat.Board.Ground.Kind.ClosedDoor))) }

    @Test
    fun `the road's gate shut fitted whole on a phone`() = onAPhone {
        pictured("fight-gate-shut-phone", aWalkInTheFight(combat = theRoadWithTheGate(Combat.Board.Ground.Kind.ClosedDoor))) { press("Fit the map") }
    }

    @Test
    fun `the road's gate open on a desktop`() = inADesktopWindow { pictured("fight-gate-open-desktop", aWalkInTheFight(combat = theRoadWithTheGate(Combat.Board.Ground.Kind.OpenDoor))) }

    @Test
    fun `the road's gate open fitted whole on a phone`() = onAPhone {
        pictured("fight-gate-open-phone", aWalkInTheFight(combat = theRoadWithTheGate(Combat.Board.Ground.Kind.OpenDoor))) { press("Fit the map") }
    }

    @Test
    fun `the wizard's light on a desktop`() = inADesktopWindow { pictured("fight-lit-desktop", aWalkInTheFight("combat-lit")) }

    @Test
    fun `the wizard's light on a phone`() = onAPhone { pictured("fight-lit-phone", aWalkInTheFight("combat-lit")) }

    @Test
    fun `bright light beside dim light and shallow water on a desktop`() =
        inADesktopWindow { pictured("fight-light-and-water-desktop", aWalkInTheFight("combat-lit", theLightBesideDimAndWater())) }

    @Test
    fun `bright light beside dim light and shallow water fitted whole on a phone`() =
        onAPhone { pictured("fight-light-and-water-phone", aWalkInTheFight("combat-lit", theLightBesideDimAndWater())) { press("Fit the map") } }

    @Test
    fun `the wizard's turn once ten feet are walked on a desktop`() = inADesktopWindow { pictured("fight-walked-desktop", aWalkInTheFight("combat-walked")) }

    @Test
    fun `the wizard's turn once ten feet are walked on a phone`() = onAPhone { pictured("fight-walked-phone", aWalkInTheFight("combat-walked")) }

    @Test
    fun `a long turn order on a desktop`() = inADesktopWindow { pictured("fight-warband-desktop", aWalkInTheFight(combat = theFightWithAWarband())) }

    @Test
    fun `a long turn order on a phone`() = onAPhone { pictured("fight-warband-phone", aWalkInTheFight(combat = theFightWithAWarband())) }

    @Test
    fun `the board zoomed in on a desktop`() = inADesktopWindow { pictured("fight-zoomed-desktop", aWalkInTheFight()) { press("Zoom in", times = 2) } }

    @Test
    fun `the board zoomed in on a phone`() = onAPhone { pictured("fight-zoomed-phone", aWalkInTheFight()) { press("Zoom in", times = 2) } }

    @Test
    fun `the board fitted whole on a phone`() = onAPhone { pictured("fight-fitted-phone", aWalkInTheFight()) { press("Fit the map") } }

    @Test
    fun `the route to the pines pointed at on a desktop`() = inADesktopWindow {
        pictured("fight-route-desktop", aWalkInTheFight(), away = false) { pointAt(Combat.Square(4, 0)) }
    }

    @Test
    fun `a route that gives the chief an opportunity attack pointed at on a desktop`() = inADesktopWindow {
        pictured("fight-risky-route-desktop", aWalkInTheFight(), away = false) { pointAt(Combat.Square(11, 9)) }
    }

    @Test
    fun `a walk out of the chief's reach pointed at on a desktop warns that he may strike`() = inADesktopWindow {
        pictured("fight-reach-warning-desktop", aWalkInTheFight(combat = theFightWithReachWarnings()), away = false) { pointAt(PAST_THE_CHIEF) }
    }

    @Test
    fun `a walk out of the chief's reach tapped once on a phone warns that he may strike`() = onAPhone {
        pictured("fight-reach-warning-phone", aWalkInTheFight(combat = theFightWithReachWarnings())) {
            // Fitted whole the zoom row stands over the square; a notch in, it moves to the other corner.
            press("Fit the map")
            press(ZOOM_IN)
            val board = requireNotNull(theFightWithReachWarnings().board)
            onNodeWithTag(BOARD).performTouchInput { click(middleOf(board, PAST_THE_CHIEF, zoomedIn = true)) }
            waitForIdle()
        }
    }

    @Test
    fun `a square past the wizard tapped once on a phone`() = onAPhone {
        pictured("fight-route-phone", aWalkInTheFight()) { tapAway(columns = 2, rows = -2) }
    }

    @Test
    fun `the chief pointed at on a desktop shows its reach and its cover`() = inADesktopWindow {
        pictured("fight-chief-desktop", aWalkInTheFight(), away = false) { pointAt(THE_CHIEFS_SQUARE) }
    }

    @Test
    fun `the chief tapped on a phone shows its reach and its cover and pulls up the sheet narrowed to the actions aimed at it`() = onAPhone {
        pictured("fight-chief-phone", aWalkInTheFight()) {
            press("Fit the map")
            onNodeWithTag(BOARD).performTouchInput { click(fittedMiddleOf(THE_CHIEFS_SQUARE)) }
            waitForIdle()
        }
    }

    @Test
    fun `the chief clicked on a desktop narrows the actions to those aimed at it`() = inADesktopWindow {
        pictured("fight-chief-picked-desktop", aWalkInTheFight()) {
            onNodeWithTag(BOARD).performMouseInput { click(fittedMiddleOf(THE_CHIEFS_SQUARE)) }
            waitForIdle()
        }
    }

    @Test
    fun `the goblin warrior clicked on a desktop says it is out of reach`() = inADesktopWindow {
        pictured("fight-out-of-reach-desktop", aWalkInTheFight()) {
            onNodeWithTag(BOARD).performMouseInput { click(fittedMiddleOf(THE_WARRIORS_SQUARE)) }
            waitForIdle()
        }
    }

    @Test
    fun `the goblins clicked once the wizard has cast says no attack is left`() = inADesktopWindow {
        pictured("fight-no-attack-left-desktop", aWalkInTheFight("combat-lit")) {
            onNodeWithTag(BOARD).performMouseInput { click(fittedMiddleOf(THE_CHIEFS_SQUARE)) }
            waitForIdle()
        }
    }

    @Test
    fun `the keyboard's cursor moved onto the chief on a desktop`() = inADesktopWindow {
        pictured("fight-cursor-desktop", aWalkInTheFight()) {
            onNodeWithTag(BOARD).requestFocus()
            onNodeWithTag(BOARD).performKeyInput {
                repeat(5) { pressKey(Key.DirectionRight) }
                repeat(3) { pressKey(Key.DirectionDown) }
            }
            waitForIdle()
        }
    }

    @Test
    fun `the sheet of actions pulled up on a phone`() = onAPhone {
        pictured("fight-sheet-raised-phone", aWalkInTheFight()) { press(RAISE_ACTIONS) }
    }

    @Test
    fun `the actions as figured rows on a desktop, one row's detail opened`() = inADesktopWindow {
        pictured("fight-figures-desktop", aWalkInTheFight()) {
            onNodeWithContentDescription("$MORE_ABOUT Fire Bolt").performClick()
            waitForIdle()
        }
    }

    @Test
    fun `the actions as figured rows on a phone, one row's detail opened`() = onAPhone {
        pictured("fight-figures-phone", aWalkInTheFight()) {
            press(RAISE_ACTIONS)
            onNodeWithContentDescription("$MORE_ABOUT Fire Bolt").performScrollTo().performClick()
            waitForIdle()
        }
    }

    @Test
    fun `asked where to move on a desktop`() = inADesktopWindow { pictured("fight-moving-desktop", aWalkInTheFight("combat-moving")) }

    @Test
    fun `asked where to move on a phone`() = onAPhone { pictured("fight-moving-phone", aWalkInTheFight("combat-moving")) }

    @Test
    fun `asked where to move in a fog on a desktop`() = inADesktopWindow { pictured("fight-fog-desktop", aWalkInTheFight("combat-moving", theRoadInAFog())) }

    @Test
    fun `asked where to move in a fog fitted whole on a phone`() = onAPhone { pictured("fight-fog-phone", aWalkInTheFight("combat-moving", theRoadInAFog())) { press("Fit the map") } }

    @Test
    fun `one dart of magic missile aimed at the chief on a desktop`() = inADesktopWindow { pictured("fight-picking-desktop", aWalkInTheFight("combat-picking")) }

    @Test
    fun `every dart of magic missile aimed at the chief on a desktop`() = inADesktopWindow { pictured("fight-picked-desktop", aWalkInTheFight("combat-picked")) }

    @Test
    fun `every dart of magic missile aimed at the chief on a phone`() = onAPhone { pictured("fight-picked-phone", aWalkInTheFight("combat-picked")) }

    @Test
    fun `sleep aimed at the chief pointed at on a desktop`() = inADesktopWindow {
        pictured("fight-aiming-desktop", aWalkInTheFight("combat-aiming"), away = false) { pointAt(THE_CHIEFS_SQUARE) }
    }

    @Test
    fun `sleep aimed at the chief tapped once on a phone`() = onAPhone {
        pictured("fight-aiming-phone", aWalkInTheFight("combat-aiming")) {
            press("Fit the map")
            onNodeWithTag(BOARD).performTouchInput { click(fittedMiddleOf(THE_CHIEFS_SQUARE)) }
            waitForIdle()
        }
    }

    @Test
    fun `the keyboard's cursor moved past the edge of a zoomed board on a phone`() = onAPhone {
        pictured("fight-cursor-zoomed-phone", aWalkInTheFight()) {
            onNodeWithTag(BOARD).requestFocus()
            onNodeWithTag(BOARD).performKeyInput { repeat(10) { pressKey(Key.DirectionRight) } }
            waitForIdle()
        }
    }

    @Test
    fun `asked where a lost attack goes on a desktop, the foes it may go to washed on the board`() = inADesktopWindow {
        pictured("fight-retarget-desktop", aRetargetOnTheRoad())
    }

    @Test
    fun `the second goblin warrior pointed at while a lost attack is asked where it goes on a desktop`() = inADesktopWindow {
        pictured("fight-retarget-pointed-desktop", aRetargetOnTheRoad(), away = false) { pointAt(THE_SECOND_WARRIORS_SQUARE) }
    }

    @Test
    fun `asked where a lost attack goes on a phone`() = onAPhone { pictured("fight-retarget-phone", aRetargetOnTheRoad()) { press("Fit the map") } }

    @Test
    fun `the second goblin warrior tapped once while a lost attack is asked where it goes on a phone`() = onAPhone {
        pictured("fight-retarget-tapped-phone", aRetargetOnTheRoad()) {
            press("Fit the map")
            onNodeWithTag(BOARD).performTouchInput { click(fittedMiddleOf(THE_SECOND_WARRIORS_SQUARE)) }
            waitForIdle()
        }
    }

    @Test
    fun `a lost attack told on the phone's sheet under whose turn it is`() = onAPhone {
        pictured("fight-lost-attack-phone", aWalkInTheFight("combat-walked", told = listOf(THE_ATTACK_IS_LOST)))
    }

    private fun ComposeUiTest.pictured(expected: String, walk: Session, away: Boolean = true, there: ComposeUiTest.() -> Unit = {}) {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsAt(walk) }) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithContentDescription(JOURNAL).fetchSemanticsNodes().isNotEmpty() }
        there()
        if (away) pointerAway()

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private fun ComposeUiTest.press(description: String, times: Int = 1) {
        repeat(times) {
            onNodeWithContentDescription(description).performClick()
            waitForIdle()
        }
    }

    /** Takes the pointer off whatever it last pressed, so no control is drawn as hovered in the picture. */
    private fun ComposeUiTest.pointerAway() {
        onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(Offset.Zero) }
        waitForIdle()
    }

    /** Rests the mouse on [square] of the board fitted whole, as a desktop opens it. */
    private fun ComposeUiTest.pointAt(square: Combat.Square) {
        onNodeWithTag(BOARD).performMouseInput { moveTo(fittedMiddleOf(square)) }
        waitForIdle()
    }

    /** Taps the square [columns] across and [rows] down from the wizard's, as a phone opens the board around it a fingertip a square. */
    private fun ComposeUiTest.tapAway(columns: Int, rows: Int) {
        onNodeWithTag(BOARD).performTouchInput {
            val side = Battle.leastSquare.toPx()
            click(center + Offset(columns * side, rows * side))
        }
        waitForIdle()
    }

    /** Where [square]'s middle is drawn on the road's board fitted whole, in the board's own pixels. */
    private fun ComposeUiTest.fittedMiddleOf(square: Combat.Square): Offset {
        val size = onNodeWithTag(BOARD).fetchSemanticsNode().size
        val side = minOf(size.width.toFloat() / ROAD_COLUMNS, size.height.toFloat() / ROAD_ROWS)
        val corner = Offset((size.width - side * ROAD_COLUMNS) / 2, (size.height - side * ROAD_ROWS) / 2)
        return corner + Offset((square.x + 0.5f) * side, (square.y + 0.5f) * side)
    }

    private companion object {
        val THE_CHIEFS_SQUARE = Combat.Square(10, 7)
        val THE_WARRIORS_SQUARE = Combat.Square(10, 2)
        const val RAISE_ACTIONS = "Pull up the actions"
        const val ROAD_COLUMNS = 16
        const val ROAD_ROWS = 11

        /** Where the second goblin warrior stands in [aRetargetOnTheRoad], come out of the pines. */
        val THE_SECOND_WARRIORS_SQUARE = Combat.Square(3, 3)
    }
}
