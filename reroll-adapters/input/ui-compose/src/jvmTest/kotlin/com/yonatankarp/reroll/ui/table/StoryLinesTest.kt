package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.rememberTextMeasurer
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
import kotlin.test.Test
import kotlin.test.assertEquals

// The scene's lines, the first opened by a raised initial its first line stands on, as a Player's Handbook opens a section.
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
    fun `a scene longer than one line runs on under its drop cap past one that fits beside it`() = inADesktopWindow {
        // Given
        setContent { twoScenes(THE_ROAD_READS, THE_AMBUSH_READS) }
        val expected = true

        // When
        val actual = heightOf(THE_ROAD_READS) > heightOf(THE_AMBUSH_READS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first line of a long scene stands on its first letter's baseline`() = inADesktopWindow {
        // Given
        setContent { oneScene(A_LONG_SCENE_THAT_NEVER_HANGS) }
        settled()
        val expected = 0f

        // When
        val actual = firstLineFootGapOf(A_LONG_SCENE_THAT_NEVER_HANGS)

        // Then
        assertEquals(expected, actual, ONE_PIXEL)
    }

    @Test
    fun `on a phone the first line of a long scene stands on its first letter's baseline`() = onAPhone {
        // Given
        setContent { oneScene(A_LONG_SCENE_THAT_NEVER_HANGS, phone = true) }
        settled()
        val expected = 0f

        // When
        val actual = firstLineFootGapOf(A_LONG_SCENE_THAT_NEVER_HANGS)

        // Then
        assertEquals(expected, actual, ONE_PIXEL)
    }

    @Test
    fun `the second line of a scene runs the page's full width under its drop cap`() = inADesktopWindow {
        // Given
        setContent { oneScene(A_LONG_SCENE_THAT_NEVER_HANGS) }
        settled()
        val expected = true

        // When
        val drawn = onNodeWithText(A_LONG_SCENE_THAT_NEVER_HANGS).captureToImage().toPixelMap()
        val underTheCap = (0 until drawn.height).last { y -> (0 until drawn.width).any { x -> drawn[x, y].isCapInk() } } + 1
        val inked = { y: Int -> (0 until drawn.width).any { x -> drawn[x, y].isTextInk() } }
        val lineUnder = (underTheCap until drawn.height).first(inked)
        val firstLineUnder = lineUnder until (lineUnder until drawn.height).first { y -> !inked(y) }
        val actual = (0 until UNDER_THE_CAP).any { x -> firstLineUnder.any { y -> drawn[x, y].isTextInk() } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first letter stands no further from its word than a word space`() = inADesktopWindow {
        // Given
        var wordSpace = 0
        setContent {
            oneScene(AN_UNQUOTED_SCENE)
            BookTheme {
                val measurer = rememberTextMeasurer()
                val story = MaterialTheme.typography.displayLarge
                wordSpace = measurer.measure(TWO_WORDS, story).size.width - measurer.measure(TWO_WORDS.replace(" ", ""), story).size.width
            }
        }
        settled()
        val expected = true

        // When
        val opening = openingOf(AN_UNQUOTED_SCENE)
        val actual = opening.linesStart - opening.capEnds - 1 <= wordSpace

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
    fun `a scene of one line stands on its first letter's baseline`() = inADesktopWindow {
        // Given
        setContent { oneScene(ONE_LINE_READ) }
        settled()
        val expected = 0f

        // When
        val actual = footGapOf(ONE_LINE_READ)

        // Then
        assertEquals(expected, actual, SMOOTHING)
    }

    @Test
    fun `on a phone at the largest text a scene of one line still stands on its first letter's baseline`() = onAPhone {
        // Given
        setContent { oneScene(ONE_LINE_READ, phone = true, textSize = TextSize.Largest) }
        settled()
        val expected = 0f

        // When
        val actual = footGapOf(ONE_LINE_READ)

        // Then
        assertEquals(expected, actual, SMOOTHING)
    }

    @Composable
    private fun twoScenes(first: String, second: String) = BookTheme {
        Column(Modifier.width(PAGE_WIDTH)) {
            StoryLines(listOf(Line(Line.Kind.Scene, first)), phone = false)
            StoryLines(listOf(Line(Line.Kind.Scene, second)), phone = false)
        }
    }

    /**
     * One scene alone at the top of a page [PAGE_WIDTH] wide, or a phone's whole width, its text at [textSize]; the drop
     * cap drawn in [CAP_MARK], so its ink is told from the lines' ink, the same on the page.
     */
    @Composable
    private fun oneScene(text: String, phone: Boolean = false, textSize: TextSize = TextSize.Regular) = BookTheme {
        val density = LocalDensity.current
        val type = MaterialTheme.typography
        MaterialTheme(typography = type.copy(displaySmall = type.displaySmall.copy(color = CAP_MARK))) {
            CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * textSize.percent / PERCENT)) {
                Column(if (phone) Modifier.fillMaxWidth() else Modifier.width(PAGE_WIDTH)) { StoryLines(listOf(Line(Line.Kind.Scene, text)), phone) }
            }
        }
    }

    /**
     * How many pixels the foot of the line beside the drop cap stands below the cap's own, in the drawing of the scene
     * opened by [text]. For a cap and a line with nothing below the line, as [ONE_LINE_READ] has, each foot is where its
     * baseline is drawn.
     */
    private fun ComposeUiTest.footGapOf(text: String): Float {
        val drawn = onNodeWithText(text).captureToImage().toPixelMap()
        val capEnds = (0 until drawn.width).last { x -> (0 until drawn.height).any { y -> drawn[x, y].isCapInk() } }
        val capFoot = (0 until drawn.height).last { y -> (0 until drawn.width).any { x -> drawn[x, y].isCapInk() } }
        val lineFoot = (0 until drawn.height).last { y -> (capEnds + 1 until drawn.width).any { x -> drawn[x, y].isTextInk() && !drawn[x, y].isCapInk() } }
        return (lineFoot - capFoot).toFloat()
    }

    /**
     * How many pixels the foot of the first line beside the drop cap stands below the cap's own, in the drawing of the
     * scene opened by [text]: the first line's ink is the first band of rows with text ink past the cap, and for a scene
     * with no letter that hangs below the line, as [A_LONG_SCENE_THAT_NEVER_HANGS] has, each foot is its baseline.
     */
    private fun ComposeUiTest.firstLineFootGapOf(text: String): Float {
        val drawn = onNodeWithText(text).captureToImage().toPixelMap()
        val capEnds = (0 until drawn.width).last { x -> (0 until drawn.height).any { y -> drawn[x, y].isCapInk() } }
        val capFoot = (0 until drawn.height).last { y -> (0 until drawn.width).any { x -> drawn[x, y].isCapInk() } }
        val inked = { y: Int -> (capEnds + 1 until drawn.width).any { x -> drawn[x, y].isTextInk() && !drawn[x, y].isCapInk() } }
        val lineTop = (0 until drawn.height).first(inked)
        val lineFoot = (lineTop until drawn.height).first { y -> !inked(y) } - 1
        return (lineFoot - capFoot).toFloat()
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

    /** Drawn in the drop cap's [CAP_MARK], redder than green as the text's near black is not. */
    private fun Color.isCapInk(): Boolean = alpha > HALF && red - green > REDDER

    /** Drawn in the text's dark ink. */
    private fun Color.isTextInk(): Boolean = alpha > HALF && red < HALF

    private fun ComposeUiTest.heightOf(text: String): Dp = boundsOf(text).let { it.bottom - it.top }

    private data class Case(val name: String, val text: String, val expected: String)

    private companion object {
        /** A scene that reads in one line beside its drop cap, with no letter that hangs below the line. */
        const val ONE_LINE_READ = "Make a hero."

        /** A scene of several lines with no letter or mark that hangs below the line. */
        const val A_LONG_SCENE_THAT_NEVER_HANGS =
            "The old road climbs to the crest and the wood is still and dark ahead and the horses tread on the stones " +
                "in the hush and at last the band halts on the old road and listens hard"

        /** Two words a space apart, to measure the space the story's face sets between words. */
        const val TWO_WORDS = "a a"

        /** How far apart two baselines drawn on the same row may be found, a smoothed edge's pixel. */
        const val ONE_PIXEL = 1f

        /** The pixels a glyph's smoothed edge may add below its baseline. */
        const val SMOOTHING = 2f

        /** A text size's percent as a share of the book's own. */
        const val PERCENT = 100f

        /** About as wide as a desktop's right page. */
        val PAGE_WIDTH = 500.dp

        /** The first pixels of a line, where the drop cap stands beside the first two. */
        const val UNDER_THE_CAP = 10

        /** A scene whose first letter comes after an opening quote, and the same scene without the quotes. */
        const val A_QUOTED_SCENE = "“Halt!” cries a goblin from the rocks."
        const val AN_UNQUOTED_SCENE = "Halt! cries a goblin from the rocks."

        /** The drop cap's colour in these tests alone: a deep red, as dark as the ink. */
        val CAP_MARK = Color(0xFF8E2A19)

        /** How much redder than green a drawn pixel is in the drop cap's deep red, and not in the text's near black. */
        const val REDDER = 0.15f

        /** Half of a colour channel's or the alpha's full measure: ink is dark and drawn. */
        const val HALF = 0.5f
    }
}
