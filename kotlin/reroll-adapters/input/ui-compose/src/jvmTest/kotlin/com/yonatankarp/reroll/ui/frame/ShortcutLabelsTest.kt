package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.FrameShortcut
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ShortcutLabelsTest {
    private fun said(names: KeyNames?, enabled: Boolean = true): List<String> {
        var said = emptyList<String>()
        inADesktopWindow {
            setContent {
                CompositionLocalProvider(LocalKeyNames provides names) {
                    BookTheme { BookButton("Save", {}, enabled = enabled, command = FrameShortcut.Save) }
                }
            }
            said = onNodeWithContentDescription("Save").fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
        }
        return said
    }

    @Test
    fun `a desktop control says its key with its platform's modifier`() {
        assertEquals(listOf("Save", "⌘S"), said(KeyNames(mac = true)))
        assertEquals(listOf("Save", "Ctrl+S"), said(KeyNames(mac = false)))
    }

    @Test
    fun `a control names no key on a phone or while its key does nothing`() {
        assertEquals(listOf("Save"), said(null))
        assertEquals(listOf("Save"), said(KeyNames(mac = true), enabled = false))
    }
}
