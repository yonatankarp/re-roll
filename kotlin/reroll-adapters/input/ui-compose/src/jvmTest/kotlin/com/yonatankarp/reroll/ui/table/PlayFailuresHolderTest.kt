package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.ui.fixtures.BROKEN
import com.yonatankarp.reroll.ui.fixtures.BrokenAnswers
import com.yonatankarp.reroll.ui.fixtures.BrokenLoads
import com.yonatankarp.reroll.ui.fixtures.BrokenStarts
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.frame.CANT_LOAD
import com.yonatankarp.reroll.ui.frame.CANT_OPEN
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

// What the game screen shows while the game works, and when a use case throws past what it tells.
class PlayFailuresHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    // A worker on a clock of its own, so the game is kept at work while the screen's time runs on.
    private val slowClock = TestCoroutineScheduler()
    private val slowWorker = StandardTestDispatcher(slowClock)

    private fun aStartOnTheOldRoad() =
        PlayHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(), table, slowWorker)

    @Test
    fun `a start still worked on once a moment has passed shows the screen busy`() {
        // Given
        val holder = aStartOnTheOldRoad()
        val expected = true

        // When
        table.advanceTimeBy(BUSY_AFTER + 1)
        table.runCurrent()
        val actual = holder.screen.value.busy

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a start worked on for less than a moment does not show the screen busy`() {
        // Given
        val holder = aStartOnTheOldRoad()
        val expected = false

        // When
        table.advanceTimeBy(BUSY_AFTER - 1)
        table.runCurrent()
        val actual = holder.screen.value.busy

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the screen is no longer busy once the start is shown`() {
        // Given
        val holder = aStartOnTheOldRoad()
        table.advanceTimeBy(BUSY_AFTER + 1)
        table.runCurrent()
        val expected = false to Page.of(aWalkOnTheOldRoad())

        // When
        slowClock.advanceUntilIdle()
        table.advanceUntilIdle()
        val actual = holder.screen.value.busy to holder.screen.value.page

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a start that throws is refused as an adventure that cannot be opened, with what it threw`() {
        // Given
        val holder = PlayHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(BrokenStarts()), table, worker)
        val expected = PlayScreen.Run.Refused(Notice(CANT_OPEN, listOf(BROKEN)))

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.run

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a load that throws is refused as a save that cannot be opened, with what it threw`() {
        // Given
        val runs = theRuns().let { RunCases(it.startRun, BrokenLoads(), it.answerDecision, it.autosave, it.saveRun, it.restartRun, it.readPicture, it.readSound, it.undoAnswer) }
        val holder = PlayHolder(cardOf(THE_OLD_ROAD), Opening.Load(SaveName(PluginId.of(THE_OLD_ROAD), "before the hill")), runs, table, worker)
        val expected = PlayScreen.Run.Refused(Notice(CANT_LOAD, listOf(BROKEN)))

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.run

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again a start that threw begins the run`() {
        // Given
        val holder = PlayHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(BrokenStarts(breaks = 1)), table, worker)
        table.advanceUntilIdle()
        val expected = Page.of(aWalkOnTheOldRoad())

        // When
        holder.playAgain()
        table.advanceUntilIdle()
        val actual = holder.screen.value.page

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that throws is told as failed and the page stays to be tried again`() {
        // Given
        val holder = PlayHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(answers = BrokenAnswers()), table, worker)
        table.advanceUntilIdle()
        val page = checkNotNull(holder.screen.value.page)
        val expected = PlayScreen.Note.Failed(BROKEN) to page

        // When
        holder.choose(page.numbered.first { it.option == UP_THE_HILL })
        table.advanceUntilIdle()
        val actual = holder.screen.value.note to holder.screen.value.page

        // Then
        assertEquals(expected, actual)
    }
}
