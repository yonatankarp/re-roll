package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.BrokenListing
import com.yonatankarp.reroll.ui.fixtures.BrokenSettings
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.CANNOT_READ_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.DISK_UNREADABLE
import com.yonatankarp.reroll.ui.fixtures.HeldListing
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.LOAD_THIS_GAME
import com.yonatankarp.reroll.ui.fixtures.ONE_MOMENT
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THAT_DID_NOT_WORK
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TRY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.noSettingsFor
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals

// The screens before a run where the game cannot read what they show, as on a disk that cannot be read: each says
// so, never a blank page, and offers to try again.
@OptIn(ExperimentalTestApi::class)
class FailedScreensTest {
    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.liveRegionOf(text: String) =
        onNodeWithText(text).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

    @Test
    fun `a shelf that cannot be read is told at once as an error`() = inADesktopWindow {
        // Given
        setContent { TheGame(BrokenListing(DISK_UNREADABLE)) }
        waitUntil(timeoutMillis = PATIENCE) { shows(CANNOT_READ_THE_MENU) }
        val expected = LiveRegionMode.Assertive

        // When
        val actual = liveRegionOf(CANNOT_READ_THE_MENU)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again once the disk is mended shows the shelf's adventures`() = inADesktopWindow {
        // Given
        val listing = BrokenListing(DISK_UNREADABLE)
        setContent { TheGame(listing) }
        waitUntil(timeoutMillis = PATIENCE) { shows(TRY_AGAIN) }
        listing.mended = true
        val expected = true

        // When
        onNodeWithText(TRY_AGAIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        val actual = shows(titleOf(THE_OLD_ROAD))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shelf says one moment while it lists when the reader is free`() = inADesktopWindow {
        HeldListing().use { listing ->
            // Given
            // The listing is held on a thread of its own, so the screen is drawn while it waits.
            setContent { TheGame(listing, worker = Dispatchers.Default) }
            val expected = LiveRegionMode.Polite

            // When
            val actual = liveRegionOf(ONE_MOMENT)

            // Then
            assertEquals(expected, actual)
        }
    }

    @Test
    fun `a setup whose adventure cannot be opened for now offers to try again and then its settings`() = inADesktopWindow {
        // Given
        val settings = BrokenSettings(DISK_UNREADABLE)
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), settings) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(CANNOT_BE_PLAYED) }
        settings.mended = true
        val expected = true

        // When
        onNodeWithText(TRY_AGAIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        val actual = shows(BEGIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a setup whose adventure is refused for its files offers no try again`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), noSettingsFor(THE_OLD_ROAD)) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(CANNOT_BE_PLAYED) }
        val expected = false

        // When
        val actual = shows(TRY_AGAIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saved games that cannot be listed are told as an error and listed once the disk is mended`() = inADesktopWindow {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = chest) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(LOAD_A_GAME, substring = true).fetchSemanticsNodes().isNotEmpty() }
        chest.unlistable = DISK_UNREADABLE
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(THAT_DID_NOT_WORK) }
        val told = liveRegionOf(THAT_DID_NOT_WORK)
        chest.unlistable = null
        val expected = LiveRegionMode.Assertive to true

        // When
        onNodeWithText(TRY_AGAIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_THIS_GAME) }
        val actual = told to shows(LOAD_THIS_GAME)

        // Then
        assertEquals(expected, actual)
    }
}
