package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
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
class ShortcutControlsTest {
    private val game = checkNotNull(theOldRoadAt("road").bar(PressedOnTheBar()) {}).copy(undoable = true)

    @Test
    fun `the menu's controls name their keys once each`() = inADesktopWindow {
        setContent {
            CompositionLocalProvider(LocalKeyNames provides KeyNames(mac = true)) {
                BookTheme { Column { MenuItems(game, TextSize.Regular, {}, com.yonatankarp.reroll.ui.audio.SoundSettings(), {}) } }
            }
        }
        for ((control, key) in listOf("Load a saved game" to "⌘L", UNDO to "⌘Z", "A+ Larger text" to "⌘+")) {
            val said = onNodeWithContentDescription(control).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
            assertEquals(listOf(control, key), said)
            // The printed cap is not read a second time.
            onNodeWithText(key).assertDoesNotExist()
        }
    }

    @Test
    fun `a bar button's tooltip names its key while it has the keyboard`() = inADesktopWindow {
        setContent {
            CompositionLocalProvider(LocalKeyNames provides KeyNames(mac = false)) {
                BookTheme { TopBar(WidthClass.Desktop, game.copy(shown = true), menuOpen = false, onMenu = {}) }
            }
        }
        onNodeWithContentDescription("Journal").requestFocus()
        waitForIdle()
        val said = onNodeWithContentDescription("Journal").fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
        assertEquals(listOf("Journal", "Ctrl+J"), said)
    }

    @Test
    fun `undo names no key while there is none to take`() = inADesktopWindow {
        setContent {
            CompositionLocalProvider(LocalKeyNames provides KeyNames(mac = true)) {
                BookTheme { Column { MenuItems(game.copy(undoable = false), TextSize.Regular, {}, com.yonatankarp.reroll.ui.audio.SoundSettings(), {}) } }
            }
        }
        onNodeWithContentDescription("⌘Z").assertDoesNotExist()
    }
}
