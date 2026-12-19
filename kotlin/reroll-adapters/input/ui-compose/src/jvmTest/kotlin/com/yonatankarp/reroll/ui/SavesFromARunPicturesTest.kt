package com.yonatankarp.reroll.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.MENU
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.openTheMenu
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

/**
 * The saved games reached from a run on the old road by the bar's Menu, once its first answer is autosaved, the run's
 * own autosave marked Current, at a desktop's 1280 by 800 and a phone's 400 by 860. Each is compared with its
 * committed picture when CI verifies; the pictures are made on Linux by CI only, since fonts render differently on
 * each system.
 */
@OptIn(ExperimentalTestApi::class)
class SavesFromARunPicturesTest {
    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    /** Begins the old road, takes the hill path, and opens the saved games by the Menu's Load a game. */
    private fun ComposeUiTest.toTheSavesFromTheHillPath() {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) }
        onNodeWithText(HILL_PATH, substring = true).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_AMBUSH_READS) }
        openTheMenu()
        onNode(hasText(LOAD_A_GAME) and hasAnyAncestor(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, MENU))).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(CURRENT) }
        settled()
    }

    @Test
    fun `the saves reached from a run on a desktop`() = inADesktopWindow {
        // Given
        toTheSavesFromTheHillPath()
        val expected = "saves-from-a-run-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the saves reached from a run on a phone`() = onAPhone {
        // Given
        toTheSavesFromTheHillPath()
        val expected = "saves-from-a-run-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private companion object {
        const val HILL_PATH = "Take the hill path"
        const val CURRENT = "Current"
    }
}
