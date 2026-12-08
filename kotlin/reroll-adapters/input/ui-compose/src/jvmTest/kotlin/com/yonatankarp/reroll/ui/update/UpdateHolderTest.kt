package com.yonatankarp.reroll.ui.update

import com.yonatankarp.reroll.application.port.input.update.Checked
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.ui.fixtures.BrokenUpdates
import com.yonatankarp.reroll.ui.fixtures.PlannedCheck
import com.yonatankarp.reroll.ui.fixtures.RE_ROLL_1_2
import com.yonatankarp.reroll.ui.fixtures.WatchedInstalls
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// What the shelf tells of an update, the game 1.1.0 installed and 1.2.0 released unless a case says otherwise.
class UpdateHolderTest {
    private val shelf = TestScope()
    private val worker = StandardTestDispatcher(shelf.testScheduler)

    private fun anUpdate(checked: Checked = Checked.Ready(RE_ROLL_1_2), installs: WatchedInstalls = WatchedInstalls()) =
        UpdateHolder(UpdateCases(PlannedCheck(checked), installs), shelf, worker)

    private fun UpdateHolder.settled(): UpdateScreen {
        shelf.advanceUntilIdle()
        return screen.value
    }

    @Test
    fun `nothing is told until the check has answered`() {
        // Given
        val expected = UpdateScreen.Quiet

        // When
        val actual = anUpdate().screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a newer release is offered`() {
        // Given
        val expected = UpdateScreen.Offered(RE_ROLL_1_2)

        // When
        val actual = anUpdate().settled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a game up to date is told nothing`() {
        // Given
        val expected = UpdateScreen.Quiet

        // When
        val actual = anUpdate(Checked.UpToDate).settled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check that failed is told nothing so the game goes on`() {
        // Given
        val expected = UpdateScreen.Quiet

        // When
        val actual = anUpdate(Checked.Failed("GitHub could not be reached")).settled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an update offered is never installed unless the player says so`() {
        // Given
        val installs = WatchedInstalls()
        val expected = emptyList<Update>()

        // When
        anUpdate(installs = installs).settled()
        val actual = installs.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an update put off is told no more and never installed`() {
        // Given
        val installs = WatchedInstalls()
        val update = anUpdate(installs = installs).also { it.settled() }
        val expected: Pair<UpdateScreen, List<Update>> = UpdateScreen.Quiet to emptyList()

        // When
        update.later()
        update.install()
        val actual = update.settled() to installs.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the update the player installs is the one offered and is installed once`() {
        // Given
        val installs = WatchedInstalls()
        val update = anUpdate(installs = installs).also { it.settled() }
        val expected = listOf(RE_ROLL_1_2)

        // When
        update.install()
        update.install()
        update.settled()
        val actual = installs.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an update being installed is told until its installer is handed over`() {
        // Given
        val update = anUpdate().also { it.settled() }
        val expected = UpdateScreen.Installing(RE_ROLL_1_2)

        // When
        update.install()
        val actual = update.screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer handed over is told so the game can close`() {
        // Given
        val update = anUpdate().also { it.settled() }
        val expected = UpdateScreen.HandedOver

        // When
        update.install()
        val actual = update.settled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tampered installer is told as not installed with why`() {
        // Given
        val update = anUpdate(installs = WatchedInstalls(Installed.Tampered)).also { it.settled() }
        val expected = UpdateScreen.Refused(Notice(CANT_UPDATE, listOf(TAMPERED)))

        // When
        update.install()
        val actual = update.settled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer that could not be fetched is told as not installed with what was said`() {
        // Given
        val update = anUpdate(installs = WatchedInstalls(Installed.Failed("the connection was reset"))).also { it.settled() }
        val expected = UpdateScreen.Refused(Notice(CANT_UPDATE, listOf("the connection was reset")))

        // When
        update.install()
        val actual = update.settled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the notice of an update not installed is put away`() {
        // Given
        val update = anUpdate(installs = WatchedInstalls(Installed.Tampered)).also { it.settled() }
        update.install()
        update.settled()
        val expected = UpdateScreen.Quiet

        // When
        update.later()
        val actual = update.settled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cancelling an update being installed goes back to the shelf and installs nothing`() {
        // Given
        val installs = WatchedInstalls()
        val update = anUpdate(installs = installs).also { it.settled() }
        val expected: Pair<UpdateScreen, List<Update>> = UpdateScreen.Quiet to emptyList()

        // When
        update.install()
        update.cancel()
        val actual = update.settled() to installs.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cancelling does nothing while no update is being installed`() {
        // Given
        val update = anUpdate().also { it.settled() }
        val expected = UpdateScreen.Offered(RE_ROLL_1_2)

        // When
        update.cancel()
        val actual = update.settled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an install that throws is told as not installed with what it threw`() {
        // Given
        val broken = BrokenUpdates("the disk is full")
        val update = UpdateHolder(UpdateCases(PlannedCheck(Checked.Ready(RE_ROLL_1_2)), broken), shelf, worker).also { it.settled() }
        val expected = UpdateScreen.Refused(Notice(CANT_UPDATE, listOf("the disk is full")))

        // When
        update.install()
        val actual = update.settled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check that throws is told nothing and throws nothing on so the game goes on`() {
        // Given
        val uncaught = mutableListOf<Throwable>()
        val scope = CoroutineScope(SupervisorJob() + worker + CoroutineExceptionHandler { _, thrown -> uncaught += thrown })
        val expected: Pair<UpdateScreen, List<Throwable>> = UpdateScreen.Quiet to emptyList()

        // When
        val update = UpdateHolder(UpdateCases(BrokenUpdates("GitHub answered nonsense"), WatchedInstalls()), scope, worker)
        shelf.advanceUntilIdle()
        val actual = update.screen.value to uncaught

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an update being installed is not put off`() {
        // Given
        val update = anUpdate().also { it.settled() }
        val expected = UpdateScreen.Installing(RE_ROLL_1_2)

        // When
        update.install()
        update.later()
        val actual = update.screen.value

        // Then
        assertEquals(expected, actual)
    }
}
