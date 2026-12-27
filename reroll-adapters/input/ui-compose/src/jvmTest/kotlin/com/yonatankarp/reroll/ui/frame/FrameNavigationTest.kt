package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.ELSEWHERE
import com.yonatankarp.reroll.ui.fixtures.GO_ELSEWHERE
import com.yonatankarp.reroll.ui.fixtures.ON_THE_SHELF
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.aFrameWithTwoScreens
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class FrameNavigationTest {
    @Test
    fun `the frame opens on the screen it starts at`() = inADesktopWindow {
        // Given
        setContent { aFrameWithTwoScreens() }
        val expected = 1

        // When
        val actual = onAllNodesWithText(ON_THE_SHELF).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going to another screen shows it in place of the first`() = inADesktopWindow {
        // Given
        setContent { aFrameWithTwoScreens() }
        val expected = listOf(0, 1)

        // When
        onNodeWithText(GO_ELSEWHERE).performClick()
        waitForIdle()
        val actual = listOf(ON_THE_SHELF, ELSEWHERE).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the platform's back goes back to the screen before`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { aFrameWithTwoScreens() } }
        onNodeWithText(GO_ELSEWHERE).performClick()
        waitForIdle()
        val expected = listOf(1, 0)

        // When
        with(back) { pressBack() }
        val actual = listOf(ON_THE_SHELF, ELSEWHERE).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }
}
