package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.ui.fixtures.FILTER
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.THE_FERRY
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_MILL
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ORCHARD
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.inANarrowDesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The shelf's cards by their number keys and the seals that show them: six adventures, a desktop's page of them two at
// a time.
@OptIn(ExperimentalTestApi::class)
class ShelfKeysTest {
    private val six = listOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE, THE_FERRY, THE_MILL, THE_ORCHARD)

    @Composable
    private fun aShelf(screen: ShelfScreen, width: WidthClass = WidthClass.Desktop, onFilter: (String) -> Unit = {}, onPick: (AdventureCard) -> Unit = {}) =
        BookTheme { Shelf(screen, width, onFilter, onPick, onContinue = {}, onSaves = {}) }

    private fun ComposeUiTest.keys(key: Key) {
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    /** What the card of [adventure] says, its texts joined. */
    private fun ComposeUiTest.said(adventure: String): String =
        onNode(hasClickAction() and hasText(titleOf(adventure), substring = true)).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString { it.text }

    @Test
    fun `a card's number key picks its adventure`() = onAPhone {
        // Given
        val picked = mutableListOf<String>()
        setContent { aShelf(ShelfScreen.Listed(six.map(::cardOf)), WidthClass.Phone, onPick = { picked += it.id.value }) }
        val expected = listOf(THE_FERRY)

        // When
        keys(Key.Four)
        val actual = picked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each card carries the seal of its number key read out after its words where keys are named`() = inANarrowDesktopWindow {
        // Given
        setContent { aShelf(ShelfScreen.Listed(six.map(::cardOf)), WidthClass.Phone) }
        val expected = listOf("1", "6")

        // When
        val actual = listOf(THE_OLD_ROAD, THE_ORCHARD).map { said(it).substringAfterLast(", ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the cards of a later page keep their numbers`() = inADesktopWindow {
        // Given
        setContent { aShelf(ShelfScreen.Listed(six.map(::cardOf))) }
        onNodeWithText("Next").performClick()
        waitForIdle()
        val expected = "3"

        // When
        val actual = said(THE_LIGHTHOUSE).substringAfterLast(", ")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop a number key picks nothing on a page not open`() = inADesktopWindow {
        // Given
        val picked = mutableListOf<String>()
        setContent { aShelf(ShelfScreen.Listed(six.map(::cardOf)), onPick = { picked += it.id.value }) }
        val expected = emptyList<String>()

        // When
        keys(Key.Three)
        val actual = picked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop a number key picks a card of the page open`() = inADesktopWindow {
        // Given
        val picked = mutableListOf<String>()
        setContent { aShelf(ShelfScreen.Listed(six.map(::cardOf)), onPick = { picked += it.id.value }) }
        onNodeWithText("Next").performClick()
        waitForIdle()
        val expected = listOf(THE_LIGHTHOUSE)

        // When
        keys(Key.Three)
        val actual = picked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the second card's key picks it on the page open`() = inADesktopWindow {
        // Given
        val picked = mutableListOf<String>()
        setContent { aShelf(ShelfScreen.Listed(six.map(::cardOf)), onPick = { picked += it.id.value }) }
        val expected = listOf(MERE_LANE)

        // When
        keys(Key.Two)
        val actual = picked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet the cards of the second row carry the numbers after the first row's`() = inATabletWindow {
        // Given
        setContent { aShelf(ShelfScreen.Listed(six.map(::cardOf)), WidthClass.Tablet) }
        val expected = listOf("3", "4")

        // When
        val actual = listOf(THE_LIGHTHOUSE, THE_FERRY).map { said(it).substringAfterLast(", ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number key pressed in the filter picks nothing`() = inADesktopWindow {
        // Given
        val picked = mutableListOf<String>()
        setContent { aShelf(ShelfScreen.Listed(six.map(::cardOf)), onPick = { picked += it.id.value }) }
        val expected = emptyList<String>()

        // When
        onNodeWithContentDescription(FILTER).apply { requestFocus() }.performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = picked

        // Then
        assertEquals(expected, actual)
    }
}
