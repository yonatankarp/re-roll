package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.center
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.fixtures.BACK
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.MENU
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PressedOnTheBar
import com.yonatankarp.reroll.ui.fixtures.REST
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.SAVE
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import com.yonatankarp.reroll.ui.table.bar
import kotlin.test.Test
import kotlin.test.assertEquals

// The bar's buttons named by a word a player sees, beside or under the glyph or not at all, as the bar has room for,
// never at the cost of the vitals or the steps of making a hero.
@OptIn(ExperimentalTestApi::class)
class BarWordsTest {
    /** The bar over [screen] (the road during a run by default), laid out for [width], its text at [fontScale] of the book's own. */
    private fun ComposeUiTest.theBar(width: WidthClass, fontScale: Float = 1f, screen: PlayScreen = theOldRoadAt("road")) = setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), LocalKeyNames provides KeyNames(mac = false)) {
            BookTheme { TopBar(width, screen.bar(PressedOnTheBar()) {}, menuOpen = false, onMenu = {}) }
        }
    }

    /** The bar off a run, with the game's name, laid out for [width]. */
    private fun ComposeUiTest.theBarOffARun(width: WidthClass) = setContent { BookTheme { TopBar(width, null, menuOpen = false, onMenu = {}) } }

    /** The words the bar's buttons draw, each on its button, in the order the keyboard reaches them. */
    private fun ComposeUiTest.shownWords(): List<String> =
        onAllNodes(SemanticsMatcher.keyIsDefined(BarWords)).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }.map { it.config[BarWords] }

    /** Each word drawn, as its own node, beside the button it is drawn on. */
    private fun ComposeUiTest.wordsOnTheirButtons(): List<Pair<SemanticsNode, SemanticsNode>> =
        onAllNodes(SemanticsMatcher.keyIsDefined(BarWords), useUnmergedTree = true).fetchSemanticsNodes()
            .filter { it.layoutInfo.isPlaced }
            .map { word -> word to generateSequence(word.parent) { it.parent }.first { SemanticsProperties.ContentDescription in it.config } }

    /** The words that stand level with the middle of their button, beside their glyph. */
    private fun ComposeUiTest.wordsBeside(): List<String> = wordsOnTheirButtons()
        .filter { (word, button) -> kotlin.math.abs(word.boundsInRoot.center.y - button.boundsInRoot.center.y) <= 1f }
        .map { (word, _) -> word.config[BarWords] }

    /** The words that stand below the middle of their button, under their glyph. */
    private fun ComposeUiTest.wordsUnder(): List<String> = wordsOnTheirButtons()
        .filter { (word, button) -> word.boundsInRoot.top >= button.boundsInRoot.center.y }
        .map { (word, _) -> word.config[BarWords] }

    /** The words that come nearer than [Sizes.near] to an edge of their button, where its ring is drawn. */
    private fun ComposeUiTest.wordsAtTheRing(): List<String> {
        val clear = with(density) { Sizes.near.toPx() } - 1f
        return wordsOnTheirButtons().filter { (word, button) -> !button.boundsInRoot.deflate(clear).holds(word.boundsInRoot) }.map { (word, _) -> word.config[BarWords] }
    }

    private fun Rect.holds(inner: Rect) = inner.left >= left && inner.right <= right && inner.top >= top && inner.bottom <= bottom

    /** How many texts reading [words] are drawn, placed and inside the window. */
    private fun ComposeUiTest.inView(words: String): Int {
        val window = onRoot().fetchSemanticsNode().boundsInRoot
        return onAllNodesWithText(words, useUnmergedTree = true).fetchSemanticsNodes()
            .count { it.layoutInfo.isPlaced && it.boundsInRoot.width > 0f && it.boundsInRoot.left >= window.left && it.boundsInRoot.right <= window.right }
    }

    /** The brightest ink of the word [words] as drawn, from 0 to 3. */
    private fun ComposeUiTest.brightestInkOf(words: String): Float {
        val pixels = onNode(SemanticsMatcher.expectValue(BarWords, words) and PLACED, useUnmergedTree = true).captureToImage().toPixelMap()
        return (0 until pixels.width).maxOf { x -> (0 until pixels.height).maxOf { y -> pixels[x, y].let { it.red + it.green + it.blue } } }
    }

    /** The words the tooltips hung under the bar draw. */
    private fun ComposeUiTest.tips(): List<String> =
        onAllNodes(SemanticsMatcher.keyIsDefined(TipWords), useUnmergedTree = true).fetchSemanticsNodes().map { it.config[TipWords] }

    /** A fingertip, the least a control of the bar is across, in the window's pixels. */
    private fun ComposeUiTest.fingertip(): Int = with(density) { Sizes.fingertip.roundToPx() }

    /** Every control of the bar that is cut by the window's sides, or is narrower or lower than a fingertip. */
    private fun ComposeUiTest.cutOrCramped(): List<String> {
        val window = onRoot().fetchSemanticsNode().boundsInRoot
        val fingertip = fingertip() - 1f
        return onAllNodes(hasClickAction()).fetchSemanticsNodes()
            .filter { it.boundsInRoot.left < window.left || it.boundsInRoot.right > window.right || it.size.width < fingertip || it.size.height < fingertip }
            .map { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString() }
    }

    @Test
    fun `during a run a desktop's bar shows each button's word`() = inADesktopWindow {
        // Given
        theBar(WidthClass.Desktop)
        val expected = listOf(REST, PARTY, JOURNAL, SAVE, MENU)

        // When
        settled()
        val actual = shownWords()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the largest text a desktop with room sets each word beside its glyph`() = inADesktopWindow {
        // Given
        theBar(WidthClass.Desktop, LARGEST)
        val expected = listOf(REST, PARTY, JOURNAL, SAVE, MENU)

        // When
        settled()
        val actual = wordsBeside()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the largest text a desktop's bar buttons stay a fingertip tall with their words beside`() = inADesktopWindow {
        // Given
        theBar(WidthClass.Desktop, LARGEST)
        val expected = listOf(REST, PARTY, JOURNAL, SAVE, MENU).map { fingertip() }

        // When
        settled()
        val actual = wordsOnTheirButtons().map { (_, button) -> button.size.height }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a desktop's bar button is as wide as its word, so journal's is the widest`() = inADesktopWindow {
        // Given
        theBar(WidthClass.Desktop)
        val expected = JOURNAL

        // When
        settled()
        val actual = wordsOnTheirButtons().maxBy { (_, button) -> button.size.width }.first.config[BarWords]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet, too narrow for every word beside its glyph, each word stands under its glyph`() = inATabletWindow {
        // Given
        theBar(WidthClass.Tablet)
        val expected = listOf(REST, PARTY, JOURNAL, SAVE, MENU)

        // When
        settled()
        val actual = wordsUnder()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every word stands clear of its button's ring, beside its glyph on a desktop`() = inADesktopWindow {
        // Given
        theBar(WidthClass.Desktop, LARGEST)
        val expected = emptyList<String>()

        // When
        settled()
        val actual = wordsAtTheRing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every word stands clear of its button's ring, under its glyph on a tablet`() = inATabletWindow {
        // Given
        theBar(WidthClass.Tablet)
        val expected = emptyList<String>()

        // When
        settled()
        val actual = wordsAtTheRing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the story has ended save's word is faded with its glyph, dimmer than party's`() = inADesktopWindow {
        // Given
        theBar(WidthClass.Desktop, screen = theOldRoadAt("safe-road"))
        val expected = true

        // When
        settled()
        val actual = brightestInkOf(SAVE) < brightestInkOf(PARTY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the narrowest desktop at the largest text the words give way`() = inTheNarrowestDesktopWindow {
        // Given
        theBar(WidthClass.Desktop, LARGEST)
        val expected = emptyList<String>()

        // When
        settled()
        val actual = shownWords()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the narrowest desktop at the largest text the vitals keep their figures by their labels`() = inTheNarrowestDesktopWindow {
        // Given
        theBar(WidthClass.Desktop, LARGEST)
        val expected = 1

        // When
        settled()
        val actual = inView(ASHS_FIGURES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the narrowest desktop at the largest text a button whose word gave way shows its name while it has the keyboard`() = inTheNarrowestDesktopWindow {
        // Given
        theBar(WidthClass.Desktop, LARGEST)
        val expected = listOf(REST)

        // When
        settled()
        onNodeWithContentDescription(REST).requestFocus()
        settled()
        val actual = tips()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text menu's word gives way`() = onAPhone {
        // Given
        theBar(WidthClass.Phone, LARGEST)
        val expected = emptyList<String>()

        // When
        settled()
        val actual = shownWords()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text the vitals keep their figures by their labels`() = onAPhone {
        // Given
        theBar(WidthClass.Phone, LARGEST)
        val expected = 1

        // When
        settled()
        val actual = inView(ASHS_FIGURES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the narrowest desktop at the largest text a button whose word gave way shows its name under the pointer`() = inTheNarrowestDesktopWindow {
        // Given
        theBar(WidthClass.Desktop, LARGEST)
        val expected = listOf(MENU)

        // When
        settled()
        onNodeWithContentDescription(MENU).performMouseInput { moveTo(center) }
        settled()
        val actual = tips()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the narrowest desktop at the largest text a button whose word gave way and that takes a key shows its name and key`() = inTheNarrowestDesktopWindow {
        // Given
        theBar(WidthClass.Desktop, LARGEST)
        val expected = listOf("Journal (Ctrl+J)")

        // When
        settled()
        onNodeWithContentDescription(JOURNAL).requestFocus()
        settled()
        val actual = tips()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text menu, its word given way, shows its name while held under a fingertip`() = onAPhone {
        // Given
        theBar(WidthClass.Phone, LARGEST)
        val expected = listOf(MENU)

        // When
        settled()
        mainClock.autoAdvance = false
        onNodeWithContentDescription(MENU).performTouchInput { longClick() }
        mainClock.advanceTimeByFrame()
        val actual = tips()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text menu's name held under a fingertip is put away after a while`() = onAPhone {
        // Given
        theBar(WidthClass.Phone, LARGEST)
        val expected = emptyList<String>()

        // When
        settled()
        mainClock.autoAdvance = false
        onNodeWithContentDescription(MENU).performTouchInput { longClick() }
        mainClock.advanceTimeBy(A_WHILE_MILLIS)
        val actual = tips()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a desktop with room for every word offers no long press`() = inADesktopWindow {
        // Given
        theBar(WidthClass.Desktop)
        val expected = emptyList<String>()

        // When
        settled()
        val actual = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick)).fetchSemanticsNodes().map { it.config[SemanticsProperties.ContentDescription].first() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a button showing its word and taking no key shows no tip while it has the keyboard`() = inADesktopWindow {
        // Given
        theBar(WidthClass.Desktop)
        val expected = emptyList<String>()

        // When
        settled()
        onNodeWithContentDescription(REST).requestFocus()
        settled()
        val actual = tips()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone menu shows its word where the bar has room`() = onAPhone {
        // Given
        theBar(WidthClass.Phone)
        val expected = listOf(MENU)

        // When
        settled()
        val actual = shownWords()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while a hero is made a desktop's bar names back and the menu`() = inADesktopWindow {
        // Given
        theBar(WidthClass.Desktop, screen = makingTheHero())
        val expected = listOf(BACK, MENU)

        // When
        settled()
        val actual = shownWords()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while a hero is made on the narrowest desktop at the largest text the step being made stays in view`() = inTheNarrowestDesktopWindow {
        // Given
        theBar(WidthClass.Desktop, LARGEST, makingTheHero())
        val expected = 1

        // When
        settled()
        val actual = inView(ABILITIES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `off a run a desktop's bar names the menu beside the game's name`() = inADesktopWindow {
        // Given
        theBarOffARun(WidthClass.Desktop)
        val expected = listOf(MENU)

        // When
        settled()
        val actual = shownWords()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet at the largest text every control of the bar is whole inside the window`() = inATabletWindow {
        // Given
        theBar(WidthClass.Tablet, LARGEST)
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
        theBar(WidthClass.Desktop, LARGEST)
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
        /** A node laid out where it is drawn, not one only measured. */
        val PLACED = SemanticsMatcher("placed") { it.layoutInfo.isPlaced }

        /** Longer than a name held under a fingertip stays, two seconds. */
        const val A_WHILE_MILLIS = 2000L

        /** The largest text size, 175% of the book's own. */
        const val LARGEST = 1.75f

        /** The hero's figures on the bar by their labels, Ash having 9 hit points of 12 and an armour class of 16. */
        const val ASHS_FIGURES = "HP 9/12 · AC 16"

        /** The step being made in [makingTheHero]. */
        const val ABILITIES = "Abilities"

        /** A hero being made on the old road, at the step of their abilities. */
        fun makingTheHero(): PlayScreen =
            theOldRoadOn(Page.of(aWalkOnTheOldRoad().copy(creation = RecordedView.of("creation-abilities").creation))).copy(making = Making.AllWaysIn)
    }
}
