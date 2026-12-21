package com.yonatankarp.reroll.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.MAP
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.look.Battle
import kotlin.test.Test

/**
 * The goblin ambush's fight on the road as the old game recorded it, begun from the shelf so the game is drawn whole,
 * as pictures at a desktop's 1280 by 800 and a phone's 400 by 860: the phone's Map showing the board alone, and a square
 * tapped there bringing the sheet back with Confirm; and, once ten feet are walked, a square ten feet on pointed at on a
 * desktop, the movement it would spend striped on the bar. Each is compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class MapPicturesTest {
    @Test
    fun `the board alone on a phones map`() = onAPhone { pictured("fight-map-alone-phone", aWalkInTheFight()) { press(MAP) } }

    @Test
    fun `a square tapped once on a phones map brings back the sheet with confirm`() = onAPhone {
        pictured("fight-map-tapped-phone", aWalkInTheFight()) {
            press(MAP)
            onNodeWithTag(BOARD).performTouchInput {
                val side = Battle.leastSquare.toPx()
                click(center + Offset(2 * side, -2 * side))
            }
            waitForIdle()
        }
    }

    @Test
    fun `a square ten feet on pointed at once ten feet are walked on a desktop`() = inADesktopWindow {
        pictured("fight-walk-cost-desktop", aWalkInTheFight("combat-walked")) {
            onNodeWithTag(BOARD).performMouseInput { moveTo(fittedMiddleOf(TEN_FEET_ON)) }
            waitForIdle()
        }
    }

    private fun DesktopComposeUiTest.pictured(expected: String, walk: Session, there: ComposeUiTest.() -> Unit) {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsAt(walk) }) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithContentDescription(JOURNAL).fetchSemanticsNodes().isNotEmpty() }
        there()

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private fun ComposeUiTest.press(description: String) {
        onNodeWithContentDescription(description).performClick()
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
        val TEN_FEET_ON = Combat.Square(9, 4)
        const val ROAD_COLUMNS = 16
        const val ROAD_ROWS = 11
    }
}
