package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.ReRoll
import com.yonatankarp.reroll.ui.fixtures.ABOUT
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.CLOSE
import com.yonatankarp.reroll.ui.fixtures.ELSEWHERE
import com.yonatankarp.reroll.ui.fixtures.GO_ELSEWHERE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.SOLBERA
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aFrameWithTwoScreens
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DrawerTest {
    @Test
    fun `about opens a drawer with the fonts' credit`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        onNodeWithText(ABOUT).performClick()
        settled()
        val actual = onAllNodesWithText(SOLBERA, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the drawer opens at the right and leaves the page in view`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        val besideThePage = 1280.dp - 360.dp
        val expected = true

        // When
        onNodeWithText(ABOUT).performClick()
        settled()
        val actual = onNodeWithText(SOLBERA, substring = true).getUnclippedBoundsInRoot().left >= besideThePage

        // Then
        assertEquals(expected, actual)
        onNodeWithText(CHOOSE_AN_ADVENTURE).assertIsDisplayed()
    }

    @Test
    fun `on a phone the drawer is a sheet that comes up from below`() = onAPhone {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        val lowerHalf = 860.dp / 2
        val expected = true

        // When
        onNodeWithText(ABOUT).performClick()
        settled()
        val actual = onNodeWithText(SOLBERA, substring = true).getUnclippedBoundsInRoot().top >= lowerHalf

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `close puts the drawer away`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(ABOUT).performClick()
        settled()
        val expected = 0

        // When
        onNodeWithText(CLOSE).performClick()
        settled()
        val actual = onAllNodesWithText(SOLBERA, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the platform's back puts the drawer away and stays on the screen`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { aFrameWithTwoScreens() } }
        onNodeWithText(GO_ELSEWHERE).performClick()
        onNodeWithText(ABOUT).performClick()
        settled()
        val expected = listOf(0, 1)

        // When
        with(back) { pressBack() }
        val actual = listOf(SOLBERA, ELSEWHERE).map { onAllNodesWithText(it, substring = true).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }
}
