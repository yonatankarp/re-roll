package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.LEAVE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inANarrowDesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import kotlin.test.Test
import kotlin.test.assertEquals

// A question put before leaving the old road, whose safe answer names Esc beside it where keys are named. Key names follow
// the platform, not the width: a phone names none, a desktop window names them however narrow.
@OptIn(ExperimentalTestApi::class)
class PhoneNamesNoKeyTest {
    @Test
    fun `a question names no key where no key names are given`() = inADesktopWindow {
        // Given
        setContent {
            CompositionLocalProvider(LocalKeyNames provides null) {
                BookTheme { Confirmation("Leave?", "The run is kept.", "Stay", "Leave", {}, {}) }
            }
        }
        val expected = 0

        // When
        val actual = onAllNodesWithText(ESC, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the question before leaving names no key`() = onAPhone {
        // Given
        val expected = 0

        // When
        askedWhetherToLeave()
        val actual = onAllNodesWithText(ESC, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the question before leaving names esc beside its safe answer`() = inADesktopWindow {
        // Given
        val expected = 1

        // When
        askedWhetherToLeave()
        val actual = onAllNodesWithText(ESC, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a desktop window as narrow as a phone still names esc beside the safe answer`() = inANarrowDesktopWindow {
        // Given
        val expected = 1

        // When
        askedWhetherToLeave()
        val actual = onAllNodesWithText(ESC, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    /** On the old road, gone back from, so the game asks whether to leave it. */
    private fun ComposeUiTest.askedWhetherToLeave() {
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD)) } }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
        with(back) { pressBack() }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(LEAVE).fetchSemanticsNodes().isNotEmpty() }
    }
}
