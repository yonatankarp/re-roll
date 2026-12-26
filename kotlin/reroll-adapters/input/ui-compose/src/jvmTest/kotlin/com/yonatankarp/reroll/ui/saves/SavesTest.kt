package com.yonatankarp.reroll.ui.saves

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.BACK_TO_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.DELETE
import com.yonatankarp.reroll.ui.fixtures.KEEP_IT
import com.yonatankarp.reroll.ui.fixtures.LOAD_THIS_GAME
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_TITLE
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

// The saved games as drawn: a save of the old road headed by its hero, kept an hour ago, and a damaged one.
@OptIn(ExperimentalTestApi::class)
class SavesTest {
    private val oldRoad = PluginId.of(THE_OLD_ROAD)
    private val ashOnTheRoad = SaveEntry.Loadable(
        SaveName(oldRoad, "kept"), cardOf(THE_OLD_ROAD), "Ash, Human fighter · 9 of 12 Hit points", titleOf(THE_OLD_ROAD),
        THE_ROAD_TITLE, "Saved · 1 hr. ago", "Dec 8, 2026, 12:00 PM", null,
    )
    private val torn = SaveEntry.Damaged(SaveName(oldRoad, "torn"), "$THE_OLD_ROAD, torn", "the card is cut short")
    private val both = SavesScreen.Listed(listOf(ashOnTheRoad, torn), selected = ashOnTheRoad.name)

    @Composable
    private fun theSaves(
        screen: SavesScreen,
        width: WidthClass = WidthClass.Desktop,
        onSelect: (SaveEntry) -> Unit = {},
        onLoad: (SaveEntry.Loadable) -> Unit = {},
        onDelete: (SaveEntry) -> Unit = {},
        onKeep: () -> Unit = {},
        onConfirmDelete: () -> Unit = {},
        onBack: () -> Unit = {},
    ) = BookTheme { Saves(screen, width, onSelect, onLoad, onDelete, onKeep, onConfirmDelete, onBack) }

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `with nothing saved the screen says so`() = inADesktopWindow {
        // Given
        setContent { theSaves(SavesScreen.Listed(emptyList())) }
        val expected = true

        // When
        val actual = shows("No saved games yet.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save selected shows its hero its adventure its scene and when it was kept`() = inADesktopWindow {
        // Given
        setContent { theSaves(both) }
        val expected = listOf(true, true, true, true)

        // When
        val actual = listOf(ashOnTheRoad.heading, titleOf(THE_OLD_ROAD), THE_ROAD_TITLE, "Saved · 1 hr. ago").map { shows(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damaged save selected says it can only be deleted and why`() = inADesktopWindow {
        // Given
        setContent { theSaves(both.copy(selected = torn.name)) }
        val expected = listOf(true, true, true)

        // When
        val actual = listOf("Damaged save", "$THE_OLD_ROAD, torn: it can't be opened, but you can delete it.", "the card is cut short").map { shows(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing a save selects it`() = inADesktopWindow {
        // Given
        val selected = mutableListOf<SaveEntry>()
        setContent { theSaves(both, onSelect = { selected += it }) }
        val expected = listOf<SaveEntry>(torn)

        // When
        onNodeWithText(torn.label, substring = true).performClick()
        val actual = selected.distinct()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `load this game loads the save selected`() = inADesktopWindow {
        // Given
        val loaded = mutableListOf<SaveEntry.Loadable>()
        setContent { theSaves(both, onLoad = { loaded += it }) }
        val expected = listOf(ashOnTheRoad)

        // When
        onNodeWithText(LOAD_THIS_GAME).performClick()
        val actual = loaded

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `delete asks about the save selected`() = inADesktopWindow {
        // Given
        val asked = mutableListOf<SaveEntry>()
        setContent { theSaves(both.copy(selected = torn.name), onDelete = { asked += it }) }
        val expected = listOf<SaveEntry>(torn)

        // When
        onNodeWithContentDescription("$DELETE ${torn.label}").performClick()
        val actual = asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while a save is thrown away neither load nor delete can be pressed`() = inADesktopWindow {
        // Given
        setContent { theSaves(both.copy(busy = true)) }
        val expected = true to true

        // When
        val actual = (SemanticsProperties.Disabled in onNodeWithText(LOAD_THIS_GAME).fetchSemanticsNode().config) to
            (SemanticsProperties.Disabled in onNodeWithContentDescription("$DELETE ${ashOnTheRoad.label}").fetchSemanticsNode().config)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damaged save selected cannot be loaded`() = inADesktopWindow {
        // Given
        val loaded = mutableListOf<SaveEntry.Loadable>()
        setContent { theSaves(both.copy(selected = torn.name), onLoad = { loaded += it }) }
        val expected = emptyList<SaveEntry.Loadable>()

        // When
        onNodeWithText(LOAD_THIS_GAME).performClick()
        val actual = loaded

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the letter about deleting a save names it and offers keep it and delete`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent {
            theSaves(both.copy(deleting = ashOnTheRoad), onKeep = { pressed += KEEP_IT }, onConfirmDelete = { pressed += DELETE })
        }
        val expected = listOf(true, true) to listOf(KEEP_IT, DELETE)

        // When
        val asked = listOf(shows("Delete this save?"), shows("${ashOnTheRoad.label}. A deleted save can't be brought back."))
        onNodeWithText(KEEP_IT).performClick()
        onAllNodesWithText(DELETE).onLast().performClick()
        val actual = asked to pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that could not be deleted says why`() = inADesktopWindow {
        // Given
        setContent { theSaves(both.copy(refusal = Notice("It couldn't be deleted.", listOf("the disk is read only")))) }
        val expected = true

        // When
        val actual = shows("It couldn't be deleted.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back sends the way back to the menu up`() = inADesktopWindow {
        // Given
        var back = 0
        setContent { theSaves(SavesScreen.Listed(emptyList()), onBack = { back++ }) }
        val expected = 1

        // When
        onNodeWithContentDescription(BACK_TO_THE_MENU).performClick()
        val actual = back

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the save selected is loaded from the foot of the page below the saves`() = onAPhone {
        // Given
        setContent { theSaves(both, WidthClass.Phone) }
        val expected = true

        // When
        val actual = onNodeWithText(LOAD_THIS_GAME).getUnclippedBoundsInRoot().top >= onNodeWithText(torn.label, substring = true).getUnclippedBoundsInRoot().bottom

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop each save carries its number key's seal`() = inADesktopWindow {
        // Given
        setContent { theSaves(both) }
        val expected = listOf(1, 1)

        // When
        val actual = listOf("1", "2").map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone no save carries a seal`() = onAPhone {
        // Given
        setContent { theSaves(both, WidthClass.Phone) }
        val expected = listOf(0, 0)

        // When
        val actual = listOf("1", "2").map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a save's words start where its padding does, with no room kept for a seal`() = onAPhone {
        // Given
        setContent { theSaves(both, WidthClass.Phone) }
        val expected = Sizes.apart

        // When
        val card = onNodeWithText(torn.label, substring = true).getUnclippedBoundsInRoot()
        val words = onNodeWithText("Damaged save", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val actual = words.left - card.left

        // Then
        assertEquals(expected, actual)
    }
}
