package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.content.RestartRun
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.BROKEN
import com.yonatankarp.reroll.ui.fixtures.BrokenAnswers
import com.yonatankarp.reroll.ui.fixtures.BrokenAutosaves
import com.yonatankarp.reroll.ui.fixtures.BrokenLoads
import com.yonatankarp.reroll.ui.fixtures.BrokenRestarts
import com.yonatankarp.reroll.ui.fixtures.BrokenSaves
import com.yonatankarp.reroll.ui.fixtures.BrokenStarts
import com.yonatankarp.reroll.ui.fixtures.CancelledStarts
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.HeldWorker
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TIMED_OUT
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.Unreadable
import com.yonatankarp.reroll.ui.fixtures.UnreadableAnswers
import com.yonatankarp.reroll.ui.fixtures.WatchedRestarts
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.frame.CANT_LOAD
import com.yonatankarp.reroll.ui.frame.CANT_OPEN
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals

// What the game screen shows while the game works, and when a use case throws past what it tells.
class PlayFailuresHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    // A worker that holds the start, so the game is kept at work while the screen's time runs on.
    private val slowWorker = HeldWorker()

    private fun aStartOnTheOldRoad() =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(), table, slowWorker)

    private fun RunCases.with(save: SaveRun = saveRun, autosave: Autosave = this.autosave, restart: RestartRun = restartRun) =
        RunCases(startRun, loadRun, answerDecision, autosave, save, restart, readPicture, readSound, undoAnswer)

    private fun aRunOnTheOldRoad(runs: RunCases, on: CoroutineContext = worker) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), runs, table, on).also { table.advanceUntilIdle() }

    private fun aLoadOf(chest: Chest, runs: RunCases) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.Load(SaveName(PluginId.of(THE_OLD_ROAD), BEFORE_THE_HILL)), runs, table, worker)
            .also { table.advanceUntilIdle() }

    private fun PlayHolder.goUpTheHill() {
        choose(checkNotNull(screen.value.page).numbered.first { it.option == UP_THE_HILL })
        table.advanceUntilIdle()
    }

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
        slowWorker.letGo()
        table.advanceUntilIdle()
        val actual = holder.screen.value.busy to holder.screen.value.page

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a start that throws is refused as an adventure that cannot be opened, with what it threw`() {
        // Given
        val holder = playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(BrokenStarts()), table, worker)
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
        val holder = playHolder(cardOf(THE_OLD_ROAD), Opening.Load(SaveName(PluginId.of(THE_OLD_ROAD), "before the hill")), runs, table, worker)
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
        val holder = playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(BrokenStarts(breaks = 1)), table, worker)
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
        val holder = playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(answers = BrokenAnswers()), table, worker)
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

    @Test
    fun `a save that throws is told as failed`() {
        // Given
        val holder = aRunOnTheOldRoad(theRuns().with(save = BrokenSaves()))
        val expected = PlayScreen.Note.Failed(BROKEN)

        // When
        holder.save()
        table.advanceUntilIdle()
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an autosave that throws is told as failed and the page stays`() {
        // Given
        val holder = aRunOnTheOldRoad(theRuns().with(autosave = BrokenAutosaves()))
        val expected = PlayScreen.Note.Failed(BROKEN) to holder.screen.value.page

        // When
        holder.goUpTheHill()
        val actual = holder.screen.value.note to holder.screen.value.page

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restart that throws is told as failed and the page stays`() {
        // Given
        val holder = aRunOnTheOldRoad(theRuns().with(restart = BrokenRestarts()))
        val expected = PlayScreen.Note.Failed(BROKEN) to holder.screen.value.page

        // When
        holder.restart()
        holder.startAgain()
        table.advanceUntilIdle()
        val actual = holder.screen.value.note to holder.screen.value.page

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that throws, waiting for an answer, is told as failed`() {
        // Given
        val answering = HeldWorker(free = true)
        val holder = aRunOnTheOldRoad(theRuns().with(save = BrokenSaves()), answering)
        answering.hold()
        holder.goUpTheHill()
        val expected = PlayScreen.Note.Failed(BROKEN)

        // When
        holder.save()
        answering.letGo()
        table.advanceUntilIdle()
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save waiting for an answer that throws is still made`() {
        // Given
        val answering = HeldWorker(free = true)
        val chest = Chest()
        val holder = aRunOnTheOldRoad(theRuns(answers = BrokenAnswers(), chest = chest), answering)
        answering.hold()
        holder.goUpTheHill()
        val expected = PlayScreen.Note.Saved to 1

        // When
        holder.save()
        answering.letGo()
        table.advanceUntilIdle()
        val actual = holder.screen.value.note to chest.saved.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a start cancelled with its screen is never told as refused`() {
        // Given
        val screen = Job()
        val holder = playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(), CoroutineScope(table.coroutineContext + screen), slowWorker)
        table.advanceUntilIdle()
        val expected = PlayScreen.Run.Opening

        // When
        screen.cancel()
        slowWorker.letGo()
        table.advanceUntilIdle()
        val actual = holder.screen.value.run

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a start whose use case cancels itself, as a timeout inside it does, is refused with what it said`() {
        // Given
        val expected = PlayScreen.Run.Refused(Notice(CANT_OPEN, listOf(TIMED_OUT)))

        // When
        val holder = aRunOnTheOldRoad(theRuns(CancelledStarts()))
        val actual = holder.screen.value.run

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again a start whose use case cancelled itself begins the run`() {
        // Given
        val holder = aRunOnTheOldRoad(theRuns(CancelledStarts(cancels = 1)))
        val expected = Page.of(aWalkOnTheOldRoad())

        // When
        holder.playAgain()
        table.advanceUntilIdle()
        val actual = holder.screen.value.page

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again a load whose page could not be read loads the save again, never starting afresh`() {
        // Given
        val chest = Chest().also { it(Unreadable(aWalkOnTheOldRoad()), BEFORE_THE_HILL) }
        val restarts = WatchedRestarts()
        val holder = aLoadOf(chest, theRuns(chest = chest, restarts = restarts))
        val expected = 2 to 0

        // When
        holder.playAgain()
        table.advanceUntilIdle()
        val actual = chest.loaded.size to restarts.asked.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after an answer whose page could not be read, the next press answers the run shown`() {
        // Given
        val answers = UnreadableAnswers()
        val holder = aRunOnTheOldRoad(theRuns(answers = answers))
        holder.goUpTheHill()
        val expected = listOf(true, true)

        // When
        holder.goUpTheHill()
        val actual = listOf(holder.screen.value.note == PlayScreen.Note.Failed(BROKEN), answers.asked[1] === answers.asked[0])

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again a refused restart that then throws names the restart, not a save`() {
        // Given
        val chest = Chest().also { it(aWalkOnTheOldRoad(), BEFORE_THE_HILL) }
        val holder = aLoadOf(chest, theRuns(chest = chest).with(restart = BrokenRestarts(refusals = 1)))
        holder.restart()
        holder.startAgain()
        table.advanceUntilIdle()
        val expected = PlayScreen.Run.Refused(Notice(CANT_OPEN, listOf(BROKEN)))

        // When
        holder.playAgain()
        table.advanceUntilIdle()
        val actual = holder.screen.value.run

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val BEFORE_THE_HILL = "before the hill"
    }
}
