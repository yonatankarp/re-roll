package com.yonatankarp.reroll.ui.library

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class RulingsTextTest {
    @Test
    fun `only paired emphasis marks leave the book's text`() = inADesktopWindow {
        val ref = RulingRef("sage", "a.md", "Is Hush loud?")
        setContent { BookTheme { RulingsDrawer(listOf(ref), { RulingText.Readable("**No**, _never_: 5 * 3 * 2 and a_b_c.") }) } }
        onNodeWithContentDescription("$RULINGS (1)").performClick()
        onNodeWithContentDescription(ref.heading).performClick()
        onNodeWithText("No, never: 5 * 3 * 2 and a_b_c.").assertExists()
    }

    // The library opens a read-aloud box with a mark that is no word of the book, so the drawer never prints it.
    @Test
    fun `a read-aloud box shows its words without the library's mark`() = inADesktopWindow {
        val ref = RulingRef("sage", "a.md", "Is Hush loud?")
        setContent { BookTheme { RulingsDrawer(listOf(ref), { RulingText.Readable("> [!read-aloud]\n> The bell tolls twice.") }) } }
        onNodeWithContentDescription("$RULINGS (1)").performClick()
        onNodeWithContentDescription(ref.heading).performClick()
        onNodeWithText("> The bell tolls twice.").assertExists()
        onNodeWithText("[!read-aloud]", substring = true).assertDoesNotExist()
    }
}
