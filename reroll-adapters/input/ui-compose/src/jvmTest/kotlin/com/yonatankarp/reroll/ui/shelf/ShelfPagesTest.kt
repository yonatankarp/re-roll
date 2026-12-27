package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.toSize
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THE_FERRY
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_MILL
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ORCHARD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.look.PAGE
import kotlin.test.Test
import kotlin.test.assertEquals

// The desktop shelf's right page of cards at 1280 by 800, a page of whole cards at a time, past a handful of
// adventures: the rest on the pages after, turned by Next and Previous or by Page Down and Page Up.
@OptIn(ExperimentalTestApi::class)
class ShelfPagesTest {
    private val six = arrayOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE, THE_FERRY, THE_MILL, THE_ORCHARD)

    @Test
    fun `every card on the right page lies whole inside the page's margin`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*six)) }
        listed()
        val expected = emptyList<String>()

        // When
        val actual = cardsOutsideTheRightPage()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every card on the right page beside Continue lies whole inside the page's margin`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*six), chest = Chest().apply { keep(aWalkOnTheOldRoad(), "on the road") }) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(LOAD_A_GAME, substring = true).fetchSemanticsNodes().isNotEmpty() }
        val expected = emptyList<String>()

        // When
        val actual = cardsOutsideTheRightPage()

        // Then
        assertEquals(expected, actual)
    }

    // In a window this tall two rows of cards would just fit the right page, but not with the buttons at its foot.
    // The v2 runner queues coroutines (StandardTestDispatcher), which these tests were not written for.
    @Suppress("DEPRECATION")
    @Test
    fun `in a taller window no card reaches down onto the buttons that turn the pages`() = runDesktopComposeUiTest(TALL_WIDTH, TALL_HEIGHT) {
        // Given
        setContent { TheGame(aShelfOf(*six)) }
        listed()
        val expected = emptyList<String>()

        // When
        val actual = cardsOutsideTheRightPage()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cards the right page has no room for wait on the next page`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*six)) }
        listed()
        val expected = listOf(true, false)

        // When
        val actual = listOf(shown(THE_OLD_ROAD), shown(THE_ORCHARD))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `next turns to the page after, which holds only cards the first had no room for`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*six)) }
        listed()
        val first = cardsShown()
        val expected = true to emptySet<String>()

        // When
        onNodeWithText(NEXT).performClick()
        waitForIdle()
        val after = cardsShown()
        val actual = after.isNotEmpty() to (after intersect first)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `previous turns back to the page before`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*six)) }
        listed()
        val expected = cardsShown()
        onNodeWithText(NEXT).performClick()
        waitForIdle()

        // When
        onNodeWithText(PREVIOUS).performClick()
        waitForIdle()
        val actual = cardsShown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `page down turns to the page after and page up back from a card`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*six)) }
        listed()
        onNode(hasClickAction() and hasText(titleOf(THE_OLD_ROAD))).requestFocus()
        val first = cardsShown()
        val expected = Triple(true, emptySet<String>(), first)

        // When
        keys(Key.PageDown)
        val after = cardsShown()
        keys(Key.PageUp)
        val actual = Triple(after.isNotEmpty(), after intersect first, cardsShown())

        // Then
        assertEquals(expected, actual)
    }

    // Enter on a focused card would pick it, so a button that moved the focus onto the new page's first card would have
    // the second Enter start an adventure the player never chose.
    @Test
    fun `enter on next twice turns two pages and picks nothing, next keeping the keyboard's focus`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*six)) }
        listed()
        onNodeWithText(NEXT).requestFocus()
        val expected = Triple(true, true, false)

        // When
        keys(Key.Enter)
        keys(Key.Enter)
        val actual = Triple(
            onAllNodesWithText(THE_LAST_PAGE).fetchSemanticsNodes().isNotEmpty(),
            onNodeWithText(NEXT).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused),
            onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty(),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the last page next keeps the keyboard's focus and cannot be pressed`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*six)) }
        listed()
        onNodeWithText(NEXT).requestFocus()
        val expected = true to true

        // When
        keys(Key.Enter)
        keys(Key.Enter)
        val next = onNodeWithText(NEXT).fetchSemanticsNode().config
        val actual = next.getOrNull(SemanticsProperties.Focused) to (SemanticsProperties.Disabled in next)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the page a turn opens is told when the reader is free`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*six)) }
        listed()
        val expected = LiveRegionMode.Polite

        // When
        val actual = onNodeWithText("Page 1 of", substring = true).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the page says which it is of how many`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*six)) }
        listed()
        val expected = true

        // When
        val actual = onAllNodesWithText("Page 1 of", substring = true).fetchSemanticsNodes().size == 1

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shelf whose cards fit the right page has no page to turn to`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE)) }
        waitUntil(timeoutMillis = PATIENCE) { shown(MERE_LANE) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(NEXT).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private fun ComposeUiTest.listed() = waitUntil(timeoutMillis = PATIENCE) { shown(THE_OLD_ROAD) }

    private fun ComposeUiTest.shown(adventure: String): Boolean = onAllNodesWithText(titleOf(adventure)).fetchSemanticsNodes().isNotEmpty()

    /** The adventures whose cards are on the open page, by title. */
    private fun ComposeUiTest.cardsShown(): Set<String> = six.filter { shown(it) }.toSet()

    private fun ComposeUiTest.keys(key: Key) {
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    /**
     * Each card on the screen, by its title, that reaches past the right page's margin, itself or anything drawn on it,
     * or down onto the buttons at its foot, or whose words are cut short inside it.
     */
    private fun ComposeUiTest.cardsOutsideTheRightPage(): List<String> {
        val page = onAllNodesWithTag(PAGE).fetchSemanticsNodes()[1].boundsInRoot
        // The buttons that turn the pages stand at the page's foot, below every card.
        val foot = onAllNodesWithText(NEXT).fetchSemanticsNodes().minOfOrNull { it.boundsInRoot.top } ?: page.bottom
        // The card, and everything drawn on it: its cover and its words; a card the page only measures, never drawn,
        // is not placed.
        return six.map(::titleOf).flatMap { title ->
            val card = hasClickAction() and hasAnyDescendant(hasText(title))
            onAllNodes(card or hasAnyAncestor(card), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }.map { title to it }
        }.filterNot { (_, drawn) ->
            val place = Rect(drawn.positionInRoot, drawn.size.toSize())
            page.contains(place.topLeft) && place.right <= page.right && place.bottom <= foot && !drawn.cutShort()
        }.map { (title, _) -> title }.distinct()
    }

    /** Whether this is words laid out in less height than they need, so their last lines are not drawn. */
    private fun SemanticsNode.cutShort(): Boolean {
        val laidOut = mutableListOf<TextLayoutResult>()
        val _ = config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(laidOut)
        return laidOut.any { it.didOverflowHeight }
    }

    private companion object {
        const val NEXT = "Next"
        const val PREVIOUS = "Previous"
        const val THE_LAST_PAGE = "Page 3 of 3"
        const val LOAD_A_GAME = "Load a game"
        const val TALL_WIDTH = 1280
        const val TALL_HEIGHT = 1090
    }
}
