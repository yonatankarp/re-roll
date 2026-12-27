package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.LOAD_THIS_GAME
import com.yonatankarp.reroll.ui.fixtures.MENU
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.leaveByTheMenu
import com.yonatankarp.reroll.ui.fixtures.openTheMenu
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// The saved games opened from a run by the bar's Menu or Ctrl+L: the run's own autosave marked current, Back returning
// to the run as it was left, and a save loaded there taking the run's place, as one loaded from the shelf does.
@OptIn(ExperimentalTestApi::class)
class SavesFromARunTest {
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

    /** Opens the saved games by the bar's Menu's Load a game, and waits for them to be listed. */
    private fun ComposeUiTest.loadAGameByTheMenu() {
        openTheMenu()
        onNode(hasText(LOAD_A_GAME) and hasAnyAncestor(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, MENU))).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_THIS_GAME) || shows(NO_SAVES) }
    }

    /** A chest holding a save of the old road at the ambush, kept before the test began. */
    private fun aChestAtTheAmbush() = Chest().apply { keep(aWalkOnTheOldRoad(at = "fight"), "at the ambush") }

    @Test
    fun `the saves opened from a run whose answer is kept mark its autosave current`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        press("Take the hill path", THE_AMBUSH_READS)
        val expected = true

        // When
        loadAGameByTheMenu()
        val actual = shows(CURRENT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with l opens the saves from a run`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        press("Take the hill path", THE_AMBUSH_READS)
        val expected = true

        // When
        onAllNodes(isRoot()).onLast().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.L) } }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_THIS_GAME) }
        val actual = shows(CURRENT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back from the saves opened from a run returns to the run as it was left, its menu put away`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        press("Take the hill path", THE_AMBUSH_READS)
        loadAGameByTheMenu()
        val expected = listOf(true, false, false)

        // When
        press(BACK_TO_THE_GAME, THE_AMBUSH_READS)
        val actual = listOf(shows(THE_AMBUSH_READS), shows(LOAD_A_GAME), shows(LOAD_THIS_GAME))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the platform's back from the saves opened from a run returns to the run without asking`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) } }
        beginTheOldRoad()
        loadAGameByTheMenu()
        val expected = listOf(true, false)

        // When
        with(back) { pressBack() }
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) }
        val actual = listOf(shows(THE_ROAD_READS), shows(LEAVE_THIS_ADVENTURE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save loaded from the saves opened from a run takes the run's place, without asking first`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), chest = aChestAtTheAmbush()) } }
        beginTheOldRoad()
        loadAGameByTheMenu()
        press(LOAD_THIS_GAME, THE_AMBUSH_READS)
        val expected = listOf(false, true)

        // When
        // The run loaded is kept, so the platform's back leaves for the shelf, never for the run it replaced.
        with(back) { pressBack() }
        waitUntil(timeoutMillis = PATIENCE) { shows(CHOOSE_AN_ADVENTURE) }
        val actual = listOf(shows(LEAVE_THIS_ADVENTURE), shows(CHOOSE_AN_ADVENTURE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the saves opened from the shelf mark nothing current after a run is left`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings()) }
        beginTheOldRoad()
        press("Take the hill path", THE_AMBUSH_READS)
        loadAGameByTheMenu()
        press(BACK_TO_THE_GAME, THE_AMBUSH_READS)
        leaveByTheMenu()
        waitUntil(timeoutMillis = PATIENCE) { shows(CHOOSE_AN_ADVENTURE) }
        val expected = false

        // When
        press("$LOAD_A_GAME (", LOAD_THIS_GAME)
        val actual = shows(CURRENT)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val CURRENT = "Current"
        const val BACK_TO_THE_GAME = "Back to the game"
        const val LEAVE_THIS_ADVENTURE = "Leave this adventure?"
        const val NO_SAVES = "No saved games yet."
    }
}
