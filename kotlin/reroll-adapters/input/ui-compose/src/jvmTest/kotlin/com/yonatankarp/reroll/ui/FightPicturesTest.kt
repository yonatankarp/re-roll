package com.yonatankarp.reroll.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theFightOnABareGrid
import com.yonatankarp.reroll.ui.fixtures.theFightWithAWarband
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

/**
 * The goblin ambush's fight on the road as the old game recorded it, begun from the shelf so the game is drawn whole,
 * as pictures at a desktop's 1280 by 800 and a phone's 400 by 860: the board on the road's battle map with the squares
 * that give the chief an Opportunity Attack, the same fight on a bare grid with its walls, the wizard's Light making its
 * squares lit, a warband making the turn order longer than the page, and the board zoomed in two notches and, on a
 * phone, which opens zoomed, fitted whole. Each is compared with its committed picture when CI verifies.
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
    fun `the wizard's light on a desktop`() = inADesktopWindow { pictured("fight-lit-desktop", aWalkInTheFight("combat-lit")) }

    @Test
    fun `the wizard's light on a phone`() = onAPhone { pictured("fight-lit-phone", aWalkInTheFight("combat-lit")) }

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

    private fun DesktopComposeUiTest.pictured(expected: String, walk: Session, there: ComposeUiTest.() -> Unit = {}) {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsAt(walk) }) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithContentDescription(JOURNAL).fetchSemanticsNodes().isNotEmpty() }
        there()
        pointerAway()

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
}
