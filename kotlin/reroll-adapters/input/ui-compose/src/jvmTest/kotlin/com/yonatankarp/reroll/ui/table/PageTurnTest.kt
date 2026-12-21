package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.HELD_FAST
import com.yonatankarp.reroll.ui.fixtures.LOOSE_AN_ARROW
import com.yonatankarp.reroll.ui.fixtures.SAFE_ROAD_PAINTING
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import kotlin.test.Test
import kotlin.test.assertEquals

// A new page or painting coming in, the book's quiet turn, timed by the test's own clock: what comes in fades in over
// a quarter of a second, and a page takes no pick until it has.
@OptIn(ExperimentalTestApi::class)
class PageTurnTest {
    @Test
    fun `a number key pressed as a page comes in is not taken and one pressed once it has come in is`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        var screen by mutableStateOf(theOldRoadAt("road"))
        setContent { aPlay(screen, onChoose = { chosen += it.option }) }
        waitForIdle()
        mainClock.autoAdvance = false
        val expected = listOf(LOOSE_AN_ARROW)

        // When
        screen = theOldRoadAt("fight")
        mainClock.advanceTimeByFrame()
        pressOne()
        mainClock.advanceTimeBy(QUARTER_SECOND + A_FEW_FRAMES)
        pressOne()
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice pressed on a page still coming in is not taken`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        var screen by mutableStateOf(theOldRoadAt("road"))
        setContent { aPlay(screen, onChoose = { chosen += it.option }) }
        waitForIdle()
        mainClock.autoAdvance = false
        val expected = emptyList<Option.Id>()

        // When
        screen = theOldRoadAt("fight")
        mainClock.advanceTimeByFrame()
        onNodeWithText(SHORTBOW).performClick()
        mainClock.advanceTimeByFrame()
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a refusal told on the page does not bring the page in again`() = inADesktopWindow {
        // Given
        var screen by mutableStateOf(theOldRoadAt("fight"))
        setContent { aPlay(screen) }
        waitForIdle()
        val settled = pixelsOf(onNodeWithText(THE_AMBUSH_READS))
        mainClock.autoAdvance = false
        val expected = true

        // When
        screen = theOldRoadAt("fight", refusal = HELD_FAST)
        mainClock.advanceTimeByFrame()
        val actual = pixelsOf(onNodeWithText(THE_AMBUSH_READS)).contentEquals(settled)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a new painting cut to fill the left page comes in`() = inADesktopWindow {
        // Given
        var screen by mutableStateOf(theOldRoadAt("road"))
        setContent { aPlay(screen) }
        waitForIdle()
        mainClock.autoAdvance = false
        val expected = false

        // When
        screen = theOldRoadAt("road", picture = SAFE_ROAD_PAINTING)
        mainClock.advanceTimeByFrame()
        val coming = pixelsOf(onNodeWithTag(PAINTING, useUnmergedTree = true))
        mainClock.advanceTimeBy(QUARTER_SECOND + A_FEW_FRAMES)
        val actual = coming.contentEquals(pixelsOf(onNodeWithTag(PAINTING, useUnmergedTree = true)))

        // Then
        assertEquals(expected, actual)
    }

    private fun ComposeUiTest.pressOne() {
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        mainClock.advanceTimeByFrame()
    }

    /** The pixels of [node] as drawn this moment. */
    private fun pixelsOf(node: SemanticsNodeInteraction): IntArray {
        val drawn = node.captureToImage()
        return IntArray(drawn.width * drawn.height).also { drawn.readPixels(it) }
    }

    private companion object {
        const val SHORTBOW = "Shortbow"

        /** How long a page takes to come in, as the book's quiet turn sets it. */
        const val QUARTER_SECOND = 250L

        /** Long enough for a fade begun on the next frame to finish, and far short of another quarter second. */
        const val A_FEW_FRAMES = 50L
    }
}
