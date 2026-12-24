package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

// A square of half cover and one of three-quarters cover, each alone on a bare board, edged in the brass of the board's
// marks, never in the brown of the book's cover (#272).
@OptIn(ExperimentalTestApi::class)
class CoverSquareTest {
    private val scheme = Scheme.Light

    /** Whether the edge of the square of [kind], drawn alone, is in brass, and whether it is in the cover's brown. */
    private fun ComposeUiTest.coloursOf(kind: Combat.Board.Ground.Kind): Pair<Boolean, Boolean> {
        val board = Combat.Board(1, 1, null, emptySet(), listOf(Combat.Board.Ground(Combat.Square(0, 0), kind)), emptySet())
        setContent {
            // Drawn dense enough that the thinnest edge covers whole pixels in its own colour.
            CompositionLocalProvider(LocalDensity provides Density(DENSITY)) {
                Canvas(Modifier.size(SQUARE).testTag(TAG)) { drawBoard(board, null, Framing.View(size.width, Offset.Zero), scheme) }
            }
        }
        val drawn = onNodeWithTag(TAG).captureToImage().toPixelMap()
        // Halfway along the top, inside the edge and below the grid line over it, where the edge's colour is drawn alone.
        val edge = drawn[drawn.width / 2, (Battle.markLine.value * DENSITY * INSIDE).toInt()]
        return edge.near(scheme.brassDeep) to edge.near(scheme.cover)
    }

    private fun Color.near(other: Color): Boolean =
        abs(red - other.red) < CLOSE && abs(green - other.green) < CLOSE && abs(blue - other.blue) < CLOSE

    @Test
    fun `a square of half cover is edged in brass and not in the cover's brown`() = inADesktopWindow {
        // Given
        val expected = true to false

        // When
        val actual = coloursOf(Combat.Board.Ground.Kind.HalfCover)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square of three-quarters cover is edged in brass and not in the cover's brown`() = inADesktopWindow {
        // Given
        val expected = true to false

        // When
        val actual = coloursOf(Combat.Board.Ground.Kind.ThreeQuartersCover)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val TAG = "square"
        val SQUARE = 48.dp
        const val DENSITY = 4f

        /** How far into the thinnest edge it is read, as a share of its width: past the grid line's half over it. */
        const val INSIDE = 0.75f

        /** How near a pixel's channels are to a colour to be it, antialiasing aside. */
        const val CLOSE = 0.04f
    }
}
