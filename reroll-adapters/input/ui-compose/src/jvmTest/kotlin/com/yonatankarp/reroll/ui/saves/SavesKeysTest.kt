package com.yonatankarp.reroll.ui.saves

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.BACK_TO_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.DELETE
import com.yonatankarp.reroll.ui.fixtures.KEEP_IT
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The saved games by keyboard, and where the keyboard's focus goes once a letter about deleting one is put away: three
// saves of the old road, kept at the road, the ambush and the village.
@OptIn(ExperimentalTestApi::class)
class SavesKeysTest {
    private val oldRoad = PluginId.of(THE_OLD_ROAD)

    // Each kept at its own time, so each is read out, and its Delete named, apart from the others.
    private fun aSaveAt(scene: String, kept: String) = SaveEntry.Loadable(
        SaveName(oldRoad, scene), cardOf(THE_OLD_ROAD), titleOf(THE_OLD_ROAD), null, scene, kept, null, null,
    )
    private val atTheRoad = aSaveAt("The Old Road", "Autosave · 2 min. ago")
    private val atTheAmbush = aSaveAt("Ambush", "Saved · 1 hr. ago")
    private val atTheVillage = aSaveAt("Back to the Village", "Saved · yesterday")
    private val three = listOf(atTheRoad, atTheAmbush, atTheVillage)

    /** The saves screen over [saves], selecting, asking, keeping and deleting as its holder does. */
    private fun ComposeUiTest.theSaves(
        saves: List<SaveEntry>,
        selected: SaveEntry,
        loaded: MutableList<SaveEntry> = mutableListOf(),
        busy: Boolean = false,
    ) {
        var screen by mutableStateOf(SavesScreen.Listed(saves, selected = selected.name, busy = busy))
        setContent {
            BookTheme {
                Saves(
                    screen, WidthClass.Desktop,
                    onSelect = { screen = screen.copy(selected = it.name) },
                    onLoad = { loaded += it },
                    onDelete = { screen = screen.copy(deleting = it) },
                    onKeep = { screen = screen.copy(deleting = null) },
                    onConfirmDelete = {
                        val gone = screen.deleting
                        val place = screen.saves.indexOf(gone)
                        val left = screen.saves - listOfNotNull(gone).toSet()
                        screen = SavesScreen.Listed(left, selected = left.getOrNull(place.coerceAtMost(left.size - 1))?.name)
                    },
                    onBack = {},
                )
            }
        }
    }

    private fun ComposeUiTest.keys(key: Key) {
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun SemanticsNodeInteraction.focused(): Boolean = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true

    private fun ComposeUiTest.selected(save: SaveEntry): Boolean = onAllNodesWithContentDescription("$DELETE ${save.label}").fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.row(save: SaveEntry.Loadable) = onAllNodesWithText(save.scene!!).onLast()

    private fun ComposeUiTest.deleteAsked(save: SaveEntry) {
        onNodeWithContentDescription("$DELETE ${save.label}").performClick()
        waitForIdle()
    }

    @Test
    fun `a save's number key selects it`() = inADesktopWindow {
        // Given
        theSaves(three, atTheRoad)
        val expected = true

        // When
        keys(Key.Two)
        val actual = selected(atTheAmbush)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the down arrow moves to the next save and selects it`() = inADesktopWindow {
        // Given
        theSaves(three, atTheRoad)
        row(atTheRoad).requestFocus()
        val expected = true to true

        // When
        keys(Key.DirectionDown)
        val actual = row(atTheAmbush).focused() to selected(atTheAmbush)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `return on a save loads it`() = inADesktopWindow {
        // Given
        val loaded = mutableListOf<SaveEntry>()
        theSaves(three, atTheRoad, loaded)
        row(atTheAmbush).requestFocus()
        val expected = listOf<SaveEntry>(atTheAmbush)

        // When
        keys(Key.Enter)
        val actual = loaded

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `return on a save loads nothing while a save is being deleted`() = inADesktopWindow {
        // Given
        val loaded = mutableListOf<SaveEntry>()
        theSaves(three, atTheRoad, loaded, busy = true)
        row(atTheAmbush).requestFocus()
        val expected = emptyList<SaveEntry>()

        // When
        keys(Key.Enter)
        val actual = loaded

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the letter about deleting a save opens with keep it holding the keyboard's focus`() = inADesktopWindow {
        // Given
        theSaves(three, atTheAmbush)
        val expected = true

        // When
        deleteAsked(atTheAmbush)
        val actual = onNodeWithText(KEEP_IT).focused()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping the save asked about puts the keyboard's focus back on delete`() = inADesktopWindow {
        // Given
        theSaves(three, atTheAmbush)
        deleteAsked(atTheAmbush)
        val expected = true

        // When
        onNodeWithText(KEEP_IT).performClick()
        waitForIdle()
        val actual = onNodeWithContentDescription("$DELETE ${atTheAmbush.label}").focused()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the save asked about is deleted the save that takes its place has the keyboard's focus`() = inADesktopWindow {
        // Given
        theSaves(three, atTheAmbush)
        deleteAsked(atTheAmbush)
        val expected = true

        // When
        onAllNodesWithText(DELETE).onLast().performClick()
        waitForIdle()
        val actual = row(atTheVillage).focused()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the last save is deleted back has the keyboard's focus`() = inADesktopWindow {
        // Given
        theSaves(listOf(atTheRoad), atTheRoad)
        deleteAsked(atTheRoad)
        val expected = true

        // When
        onAllNodesWithText(DELETE).onLast().performClick()
        waitForIdle()
        val actual = onNodeWithContentDescription(BACK_TO_THE_MENU).focused()

        // Then
        assertEquals(expected, actual)
    }
}
