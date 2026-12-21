package com.yonatankarp.reroll.ui.update

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import com.yonatankarp.reroll.application.port.input.update.Checked
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CANCEL
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.INSTALL
import com.yonatankarp.reroll.ui.fixtures.NOT_NOW
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlannedCheck
import com.yonatankarp.reroll.ui.fixtures.RE_ROLL_1_2
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.UPDATE_INSTALLING
import com.yonatankarp.reroll.ui.fixtures.UPDATE_OFFERED
import com.yonatankarp.reroll.ui.fixtures.WatchedInstalls
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

// The update to 1.2.0 offered over the shelf of the old road.
@OptIn(ExperimentalTestApi::class)
class UpdateOfferTest {
    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `the update is offered over the shelf`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), WatchedInstalls())) }
        val expected = listOf(UPDATE_OFFERED, NOT_NOW, INSTALL, CHOOSE_AN_ADVENTURE)

        // When
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_OFFERED) }
        val actual = expected.filter { shows(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the offer tells that the saved games are kept and how much there is to download`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), WatchedInstalls())) }
        val expected = listOf(true, true)

        // When
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_OFFERED) }
        val actual = listOf(shows("Your saved games are kept."), shows("70 MB download"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `install holds the keyboard's focus as the offer opens`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), WatchedInstalls())) }
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_OFFERED) }
        val expected = true

        // When
        waitForIdle()
        val actual = onAllNodes(isFocused() and hasText(INSTALL)).fetchSemanticsNodes().size == 1

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing install installs the update offered and closes the game once its installer runs`() = inADesktopWindow {
        // Given
        val installs = WatchedInstalls()
        val closed = mutableStateListOf<Unit>()
        setContent {
            TheGame(aShelfOf(THE_OLD_ROAD), updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), installs), onHandedOver = { closed += Unit })
        }
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_OFFERED) }
        val expected = listOf(RE_ROLL_1_2) to 1

        // When
        onAllNodesWithText(INSTALL).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { closed.isNotEmpty() }
        val actual = installs.asked.toList() to closed.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing not now puts the update away and installs nothing`() = inADesktopWindow {
        // Given
        val installs = WatchedInstalls()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), installs)) }
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_OFFERED) }
        val expected = false to emptyList<Update>()

        // When
        onAllNodesWithText(NOT_NOW).onFirst().performClick()
        waitForIdle()
        val actual = shows(UPDATE_OFFERED) to installs.asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `putting the offer away installs nothing`() = inADesktopWindow {
        // Given
        val installs = WatchedInstalls()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), installs)) }
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_OFFERED) }
        val expected = false to emptyList<Update>()

        // When
        onAllNodes(isRoot()).onFirst().performMouseInput { click(Offset(2f, 2f)) }
        waitForIdle()
        val actual = shows(UPDATE_OFFERED) to installs.asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing cancel while an update is fetched stops it and goes back to the shelf without closing the game`() = inADesktopWindow {
        // Given
        val installs = WatchedInstalls(answering = CountDownLatch(1))
        val closed = mutableStateListOf<Unit>()
        setContent {
            TheGame(
                aShelfOf(THE_OLD_ROAD),
                updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), installs),
                onHandedOver = { closed += Unit },
                worker = Dispatchers.Default,
            )
        }
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_OFFERED) }
        onAllNodesWithText(INSTALL).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_INSTALLING) }
        val expected = listOf(true, false, false, true, false)

        // When
        onAllNodesWithText(CANCEL).onFirst().performClick()
        val stopped = installs.interrupted.await(WITHIN_SECONDS, TimeUnit.SECONDS)
        waitForIdle()
        val actual = listOf(stopped, shows(UPDATE_INSTALLING), shows(CANT_UPDATE), shows(CHOOSE_AN_ADVENTURE), closed.isNotEmpty())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cancel that comes once the installer has started closes the game as the installer runs`() = inADesktopWindow {
        // Given
        val installs = WatchedInstalls(answering = CountDownLatch(1), whenStopped = Installed.HandedOver)
        val closed = mutableStateListOf<Unit>()
        setContent {
            TheGame(
                aShelfOf(THE_OLD_ROAD),
                updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), installs),
                onHandedOver = { closed += Unit },
                worker = Dispatchers.Default,
            )
        }
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_OFFERED) }
        onAllNodesWithText(INSTALL).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_INSTALLING) }
        val expected = true

        // When
        onAllNodesWithText(CANCEL).onFirst().performClick()
        waitUntil(timeoutMillis = TimeUnit.SECONDS.toMillis(WITHIN_SECONDS)) { closed.isNotEmpty() }
        val actual = closed.isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an update that was not installed never closes the game`() = inADesktopWindow {
        // Given
        val closed = mutableStateListOf<Unit>()
        val installs = WatchedInstalls(Installed.Failed("the connection was reset"))
        setContent {
            TheGame(aShelfOf(THE_OLD_ROAD), updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), installs), onHandedOver = { closed += Unit })
        }
        waitUntil(timeoutMillis = PATIENCE) { shows(UPDATE_OFFERED) }
        val expected = true to false

        // When
        onAllNodesWithText(INSTALL).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(CANT_UPDATE) }
        waitForIdle()
        val actual = shows(CANT_UPDATE) to closed.isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an update found while a run is played is not offered over it`() = inADesktopWindow {
        // Given
        val answering = CountDownLatch(1)
        val working = Executors.newCachedThreadPool()
        setContent {
            TheGame(
                aShelfOf(THE_OLD_ROAD),
                updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2), answering), WatchedInstalls()),
                worker = working.asCoroutineDispatcher(),
            )
        }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        onAllNodesWithText(titleOf(THE_OLD_ROAD)).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        onAllNodesWithText(BEGIN).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) }
        val expected = false

        // When
        answering.countDown()
        // Once the worker has finished all it was given, the check has answered and its answer been sent to the shelf.
        working.shutdown()
        working.awaitTermination(WITHIN_SECONDS, TimeUnit.SECONDS)
        waitForIdle()
        val actual = shows(UPDATE_OFFERED)

        // Then
        assertEquals(expected, actual)
    }
}

// Longer than anything a test waits on should take, so one that never comes fails rather than hangs.
private const val WITHIN_SECONDS = 20L
