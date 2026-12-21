package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.LEAVE
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.MENU
import com.yonatankarp.reroll.ui.fixtures.openTheMenu
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// What the game tells whoever holds its window, so closing it can ask first: whether a run on the old road would be
// lost, while it goes on and is not kept.
@OptIn(ExperimentalTestApi::class)
class PlayUnkeptTest {
    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.beginTheOldRoad() {
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) }
    }

    private fun ComposeUiTest.takeTheHillPath() {
        onNodeWithText(HILL_PATH, substring = true).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_AMBUSH_READS) }
        waitForIdle()
    }

    @Test
    fun `a run just begun would be lost`() = inADesktopWindow {
        // Given
        val told = mutableListOf<Boolean>()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), onUnkept = { told += it }) }
        val expected = true

        // When
        beginTheOldRoad()
        waitForIdle()
        val actual = told.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run whose answer is autosaved would lose nothing`() = inADesktopWindow {
        // Given
        val told = mutableListOf<Boolean>()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), onUnkept = { told += it }) }
        beginTheOldRoad()
        val expected = false

        // When
        takeTheHillPath()
        val actual = told.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run whose autosave fails would be lost`() = inADesktopWindow {
        // Given
        val told = mutableListOf<Boolean>()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), chest = Chest(refusal = "the disk is full"), onUnkept = { told += it }) }
        beginTheOldRoad()
        val expected = true

        // When
        takeTheHillPath()
        val actual = told.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run left for the menu would lose nothing more`() = inADesktopWindow {
        // Given
        val told = mutableListOf<Boolean>()
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), onUnkept = { told += it }) } }
        beginTheOldRoad()
        with(back) { pressBack() }
        val expected = false

        // When
        onNodeWithText(LEAVE).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(CHOOSE_AN_ADVENTURE) }
        waitForIdle()
        val actual = told.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with the saved games opened over it would still be lost`() = inADesktopWindow {
        // Given
        val told = mutableListOf<Boolean>()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), onUnkept = { told += it }) }
        beginTheOldRoad()
        val expected = true

        // When
        openTheMenu()
        onNode(hasText(LOAD_A_GAME) and hasAnyAncestor(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, MENU))).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(NO_SAVES) }
        waitForIdle()
        val actual = told.last()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val NO_SAVES = "No saved games yet."
        const val HILL_PATH = "Take the hill path"
    }
}
