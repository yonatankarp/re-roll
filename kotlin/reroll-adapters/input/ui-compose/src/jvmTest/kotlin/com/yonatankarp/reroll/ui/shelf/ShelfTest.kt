package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.DpRect
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.FILTER
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.NO_ADVENTURES
import com.yonatankarp.reroll.ui.fixtures.OLD_ROAD_PAINTING
import com.yonatankarp.reroll.ui.fixtures.ONE_MOMENT
import com.yonatankarp.reroll.ui.fixtures.THE_FERRY
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_MILL
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ORCHARD
import com.yonatankarp.reroll.ui.fixtures.THE_TOWER
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.covers
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ShelfTest {
    private val six = listOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE, THE_FERRY, THE_MILL, THE_ORCHARD)

    @Test
    fun `a card shows the adventures title its levels and its blurb`() = inADesktopWindow {
        // Given
        setContent { aShelf(aShelfHolding(THE_LIGHTHOUSE)) }
        val expected = listOf("The Lighthouse at Gull Point", "Levels 1-3", "The lamp has gone dark.")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    // The leather plate drawn where there is no cover shows the title again; the card a screen reader reads, its parts
    // merged, holds the title once.
    @Test
    fun `a card without a cover gives its title to a screen reader once`() = inADesktopWindow {
        // Given
        setContent { aShelf(aShelfHolding(THE_LIGHTHOUSE)) }
        val expected = 1

        // When
        val read = onNodeWithText(titleOf(THE_LIGHTHOUSE)).fetchSemanticsNode().config[SemanticsProperties.Text]
        val actual = read.count { it.text == titleOf(THE_LIGHTHOUSE) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card of an adventure that names no levels says nothing of them`() = inADesktopWindow {
        // Given
        setContent { aShelf(aShelfHolding(MERE_LANE)) }
        val expected = 0

        // When
        val actual = onAllNodesWithText("Levels", substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card shows its cover once it is read`() = inADesktopWindow {
        // Given
        val shelf = aShelfHolding(THE_OLD_ROAD, MERE_LANE).copy(covers = mapOf(PluginId.of(THE_OLD_ROAD) to OLD_ROAD_PAINTING))
        setContent { aShelf(shelf) }
        val expected = 1

        // When
        val actual = covers()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty shelf says there are no adventures to play`() = inADesktopWindow {
        // Given
        setContent { aShelf(ShelfScreen.Listed(emptyList())) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(NO_ADVENTURES).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the adventures are being listed the shelf does not say there are none`() = inADesktopWindow {
        // Given
        setContent { aShelf(ShelfScreen.Listing) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(NO_ADVENTURES).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone while the adventures are being listed the shelf asks for a moment and does not say there are none`() = onAPhone {
        // Given
        setContent { aShelf(ShelfScreen.Listing, WidthClass.Phone) }
        val expected = listOf(1, 0)

        // When
        val actual = listOf(ONE_MOMENT, NO_ADVENTURES).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a handful of adventures is shown with no filter`() = inADesktopWindow {
        // Given
        setContent { aShelf(aShelfHolding(*six.drop(1).toTypedArray())) }
        val expected = 0

        // When
        val actual = onAllNodesWithContentDescription(FILTER).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more than a handful of adventures are shown under a filter`() = inADesktopWindow {
        // Given
        setContent { aShelf(aShelfHolding(*six.toTypedArray())) }
        val expected = 1

        // When
        val actual = onAllNodesWithContentDescription(FILTER).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what is typed in the filter is sent up`() = inADesktopWindow {
        // Given
        val typed = mutableListOf<String>()
        setContent { aShelf(aShelfHolding(*six.toTypedArray()), onFilter = { typed += it }) }
        val expected = listOf("mill")

        // When
        onNodeWithContentDescription(FILTER).performTextInput("mill")
        val actual = typed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shelf shows only the adventures the filter matches`() = inADesktopWindow {
        // Given
        setContent { aShelf(aShelfHolding(*six.toTypedArray()).copy(filter = " MILL")) }
        val expected = listOf(titleOf(THE_MILL))

        // When
        val actual = six.map(::titleOf).filter { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a filter that matches nothing says so in words`() = inADesktopWindow {
        // Given
        setContent { aShelf(aShelfHolding(*six.toTypedArray()).copy(filter = " no such adventure ")) }
        val expected = 1

        // When
        val actual = onAllNodesWithText("No adventure's title has “no such adventure” in it. Try a shorter word.")
            .fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking a card sends its adventure up`() = inADesktopWindow {
        // Given
        val picked = mutableListOf<AdventureCard>()
        setContent { aShelf(aShelfHolding(THE_OLD_ROAD, THE_TOWER), onPick = { picked += it }) }
        val expected = listOf(cardOf(THE_TOWER))

        // When
        onNodeWithText(titleOf(THE_TOWER)).performClick()
        val actual = picked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the adventures stand one above the other`() = onAPhone {
        // Given
        setContent { aShelf(aShelfHolding(THE_OLD_ROAD, MERE_LANE), WidthClass.Phone) }
        val expected = true

        // When
        val (first, second) = listOf(THE_OLD_ROAD, MERE_LANE).map { boundsOf(it) }
        val actual = second.top >= first.bottom

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet two adventures share a row and a third starts the next`() = inATabletWindow {
        // Given
        setContent { aShelf(aShelfHolding(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE), WidthClass.Tablet) }
        val expected = listOf(true, true)

        // When
        val (first, second, third) = listOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE).map { boundsOf(it) }
        val actual = listOf(second.top == first.top, third.top >= first.bottom)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop two adventures share a row of the right page and a third does not join it`() = inADesktopWindow {
        // Given
        setContent { aShelf(aShelfHolding(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE), WidthClass.Desktop) }
        val expected = listOf(true, true)

        // When
        val (first, second) = listOf(THE_OLD_ROAD, MERE_LANE).map { boundsOf(it) }
        // The third starts the next row, or the next page where the right page has no room for a second row.
        val third = onAllNodesWithText(titleOf(THE_LIGHTHOUSE)).fetchSemanticsNodes().isEmpty() || boundsOf(THE_LIGHTHOUSE).top >= first.bottom
        val actual = listOf(second.top == first.top, third)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folder of adventures linked from elsewhere is told at once to a screen reader`() = inADesktopWindow {
        // Given
        val notice = linkedAway("books")
        setContent { aShelf(ShelfScreen.Listed(listOf(cardOf(THE_OLD_ROAD)), unread = listOf(notice))) }
        val expected = LiveRegionMode.Assertive

        // When
        val actual = onNodeWithText(notice.words).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

        // Then
        assertEquals(expected, actual)
    }

    @Composable
    private fun aShelf(
        screen: ShelfScreen,
        width: WidthClass = WidthClass.Desktop,
        onFilter: (String) -> Unit = {},
        onPick: (AdventureCard) -> Unit = {},
        onContinue: (ListedSave.Kept) -> Unit = {},
        onSaves: () -> Unit = {},
    ) = BookTheme { Shelf(screen, width, onFilter, onPick, onContinue, onSaves) }

    /** The tests' adventures [adventures] on the shelf, in the order given. */
    private fun aShelfHolding(vararg adventures: String) = ShelfScreen.Listed(adventures.map(::cardOf))

    /** Where the card of the tests' adventure [adventure] is, found by its title. */
    private fun ComposeUiTest.boundsOf(adventure: String): DpRect = onNodeWithText(titleOf(adventure)).getUnclippedBoundsInRoot()
}
