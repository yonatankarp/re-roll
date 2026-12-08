package com.yonatankarp.reroll.ui.look

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.LocalSystemTheme
import androidx.compose.ui.SystemTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGameAsTheSystemShowsIt
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.isDark
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.test.Test
import kotlin.test.assertEquals

// The desktop reads the system's scheme through this local alone; Compose means to hide it, so a test stands in for the system by it until then.
@Suppress("DEPRECATION")
@OptIn(ExperimentalTestApi::class, InternalComposeUiApi::class)
class SystemSchemeTest {
    @Test
    fun `the book is drawn in the dark while the system is in its dark scheme`() = inADesktopWindow {
        // Given
        setContent {
            CompositionLocalProvider(LocalSystemTheme provides SystemTheme.Dark) { TheGameAsTheSystemShowsIt(aShelfOf(THE_OLD_ROAD)) }
        }
        val expected = true

        // When
        settled()
        val actual = onRoot().isDark()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the book is drawn by day while the system is in its light scheme`() = inADesktopWindow {
        // Given
        setContent {
            CompositionLocalProvider(LocalSystemTheme provides SystemTheme.Light) { TheGameAsTheSystemShowsIt(aShelfOf(THE_OLD_ROAD)) }
        }
        val expected = false

        // When
        settled()
        val actual = onRoot().isDark()

        // Then
        assertEquals(expected, actual)
    }
}
