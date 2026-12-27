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
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class RulingsDrawerTest {
    private val loud = RulingRef("sage", "answers.md", "Is Hush loud?")
    private val lost = RulingRef("errata", "gone.md", "Is Gloom dark?")

    @Test
    fun `a section without rulings has no drawer`() = inADesktopWindow {
        setContent { BookTheme { RulingsDrawer(emptyList(), { RulingText.Unreadable }) } }
        onNodeWithText("Rulings", substring = true).assertDoesNotExist()
    }

    @Test
    fun `each ruling is read when first opened and once only`() = inADesktopWindow {
        val read = mutableListOf<RulingRef>()
        setContent {
            BookTheme {
                RulingsDrawer(listOf(loud, lost), { ref ->
                    read += ref
                    if (ref == loud) RulingText.Readable("## Is Hush loud?\nNo.") else RulingText.Unreadable
                })
            }
        }
        onNodeWithContentDescription("$RULINGS (2)").performClick()
        assertEquals(emptyList(), read)
        repeat(3) { onNodeWithContentDescription(loud.heading).performClick() }
        onNodeWithText("No.").assertExists()
        // The heading is set as one, its marks not printed.
        onNodeWithText("#", substring = true).assertDoesNotExist()
        onNodeWithContentDescription(lost.heading).performClick()
        onNodeWithText(UNREADABLE).assertExists()
        assertEquals(listOf(loud, lost), read)
    }
}
