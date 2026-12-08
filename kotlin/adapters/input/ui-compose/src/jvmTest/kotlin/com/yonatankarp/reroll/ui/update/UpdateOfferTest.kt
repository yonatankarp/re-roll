package com.yonatankarp.reroll.ui.update

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.update.Checked
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.INSTALL
import com.yonatankarp.reroll.ui.fixtures.NOT_NOW
import com.yonatankarp.reroll.ui.fixtures.PlannedCheck
import com.yonatankarp.reroll.ui.fixtures.RE_ROLL_1_2
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.UPDATE_OFFERED
import com.yonatankarp.reroll.ui.fixtures.WatchedInstalls
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.titleOf
import java.util.concurrent.CountDownLatch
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
        waitUntil { shows(UPDATE_OFFERED) }
        val actual = expected.filter { shows(it) }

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
        waitUntil { shows(UPDATE_OFFERED) }
        val expected = listOf(RE_ROLL_1_2) to 1

        // When
        onAllNodesWithText(INSTALL).onFirst().performClick()
        waitUntil { closed.isNotEmpty() }
        val actual = installs.asked.toList() to closed.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing not now puts the update away and installs nothing`() = inADesktopWindow {
        // Given
        val installs = WatchedInstalls()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), installs)) }
        waitUntil { shows(UPDATE_OFFERED) }
        val expected = false to emptyList<Update>()

        // When
        onAllNodesWithText(NOT_NOW).onFirst().performClick()
        waitForIdle()
        val actual = shows(UPDATE_OFFERED) to installs.asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an update found while a run is played is not offered over it`() = inADesktopWindow {
        // Given
        val answering = CountDownLatch(1)
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), updates = UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2), answering), WatchedInstalls())) }
        waitUntil { shows(titleOf(THE_OLD_ROAD)) }
        onAllNodesWithText(titleOf(THE_OLD_ROAD)).onFirst().performClick()
        waitUntil { shows(BEGIN) }
        onAllNodesWithText(BEGIN).onFirst().performClick()
        waitUntil { shows(THE_ROAD_READS) }
        val expected = false

        // When
        answering.countDown()
        Thread.sleep(SETTLING)
        waitForIdle()
        val actual = shows(UPDATE_OFFERED)

        // Then
        assertEquals(expected, actual)
    }
}

// Long enough for the check, let go, to answer on its worker before the screen is read.
private const val SETTLING = 300L
