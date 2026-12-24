package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import kotlin.test.Test
import kotlin.test.assertEquals

// A square of shallow water and one in dim light, each alone on a bare board and read in greyscale, so they are told apart
// by their pattern and not by colour (#391): water's ripples run across the whole square, dim light's stipple is dots.
@OptIn(ExperimentalTestApi::class)
class WaterAndDimSquareTest {
    private val scheme = Scheme.Light

    /**
     * The marks over the square of [kind], drawn alone and read in greyscale: each patch of pixels darker than the
     * square's own fill, as how wide it runs, inside the grid lines.
     */
    private fun ComposeUiTest.marksOf(kind: Combat.Board.Ground.Kind): List<Int> {
        val board = Combat.Board(1, 1, null, emptySet(), listOf(Combat.Board.Ground(Combat.Square(0, 0), kind)), emptySet())
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY)) {
                Canvas(Modifier.size(SQUARE).testTag(TAG)) { drawBoard(board, null, Framing.View(size.width, Offset.Zero), scheme) }
            }
        }
        val drawn = onNodeWithTag(TAG).captureToImage().toPixelMap()
        val margin = (Battle.gridLine.value * DENSITY * 2).toInt()
        val inside = drawn.width - 2 * margin
        val grey = List(inside) { y -> List(inside) { x -> drawn[x + margin, y + margin].run { 0.299f * red + 0.587f * green + 0.114f * blue } } }
        val fill = grey.flatten().sorted()[inside * inside / 2]
        val marked = grey.map { row -> row.map { it < fill - DARKER }.toMutableList() }
        return buildList {
            for (y in 0 until inside) for (x in 0 until inside) if (marked[y][x]) add(widthOfPatchAt(marked, x, y))
        }
    }

    /** How wide the patch of marked pixels that holds [x], [y] runs, clearing it so it is counted once. */
    private fun widthOfPatchAt(marked: List<MutableList<Boolean>>, x: Int, y: Int): Int {
        val open = ArrayDeque(listOf(x to y))
        marked[y][x] = false
        var least = x
        var most = x
        while (open.isNotEmpty()) {
            val (atX, atY) = open.removeFirst()
            least = minOf(least, atX)
            most = maxOf(most, atX)
            for ((nextX, nextY) in listOf(atX + 1 to atY, atX - 1 to atY, atX to atY + 1, atX to atY - 1)) {
                if (nextY in marked.indices && nextX in marked[nextY].indices && marked[nextY][nextX]) {
                    marked[nextY][nextX] = false
                    open.add(nextX to nextY)
                }
            }
        }
        return most - least + 1
    }

    private val across = ((SQUARE.value - Battle.gridLine.value * 4) * DENSITY).toInt()
    private val dotAcross = (Battle.stipple.value * DENSITY).toInt()

    @Test
    fun `shallow water is crossed by ripples running the whole square in greyscale`() = inADesktopWindow {
        // Given
        val expected = List((SQUARE / Battle.hatch).toInt()) { across }

        // When
        val actual = marksOf(Combat.Board.Ground.Kind.Water)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dim light is stippled with dots each narrower than the space between them in greyscale`() = inADesktopWindow {
        // Given
        val expected = true to true

        // When
        val marks = marksOf(Combat.Board.Ground.Kind.Dim)
        val actual = (marks.size >= DOTS_AT_LEAST) to marks.all { it < dotAcross }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val TAG = "square"
        val SQUARE = 48.dp
        const val DENSITY = 4f

        /** How much darker than a square's fill a pixel is, in greyscale, to be a mark on it, antialiasing aside. */
        const val DARKER = 0.08f

        /** The fewest dots a stippled square of [SQUARE] shows inside its grid lines: nine rows, of eight dots or more. */
        const val DOTS_AT_LEAST = 72
    }
}
