package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.fixtures.PressedOnTheBar
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.table.bar
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ShortcutScreenTest {
    private val game = checkNotNull(theOldRoadAt("road").bar(PressedOnTheBar()) {}).copy(undoable = true, shown = true)

    private fun ComposeUiTest.menu(names: KeyNames?, bar: GameBar = game) = setContent {
        CompositionLocalProvider(LocalKeyNames provides names) {
            BookTheme {
                Column {
                    TopBar(WidthClass.Desktop, bar, menuOpen = false, onMenu = {})
                    MenuItems(bar, TextSize.Regular, {}, SoundSettings(), {})
                }
            }
        }
    }

    private fun ComposeUiTest.said(control: String) =
        onNodeWithContentDescription(control).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

    @Test
    fun `off a mac the menu names save, load and undo with ctrl`() = inADesktopWindow {
        menu(KeyNames(mac = false))
        for ((control, key) in listOf(SAVE_GAME to "Ctrl+S", "Load a saved game" to "Ctrl+L", UNDO to "Ctrl+Z")) {
            assertEquals(listOf(control, key), said(control))
        }
    }

    @Test
    fun `a focused party button shows its name and key`() = inADesktopWindow {
        menu(KeyNames(mac = true))
        onNodeWithContentDescription("Party").requestFocus()
        waitForIdle()
        assertEquals(listOf("Party", "⌘I"), said("Party"))
        // The tooltip is drawn for the eye alone, so it is told by the window it opens.
        onAllNodes(isRoot()).assertCountEquals(2)
    }

    @Test
    fun `a difficulty that takes nothing back shows no undo and no key for it`() = inADesktopWindow {
        menu(KeyNames(mac = true), game.copy(undoable = false, undoForbidden = true))
        onNodeWithContentDescription(UNDO).assertDoesNotExist()
        onNodeWithContentDescription("⌘Z").assertDoesNotExist()
    }

    @Test
    fun `where no key is named, no node on the bar or menu names one`() = inADesktopWindow {
        menu(null)
        val named = Regex("⌘|Ctrl\\+|Esc")
        val matches = SemanticsMatcher("names a key") { node ->
            val said = node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
            val printed = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text }
            (said + printed).any(named::containsMatchIn)
        }
        onAllNodes(matches, useUnmergedTree = true).assertCountEquals(0)
    }
}
