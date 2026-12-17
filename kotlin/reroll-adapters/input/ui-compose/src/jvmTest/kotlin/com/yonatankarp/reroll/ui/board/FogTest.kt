package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theFightOnABareGrid
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theRoadInAFog
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The fog over the road (its pictures made in a window, which brings Compose's graphics): as recorded the party sees all of it but six corners among the trees, never seen; in the
// test-made fog it sees round the wizard, remembers the road behind and has never seen the goblins' end of it.
@OptIn(ExperimentalTestApi::class)
class FogTest {
    private val inAFog = requireNotNull(theRoadInAFog().board)

    @Test
    fun `on a board with no fog every square shows as it is`() {
        // Given
        val board = requireNotNull(theFightOnABareGrid().board)
        val expected = setOf(Sight.Clear)

        // When
        val actual = (0 until board.rows).flatMap { y -> (0 until board.columns).map { x -> board.sightOf(Combat.Square(x, y)) } }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square the party sees now shows as it is one it saw once as it was and one it never saw not at all`() {
        // Given
        val expected = listOf(Sight.Clear, Sight.Remembered, Sight.Hidden)

        // When
        val actual = listOf(BY_THE_WIZARD, BEHIND_ON_THE_ROAD, AMONG_THE_GOBLINS).map(inAFog::sightOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the six corners among the trees are left out of the squares sleep is aimed at on the board`() {
        // Given
        val board = requireNotNull(RecordedView.of("combat-aiming").combat.board)
        val expected = setOf(Combat.Square(0, 0), Combat.Square(0, 10), Combat.Square(14, 10), Combat.Square(15, 0), Combat.Square(15, 9), Combat.Square(15, 10))

        // When
        val actual = (board.spots - board.shownSpots.toSet()).map { it.square }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square remembered still answers where to move but one never seen does not`() {
        // Given
        val expected = listOf(true, false)

        // When
        val shown = inAFog.shownSpots.map { it.square }
        val actual = listOf(REMEMBERED_SPOT, NEVER_SEEN_SPOT).map { it in shown }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fogs picture is clear where the party sees sepia where it saw once and parchment where it never saw`() = inADesktopWindow {
        // Given
        val expected = listOf(0, Battle.remembered.alphaOf(), 255)

        // When
        val pixels = requireNotNull(inAFog.fogPicture()).toPixelMap()
        val actual = listOf(BY_THE_WIZARD, BEHIND_ON_THE_ROAD, AMONG_THE_GOBLINS).map { pixels[it.x, it.y].alphaOf() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square never seen is drawn in the old boards mottled parchment`() = inADesktopWindow {
        // Given
        val expected = Battle.unseen(AMONG_THE_GOBLINS.x, AMONG_THE_GOBLINS.y)

        // When
        val actual = requireNotNull(inAFog.fogPicture()).toPixelMap()[AMONG_THE_GOBLINS.x, AMONG_THE_GOBLINS.y]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a click on a corner in the fog aims sleep nowhere`() = inADesktopWindow {
        // Given
        val aimingSleep = theOldRoadOn(Page.of(aWalkInTheFight("combat-aiming")))
        val board = requireNotNull(aimingSleep.page?.combat?.board)
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(aimingSleep, onWalk = { walked += it }) }
        val expected = emptyList<Combat.Board.Spot>()

        // When
        onNodeWithTag(BOARD).performMouseInput { click(middleOf(board, Combat.Square(0, 0))) }
        waitForIdle()
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    private fun Color.alphaOf(): Int = (alpha * 255 + 0.5f).toInt()

    private companion object {
        val BY_THE_WIZARD = Combat.Square(5, 4)
        val BEHIND_ON_THE_ROAD = Combat.Square(9, 4)
        val AMONG_THE_GOBLINS = Combat.Square(12, 4)
        val REMEMBERED_SPOT = Combat.Square(9, 7)
        val NEVER_SEEN_SPOT = Combat.Square(10, 8)
    }
}
