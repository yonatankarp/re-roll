package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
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
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.look.BookTheme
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
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                BookTheme { Column(Modifier.width(PAGE_WIDTH)) { StoryLines(listOf(Line(Line.Kind.Scene, THE_ROAD_READS))) } }
            }
        }
        settled()
        val expected = true

        // When
        val drawn = onNodeWithText(THE_ROAD_READS).captureToImage().toPixelMap()
        val actual = (0 until UNDER_THE_CAP).any { x ->
            (THIRD_LINE_TOP until THIRD_LINE_BOTTOM).any { y -> drawn[x, y].let { it.alpha > HALF && it.red < HALF } }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene opened by a quote sets its first letter in the drop cap with the quote`() = inADesktopWindow {
        // Given
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) { twoScenes(A_QUOTED_SCENE, AN_UNQUOTED_SCENE) }
        }
        settled()
        val expected = true

        // When
        val actual = capInkOf(A_QUOTED_SCENE) > capInkOf(AN_UNQUOTED_SCENE)

        // Then
        assertEquals(expected, actual)
    }

    @Composable
    private fun twoScenes(first: String, second: String) = BookTheme {
        Column(Modifier.width(PAGE_WIDTH)) {
            StoryLines(listOf(Line(Line.Kind.Scene, first)))
            StoryLines(listOf(Line(Line.Kind.Scene, second)))
        }
    }

    /** How many pixels of the scene opened by [text] are drawn in the drop cap's deep red rather than the text's ink. */
    private fun ComposeUiTest.capInkOf(text: String): Int =
        onNodeWithText(text).captureToImage().toPixelMap().let { drawn ->
            (0 until drawn.width).sumOf { x -> (0 until drawn.height).count { y -> drawn[x, y].let { it.alpha > HALF && it.red - it.green > REDDER } } }
        }

    private fun ComposeUiTest.heightOf(text: String): Dp = boundsOf(text).let { it.bottom - it.top }

    private data class Case(val name: String, val text: String, val expected: String)

    private companion object {
        /** A scene that reads in two lines beside the drop cap on a page [PAGE_WIDTH] wide. */
        const val TWO_LINES_READ = "The old road climbs east between the pines. Somewhere ahead a crow calls twice."

        /** About as wide as a desktop's right page. */
        val PAGE_WIDTH = 500.dp

        /**
         * The third line of the book's text, of 25 to a line at one pixel to a dp, kept clear of the lines above and
         * below it, and the first pixels of it, where the drop cap stands on the two lines above.
         */
        const val THIRD_LINE_TOP = 55
        const val THIRD_LINE_BOTTOM = 70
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
