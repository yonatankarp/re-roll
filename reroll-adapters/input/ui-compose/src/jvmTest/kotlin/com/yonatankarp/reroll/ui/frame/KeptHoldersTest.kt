package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.Storeroom
import com.yonatankarp.reroll.ui.fixtures.TALES
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.WatchedListing
import com.yonatankarp.reroll.ui.fixtures.WatchedStarts
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.talesListed
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.shelf.STORE
import kotlin.test.Test
import kotlin.test.assertEquals

// Each screen's holder is kept by its place on the back stack, so it outlives the screen being drawn again.
@OptIn(ExperimentalTestApi::class)
class KeptHoldersTest {
    private fun ComposeUiTest.shows(text: String): Boolean =
        onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `the shelf lists its adventures once though the player comes back to it from a setup`() = inADesktopWindow {
        // Given
        val listing = WatchedListing(THE_OLD_ROAD)
        val back = PlatformBack()
        setContent { back.watched { TheGame(listing, theSettings()) } }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        val expected = 1

        // When
        with(back) { pressBack() }
        // The setup names the adventure too, so the shelf is only back once the setup has gone.
        waitUntil(timeoutMillis = PATIENCE) { !shows(BEGIN) && shows(titleOf(THE_OLD_ROAD)) }
        val actual = listing.askedOn.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shelf lists its adventures again when the player comes back from the store`() = inADesktopWindow {
        // Given
        val listing = WatchedListing(THE_OLD_ROAD)
        setContent { TheGame(listing, theSettings(), store = Storeroom(talesListed).cases) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onNodeWithText(STORE).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(TALES.value) }
        val expected = 2

        // When
        onNodeWithContentDescription("Back to the menu").performClick()
        waitUntil(timeoutMillis = PATIENCE) { listing.askedOn.size == expected }
        val actual = listing.askedOn.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run drawn again after its screen is made anew goes on where it stood, never started again`() = inADesktopWindow {
        // Given
        val starts = WatchedStarts()
        var drawn by mutableStateOf(true)
        setContent {
            // What a platform does when it makes a screen anew: the screens leave, their saved state kept, and return.
            val saved = rememberSaveableStateHolder()
            if (drawn) saved.SaveableStateProvider(GAME) { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), starts = starts) }
        }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) }
        onNodeWithText(HILL_PATH, substring = true).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_AMBUSH_READS) }
        val expected = 1 to true

        // When
        drawn = false
        waitForIdle()
        drawn = true
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_AMBUSH_READS) || shows(THE_ROAD_READS) }
        val actual = starts.asked.size to shows(THE_AMBUSH_READS)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val HILL_PATH = "Take the hill path"

        const val GAME = "game"
    }
}
