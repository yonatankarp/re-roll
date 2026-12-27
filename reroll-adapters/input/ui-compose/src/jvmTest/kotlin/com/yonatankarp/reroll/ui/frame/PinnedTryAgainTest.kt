package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.remember
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.BrokenListing
import com.yonatankarp.reroll.ui.fixtures.BrokenSettings
import com.yonatankarp.reroll.ui.fixtures.BrokenStarts
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.DISK_UNREADABLE
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TRY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// On a phone the step to take after a failure, Try again, is pinned once at the page's foot, in reach of a thumb, as
// Begin, Continue and Load this game are on the same screens.
@OptIn(ExperimentalTestApi::class)
class PinnedTryAgainTest {
    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    /** How many Try agains there are, and whether the one there is stands in the lowest tenth of the window. */
    private fun ComposeUiTest.pinned(): Pair<Int, Boolean> {
        val window = onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val count = onAllNodesWithText(TRY_AGAIN).fetchSemanticsNodes().size
        val foot = onNodeWithText(TRY_AGAIN).getUnclippedBoundsInRoot().bottom
        return count to (foot > window.bottom - (window.bottom - window.top) / LOWEST_TENTH)
    }

    @Test
    fun `a shelf that cannot be read pins try again at the foot of a phones page`() = onAPhone {
        // Given
        setContent { TheGame(BrokenListing(DISK_UNREADABLE)) }
        waitUntil(timeoutMillis = PATIENCE) { shows(TRY_AGAIN) }
        val expected = 1 to true

        // When
        val actual = pinned()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a setup that cannot open its adventure pins try again at the foot of a phones page`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), BrokenSettings(DISK_UNREADABLE)) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(TRY_AGAIN) }
        val expected = 1 to true

        // When
        val actual = pinned()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saved games that cannot be listed pin try again at the foot of a phones page`() = onAPhone {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = chest) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        chest.unlistable = DISK_UNREADABLE
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(TRY_AGAIN) }
        val expected = 1 to true

        // When
        val actual = pinned()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run that could not be begun pins try again at the foot of a phones page`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { BrokenStarts() }) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(TRY_AGAIN) }
        val expected = 1 to true

        // When
        val actual = pinned()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The share of the window's height the foot's tenth is. */
        const val LOWEST_TENTH = 10
    }
}
