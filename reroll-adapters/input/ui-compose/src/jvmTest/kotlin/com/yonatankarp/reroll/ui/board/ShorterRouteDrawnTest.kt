package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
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
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theFightWithTwoWays
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.riskyRoute
import com.yonatankarp.reroll.ui.look.Battle.route
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

// A bare white board ten squares by three, the player on the left of the middle row and the square pointed at on its
// right: the safe way climbs to the top row and back down, the shorter way runs straight along the middle row, so the
// middle row between them shows the shorter way's dots alone (#416 b).
@OptIn(ExperimentalTestApi::class)
class ShorterRouteDrawnTest {
    private val from = Combat.Square(0, 1)
    private val to = Combat.Square(8, 1)
    private val shorter = Combat.Board.Spot.Way(
        listOf(Option.Id("8,1,shorter")), "40 ft, the shorter way", "40 ft", (1..8).map { Combat.Square(it, 1) }, spends = null, provokes = 1,
    )
    private val spot = Combat.Board.Spot(
        to, listOf(Option.Id("8,1")), "50 ft, the safer way", "50 ft", (1..7).map { Combat.Square(it, 0) } + to, shorter = shorter,
    )
    private val board = Combat.Board(10, 3, null, emptySet(), emptyList(), emptySet(), listOf(spot))

    /** The middle row as drawn in [scheme], at [DENSITY] pixels to a dp. */
    private fun ComposeUiTest.drawn(scheme: Scheme): PixelMap {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY)) {
                Canvas(Modifier.size(SIDE * board.columns, SIDE * board.rows).testTag(TAG)) {
                    drawRect(Color.White)
                    drawPointing(board, Framing.View(size.width / board.columns, Offset.Zero), to, from, null, scheme)
                }
            }
        }
        return onNodeWithTag(TAG).captureToImage().toPixelMap()
    }

    @Test
    fun `the shorter way is round dots three widths apart, none drawn as long as a dash`() = inADesktopWindow {
        // Given
        val pixels = drawn(Scheme.Light)
        val width = Battle.routeLine.value * DENSITY
        val expected = Triple(true, true, true)

        // When
        val dots = dotsAlong(pixels, Scheme.Light.riskyRoute)
        // A round dot fills less of the square round it than a square one, which fills it whole.
        val round = dots.all { (centre, _) -> filled(pixels, centre, width, Scheme.Light.riskyRoute) < width * width * ROUND }
        val actual = Triple(
            dots.size >= MIN_DOTS && dots.all { (_, length) -> length in width * 0.5f..width * 1.5f },
            dots.zipWithNext().all { (a, b) -> b.first - a.first in width * 2.5f..width * 3.5f },
            round,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way's dots are drawn in the red of a way that gives an Opportunity Attack, not the route's brass`() = inADesktopWindow {
        // Given
        val scheme = Scheme.Light
        val pixels = drawn(scheme)
        val expected = true to false

        // When
        val dots = dotsAlong(pixels, scheme.riskyRoute)
        val actual = dots.isNotEmpty() to dotsAlong(pixels, scheme.route).isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in the dark each of the shorter way's dots is ringed dark beside it`() = inADesktopWindow {
        // Given
        val scheme = Scheme.Dark
        val pixels = drawn(scheme)
        val width = Battle.routeLine.value * DENSITY
        val expected = true

        // When
        val dots = dotsAlong(pixels, scheme.riskyRoute)
        val actual = dots.size >= MIN_DOTS && dots.all { (centre, _) ->
            pixels[(centre + width * 0.8f).roundToInt(), middle(pixels)].luminance() < DARK
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `by day the shorter way's dots have no dark ring beside them`() = inADesktopWindow {
        // Given
        val pixels = drawn(Scheme.Light)
        val width = Battle.routeLine.value * DENSITY
        val expected = true

        // When
        val dots = dotsAlong(pixels, Scheme.Light.riskyRoute)
        val actual = dots.size >= MIN_DOTS && dots.all { (centre, _) -> pixels[(centre + width * 0.8f).roundToInt(), middle(pixels)] == Color.White }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the legend's sample of the shorter way is dotted in its red`() = inADesktopWindow {
        // Given
        val twoWays = requireNotNull(theFightWithTwoWays().board)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY)) { BookTheme { Legend(twoWays, null) } }
        }
        val pixels = onNodeWithTag(SWATCH + SHORTER).captureToImage().toPixelMap()
        val width = Battle.routeLine.value * DENSITY
        val expected = true

        // When
        val dots = dotsAlong(pixels, Scheme.Light.riskyRoute, from = 0, to = pixels.width)
        val actual = dots.size >= 2 && dots.all { (_, length) -> length <= width * 1.5f }

        // Then
        assertEquals(expected, actual)
    }

    private fun middle(pixels: PixelMap) = pixels.height / 2

    /**
     * The runs of [colour] along the middle row of [pixels] from the square after the player's on ([from] pixels in) to
     * the square before the one the safe way comes back down to ([to]), clear of it: each its middle and length, in pixels.
     */
    private fun dotsAlong(pixels: PixelMap, colour: Color, from: Int = pixels.width / 10 + 1, to: Int = pixels.width * 7 / 10): List<Pair<Float, Float>> {
        val y = middle(pixels)
        val runs = mutableListOf<Pair<Float, Float>>()
        var start = -1
        for (x in from until to) {
            val inside = pixels.near(x.toFloat(), y.toFloat(), colour)
            if (inside && start < 0) start = x
            if (!inside && start >= 0) {
                runs += (start + x - 1) / 2f to (x - start).toFloat()
                start = -1
            }
        }
        return runs
    }

    /** How many pixels of [colour] the square [width] across round the dot at [centre] on the middle row holds, and a little round it. */
    private fun filled(pixels: PixelMap, centre: Float, width: Float, colour: Color): Int {
        val reach = width.roundToInt()
        val y = middle(pixels)
        val x = centre.roundToInt()
        return (x - reach..x + reach).sumOf { across -> (y - reach..y + reach).count { down -> pixels.near(across.toFloat(), down.toFloat(), colour) } }
    }

    private fun PixelMap.near(x: Float, y: Float, other: Color): Boolean {
        val pixel = this[x.roundToInt().coerceIn(0, width - 1), y.roundToInt().coerceIn(0, height - 1)]
        return abs(pixel.red - other.red) < CLOSE && abs(pixel.green - other.green) < CLOSE && abs(pixel.blue - other.blue) < CLOSE
    }

    private companion object {
        const val TAG = "route"
        val SIDE = 40.dp
        const val DENSITY = 2f
        const val CLOSE = 0.1f
        const val DARK = 0.1f

        /** The most of a square round a dot a round one fills: a circle fills about 0.79 of the square it fits in. */
        const val ROUND = 0.85f

        /** The fewest dots the middle row between the two ways holds: six squares of 80 pixels, a dot every 18. */
        const val MIN_DOTS = 20
    }
}
