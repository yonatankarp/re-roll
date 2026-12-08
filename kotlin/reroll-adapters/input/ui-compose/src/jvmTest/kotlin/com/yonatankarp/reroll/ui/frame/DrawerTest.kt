package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.ABOUT
import com.yonatankarp.reroll.ui.fixtures.BSD_DISCLAIMER
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.CLOSE
import com.yonatankarp.reroll.ui.fixtures.ELSEWHERE
import com.yonatankarp.reroll.ui.fixtures.GO_ELSEWHERE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.SOLBERA
import com.yonatankarp.reroll.ui.fixtures.SETTINGS
import com.yonatankarp.reroll.ui.fixtures.SOUND
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.VOLUME
import com.yonatankarp.reroll.ui.fixtures.aFrameWithTwoScreens
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.pressByKeyboard
import com.yonatankarp.reroll.ui.fixtures.stepByKeyboard
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DrawerTest {
    @Test
    fun `about opens a drawer with the fonts' credit`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        onNodeWithText(ABOUT).performClick()
        settled()
        val actual = onAllNodesWithText(SOLBERA, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `about carries the licence of the code the game's sounds are decoded with`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        onNodeWithText(ABOUT).performClick()
        settled()
        val actual = onAllNodesWithText(BSD_DISCLAIMER, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the drawer opens at the right`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = true

        // When
        onNodeWithText(ABOUT).performClick()
        settled()
        val actual = onNodeWithText(SOLBERA, substring = true).getUnclippedBoundsInRoot().left >= BESIDE_THE_PAGE

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the drawer leaves the page's heading in view beside it`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = true

        // When
        onNodeWithText(ABOUT).performClick()
        settled()
        val actual = onNodeWithText(CHOOSE_AN_ADVENTURE).getUnclippedBoundsInRoot().right <= BESIDE_THE_PAGE

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the drawer is a sheet that comes up from below`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val lowerHalf = 860.dp / 2
        val expected = true

        // When
        mainClock.autoAdvance = false
        onNodeWithText(SETTINGS).performClick()
        mainClock.advanceTimeBy(EARLY_IN_ITS_RISE)
        val actual = onNodeWithText(VOLUME).getUnclippedBoundsInRoot().top >= lowerHalf

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `close puts the drawer away and opens no other`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(ABOUT).performClick()
        settled()
        // No credit and no Close left, and About and Sound each only on the bar, with no drawer's title.
        val expected = listOf(0, 0, 1, 1)

        // When
        onNodeWithText(CLOSE).performClick()
        settled()
        val actual = listOf(SOLBERA, CLOSE, ABOUT, SOUND).map { onAllNodesWithText(it, substring = it == SOLBERA).fetchSemanticsNodes().size }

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

    @Test
    fun `close puts the sheet away on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(SETTINGS).performClick()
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
    fun `the platform's back puts the sheet away on a phone and stays on the screen`() = onAPhone {
        // Given
        val back = PlatformBack()
        setContent { back.watched { aFrameWithTwoScreens() } }
        onNodeWithText(GO_ELSEWHERE).performClick()
        onNodeWithText(SETTINGS).performClick()
        settled()
        val expected = listOf(0, 1)

        // When
        with(back) { pressBack() }
        val actual = listOf(SOLBERA, ELSEWHERE).map { onAllNodesWithText(it, substring = true).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swipe down puts the sheet away on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(SETTINGS).performClick()
        settled()
        val expected = 0

        // When
        onAllNodes(isRoot()).onLast().performTouchInput { swipeDown() }
        settled()
        val actual = onAllNodesWithText(VOLUME).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the keyboard's first step in the sheet reaches its close and enter puts the sheet away`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(SETTINGS).performClick()
        settled()
        val expected = 0

        // When
        stepByKeyboard()
        pressByKeyboard()
        settled()
        val actual = onAllNodesWithText(SOLBERA, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The left edge of a desktop drawer beside the page: the window's width less the drawer's. */
        val BESIDE_THE_PAGE = 1280.dp - 360.dp

        /** Four frames into the sheet's rise, in milliseconds: it has begun to come up and has not yet come far. */
        const val EARLY_IN_ITS_RISE = 64L
    }
}
