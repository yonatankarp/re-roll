package com.yonatankarp.reroll.ui.board

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theFightOnABareGrid
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theRoadInAFog
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.BookTheme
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
    fun `a square never seen is drawn in its mottled parchment`() = inADesktopWindow {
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

    @Test
    fun `the fogs colours are an aged parchment mottled square by square and a sepia shade`() {
        // Given
        val expected = listOf(Color(236, 218, 180), Color(215, 197, 159), Color(58, 40, 20, 105))

        // When
        val actual = listOf(Battle.unseen(3, 5), Battle.unseen(0, 0), Battle.remembered)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `enter with the cursor on a corner in the fog aims sleep nowhere`() = inADesktopWindow {
        // Given
        val aimingSleep = theOldRoadOn(Page.of(aWalkInTheFight("combat-aiming")))
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(aimingSleep, onWalk = { walked += it }) }
        val expected = emptyList<Combat.Board.Spot>()

        // When
        onNodeWithTag(BOARD).requestFocus()
        waitForIdle()
        onNodeWithTag(BOARD).performKeyInput {
            repeat(CORNERWARD) {
                pressKey(Key.DirectionLeft)
                pressKey(Key.DirectionUp)
            }
            pressKey(Key.Enter)
        }
        waitForIdle()
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pointing at a corner in the fog shows no slip for it`() = inADesktopWindow {
        // Given
        val aimingSleep = theOldRoadOn(Page.of(aWalkInTheFight("combat-aiming")))
        val board = requireNotNull(aimingSleep.page?.combat?.board)
        val corner = board.spots.first { it.square == Combat.Square(0, 0) }
        setContent { aPlay(aimingSleep) }
        val expected = 0

        // When
        onNodeWithTag(BOARD).performMouseInput { moveTo(middleOf(board, corner.square)) }
        waitForIdle()
        val actual = onAllNodesWithContentDescription(corner.said).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heros token dragged into the fog walks nowhere`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-moving", theRoadInAFog()))), onWalk = { walked += it }) }
        val expected = emptyList<Combat.Square>()

        // When
        dragTheHeroOnto(NEVER_SEEN_SPOT)
        val actual = walked.map { it.square }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heros token dragged onto the road remembered walks there`() = inADesktopWindow {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-moving", theRoadInAFog()))), onWalk = { walked += it }) }
        val expected = listOf(REMEMBERED_SPOT)

        // When
        dragTheHeroOnto(REMEMBERED_SPOT)
        val actual = walked.map { it.square }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square the party sees now but has never had revealed is not taken`() {
        // Given
        val board = requireNotNull(theRoadInAFog().board)
        val fog = requireNotNull(board.fog)
        val seenButNotRevealed = Combat.Board(board.columns, board.rows, board.map, board.walls, board.ground, board.risky, board.spots, Combat.Board.Fog(fog.revealed - REMEMBERED_SPOT, fog.seen + REMEMBERED_SPOT))
        val expected = false

        // When
        val actual = REMEMBERED_SPOT in seenButNotRevealed.shownSpots.map { it.square }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square never seen is not hatched as risky`() = inADesktopWindow {
        // Given
        val fight = theRoadInAFog()
        val board = requireNotNull(fight.board)
        val unhatched = Combat.Board(board.columns, board.rows, board.map, board.walls, board.ground, emptySet(), board.spots, board.fog)
        var shown by mutableStateOf(fight)
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-moving", shown)))) }
        waitForIdle()
        val expected = onNodeWithTag(BOARD).captureToImage().toPixelMap().buffer.toList()

        // When
        shown = Combat(fight.title, fight.fighters, unhatched, fight.picking, fight.turn, fight.endTurn)
        waitForIdle()
        val actual = onNodeWithTag(BOARD).captureToImage().toPixelMap().buffer.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the board a square never seen is covered whole by its parchment`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-moving", theRoadInAFog())))) }
        waitForIdle()
        val expected = Battle.unseen(AMONG_THE_GOBLINS.x, AMONG_THE_GOBLINS.y).channels()

        // When
        val middle = middleOf(inAFog, AMONG_THE_GOBLINS)
        val actual = onNodeWithTag(BOARD).captureToImage().toPixelMap()[middle.x.toInt(), middle.y.toInt()].channels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `squares never seen hide the battle map and the grid lines between them alike`() = inADesktopWindow {
        // Given
        val map = requireNotNull(inAFog.map)
        val painted = ImageBitmap(map.crop.x + map.crop.width, map.crop.y + map.crop.height)
        var pictures by mutableStateOf(emptyMap<PicturePath, ImageBitmap>())
        setContent { BookTheme { FightBoard(inAFog, emptyList(), pictures, touched = false, ZoomKeys(), picked = null, onWalk = {}, onPick = {}, onPreview = {}) } }
        waitForIdle()
        val expected = pixelsAt(theGoblinsEnd(inAFog))

        // When
        pictures = mapOf(map.picture to painted)
        waitForIdle()
        val actual = pixelsAt(theGoblinsEnd(inAFog))

        // Then
        assertEquals(expected, actual)
    }

    // Every point from the middle of the square at 12 across and 3 down to that at 14 across and 6 down, all never seen,
    // the grid's lines between them among them.
    private fun ComposeUiTest.theGoblinsEnd(board: Combat.Board): List<Offset> {
        val from = middleOf(board, Combat.Square(12, 3))
        val to = middleOf(board, Combat.Square(14, 6))
        return (from.x.toInt()..to.x.toInt()).flatMap { x -> (from.y.toInt()..to.y.toInt()).map { y -> Offset(x.toFloat(), y.toFloat()) } }
    }

    private fun ComposeUiTest.dragTheHeroOnto(square: Combat.Square) {
        onNodeWithTag(BOARD).performMouseInput {
            val from = middleOf(inAFog, BY_THE_WIZARD)
            val to = middleOf(inAFog, square)
            moveTo(from)
            press()
            (1..STEPS).forEach { moveTo(from + (to - from) * (it / STEPS.toFloat())) }
            release()
        }
        waitForIdle()
    }

    private fun ComposeUiTest.pixelsAt(points: List<Offset>): List<Color> =
        onNodeWithTag(BOARD).captureToImage().toPixelMap().let { pixels -> points.map { pixels[it.x.toInt(), it.y.toInt()] } }

    private fun Color.channels(): List<Int> = listOf(red, green, blue, alpha).map { (it * 255 + 0.5f).toInt() }

    private fun Color.alphaOf(): Int = (alpha * 255 + 0.5f).toInt()

    private companion object {
        val BY_THE_WIZARD = Combat.Square(5, 4)
        val BEHIND_ON_THE_ROAD = Combat.Square(9, 4)
        val AMONG_THE_GOBLINS = Combat.Square(12, 4)
        val REMEMBERED_SPOT = Combat.Square(9, 7)
        val NEVER_SEEN_SPOT = Combat.Square(10, 8)
        const val CORNERWARD = 16
        const val STEPS = 10
    }
}
