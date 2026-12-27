package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.MENU
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PressedOnTheBar
import com.yonatankarp.reroll.ui.fixtures.REST
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.table.bar
import kotlin.test.Test
import kotlin.test.assertEquals

// The bar's buttons named by a word a player sees, not only by a tooltip and a screen reader's label.
@OptIn(ExperimentalTestApi::class)
class BarWordsTest {
    /** The bar during a run on the road, laid out for [width], its text at [fontScale] of the book's own. */
    private fun ComposeUiTest.theBarOnTheRoad(width: WidthClass, fontScale: Float = 1f) = setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            BookTheme { TopBar(width, theOldRoadAt("road").bar(PressedOnTheBar()) {}, menuOpen = false, onMenu = {}) }
        }
    }

    private fun ComposeUiTest.barButtons(): List<SemanticsNode> = onAllNodes(SemanticsMatcher.keyIsDefined(BarWords)).fetchSemanticsNodes()

    /** The words the bar's buttons show, in the order the keyboard reaches them. */
    private fun ComposeUiTest.shownWords(): List<String> = barButtons().map { it.config[BarWords] }

    /** A fingertip, the least a control of the bar is across, in the window's pixels. */
    private fun ComposeUiTest.fingertip(): Int = with(density) { Sizes.fingertip.roundToPx() }

    /** Every control of the bar that is cut by the window's sides, or is narrower or lower than a fingertip. */
    private fun ComposeUiTest.cutOrCramped(): List<String> {
        val window = onRoot().fetchSemanticsNode().boundsInRoot
        val fingertip = with(density) { Sizes.fingertip.toPx() } - 1f
        return onAllNodes(hasClickAction()).fetchSemanticsNodes()
            .filter { it.boundsInRoot.left < window.left || it.boundsInRoot.right > window.right || it.size.width < fingertip || it.size.height < fingertip }
            .map { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString() }
    }

    @Test
    fun `during a run a desktop's bar shows each button's word`() = inADesktopWindow {
        // Given
        theBarOnTheRoad(WidthClass.Desktop)
        val expected = listOf(REST, PARTY, JOURNAL, SAVE, MENU)

        // When
        val actual = shownWords()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the largest text a desktop's bar buttons set their words beside their glyphs and stay a fingertip tall`() = inADesktopWindow {
        // Given
        theBarOnTheRoad(WidthClass.Desktop, LARGEST)
        val expected = listOf(REST, PARTY, JOURNAL, SAVE, MENU).map { fingertip() }

        // When
        settled()
        val actual = barButtons().map { it.size.height }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a desktop's bar button is as wide as its word, so journal's is the widest`() = inADesktopWindow {
        // Given
        theBarOnTheRoad(WidthClass.Desktop)
        val expected = JOURNAL

        // When
        settled()
        val actual = barButtons().maxBy { it.size.width }.config[BarWords]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `during a run a phone's bar shows no word, its menu a glyph alone as its bar at the foot names the rest`() = onAPhone {
        // Given
        theBarOnTheRoad(WidthClass.Phone)
        val expected = emptyList<String>()

        // When
        val actual = shownWords()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text the menu stays a fingertip across, leaving the vitals their room`() = onAPhone {
        // Given
        theBarOnTheRoad(WidthClass.Phone, LARGEST)
        val expected = IntSize(fingertip(), fingertip())

        // When
        settled()
        val actual = onNodeWithContentDescription(MENU).fetchSemanticsNode().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet at the largest text each bar button sets its word under its glyph and grows taller than a fingertip`() = inATabletWindow {
        // Given
        theBarOnTheRoad(WidthClass.Tablet, LARGEST)
        val expected = listOf(REST, PARTY, JOURNAL, SAVE, MENU)

        // When
        settled()
        val actual = barButtons().filter { it.size.height > fingertip() }.map { it.config[BarWords] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet at the largest text every control of the bar is whole inside the window`() = inATabletWindow {
        // Given
        theBarOnTheRoad(WidthClass.Tablet, LARGEST)
        val expected = emptyList<String>()

        // When
        settled()
        val actual = cutOrCramped()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the narrowest desktop at the largest text every control of the bar is whole inside the window`() = inTheNarrowestDesktopWindow {
        // Given
        theBarOnTheRoad(WidthClass.Desktop, LARGEST)
        val expected = emptyList<String>()

        // When
        settled()
        val actual = cutOrCramped()

        // Then
        assertEquals(expected, actual)
    }

    /** A window just wide enough to be laid out as a desktop, 840 by 800. */
    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    private fun inTheNarrowestDesktopWindow(test: ComposeUiTest.() -> Unit) = runDesktopComposeUiTest(840, 800) { test() }

    private companion object {
        /** Save's word on the bar, shorter than what it is read out as. */
        const val SAVE = "Save"

        /** The largest text size, 175% of the book's own. */
        const val LARGEST = 1.75f
    }
}
