package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.ui.fixtures.BACK_TO_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.CONTINUE
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.DELETE
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.LOAD_THIS_GAME
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.THE_SAFE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// The saves reached through the game's own routes: kept from the game screen, continued and loaded from the shelf,
// and thrown away from the saved games.
@OptIn(ExperimentalTestApi::class)
class SavesNavigationTest {
    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.press(text: String, then: String) {
        onAllNodes((hasText(text, substring = true) or hasContentDescription(text, substring = true)) and hasClickAction()).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(then) }
    }

    private fun ComposeUiTest.beginTheOldRoad() {
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        press(titleOf(THE_OLD_ROAD), BEGIN)
        press(BEGIN, THE_ROAD_READS)
    }

    /** A chest holding a save of the old road at the ambush, kept before the test began. */
    private fun aChestAtTheAmbush() = Chest().apply { keep(aWalkOnTheOldRoad(at = "fight"), "at the ambush") }

    @Test
    fun `back once an answer is kept returns to the shelf without asking`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) } }
        beginTheOldRoad()
        press("Take the hill path", THE_AMBUSH_READS)
        val expected = listOf(false, true)

        // When
        with(back) { pressBack() }
        waitUntil(timeoutMillis = PATIENCE) { shows(CHOOSE_AN_ADVENTURE) }
        val actual = listOf(shows("Leave this adventure?"), shows(CHOOSE_AN_ADVENTURE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back on a run whose answer could not be kept asks before leaving`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), chest = Chest(refusal = "the disk is full")) } }
        beginTheOldRoad()
        press("Take the hill path", THE_AMBUSH_READS)
        val expected = true

        // When
        with(back) { pressBack() }
        val actual = shows("Leave this adventure?")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shelf shown again after an answer offers to continue it`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        press("Take the hill path", THE_AMBUSH_READS)
        press("Shortbow", THE_SAFE_ROAD_READS)
        val expected = listOf(false, true)

        // When
        press(BACK_TO_THE_MENU, CHOOSE_AN_ADVENTURE)
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        val actual = listOf(shows(CONTINUE), shows("$LOAD_A_GAME (1)"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shelf with no saves offers neither continue nor the saved games`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        val expected = listOf(false, false)

        // When
        waitForIdle()
        val actual = listOf(shows(CONTINUE), shows(LOAD_A_GAME))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `continue takes up the newest save that plays on`() = inADesktopWindow {
        // Given
        val chest = aChestAtTheAmbush().apply { keep(aWalkOnTheOldRoad(at = "safe-road"), "safe", ended = true) }
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), chest = chest) }
        waitUntil(timeoutMillis = PATIENCE) { shows(CONTINUE) }
        val expected = true

        // When
        press(CONTINUE, THE_AMBUSH_READS)
        val actual = shows(THE_AMBUSH_READS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shelf whose saves have all ended offers the saved games but not continue`() = inADesktopWindow {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(at = "safe-road"), "safe", SaveCard.Kind.Autosave, ended = true) }
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), chest = chest) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        val expected = listOf(false, true)

        // When
        val actual = listOf(shows(CONTINUE), shows(LOAD_A_GAME))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save loaded from the saved games is taken up on the game screen`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), chest = aChestAtTheAmbush()) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        press(LOAD_A_GAME, "Saved · 1 hr. ago")
        val expected = true

        // When
        press(LOAD_THIS_GAME, THE_AMBUSH_READS)
        val actual = shows(THE_AMBUSH_READS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back to the menu from the saved games returns to the shelf`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), chest = aChestAtTheAmbush()) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        press(LOAD_A_GAME, "Saved · 1 hr. ago")
        val expected = true

        // When
        press(BACK_TO_THE_MENU, CHOOSE_AN_ADVENTURE)
        val actual = shows(CHOOSE_AN_ADVENTURE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save deleted from the saved games is asked about then gone`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), chest = aChestAtTheAmbush()) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        press(LOAD_A_GAME, "Saved · 1 hr. ago")
        press("$DELETE ", "Delete this save?")
        val expected = listOf(false, true)

        // When
        onAllNodesWithText(DELETE).onLast().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("No saved games yet.") }
        // The save's row is gone, so no save is selected to load; its name is told once more, as deleted.
        val actual = listOf(shows(LOAD_THIS_GAME), shows("No saved games yet."))

        // Then
        assertEquals(expected, actual)
    }
}
