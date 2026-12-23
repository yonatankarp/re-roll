package com.yonatankarp.reroll.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Palette
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class RulingsDrawerPicturesTest {
    @Test
    fun `an opened ruling on a desktop`() = inADesktopWindow { pictured("rulings-drawer-desktop") }

    @Test
    fun `an opened ruling on a phone`() = onAPhone { pictured("rulings-drawer-phone") }

    private fun DesktopComposeUiTest.pictured(name: String) {
        val loud = RulingRef("sage", "a.md", "Is Hush loud?")
        val text = "## Is Hush loud?\n\nNo. This made-up answer runs long enough that a narrow screen has to wrap it onto more lines."
        setContent {
            BookTheme {
                RulingsDrawer(listOf(loud, loud.copy(heading = "Is Gloom dark?")), { RulingText.Readable(text) }, Modifier.fillMaxSize().background(Palette.vellum))
            }
        }
        onNodeWithContentDescription("$RULINGS (2)").performClick()
        onNodeWithContentDescription(loud.heading).performClick()
        assertPicture(name, window())
    }
}
