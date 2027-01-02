package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.STORY
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TURNING_HOME
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTamsStall
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.largerBy
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.tagged
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

// The room a page shares between the scene's lines and its choices: the lines keep a few lines to be read, the choices
// give up room for them, and in a window as short as the desktop allows the painting gives up its band to them both.
@OptIn(ExperimentalTestApi::class)
class PageRoomTest {
    @Test
    fun `on a phone at the largest text a fight's choices leave the scene's lines room to be read`() = onAPhone {
        // Given
        intoTheFight(TextSize.Largest)
        val expected = true

        // When
        val actual = readable(onNodeWithText(THE_AMBUSH_READS, substring = true).fetchSemanticsNode(), TextSize.Largest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text a fight's choices under a long scene leave its lines room to be read`() = onAPhone {
        // Given
        aFightUnderALongSceneAtTheLargestText()
        val expected = true

        // When
        val actual = readable(onNodeWithText(A_LONG_SCENE).fetchSemanticsNode(), TextSize.Largest)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text a story scene's choices stand above the bar at the foot, the lines scrolling above them`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        largerBy(TextSize.Largest.ordinal)
        waitForIdle()
        val expected = true to true

        // When
        val lastChoice = onNodeWithText(TURNING_HOME, substring = true).fetchSemanticsNode()
        val foot = onNodeWithContentDescription(STORY).getUnclippedBoundsInRoot().top.value
        val actual = wholly(lastChoice) to (lastChoice.boundsInRoot.bottom <= foot)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a window as short as the desktop allows a fight's lines and its first choice are in view`() = inTheShortestWindow {
        // Given
        intoTheFight(TextSize.Regular)
        val expected = listOf(true, true)

        // When
        val lines = onNodeWithText(THE_AMBUSH_READS, substring = true).fetchSemanticsNode()
        val actual = listOf(readable(lines, TextSize.Regular), wholly(onNodeWithText(SHORTBOW).fetchSemanticsNode()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a window as short and as narrow as the desktop allows a fight's lines and its first choice are in view`() =
        inTheSmallestWindow {
            // Given
            intoTheFight(TextSize.Regular)
            val expected = listOf(true, true)

            // When
            val lines = onNodeWithText(THE_AMBUSH_READS, substring = true).fetchSemanticsNode()
            val actual = listOf(readable(lines, TextSize.Regular), wholly(onNodeWithText(SHORTBOW).fetchSemanticsNode()))

            // Then
            assertEquals(expected, actual)
        }

    @Test
    fun `in a window as short as the desktop allows no sliver of the painting is left on the page`() = inTheShortestWindow {
        // Given
        intoTheFight(TextSize.Regular)
        val expected = 0

        // When
        val actual = listOf(PAINTING, SHARP_PAINTING, PLATE)
            .flatMap { onAllNodesWithTag(it, useUnmergedTree = true).fetchSemanticsNodes() }
            .count { with(density) { it.boundsInRoot.height.toDp() } < Sizes.leastBanner }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a fight with room for its painting keeps it across its top over the scene's whole lines`() = onAPhone {
        // Given
        intoTheFight(TextSize.Regular)
        settled()
        val expected = 1 to true

        // When
        val actual = tagged(PAINTING) to wholly(onNodeWithText(THE_AMBUSH_READS).fetchSemanticsNode())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a fight under a one-line scene leaves its painting more room than under a long one`() = onAPhone {
        // Given
        val fight = Page.of(aWalkOnTheOldRoad(at = "fight"))
        var scene by mutableStateOf(A_ONE_LINE_SCENE)
        setContent { aPlay(theOldRoadOn(fight.copy(lines = listOf(Line(Line.Kind.Scene, scene)))), WidthClass.Phone) }
        settled()
        val expected = true

        // When
        val underOneLine = paintingHeight()
        scene = A_LONG_SCENE
        settled()
        val actual = underOneLine > paintingHeight()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a stall whose wares scroll anyway keeps the scene's painting across its top`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkAtTamsStall())), WidthClass.Phone) }
        val expected = 1

        // When
        val actual = tagged(PAINTING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `under a long scene a fight's choices keep their room and every one can be reached on the page`() = inADesktopWindow {
        // Given
        val fight = Page.of(aWalkOnTheOldRoad(at = "fight"))
        setContent { aPlay(theOldRoadOn(fight.copy(lines = listOf(Line(Line.Kind.Scene, A_LONG_SCENE))))) }
        val expected = listOf(true, true, true)

        // When
        val first = wholly(onNodeWithText(SHORTBOW).fetchSemanticsNode())
        // Choices left no room at all would scroll for ever, so the last is scrolled to only when the first is in view.
        val last = first && wholly(onNodeWithText(RUN_FOR_IT).performScrollTo().fetchSemanticsNode())
        val page = onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot().bottom - Sizes.margin
        val actual = listOf(first, last, onNodeWithText(RUN_FOR_IT).getUnclippedBoundsInRoot().bottom <= page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a page with room the scene's first letter rises over its first line`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road")) }
        settled()
        val expected = true

        // When
        val actual = risesOverItsFirstLine(onNodeWithText(THE_ROAD_READS).captureToImage().toPixelMap())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text a fight's scene opens with a raised first letter and every one of its lines in view`() = onAPhone {
        // Given
        intoTheFight(TextSize.Largest)
        settled()
        val expected = true to true

        // When
        val scene = onNodeWithText(THE_AMBUSH_READS)
        val actual = risesOverItsFirstLine(scene.captureToImage().toPixelMap()) to wholly(scene.fetchSemanticsNode())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop a fight's scene opens with a raised first letter`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("fight")) }
        settled()
        val expected = true

        // When
        val actual = risesOverItsFirstLine(onNodeWithText(THE_AMBUSH_READS).captureToImage().toPixelMap())

        // Then
        assertEquals(expected, actual)
    }

    /** Whether the top [RISE] pixels of [drawn]'s ink lie only in its first quarter, where a raised initial stands alone. */
    private fun risesOverItsFirstLine(drawn: PixelMap): Boolean {
        val inkTop = (0 until drawn.height).first { y -> (0 until drawn.width).any { x -> drawn[x, y].isInk() } }
        val risen = inkTop until inkTop + RISE
        return (0 until drawn.width).last { x -> risen.any { y -> drawn[x, y].isInk() } } < drawn.width / QUARTERS
    }

    /** Drawn in the book's dark ink. */
    private fun Color.isInk(): Boolean = alpha > HALF && red < HALF

    private fun ComposeUiTest.intoTheFight(size: TextSize) {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(HILL_PATH, substring = true).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_AMBUSH_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        largerBy(size.ordinal)
        waitForIdle()
    }

    /** Whether [lines] show at least three lines of the book's text at [size], or all of them when they are fewer. */
    private fun readable(lines: SemanticsNode, size: TextSize): Boolean =
        lines.boundsInRoot.height >= minOf(LEAST_LINES * LINE * size.percent / PERCENT, lines.size.height.toFloat())

    /** Whether all of [node] is in view, none of it scrolled or cut off. */
    private fun wholly(node: SemanticsNode): Boolean = node.boundsInRoot.height == node.size.height.toFloat()

    /** The smallest window the desktop opens, as wide as a tablet held upright: 700 by 480. */
    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    private fun inTheShortestWindow(test: DesktopComposeUiTest.() -> Unit) = runDesktopComposeUiTest(TABLET_WIDTH, SHORTEST) { test() }

    /** The smallest window the desktop opens, as narrow as a phone: 360 by 480. */
    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    private fun inTheSmallestWindow(test: DesktopComposeUiTest.() -> Unit) = runDesktopComposeUiTest(NARROWEST, SHORTEST) { test() }

    /** How tall the scene's painting stands on the page. */
    private fun ComposeUiTest.paintingHeight(): Float = onAllNodesWithTag(PAINTING, useUnmergedTree = true).fetchSemanticsNodes().single().boundsInRoot.height

    /** The fight on the old road under [A_LONG_SCENE], on a phone at the largest text. */
    private fun ComposeUiTest.aFightUnderALongSceneAtTheLargestText() {
        val fight = Page.of(aWalkOnTheOldRoad(at = "fight"))
        setContent { atTheLargestText { aPlay(theOldRoadOn(fight.copy(lines = listOf(Line(Line.Kind.Scene, A_LONG_SCENE)))), WidthClass.Phone) } }
    }

    /** [content] drawn at the largest text, its type scaled as the frame scales it. */
    @Composable
    private fun atTheLargestText(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * TextSize.Largest.percent / PERCENT), content = content)
    }

    private companion object {
        const val HILL_PATH = "Take the hill path"
        const val SHORTBOW = "Shortbow"
        const val RUN_FOR_IT = "Run for it"

        /** A scene that reads in one line. */
        const val A_ONE_LINE_SCENE = "Goblins!"

        /** A scene far longer than a page: the road's twelve times over. */
        val A_LONG_SCENE = List(12) { THE_ROAD_READS }.joinToString(" ")

        /** How many lines of a scene are always left to be read. */
        const val LEAST_LINES = 3

        /** A line of the book's text at its own size, in dp at one pixel to a dp. */
        const val LINE = 25f

        const val PERCENT = 100f

        /** Pixels from the top of a scene's ink that its raised initial alone reaches, above any letter of its line. */
        const val RISE = 8

        /** The opening's top [RISE] pixels are inked only in the first of this many parts of its width. */
        const val QUARTERS = 4

        /** Half of a colour channel's or the alpha's full measure: ink is dark and drawn. */
        const val HALF = 0.5f

        const val TABLET_WIDTH = 700
        const val NARROWEST = 360
        const val SHORTEST = 480
    }
}
