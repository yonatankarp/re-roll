package com.yonatankarp.reroll.ui.library

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class RulingsListTest {
    @Test
    fun `one ruling is counted as one and two as two`() = inADesktopWindow {
        val one = RulingRef("sage", "a.md", "Is Hush loud?")
        setContent {
            BookTheme {
                Column {
                    RulingsDrawer(listOf(one), { RulingText.Unreadable })
                    RulingsDrawer(listOf(one, one.copy(book = "errata")), { RulingText.Unreadable })
                }
            }
        }
        onNodeWithContentDescription("$RULINGS (1)").performClick()
        onNodeWithContentDescription(one.heading).assertExists()
        onNodeWithContentDescription("$RULINGS (2)").assertExists()
    }
}
