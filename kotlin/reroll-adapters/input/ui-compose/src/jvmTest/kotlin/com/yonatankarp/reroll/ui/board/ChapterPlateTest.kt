package com.yonatankarp.reroll.ui.board

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.ChapterOpening
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ChapterPlateTest {
    private val opening = ChapterOpening("tale:road", requireNotNull(PicturePath.parse("plugins/a/assets/road.png")), "The Tale", "The Road")

    @Test
    fun `it shows the titles and closes by a press on it or its button`() = inADesktopWindow {
        var closed = 0
        setContent { BookTheme { ChapterPlate(opening, null, { closed += 1 }) } }
        onNodeWithText("The Tale").assertExists()
        onNodeWithText("The Road").performClick()
        onNodeWithContentDescription(CONTINUE).performClick()
        assertEquals(2, closed)
    }

    @Test
    fun `its button prints no key where no key is named`() = inADesktopWindow {
        var names by mutableStateOf<KeyNames?>(KeyNames(mac = false))
        setContent { CompositionLocalProvider(LocalKeyNames provides names) { BookTheme { ChapterPlate(opening, null, {}) } } }
        val named = onNodeWithContentDescription(CONTINUE).getBoundsInRoot()
        onNodeWithContentDescription("Esc").assertExists()
        names = null
        waitForIdle()
        val bare = onNodeWithContentDescription(CONTINUE).getBoundsInRoot()
        onNodeWithContentDescription("Esc").assertDoesNotExist()
        assertTrue(bare.right - bare.left < named.right - named.left)
    }
}
