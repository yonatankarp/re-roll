package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.boundsOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

// The scene's lines, the first opened by a drop cap two lines tall, as a Player's Handbook opens a section.
@OptIn(ExperimentalTestApi::class)
class StoryLinesTest {
    @Test
    fun `a drop cap takes the first letter with the punctuation before it and never half a character`() {
        // Given
        val cases = listOf(
            Case("a plain letter", "The road", expected = "T"),
            Case("a straight quote", "\"Halt!\"", expected = "\"H"),
            Case("a curly quote", "“Halt!”", expected = "“H"),
            Case("a guillemet", "«Halte»", expected = "«H"),
            Case("a bracket", "(Quietly) the road", expected = "(Q"),
            Case("an ellipsis", "…and then", expected = "…a"),
            Case("three stops", "...and then", expected = "...a"),
            Case("an emoji, two halves of one character", "🐉 wakes", expected = "🐉"),
            Case("an emoji with its variation", "❤️ burns", expected = "❤️"),
            Case("an accent written apart", "éclair", expected = "é"),
            Case("an accent written in", "Éclair", expected = "É"),
            Case("a single letter", "A", expected = "A"),
            Case("nothing but punctuation", "…", expected = "…"),
        )
        val expected = cases.map { it.name to it.expected }

        // When
        val actual = cases.map { it.name to capOf(it.text) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene opened by its drop cap reads out whole`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road")) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(THE_ROAD_READS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene longer than two lines runs on under its drop cap past one that fits beside it`() = inADesktopWindow {
        // Given
        setContent { twoScenes(THE_ROAD_READS, THE_AMBUSH_READS) }
        val expected = true

        // When
        val actual = heightOf(THE_ROAD_READS) > heightOf(THE_AMBUSH_READS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene of two lines stands beside its drop cap no taller than a scene of one`() = inADesktopWindow {
        // Given
        setContent { twoScenes(TWO_LINES_READ, THE_AMBUSH_READS) }
        val expected = heightOf(THE_AMBUSH_READS)

        // When
        val actual = heightOf(TWO_LINES_READ)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the third line of a scene runs the page's full width under its drop cap`() = inADesktopWindow {
        // Given
        setContent { oneScene(THE_ROAD_READS) }
        settled()
        val expected = true

        // When
        val drawn = onNodeWithText(THE_ROAD_READS).captureToImage().toPixelMap()
        val underTheCap = (0 until drawn.height).last { y -> (0 until drawn.width).any { x -> drawn[x, y].isCapInk() } } + 1
        val actual = (0 until UNDER_THE_CAP).any { x -> (underTheCap until drawn.height).any { y -> drawn[x, y].isTextInk() } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the lines beside a drop cap stand clear of it by the cap's gap`() = inADesktopWindow {
        // Given
        setContent { oneScene(THE_ROAD_READS) }
        settled()
        val expected = true

        // When
        val opening = openingOf(THE_ROAD_READS)
        val actual = opening.linesStart - opening.capEnds > with(density) { Sizes.capGap.toPx() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene opened by a quote sets its first letter in the drop cap with the quote`() = inADesktopWindow {
        // Given
        var scene by mutableStateOf(AN_UNQUOTED_SCENE)
        setContent { oneScene(scene) }
        settled()
        val expected = true

        // When
        val besideTheLetterAlone = openingOf(AN_UNQUOTED_SCENE).linesStart
        scene = A_QUOTED_SCENE
        settled()
        val actual = openingOf(A_QUOTED_SCENE).linesStart > besideTheLetterAlone

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene of two lines keeps its drop cap, half as tall as one of four but for rounding`() = inADesktopWindow {
        // Given
        setContent { twoScenes(TWO_LINES_READ, FOUR_LINES_READ) }
        val expected = true

        // When
        val actual = abs((heightOf(TWO_LINES_READ) * 2 - heightOf(FOUR_LINES_READ)).value) < HALF_A_LINE.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene of one line stands on its first letter's baseline`() = inADesktopWindow {
        // Given
        setContent { oneScene(ONE_LINE_READ) }
        settled()
        val expected = true

        // When
        val actual = baselinesOf(ONE_LINE_READ).agree()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text a scene of one line still stands on its first letter's baseline`() = onAPhone {
        // Given
        setContent { oneScene(ONE_LINE_READ, phone = true, textSize = TextSize.Largest) }
        settled()
        val expected = true

        // When
        val actual = baselinesOf(ONE_LINE_READ).agree()

        // Then
        assertEquals(expected, actual)
    }

    @Composable
    private fun twoScenes(first: String, second: String) = BookTheme {
        Column(Modifier.width(PAGE_WIDTH)) {
            StoryLines(listOf(Line(Line.Kind.Scene, first)), phone = false)
            StoryLines(listOf(Line(Line.Kind.Scene, second)), phone = false)
        }
    }

    /** One scene alone at the top of a page [PAGE_WIDTH] wide, or a phone's whole width, its text at [textSize]. */
    @Composable
    private fun oneScene(text: String, phone: Boolean = false, textSize: TextSize = TextSize.Regular) = BookTheme {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * textSize.percent / PERCENT)) {
            Column(if (phone) Modifier.fillMaxWidth() else Modifier.width(PAGE_WIDTH)) { StoryLines(listOf(Line(Line.Kind.Scene, text)), phone) }
        }
    }

    /** Where, in the drawing of the scene opened by [text], the drop cap's ink and the ink of the line beside it end. */
    private fun ComposeUiTest.baselinesOf(text: String): Baselines {
        val drawn = onNodeWithText(text).captureToImage().toPixelMap()
        val capEnds = (0 until drawn.width).last { x -> (0 until drawn.height).any { y -> drawn[x, y].isCapInk() } }
        val capFoot = (0 until drawn.height).last { y -> (0 until drawn.width).any { x -> drawn[x, y].isCapInk() } }
        val lineFoot = (0 until drawn.height).last { y -> (capEnds + 1 until drawn.width).any { x -> drawn[x, y].isTextInk() && !drawn[x, y].isCapInk() } }
        return Baselines(capFoot, lineFoot)
    }

    /**
     * The lowest row of a drop cap's ink and of the ink beside it, in pixels from the scene's top. For a cap and a line
     * with nothing below the line, as [ONE_LINE_READ] has, each is where its baseline is drawn.
     */
    private data class Baselines(val capFoot: Int, val lineFoot: Int) {
        /** Whether the two stand on one baseline, but for the edge a glyph's smoothing draws. */
        fun agree(): Boolean = abs(capFoot - lineFoot) <= SMOOTHING
    }

    /** Where, in the drawing of the scene opened by [text], its drop cap's ink ends and the lines beside it start. */
    private fun ComposeUiTest.openingOf(text: String): Opening {
        val drawn = onNodeWithText(text).captureToImage().toPixelMap()
        val besideTheCap = 0 until (0 until drawn.height).last { y -> (0 until drawn.width).any { x -> drawn[x, y].isCapInk() } }
        val capEnds = (0 until drawn.width).last { x -> besideTheCap.any { y -> drawn[x, y].isCapInk() } }
        val linesStart = (capEnds + 1 until drawn.width).first { x -> besideTheCap.any { y -> drawn[x, y].isTextInk() && !drawn[x, y].isCapInk() } }
        return Opening(capEnds, linesStart)
    }

    /** The last column of a drop cap's ink and the first of the lines' beside it, in pixels from the page's edge. */
    private data class Opening(val capEnds: Int, val linesStart: Int)

    /** Drawn in the drop cap's deep red, redder than green as the text's near black is not. */
    private fun Color.isCapInk(): Boolean = alpha > HALF && red - green > REDDER

    /** Drawn in the text's dark ink. */
    private fun Color.isTextInk(): Boolean = alpha > HALF && red < HALF

    private fun ComposeUiTest.heightOf(text: String): Dp = boundsOf(text).let { it.bottom - it.top }

    private data class Case(val name: String, val text: String, val expected: String)

    private companion object {
        /** A scene that reads in two lines beside the drop cap on a page [PAGE_WIDTH] wide. */
        const val TWO_LINES_READ = "The old road climbs east between the pines. Somewhere ahead a crow calls twice."

        /** A scene that reads in four lines on a page [PAGE_WIDTH] wide: two beside its drop cap, two under it. */
        const val FOUR_LINES_READ = "The old road climbs east between the pines. Somewhere ahead a crow calls twice, and then the wood " +
            "goes still in the way woods do when something in them is listening. Far down the slope a cart creaks on."

        /** A scene that reads in one line beside its drop cap, with no letter that hangs below the line. */
        const val ONE_LINE_READ = "Make a hero."

        /** Half a line of the scene's type on a desktop, far more than rounding and far less than a line moved. */
        val HALF_A_LINE = 13.dp

        /** The pixels a glyph's smoothed edge may add below its baseline. */
        const val SMOOTHING = 2

        /** A text size's percent as a share of the book's own. */
        const val PERCENT = 100f

        /** About as wide as a desktop's right page. */
        val PAGE_WIDTH = 500.dp

        /** The first pixels of a line, where the drop cap stands beside the first two. */
        const val UNDER_THE_CAP = 10

        /** A scene whose first letter comes after an opening quote, and the same scene without the quotes. */
        const val A_QUOTED_SCENE = "“Halt!” cries a goblin from the rocks."
        const val AN_UNQUOTED_SCENE = "Halt! cries a goblin from the rocks."

        /** How much redder than green a drawn pixel is in the drop cap's deep red, and not in the text's near black. */
        const val REDDER = 0.15f

        /** Half of a colour channel's or the alpha's full measure: ink is dark and drawn. */
        const val HALF = 0.5f
    }
}
