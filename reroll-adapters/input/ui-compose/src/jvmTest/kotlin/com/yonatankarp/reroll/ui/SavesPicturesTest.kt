package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CONTINUE
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.DELETE
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.LOAD_THIS_GAME
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.MORE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.SAVE
import com.yonatankarp.reroll.ui.fixtures.SAVE_THE_GAME
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.coversDrawn
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.pressOnTheBar
import com.yonatankarp.reroll.ui.fixtures.restartByTheMenu
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.preferences.Preferences
import com.yonatankarp.reroll.ui.saves.SAVE_PAINTING
import com.yonatankarp.reroll.ui.table.PAINTING
import com.yonatankarp.reroll.ui.table.SHARP_PAINTING
import kotlin.test.Test

/**
 * The saves as pictures, at a desktop's 1280 by 800 and a phone's 400 by 860: the shelf offering them, the saved
 * games, the question of deleting one, on a phone as well, none left, and the game screen saving, asking to start again, telling an
 * autosave that failed, and a save that cannot be taken up. Each is compared with its committed picture when CI
 * verifies; the pictures are made on Linux by CI only, since fonts render differently on each system.
 */
@OptIn(ExperimentalTestApi::class)
class SavesPicturesTest {
    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.drawn(tag: String, count: Int) {
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size == count }
    }

    /**
     * Saves of the old road: Ash's at the ambush, its autosave on the road an hour on, newest, and one whose card is
     * torn.
     */
    private fun aChestOfSaves() = Chest(alsoListed = listOf(ListedSave.Damaged(SaveName(PluginId.of(THE_OLD_ROAD), "torn"), "the card is cut short"))).apply {
        keep(aWalkOnTheOldRoad(at = "fight"), "at the ambush", hero = "Ash, Human fighter · 9 of 12 Hit points")
        keep(aWalkOnTheOldRoad(), "autosave", SaveCard.Kind.Autosave)
    }

    private fun ComposeUiTest.ontoTheSaves() {
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("Damaged save") }
        drawn(SAVE_PAINTING, 1)
    }

    private fun ComposeUiTest.ontoTheRoad() {
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onAllNodesWithText(titleOf(THE_OLD_ROAD)).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        onAllNodesWithText(BEGIN).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) {
            shows(THE_ROAD_READS) &&
                listOf(PAINTING, SHARP_PAINTING).any { onAllNodesWithTag(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        }
    }

    @Test
    fun `the shelf offering the saves on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE), chest = aChestOfSaves()) }
        // Two cards' covers, and Continue's, its save's adventure's.
        coversDrawn(3)
        waitUntil(timeoutMillis = PATIENCE) { shows(CONTINUE) }
        val expected = "shelf-saves-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the shelf offering the saves on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE), chest = aChestOfSaves()) }
        // Two cards' covers, and Continue's, its save's adventure's.
        coversDrawn(3)
        waitUntil(timeoutMillis = PATIENCE) { shows(CONTINUE) }
        val expected = "shelf-saves-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the saved games on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = aChestOfSaves()) }
        ontoTheSaves()
        val expected = "saves-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the saved games on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = aChestOfSaves()) }
        ontoTheSaves()
        val expected = "saves-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `asked whether to delete a save on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = aChestOfSaves()) }
        ontoTheSaves()
        val expected = "saves-delete-desktop"

        // When
        onAllNodesWithText(DELETE).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("Delete this save?") }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `asked whether to delete a save on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = aChestOfSaves()) }
        ontoTheSaves()
        val expected = "saves-delete-phone"

        // When
        onAllNodesWithText(DELETE).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("Delete this save?") }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `no saved games left on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(DELETE) }
        val expected = "saves-empty-desktop"

        // When
        onAllNodesWithText(DELETE).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("Delete this save?") }
        onAllNodesWithText(DELETE).onLast().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("No saved games yet.") }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a run just saved on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = "play-saved-desktop"

        // When
        pressOnTheBar(SAVE_THE_GAME)
        waitUntil(timeoutMillis = PATIENCE) { shows("Saved") }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a run just saved on a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = "play-saved-phone"

        // When
        pressOnTheBar(MORE)
        onNodeWithText(SAVE).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("Saved") }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `asked whether to start again on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = "play-restart-desktop"

        // When
        restartByTheMenu()
        waitUntil(timeoutMillis = PATIENCE) { shows("Start this adventure again") }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a run whose autosave failed on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = Chest(refusal = "No space left on device")) }
        ontoTheRoad()
        val expected = "play-autosave-failed-desktop"

        // When
        onAllNodesWithText("Take the hill path", substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("Autosave failed") }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a save that cannot be taken up again on a desktop`() = inADesktopWindow {
        // Given
        val gone = ListedSave.Kept(SaveName(PluginId.of(THE_OLD_ROAD), "gone"), cardOf(THE_OLD_ROAD), null)
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = Chest(alsoListed = listOf(gone))) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_THIS_GAME) }
        val expected = "play-unloaded-desktop"

        // When
        onAllNodesWithText(LOAD_THIS_GAME).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("This save is no longer there.") }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the saved games in the night scheme on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = aChestOfSaves(), dark = true) }
        ontoTheSaves()
        val expected = "saves-dark-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `asked whether to delete a save in the night scheme on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = aChestOfSaves(), dark = true) }
        ontoTheSaves()
        val expected = "saves-delete-dark-desktop"

        // When
        onAllNodesWithText(DELETE).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("Delete this save?") }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `asked whether to delete a save on a phone at the largest text`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = aChestOfSaves(), preferences = Preferences(textSize = TextSize.Largest)) }
        ontoTheSaves()
        val expected = "saves-delete-phone-largest-text"

        // When
        onAllNodesWithText(DELETE).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("Delete this save?") }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
