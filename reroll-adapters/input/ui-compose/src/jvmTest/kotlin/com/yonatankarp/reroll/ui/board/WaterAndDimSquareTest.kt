package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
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
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

// A square of shallow water and one in dim light, each alone on a bare board and read in greyscale, so they are told apart
// by their pattern and not by colour (#391): water's ripples run across the whole square, rising and falling, in step with
// the board and plain against the wash; dim light's stipple is dots, each row set off by half.
@OptIn(ExperimentalTestApi::class)
class WaterAndDimSquareTest {
    /** A patch of marked pixels, by the first and last column and row it reaches inside the grid lines. */
    private data class Patch(val left: Int, val right: Int, val top: Int, val bottom: Int) {
        val wide get() = right - left + 1
        val tall get() = bottom - top + 1
        val centreX get() = (left + right) / 2f
        val centreY get() = (top + bottom) / 2f
    }

    /** A square of [kind] drawn alone in [scheme], on a board whose left and top edges stand [pan] pixels into its canvas. */
    private data class Way(val kind: Combat.Board.Ground.Kind, val scheme: Scheme = Scheme.Light, val pan: Float = 0f)

    /** Each of [ways] drawn, side by side, cut to its square and read inside its grid lines, as pixels. */
    private fun ComposeUiTest.drawn(vararg ways: Way): List<List<List<Color>>> {
        val side = SQUARE.value * DENSITY
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY)) {
                Column {
                    ways.forEachIndexed { index, way ->
                        val board = Combat.Board(1, 1, null, emptySet(), listOf(Combat.Board.Ground(Combat.Square(0, 0), way.kind)), emptySet())
                        Canvas(Modifier.size(SQUARE + (way.pan / DENSITY).dp).testTag("$TAG$index")) {
                            drawBoard(board, null, Framing.View(side, Offset(way.pan, way.pan)), way.scheme)
                        }
                    }
                }
            }
        }
        return ways.mapIndexed { index, way ->
            val picture = onNodeWithTag("$TAG$index").captureToImage().toPixelMap()
            val from = way.pan.toInt() + MARGIN
            List(INSIDE) { y -> List(INSIDE) { x -> picture[from + x, from + y] } }
        }
    }

    /** The square of [kind] drawn alone on the day's parchment, read inside its grid lines. */
    private fun ComposeUiTest.drawn(kind: Combat.Board.Ground.Kind) = drawn(Way(kind)).single()

    /** Each patch of [pixels] darker in greyscale than the square's own fill. */
    private fun marksIn(pixels: List<List<Color>>): List<Patch> {
        val grey = pixels.map { row -> row.map { 0.299f * it.red + 0.587f * it.green + 0.114f * it.blue } }
        val fill = grey.flatten().sorted()[INSIDE * INSIDE / 2]
        val marked = grey.map { row -> row.map { it < fill - DARKER }.toMutableList() }
        return buildList {
            for (y in 0 until INSIDE) for (x in 0 until INSIDE) if (marked[y][x]) add(patchAt(marked, x, y))
        }
    }

    /** The patch of marked pixels that holds [x], [y], cleared so it is counted once. */
    private fun patchAt(marked: List<MutableList<Boolean>>, x: Int, y: Int): Patch {
        val open = ArrayDeque(listOf(x to y))
        marked[y][x] = false
        var patch = Patch(x, x, y, y)
        while (open.isNotEmpty()) {
            val (atX, atY) = open.removeFirst()
            patch = Patch(minOf(patch.left, atX), maxOf(patch.right, atX), minOf(patch.top, atY), maxOf(patch.bottom, atY))
            for ((nextX, nextY) in listOf(atX + 1 to atY, atX - 1 to atY, atX to atY + 1, atX to atY - 1)) {
                if (nextY in marked.indices && nextX in marked[nextY].indices && marked[nextY][nextX]) {
                    marked[nextY][nextX] = false
                    open.add(nextX to nextY)
                }
            }
        }
        return patch
    }

    /** The contrast ratio between the square's fill and the pixel of [pixels] that stands out from it the most. */
    private fun contrastOf(pixels: List<List<Color>>): Float {
        val light = pixels.flatten().map { it.luminance() }
        val fill = light.sorted()[light.size / 2]
        val most = light.maxBy { abs(it - fill) }
        return (maxOf(fill, most) + FLARE) / (minOf(fill, most) + FLARE)
    }

    @Test
    fun `shallow water is crossed by ripples running the whole square in greyscale`() = inADesktopWindow {
        // Given
        val expected = List((SQUARE / Battle.hatch).toInt()) { INSIDE }

        // When
        val actual = marksIn(drawn(Combat.Board.Ground.Kind.Water)).map { it.wide }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each ripple on shallow water rises and falls, taller than a straight line of its width`() = inADesktopWindow {
        // Given
        val expected = true

        // When
        val actual = marksIn(drawn(Combat.Board.Ground.Kind.Water)).all { it.tall >= Battle.rippleHeight.value * DENSITY * 2 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ripples stay put on the board as it is panned`() = inADesktopWindow {
        // Given
        val expected = true

        // When
        val (still, panned) = drawn(Way(Combat.Board.Ground.Kind.Water), Way(Combat.Board.Ground.Kind.Water, pan = PAN))
        val actual = still.flatten().zip(panned.flatten()).all { (one, other) -> abs(one.luminance() - other.luminance()) < SAME }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ripples run on unbroken from one square of water into the next`() = inADesktopWindow {
        // Given
        val side = POOL_SQUARE.value * DENSITY
        val shift = ((POOL_SQUARE.value % Battle.hatch.value) * DENSITY).toInt()
        val pool = Combat.Board(2, 1, null, emptySet(), listOf(Combat.Board.Ground(Combat.Square(0, 0), Combat.Board.Ground.Kind.Water), Combat.Board.Ground(Combat.Square(1, 0), Combat.Board.Ground.Kind.Water)), emptySet())
        val inside = side.toInt() - 2 * MARGIN
        val expected = true

        // When
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY)) {
                Canvas(Modifier.size(POOL_SQUARE * 2, POOL_SQUARE).testTag(TAG)) {
                    drawBoard(pool, null, Framing.View(side, Offset.Zero), Scheme.Light)
                }
            }
        }
        val picture = onNodeWithTag(TAG).captureToImage().toPixelMap()
        val first = List(inside) { y -> List(inside - shift) { x -> picture[MARGIN + x + shift, MARGIN + y].luminance() } }
        val second = List(inside) { y -> List(inside - shift) { x -> picture[side.toInt() + MARGIN + x, MARGIN + y].luminance() } }
        val actual = first.flatten().zip(second.flatten()).all { (one, other) -> abs(one - other) < SAME }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ripples stand out from the water's wash by three to one on the day's and the night's parchment`() = inADesktopWindow {
        // Given
        val expected = true to true

        // When
        val (day, night) = drawn(Way(Combat.Board.Ground.Kind.Water, Scheme.Light), Way(Combat.Board.Ground.Kind.Water, Scheme.Dark))
        val actual = (contrastOf(day) >= LEAST_CONTRAST) to (contrastOf(night) >= LEAST_CONTRAST)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dim light is stippled with dots each narrower than the space between them in greyscale`() = inADesktopWindow {
        // Given
        val expected = true to true

        // When
        val marks = marksIn(drawn(Combat.Board.Ground.Kind.Dim))
        val actual = (marks.size >= DOTS_AT_LEAST) to marks.all { it.wide < Battle.stipple.value * DENSITY }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dim light's dots leave most of the square to its soft shade`() = inADesktopWindow {
        // Given
        val shade = 0.299f * SHADED.red + 0.587f * SHADED.green + 0.114f * SHADED.blue
        val expected = true

        // When
        val grey = drawn(Combat.Board.Ground.Kind.Dim).flatten().map { 0.299f * it.red + 0.587f * it.green + 0.114f * it.blue }
        val actual = grey.count { it < shade - DARKER } < grey.size * MOST_DOTTED

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each row of dim light's stipple is set off by half the space between its dots from the row above`() = inADesktopWindow {
        // Given
        val half = Battle.stipple.value / 2
        val expected = List(FULL_ROWS - 1) { half }

        // When
        val whole = marksIn(drawn(Combat.Board.Ground.Kind.Dim)).filter { it.left > 0 && it.top > 0 && it.right < INSIDE - 1 && it.bottom < INSIDE - 1 }
        val rows = whole.groupBy { (it.centreY / DENSITY).roundToInt() }.toSortedMap().values.map { row -> row.minOf { it.centreX } / DENSITY }
        val actual = rows.zipWithNext { above, below -> ((abs(above - below)) * 2).roundToInt() / 2f }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val TAG = "square"
        val SQUARE = 48.dp
        const val DENSITY = 4f

        /** A square of a pool two squares wide, not a whole number of ripples' waves across, so waves begun afresh in each square would break at the seam. */
        val POOL_SQUARE = 46.dp

        /** How far in from the square's edge it is read, in pixels: past the grid line over it. */
        val MARGIN = (Battle.gridLine.value * DENSITY * 2).toInt()

        /** How many pixels across the square is read, inside its grid lines. */
        val INSIDE = (SQUARE.value * DENSITY).toInt() - 2 * MARGIN

        /** How much darker than a square's fill a pixel is, in greyscale, to be a mark on it, antialiasing aside. */
        const val DARKER = 0.08f

        /** The fewest dots a stippled square of [SQUARE] shows inside its grid lines: nine rows, of eight dots or more. */
        const val DOTS_AT_LEAST = 72

        /** Dim light's shade over the day's parchment, as a square in it is drawn under its dots. */
        val SHADED = Battle.dim.compositeOver(Scheme.Light.parchment)

        /** The most of a square of dim light its dots may cover, so it reads as a soft shade and not a fill. */
        const val MOST_DOTTED = 0.25f

        /** The rows of dots wholly inside a square of [SQUARE]'s grid lines, the first and last cut by them. */
        const val FULL_ROWS = 8

        /** How far the board is panned, in pixels: a part of a ripple's wave, so waves tied to the screen would move. */
        const val PAN = 12f

        /** How near in luminance two pixels are to be the same, antialiasing aside. */
        const val SAME = 0.02f

        /** The least contrast a mark needs to be seen, WCAG's for a graphical object. */
        const val LEAST_CONTRAST = 3f

        /** The flare added to each luminance in a contrast ratio, as WCAG's formula has it. */
        const val FLARE = 0.05f
    }
}
