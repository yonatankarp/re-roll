package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.NO_ADVENTURES
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ShelfTest {
    @Test
    fun `the shelf shows each adventure by its id`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Shelf(aShelfHolding(THE_OLD_ROAD, MERE_LANE), WidthClass.Desktop) } }
        val expected = listOf(THE_OLD_ROAD, MERE_LANE)

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty shelf says there are no adventures to play`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Shelf(ShelfScreen.Listed(emptyList()), WidthClass.Desktop) } }
        val expected = 1

        // When
        val actual = onAllNodesWithText(NO_ADVENTURES).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the adventures are being listed the shelf does not say there are none`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Shelf(ShelfScreen.Listing, WidthClass.Desktop) } }
        val expected = 0

        // When
        val actual = onAllNodesWithText(NO_ADVENTURES).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the adventures stand one above the other`() = onAPhone {
        // Given
        setContent { BookTheme { Shelf(aShelfHolding(THE_OLD_ROAD, MERE_LANE), WidthClass.Phone) } }
        val expected = true

        // When
        val (first, second) = listOf(THE_OLD_ROAD, MERE_LANE).map { cardOf(it) }
        val actual = second.top >= first.bottom

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet two adventures share a row and a third starts the next`() = inATabletWindow {
        // Given
        setContent { BookTheme { Shelf(aShelfHolding(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE), WidthClass.Tablet) } }
        val expected = listOf(true, true)

        // When
        val (first, second, third) = listOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE).map { cardOf(it) }
        val actual = listOf(second.top == first.top, third.top >= first.bottom)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop three adventures share a row`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Shelf(aShelfHolding(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE), WidthClass.Desktop) } }
        val expected = listOf(true, true)

        // When
        val (first, second, third) = listOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE).map { cardOf(it) }
        val actual = listOf(second.top == first.top, third.top == first.top)

        // Then
        assertEquals(expected, actual)
    }

    private fun aShelfHolding(vararg adventures: String) = ShelfScreen.Listed(adventures.map(PluginId::of))

    private fun ComposeUiTest.cardOf(adventure: String): DpRect = onNodeWithText(adventure).getUnclippedBoundsInRoot()
}
