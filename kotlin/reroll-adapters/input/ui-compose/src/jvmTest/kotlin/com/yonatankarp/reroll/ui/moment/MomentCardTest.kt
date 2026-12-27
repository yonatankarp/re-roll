package com.yonatankarp.reroll.ui.moment

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.THE_LONG_REST_TAKEN
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_LEVELLED
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The treasure card, drawn from the first find recorded: its title, its lines and its footer, read out as news, and
// how it comes in, timed by the test's own clock; and the camp's party after a long rest and gone up a level.
/** Corin Vale's heading as drawn, its last word kept with the one before it. */
private const val HEADED_CORIN = "Corin\u00A0Vale"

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
    fun `the coin stands before the title`() = inADesktopWindow {
        // Given
        setContent { BookTheme { MomentCard(treasure) } }
        val expected = true

        // When
        val actual = leftOf("Found") - leftOf(FIRST_LINE) >= Sizes.coin

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gold hairline stands between the card's lines`() = inADesktopWindow {
        // Given
        setContent { BookTheme { MomentCard(treasure) } }
        val expected = Sizes.near + Sizes.line + Sizes.near

        // When
        val actual = topOf(SECOND_LINE) - onNodeWithText(FIRST_LINE, useUnmergedTree = true).getBoundsInRoot().bottom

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
    fun `each of the party a card tells of is read out as one, its gain among it`() = inADesktopWindow {
        // Given
        setContent { BookTheme { MomentCard(THE_LONG_REST_TAKEN) } }
        val expected = 1

        // When
        val actual = onAllNodesWithContentDescription("Corin Vale, 14 of 14 HP, +5, 2 spell slots back, 3 of 3").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest's hours stand at the far end of its title`() = inADesktopWindow {
        // Given
        setContent { BookTheme { MomentCard(THE_LONG_REST_TAKEN) } }
        val expected = Sizes.margin

        // When
        val actual = onRoot().getBoundsInRoot().right - onNodeWithText("8 hours", useUnmergedTree = true).getBoundsInRoot().right

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fanfare's title is centred over the card`() = inADesktopWindow {
        // Given
        setContent { BookTheme { MomentCard(THE_PARTY_LEVELLED) } }
        val card = onRoot().getBoundsInRoot()

        // When
        val title = onNodeWithText("Level up!", useUnmergedTree = true).getBoundsInRoot()
        val off = (title.left - card.left) - (card.right - title.right)
        val actual = off.value in -2f..2f

        // Then
        assertTrue(actual, "The title stood $off off the card's middle")
    }

    @Test
    fun `on a desktop a member's figure stands beside their name`() = inADesktopWindow {
        // Given
        setContent { BookTheme { MomentCard(THE_LONG_REST_TAKEN) } }

        // When
        val actual = topOf("14 of 14 HP") < onNodeWithText(HEADED_CORIN, useUnmergedTree = true).getBoundsInRoot().bottom

        // Then
        assertTrue(actual)
    }

    @Test
    fun `on a phone a member's figure stands under their name`() = inADesktopWindow {
        // Given
        setContent { BookTheme { CompositionLocalProvider(LocalWidthClass provides WidthClass.Phone) { MomentCard(THE_LONG_REST_TAKEN) } } }

        // When
        val actual = topOf("14 of 14 HP") >= onNodeWithText(HEADED_CORIN, useUnmergedTree = true).getBoundsInRoot().bottom

        // Then
        assertTrue(actual)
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

    private fun ComposeUiTest.leftOf(text: String): Dp = onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot().left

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
