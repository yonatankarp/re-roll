package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.ui.fixtures.PressedOnTheBar
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.table.bar
import kotlin.test.Test

// The words a compact control's tooltip draws while it has the keyboard. The Kotlin UI calls the character control Party.
@OptIn(ExperimentalTestApi::class)
class TooltipWordsTest {
    private val game = checkNotNull(theOldRoadAt("road").bar(PressedOnTheBar()) {}).copy(shown = true)

    private fun reads(mac: Boolean, control: String, words: String) = inADesktopWindow {
        setContent {
            CompositionLocalProvider(LocalKeyNames provides KeyNames(mac)) {
                BookTheme { TopBar(WidthClass.Desktop, game, menuOpen = false, onMenu = {}) }
            }
        }
        onNodeWithContentDescription(control).requestFocus()
        waitForIdle()
        onNode(SemanticsMatcher.expectValue(TipWords, words)).assertExists()
    }

    @Test
    fun `on a mac the journal and party tooltips name command`() {
        reads(mac = true, "Journal", "Journal (⌘J)")
        reads(mac = true, "Party", "Party (⌘I)")
    }

    @Test
    fun `off a mac they name ctrl`() {
        reads(mac = false, "Journal", "Journal (Ctrl+J)")
        reads(mac = false, "Party", "Party (Ctrl+I)")
    }
}
