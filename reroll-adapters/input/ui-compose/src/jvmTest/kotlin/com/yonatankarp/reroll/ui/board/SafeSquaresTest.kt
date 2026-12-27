package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.test.Test
import kotlin.test.assertEquals

// Corin Vale's turn beside the goblin chief, as the goblin ambush recorded it while Lys lay dying: nearly every square
// in reach takes him out of the chief's reach and gives the chief an Opportunity Attack, so the few that keep him in it
// are the ones marked. On the first turn, far from any foe, the few risky squares are hatched as before.
@OptIn(ExperimentalTestApi::class)
class SafeSquaresTest {
    private val besideTheChief = RecordedView.of("combat-dying").combat.board!!
    private val farFromTheFoes = RecordedView.of("combat-first-turn").combat.board!!

    @Test
    fun `beside the chief the squares marked are those in reach that keep corin in the chiefs reach`() {
        // Given
        val expected = listOf(Combat.Square(6, 2), Combat.Square(7, 2), Combat.Square(5, 3), Combat.Square(7, 3), Combat.Square(6, 4), Combat.Square(7, 4))

        // When
        val actual = besideTheChief.safeSquares

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where exactly half the squares in reach are risky they are hatched, not the safe ones marked`() {
        // Given
        val walks = besideTheChief.spots.filter { it.cost != null }.map { it.square }
        val halfRisky = with(besideTheChief) { Combat.Board(columns, rows, map, walls, ground, walks.take(walks.size / 2).toSet(), spots, fog) }
        val expected: List<Combat.Square>? = null

        // When
        val actual = halfRisky.safeSquares

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where one more than half the squares in reach are risky the safe ones are marked`() {
        // Given
        val walks = besideTheChief.spots.filter { it.cost != null }.map { it.square }
        val overHalfRisky = with(besideTheChief) { Combat.Board(columns, rows, map, walls, ground, walks.take(walks.size / 2 + 1).toSet(), spots, fog) }
        val expected = walks.drop(walks.size / 2 + 1)

        // When
        val actual = overHalfRisky.safeSquares

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `far from the foes no safe square is marked in place of the risky ones`() {
        // Given
        val expected: List<Combat.Square>? = null

        // When
        val actual = farFromTheFoes.safeSquares

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside the chief the key names the safe squares and not the risky`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Legend(besideTheChief, "Corin Vale") } }
        val expected = mapOf(SAFE to 1, RISKY to 0)

        // When
        val actual = counted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `far from the foes the key names the risky squares and not the safe`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Legend(farFromTheFoes, "Corin Vale") } }
        val expected = mapOf(SAFE to 0, RISKY to 1)

        // When
        val actual = counted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside the chief the board dots the safe squares middles and hatches none of the risky`() = inADesktopWindow {
        // Given
        setContent {
            BookTheme {
                Canvas(Modifier.size(SIDE * besideTheChief.columns, SIDE * besideTheChief.rows).testTag(TAG)) {
                    drawBoard(besideTheChief, null, Framing.View(SIDE.toPx(), Offset.Zero), Scheme.Light)
                }
            }
        }
        val expected = true to false

        // When
        val drawn = onNodeWithTag(TAG).captureToImage().toPixelMap()
        val side = drawn.width / besideTheChief.columns
        val dotted = drawn[SAFE_ONE.x * side + side / 2, SAFE_ONE.y * side + side / 2].luminance() < DARK
        val hatched = (0 until side).any { across -> drawn[RISKY_ONE.x * side + across, RISKY_ONE.y * side + side / 2].red > drawn[RISKY_ONE.x * side + across, RISKY_ONE.y * side + side / 2].green + REDDER }
        val actual = dotted to hatched

        // Then
        assertEquals(expected, actual)
    }

    /** How often the key names the safe squares and the risky ones. */
    private companion object {
        const val TAG = "board"
        val SIDE = 24.dp

        /** A square in reach that keeps Corin in the chief's reach, and one that takes him out of it. */
        val SAFE_ONE = Combat.Square(6, 2)
        val RISKY_ONE = Combat.Square(2, 7)

        /** Darker than the bare page: the dot's ink. */
        const val DARK = 0.5f

        /** How much redder than green a pixel of the risky hatching is. */
        const val REDDER = 0.15f
    }

    private fun ComposeUiTest.counted(): Map<String, Int> = listOf(SAFE, RISKY).associateWith { onAllNodesWithText(it).fetchSemanticsNodes().size }
}
