package com.yonatankarp.reroll.ui.moment

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The treasure card, drawn from the first find recorded: its title, its lines and its footer, read out as news, and
// how it comes in, timed by the test's own clock.
@OptIn(ExperimentalTestApi::class)
class MomentCardTest {
    private val treasure: Card = RecordedView.of("card-treasure").card

    @Test
    fun `the card shows its title each of its lines and its footer`() = inADesktopWindow {
        // Given
        setContent { BookTheme { MomentCard(treasure) } }
        val said = listOf("Found", "12 gp", "Spell Scroll (Magic Missile)", "Purse: 12 gp")
        val expected = said.associateWith { 1 }

        // When
        val actual = said.associateWith { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the card is read out politely as it comes`() = inADesktopWindow {
        // Given
        setContent { BookTheme { MomentCard(treasure) } }
        val expected = LiveRegionMode.Polite

        // When
        val actual = onNodeWithText("Found", useUnmergedTree = true).liveRegionAbove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the card rises into place as it comes in`() = inADesktopWindow {
        // Given
        mainClock.autoAdvance = false
        setContent { BookTheme { MomentCard(treasure) } }

        // When
        mainClock.advanceTimeBy(A_TENTH_OF_A_SECOND)
        val rising = topOf("Found")
        mainClock.advanceTimeBy(TWO_SECONDS)
        val risen = topOf("Found")
        val actual = rising - risen

        // Then
        assertTrue(actual > Dp(0f), "The card stood $actual below its place a tenth of a second in")
    }

    @Test
    fun `the card's lines come in one after the other`() = inADesktopWindow {
        // Given
        mainClock.autoAdvance = false
        setContent { BookTheme { MomentCard(treasure) } }

        // When
        mainClock.advanceTimeBy(LINES_UNDER_WAY)
        val coming = topOf(FIRST_LINE) to topOf(SECOND_LINE)
        mainClock.advanceTimeBy(TWO_SECONDS)
        val actual = (coming.first - topOf(FIRST_LINE)) to (coming.second - topOf(SECOND_LINE))

        // Then
        assertTrue(actual.first < actual.second, "The first line stood ${actual.first} below its place and the second ${actual.second}")
    }

    @Test
    fun `a glint sweeps across the card once its lines have come in and is gone after`() = inADesktopWindow {
        // Given
        mainClock.autoAdvance = false
        setContent { BookTheme { MomentCard(treasure) } }

        // When
        mainClock.advanceTimeBy(GLINT_UNDER_WAY)
        val sweeping = drawn()
        mainClock.advanceTimeBy(TWO_SECONDS)
        val settled = drawn()
        val actual = sweeping.contentEquals(settled)

        // Then
        assertFalse(actual, "The card looked the same with its lines in and the glint under way as once settled")
    }

    /** The pixels of the window, the card alone in it, as drawn this moment. */
    private fun ComposeUiTest.drawn(): IntArray {
        val drawn = onRoot().captureToImage()
        return IntArray(drawn.width * drawn.height).also { drawn.readPixels(it) }
    }

    private fun ComposeUiTest.topOf(text: String): Dp = onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot().top

    private fun SemanticsNodeInteraction.liveRegionAbove(): LiveRegionMode? {
        var node: SemanticsNode? = fetchSemanticsNode()
        while (node != null) {
            node.config.getOrNull(SemanticsProperties.LiveRegion)?.let { return it }
            node = node.parent
        }
        return null
    }

    private companion object {
        const val A_TENTH_OF_A_SECOND = 100L
        const val TWO_SECONDS = 2_000L

        /** Past the first line's start and short of the second's end, as each follows the one above it. */
        const val LINES_UNDER_WAY = 420L

        /** The card and its lines all in place, the glint a little past half way across. */
        const val GLINT_UNDER_WAY = 760L

        const val FIRST_LINE = "12 gp"
        const val SECOND_LINE = "Spell Scroll (Magic Missile)"
    }
}
