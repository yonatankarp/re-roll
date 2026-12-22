package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import kotlin.test.Test
import kotlin.test.assertEquals

class KeyNamesEscTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `esc is said as it is, with no modifier`() {
        for (mac in listOf(true, false)) {
            inADesktopWindow {
                setContent { CompositionLocalProvider(LocalKeyNames provides KeyNames(mac)) { BookTheme { BookButton("Continue", {}, keycap = "Esc") } } }
                val said = onNodeWithContentDescription("Continue").fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
                assertEquals(listOf("Continue", "Esc"), said)
            }
        }
    }
}
