package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.ui.fixtures.BrokenListing
import com.yonatankarp.reroll.ui.fixtures.BrokenSettings
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.DISK_UNREADABLE
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TRY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.coversDrawn
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.saves.SAVE_PAINTING
import kotlin.test.Test

/**
 * The screens before a run that cannot read what they show, the saved games with a run's earlier autosave, and a
 * phone's plate at the largest text, as pictures at a desktop's 1280 by 800 and a phone's 400 by 860.
 */
@OptIn(ExperimentalTestApi::class)
class R3bPicturesTest {
    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    /** The game with saves of the old road kept, whose listing then fails, at its saved games. */
    private fun ComposeUiTest.atSavesThatCannotBeListed() {
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = chest) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        chest.unlistable = DISK_UNREADABLE
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(TRY_AGAIN) }
    }

    /** The game at the setup of the old road, whose settings cannot be read. */
    private fun ComposeUiTest.atASetupThatCannotOpen() {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), BrokenSettings(DISK_UNREADABLE)) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(CANNOT_BE_PLAYED) }
    }

    @Test
    fun `a shelf that cannot be read on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(BrokenListing(DISK_UNREADABLE)) }
        waitUntil(timeoutMillis = PATIENCE) { shows(TRY_AGAIN) }
        val expected = "shelf-failed-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a shelf that cannot be read on a phone`() = onAPhone {
        // Given
        setContent { TheGame(BrokenListing(DISK_UNREADABLE)) }
        waitUntil(timeoutMillis = PATIENCE) { shows(TRY_AGAIN) }
        val expected = "shelf-failed-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a setup that cannot open its adventure on a desktop`() = inADesktopWindow {
        // Given
        atASetupThatCannotOpen()
        val expected = "setup-failed-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a setup that cannot open its adventure on a phone`() = onAPhone {
        // Given
        atASetupThatCannotOpen()
        val expected = "setup-failed-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `saved games that cannot be listed on a desktop`() = inADesktopWindow {
        // Given
        atSavesThatCannotBeListed()
        val expected = "saves-failed-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `saved games that cannot be listed on a phone`() = onAPhone {
        // Given
        atSavesThatCannotBeListed()
        val expected = "saves-failed-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the saved games with a runs earlier autosave on a desktop`() = inADesktopWindow {
        // Given
        val chest = Chest().apply {
            keep(aWalkOnTheOldRoad(at = "fight"), "at the ambush")
            keepAsTheEarlierAutosave(aWalkOnTheOldRoad(at = "fight"), "4f2a-earlier-autosave")
            keep(aWalkOnTheOldRoad(), "4f2a-autosave", SaveCard.Kind.Autosave)
        }
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = chest) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("Earlier autosave") && onAllNodesWithTag(SAVE_PAINTING, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        val expected = "saves-earlier-autosave-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a cards plate on a phone at the largest text`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE)) }
        coversDrawn(2)
        repeat(LARGEST_STEP) { onNodeWithText(LARGER).performClick() }
        onNodeWithText(titleOf(THE_LIGHTHOUSE)).performScrollTo()
        val expected = "shelf-plate-phone-largest-text"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private companion object {
        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4
    }
}
