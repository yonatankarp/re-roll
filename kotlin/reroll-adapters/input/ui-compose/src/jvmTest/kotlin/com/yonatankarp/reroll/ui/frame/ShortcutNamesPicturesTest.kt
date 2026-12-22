package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.fixtures.PressedOnTheBar
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.table.bar
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ShortcutNamesPicturesTest {
    private val game = checkNotNull(theOldRoadAt("road").bar(PressedOnTheBar()) {}).copy(undoable = true, shown = true)

    @Test
    fun `the menu on a desktop names its keys`() = inADesktopWindow { menu("shortcut-names-menu-desktop", KeyNames(mac = true)) }

    @Test
    fun `the menu on a phone names none`() = onAPhone { menu("shortcut-names-menu-phone", null) }

    @Test
    fun `a bar button's tooltip on a desktop`() = inADesktopWindow {
        setContent {
            CompositionLocalProvider(LocalKeyNames provides KeyNames(mac = false)) {
                BookTheme { TopBar(WidthClass.Desktop, game, menuOpen = false, onMenu = {}) }
            }
        }
        onNodeWithContentDescription("Journal").requestFocus()
        assertPicture("shortcut-names-tooltip-desktop", window())
    }

    private fun DesktopComposeUiTest.menu(name: String, names: KeyNames?) {
        setContent {
            CompositionLocalProvider(LocalKeyNames provides names) {
                BookTheme { Column(Modifier.fillMaxSize().background(Palette.vellum)) { MenuItems(game, TextSize.Regular, {}, SoundSettings(), {}) } }
            }
        }
        assertPicture(name, window())
    }
}
